const copyFeedback = document.querySelector("#availability-copy-feedback");

for (const button of document.querySelectorAll(".copy-reply-link")) {
    const link = button.parentElement.querySelector(".player-reply-link");
    button.hidden = false;
    button.addEventListener("click", async () => {
        try {
            await navigator.clipboard.writeText(link.href);
            copyFeedback.textContent = "Player link copied.";
        } catch {
            window.prompt("Copy this player’s availability link:", link.href);
        }
    });
}
