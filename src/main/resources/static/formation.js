const form = document.querySelector("#lineup-form");
const preset = document.querySelector("#preset");
const pitch = document.querySelector("#formation-pitch");
const available = document.querySelector("#formation-available");
const benchPanel = document.querySelector("#formation-bench");
const benchField = document.querySelector("#lineup-bench");
const addToBenchButton = document.querySelector("#formation-add-bench");
const returnButton = document.querySelector("#formation-unassign");
const availableMessage = document.querySelector("#formation-no-available");
const benchMessage = document.querySelector("#formation-empty-bench");
const lineupCount = document.querySelector("#lineup-count");
const warnings = document.querySelector("#lineup-warnings");
const feedback = document.querySelector("#formation-feedback");
const positionTemplate = document.querySelector("#formation-slot-template");

const layouts = new Map(Array.from(document.querySelectorAll("template[data-formation]"),
    template => [template.dataset.formation, template]));
const players = new Map(Array.from(available.querySelectorAll("[data-player]"),
    button => [button.dataset.player, button]));
const playerGroups = available.querySelectorAll("[data-position-group]");
const benchButtons = benchPanel.querySelectorAll("[data-player]");
const rosterBadges = document.querySelectorAll("[data-roster-player]");

const assignments = new Map(Array.from(pitch.querySelectorAll('input[type="hidden"]'),
    field => [field.name, field.value]).filter(([, id]) => players.has(id)));
const bench = new Set(benchField.value.split(",").filter(id => players.has(id) && !positionOf(id)));
const initialPreset = Array.from(preset.options).find(option => option.defaultSelected).value;
preset.value = initialPreset;

let selected = null;
let dragged = null;

function positionOf(id) {
    return Array.from(assignments).find(([, playerId]) => playerId === id)?.[0];
}

function roleFor(position) {
    if (position === "GK") return "GK";
    if (position.endsWith("B")) return "DEF";
    if (position.endsWith("M")) return "MID";
    return "ATT";
}

function updateBoard() {
    const assignedPlayers = new Set(assignments.values());
    for (const [id, button] of players) {
        button.disabled = false;
        button.hidden = assignedPlayers.has(id) || bench.has(id);
        button.setAttribute("aria-pressed", String(selected === id));
    }
    for (const group of playerGroups) {
        group.hidden = !group.querySelector("[data-player]:not([hidden])");
    }
    for (const button of benchButtons) {
        button.hidden = !bench.has(button.dataset.player);
        button.setAttribute("aria-pressed", String(selected === button.dataset.player));
    }
    for (const badge of rosterBadges) {
        const id = badge.dataset.rosterPlayer;
        badge.textContent = assignedPlayers.has(id) ? "Starting XI" : bench.has(id) ? "Bench" : "Available";
    }

    const slots = pitch.querySelectorAll(".formation-slot");
    warnings.replaceChildren();
    for (const slot of slots) {
        const position = slot.dataset.position;
        const id = assignments.get(position);
        const player = players.get(id);
        const name = player?.textContent.trim();
        const role = player?.dataset.role;
        const outOfPosition = role && role !== "Other" && role !== roleFor(position);
        const unavailable = player?.dataset.unavailable === "true";
        slot.querySelector(".slot-player").textContent = name ?? "Unassigned";
        slot.setAttribute("aria-label", position + ", " + (name ?? "unassigned") + (unavailable ? ", unavailable" : ""));
        slot.toggleAttribute("data-unavailable", unavailable);
        slot.classList.toggle("is-selected", Boolean(id && selected === id));
        slot.classList.toggle("is-assigned", Boolean(id));
        if (outOfPosition) {
            const warning = document.createElement("li");
            warning.textContent = name + " is listed as " + role + " and is playing at " + position + ".";
            warnings.append(warning);
        }
        if (unavailable) {
            const warning = document.createElement("li");
            warning.textContent = name + " is unavailable for this fixture.";
            warnings.append(warning);
        }
        slot.draggable = Boolean(id);
        slot.disabled = false;
        slot.parentElement.querySelector("input").value = id ?? "";
    }

    const empty = slots.length - assignedPlayers.size;
    lineupCount.textContent = assignedPlayers.size + "/" + slots.length + " starting · " + empty
        + " open · " + bench.size + " substitutes";
    warnings.hidden = !warnings.childElementCount;
    benchField.value = Array.from(bench).join(",");
    benchMessage.hidden = bench.size > 0;
    availableMessage.hidden = !players.size || players.size !== assignedPlayers.size + bench.size;
    returnButton.hidden = !selected || (!assignedPlayers.has(selected) && !bench.has(selected));
    addToBenchButton.hidden = !selected || bench.has(selected);
}

function selectPlayer(id) {
    selected = selected === id ? null : id;
    updateBoard();
    feedback.textContent = selected ? players.get(selected).textContent.trim() + " selected." : "";
}

function placePlayer(id, position) {
    bench.delete(id);
    assignments.delete(positionOf(id));
    assignments.set(position, id);
    selected = null;
    updateBoard();
    feedback.textContent = players.get(id).textContent.trim() + " assigned to " + position + ".";
}

function returnPlayer(id) {
    bench.delete(id);
    assignments.delete(positionOf(id));
    selected = null;
    updateBoard();
    players.get(id).focus();
    feedback.textContent = players.get(id).textContent.trim() + " returned to available players.";
}

function benchPlayer(id) {
    assignments.delete(positionOf(id));
    bench.add(id);
    selected = null;
    updateBoard();
    feedback.textContent = players.get(id).textContent.trim() + " added to the bench.";
}

function selectPlayerButton(event) {
    const player = event.target.closest("[data-player]");
    if (player) {
        selectPlayer(player.dataset.player);
    }
}
available.addEventListener("click", selectPlayerButton);
benchPanel.addEventListener("click", selectPlayerButton);
addToBenchButton.addEventListener("click", () => {
    if (selected) {
        const id = selected;
        benchPlayer(id);
        Array.from(benchButtons).find(button => button.dataset.player === id)?.focus();
    }
});
returnButton.addEventListener("click", () => returnPlayer(selected));

pitch.addEventListener("click", event => {
    const slot = event.target.closest(".formation-slot");
    if (!slot) {
        return;
    }
    const position = slot.dataset.position;
    const occupant = assignments.get(position);
    if (selected && selected !== occupant) {
        placePlayer(selected, position);
    } else if (occupant) {
        selectPlayer(occupant);
    }
});

form.addEventListener("dragstart", event => {
    const source = event.target.closest("[data-player], .formation-slot");
    const id = source?.dataset.player ?? assignments.get(source?.dataset.position);
    if (id) {
        dragged = id;
        event.dataTransfer.setData("text/plain", id);
        event.dataTransfer.effectAllowed = "move";
    }
});
form.addEventListener("dragend", () => { dragged = null; });

form.addEventListener("dragover", event => {
    if (dragged && event.target.closest(".formation-slot, #formation-available, #formation-bench")) {
        event.preventDefault();
        event.dataTransfer.dropEffect = "move";
    }
});

form.addEventListener("drop", event => {
    if (!dragged) {
        return;
    }
    const slot = event.target.closest(".formation-slot");
    if (slot) {
        event.preventDefault();
        placePlayer(dragged, slot.dataset.position);
    } else if (event.target.closest("#formation-bench")) {
        event.preventDefault();
        benchPlayer(dragged);
    } else if (event.target.closest("#formation-available")) {
        event.preventDefault();
        returnPlayer(dragged);
    }
});

preset.addEventListener("change", () => {
    const layout = layouts.get(preset.value).content.cloneNode(true);
    const positions = new Set();

    for (const row of layout.querySelectorAll(".formation-row")) {
        for (const position of row.dataset.positions.split(" ")) {
            positions.add(position);
            const slot = positionTemplate.content.cloneNode(true);
            slot.querySelector(".formation-slot").dataset.position = position;
            slot.querySelector(".slot-position").textContent = position;
            slot.querySelector("input").name = position;
            row.append(slot);
        }
    }

    for (const position of assignments.keys()) {
        if (!positions.has(position)) {
            assignments.delete(position);
        }
    }
    pitch.replaceChildren(layout);
    selected = null;
    updateBoard();
});

updateBoard();
preset.disabled = false;
document.querySelector("#formation-save").disabled = false;
