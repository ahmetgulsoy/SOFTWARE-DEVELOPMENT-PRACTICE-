const PropertyOptions = (() => {
    const refreshByCard = new WeakMap();
    let nextId = 0;

    function element(tag, className, text) {
        const node = document.createElement(tag);
        node.className = className;
        if (text !== undefined) node.textContent = text;
        return node;
    }

    function button(className, text) {
        const node = element("button", className, text);
        node.type = "button";
        return node;
    }

    function addHelp(container, value, description) {
        if (!description?.trim()) return;
        const help = button("property-option-help", "i");
        help.setAttribute("aria-label", `About ${value}`);
        help.dataset.optionHelp = "";
        help.dataset.bsTitle = description.trim();
        container.append(help);
    }

    function render(card, attribute, state, inputName) {
        if (!attribute.options?.length) return;
        const multiple = attribute.multiSelect;
        const dropdown = element("div", "dropdown property-options");
        const trigger = button("dropdown-toggle property-options-trigger text-wrap text-start");
        const selectedLabel = element("span", "");
        trigger.append(selectedLabel);
        trigger.setAttribute("aria-label", `Select ${attribute.name}`);
        trigger.setAttribute("aria-expanded", "false");
        trigger.dataset.bsToggle = "dropdown";
        trigger.dataset.bsAutoClose = "outside";
        const menu = element("div", "dropdown-menu property-options-menu p-2");
        menu.id = `property-options-${++nextId}`;
        trigger.setAttribute("aria-controls", menu.id);
        const list = element("div", "property-options-list");
        const chips = element("div", "property-options-chips d-flex flex-wrap gap-2");
        const initialIds = new Set((state.optionIds || []).map(String));
        let choices;

        function refresh() {
            const selected = choices.filter(({input}) => input.checked);
            selectedLabel.textContent = multiple
                ? (selected.length ? `${selected.length} selected` : "Select options")
                : (selected[0]?.option.value || "Select an option");
            trigger.setAttribute("aria-label", `${attribute.name}, ${selectedLabel.textContent}`);
            chips.replaceChildren();
            for (const {input, option, select} of choices) {
                select.setAttribute("aria-pressed", String(input.checked));
                select.classList.toggle("active", input.checked);
                if (multiple && input.checked) {
                    const chip = button("property-option-chip", `${option.value} ×`);
                    chip.setAttribute("aria-label", `Remove ${option.value}`);
                    chip.addEventListener("click", () => {
                        input.checked = false;
                        const index = Array.from(chips.children).indexOf(chip);
                        refresh();
                        (chips.children[index] || chips.lastElementChild || trigger).focus();
                    });
                    chips.append(chip);
                }
            }
        }

        function close() {
            bootstrap.Dropdown.getOrCreateInstance(trigger).hide();
            trigger.focus();
        }

        if (multiple && attribute.options.length > 8) {
            const search = element("input", "form-control form-control-sm mb-2");
            search.type = "search";
            search.placeholder = "Search options";
            search.setAttribute("aria-label", `Search ${attribute.name} options`);
            // Enter in the search field should not submit the surrounding Craft form.
            search.addEventListener("keydown", event => {
                if (event.key === "Enter") event.preventDefault();
            });
            search.addEventListener("input", () => {
                const query = search.value.trim().toLocaleLowerCase();
                let matches = 0;
                for (const {row, option} of choices) {
                    row.hidden = !option.value.toLocaleLowerCase().includes(query);
                    if (!row.hidden) matches++;
                }
                empty.hidden = matches > 0;
            });
            const empty = element("p", "small text-muted px-2 mb-0", "No matching options.");
            empty.hidden = true;
            menu.append(search, list, empty);
        } else {
            menu.append(list);
        }

        if (!multiple) {
            const clear = button("dropdown-item property-option-select", "Clear selection");
            clear.addEventListener("click", () => {
                PropertyOptions.clear(card);
                close();
            });
            list.append(clear);
        }

        choices = attribute.options.map(option => {
            const row = element("div", "property-options-row");
            const input = document.createElement("input");
            input.type = multiple ? "checkbox" : "radio";
            input.name = inputName;
            input.value = option.id;
            input.dataset.role = "option";
            input.hidden = true;
            input.checked = initialIds.has(String(option.id));
            const select = button("dropdown-item property-option-select");
            if (attribute.type === "COLOR" && option.colorHex) {
                const swatch = element("span", "property-color-swatch flex-shrink-0");
                swatch.style.backgroundColor = option.colorHex;
                swatch.setAttribute("aria-hidden", "true");
                select.append(swatch);
            }
            select.append(document.createTextNode(option.value));
            select.addEventListener("click", () => {
                input.checked = multiple ? !input.checked : true;
                if (!multiple) {
                    card.querySelectorAll('[data-role="other"]').forEach(custom => custom.value = "");
                    card.querySelectorAll('[data-role="hex"]').forEach(custom => {
                        (custom.closest(".hex-input-row") || custom).remove();
                    });
                    const addHex = card.querySelector('[data-role="hex-container"] button');
                    if (addHex) addHex.disabled = false;
                }
                refresh();
                if (!multiple) close();
            });
            row.append(input, select);
            addHelp(row, option.value, option.description);
            list.append(row);
            return {input, option, row, select};
        });

        refreshByCard.set(card, refresh);
        dropdown.addEventListener("hide.bs.dropdown", () => {
            menu.querySelectorAll("[data-option-help]").forEach(help => {
                bootstrap.Tooltip.getInstance(help)?.hide();
            });
        });
        dropdown.append(trigger, menu, chips);
        card.append(dropdown);
        refresh();
    }

    function clear(card) {
        card.querySelectorAll('[data-role="option"]:checked').forEach(input => input.checked = false);
        refreshByCard.get(card)?.();
    }

    document.addEventListener("DOMContentLoaded", () => {
        for (const value of document.querySelectorAll("[data-property-description]")) {
            addHelp(value, value.dataset.propertyLabel, value.dataset.propertyDescription);
        }
        new bootstrap.Tooltip(document.body, {
            selector: "[data-option-help]",
            customClass: "property-help-tooltip"
        });
        document.addEventListener("click", event => event.target.closest("[data-option-help]")?.focus());
    });

    return {render, clear};
})();
