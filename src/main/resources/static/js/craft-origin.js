const craftOrigin = document.querySelector("[data-craft-origin]");
if (craftOrigin) {
    fetch(craftOrigin.dataset.craftOrigin)
        .then(async response => {
            if (response.status !== 200) return;
            const { label } = await response.json();
            if (!label) return;
            craftOrigin.querySelector("[data-origin-label]").textContent = label;
            craftOrigin.hidden = false;
        })
        .catch(() => {
            // The label is optional and the detail page is already usable.
        });
}
