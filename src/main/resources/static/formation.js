const form = document.querySelector("#lineup-form");
const preset = document.querySelector("#preset");
const pitch = document.querySelector("#formation-pitch");
const available = document.querySelector("#formation-available");
const returnButton = document.querySelector("#formation-unassign");
const availableMessage = document.querySelector("#formation-no-available");
const feedback = document.querySelector("#formation-feedback");
const positionTemplate = document.querySelector("#formation-slot-template");

const layouts = new Map(Array.from(document.querySelectorAll("template[data-formation]"),
    template => [template.dataset.formation, template]));
const players = new Map(Array.from(available.querySelectorAll("[data-player]"),
    button => [button.dataset.player, button]));
const playerGroups = available.querySelectorAll("[data-position-group]");

const assignments = new Map(Array.from(pitch.querySelectorAll('input[type="hidden"]'),
    field => [field.name, field.value]).filter(([, id]) => players.has(id)));
const initialPreset = Array.from(preset.options).find(option => option.defaultSelected).value;
preset.value = initialPreset;

let selected = null;
let dragged = null;

function positionOf(id) {
    return Array.from(assignments).find(([, playerId]) => playerId === id)?.[0];
}

function updateBoard() {
    const assignedPlayers = new Set(assignments.values());
    for (const [id, button] of players) {
        button.disabled = false;
        button.hidden = assignedPlayers.has(id);
        button.setAttribute("aria-pressed", String(selected === id));
    }
    for (const group of playerGroups) {
        group.hidden = !group.querySelector("[data-player]:not([hidden])");
    }

    for (const slot of pitch.querySelectorAll(".formation-slot")) {
        const position = slot.dataset.position;
        const id = assignments.get(position);
        const name = players.get(id)?.textContent.trim();
        slot.querySelector(".slot-player").textContent = name ?? "Unassigned";
        slot.setAttribute("aria-label", position + ", " + (name ?? "unassigned"));
        slot.classList.toggle("is-selected", Boolean(id && selected === id));
        slot.classList.toggle("is-assigned", Boolean(id));
        slot.draggable = Boolean(id);
        slot.disabled = false;
        slot.parentElement.querySelector("input").value = id ?? "";
    }

    availableMessage.hidden = !players.size || players.size !== assignedPlayers.size;
    returnButton.hidden = !selected || !assignedPlayers.has(selected);
}

function selectPlayer(id) {
    selected = selected === id ? null : id;
    updateBoard();
    feedback.textContent = selected ? players.get(selected).textContent.trim() + " selected." : "";
}

function placePlayer(id, position) {
    assignments.delete(positionOf(id));
    assignments.set(position, id);
    selected = null;
    updateBoard();
    feedback.textContent = players.get(id).textContent.trim() + " assigned to " + position + ".";
}

function returnPlayer(id) {
    assignments.delete(positionOf(id));
    selected = null;
    updateBoard();
    players.get(id).focus();
    feedback.textContent = players.get(id).textContent.trim() + " returned to available players.";
}

available.addEventListener("click", event => {
    const player = event.target.closest("[data-player]");
    if (player) {
        selectPlayer(player.dataset.player);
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
    if (dragged && event.target.closest(".formation-slot, #formation-available")) {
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
