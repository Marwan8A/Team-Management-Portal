const printButton = document.querySelector("#print-match-sheet");
const matchDetails = document.querySelector(".sheet-details-form");
printButton.hidden = false;
printButton.addEventListener("click", () => window.print());
matchDetails?.addEventListener("input", () => {
    printButton.disabled = Array.from(matchDetails.querySelectorAll("input:not([type=hidden])"))
        .some(input => input.value !== input.defaultValue);
});
