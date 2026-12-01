document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("craft-create-form")
        || document.getElementById("craft-edit-form");
    if (!form) return;

    const endpoint = form.dataset.partAttributesUrl;
    const initialValues = window.initialPartProperties || {};
    const stateByCard = new WeakMap();
    let attributes = [];
    let requestSequence = 0;
    let cardSequence = 0;

    function categories() {
        return Array.from(document.querySelectorAll("#selected-category-inputs input[name='categoryIds']"))
            .map(input => input.value);
    }

    function loadInitialState(card) {
        const state = new Map();
        const partId = card.dataset.partId;
        const values = partId ? initialValues[partId] : [];
        (values || []).forEach(item => state.set(String(item.attributeId), {
            optionIds: (item.optionIds || []).map(String),
            otherValues: item.otherValues || [],
            valueText: item.valueText || "",
            valueNumber: item.valueNumber ?? "",
            valueHexes: item.valueHexes || [],
            unitId: item.unitId == null ? "" : String(item.unitId)
        }));
        stateByCard.set(card, state);
        return state;
    }

    function captureState(card) {
        let state = stateByCard.get(card);
        if (!state) state = loadInitialState(card);
        card.querySelectorAll(".part-property-card").forEach(propertyCard => {
            const id = propertyCard.dataset.attributeId;
            state.set(id, {
                optionIds: Array.from(propertyCard.querySelectorAll("[data-role='option']:checked"))
                    .map(input => input.value),
                otherValues: Array.from(propertyCard.querySelectorAll("[data-role='other']"))
                    .map(input => input.value),
                valueText: propertyCard.querySelector("[data-role='text']")?.value || "",
                valueNumber: propertyCard.querySelector("[data-role='number']")?.value || "",
                valueHexes: Array.from(propertyCard.querySelectorAll("[data-role='hex']"))
                    .map(input => input.value),
                unitId: propertyCard.querySelector("[data-role='unit']")?.value || ""
            });
        });
        return state;
    }

    function renderOptionValues(card, attribute, state) {
        (attribute.options || []).forEach(option => {
            const label = document.createElement("label");
            label.title = option.description || "";
            const input = document.createElement("input");
            input.type = attribute.multiSelect ? "checkbox" : "radio";
            input.name = `part-option-${card.dataset.uiId}-${attribute.id}`;
            input.value = option.id;
            input.dataset.role = "option";
            input.checked = (state.optionIds || []).includes(String(option.id));
            input.addEventListener("change", () => {
                if (!input.checked || attribute.multiSelect) return;
                if (attribute.type === "COLOR") {
                    card.querySelectorAll("[data-role='hex']").forEach(hex => hex.value = "");
                }
                if (attribute.type === "CHOICE") {
                    card.querySelectorAll("[data-role='other']").forEach(other => other.value = "");
                }
            });
            label.appendChild(input);
            if (attribute.type === "COLOR" && option.colorHex) {
                const swatch = document.createElement("span");
                swatch.style.cssText = `display:inline-block;width:18px;height:18px;background:${option.colorHex};border:1px solid #777;margin:0 5px`;
                label.appendChild(swatch);
            }
            label.append(document.createTextNode(` ${option.value}`));
            card.append(label, document.createElement("br"));
        });
    }

    function addOtherInput(container, value = "") {
        const input = document.createElement("input");
        input.type = "text";
        input.dataset.role = "other";
        input.value = value;
        input.placeholder = "Enter another value";
        container.appendChild(input);
    }

    function renderProperty(card, attribute, state) {
        const propertyCard = document.createElement("fieldset");
        propertyCard.className = "part-property-card";
        propertyCard.dataset.attributeId = attribute.id;
        propertyCard.dataset.type = attribute.type;
        const legend = document.createElement("legend");
        legend.textContent = attribute.name;
        propertyCard.appendChild(legend);

        if (attribute.type === "TEXT") {
            const input = document.createElement("input");
            input.type = "text";
            input.dataset.role = "text";
            input.value = state.valueText || "";
            input.placeholder = "Enter a value";
            propertyCard.appendChild(input);
        } else if (attribute.type === "NUMBER") {
            const input = document.createElement("input");
            input.type = "number";
            input.step = "any";
            input.dataset.role = "number";
            input.value = state.valueNumber ?? "";
            propertyCard.appendChild(input);
            if ((attribute.units || []).length > 0) {
                const unit = document.createElement("select");
                unit.dataset.role = "unit";
                const empty = document.createElement("option");
                empty.value = "";
                empty.textContent = "Select unit";
                unit.appendChild(empty);
                attribute.units.forEach(item => {
                    const option = document.createElement("option");
                    option.value = item.id;
                    option.textContent = `${item.name} (${item.symbol})`;
                    option.selected = String(item.id) === String(state.unitId || "");
                    unit.appendChild(option);
                });
                propertyCard.appendChild(unit);
            }
        } else if (attribute.type === "CHOICE" || attribute.type === "COLOR") {
            renderOptionValues(propertyCard, attribute, state);
            if (attribute.type === "CHOICE" && attribute.allowOther) {
                const otherContainer = document.createElement("div");
                otherContainer.dataset.role = "other-container";
                (state.otherValues || []).forEach(value => addOtherInput(otherContainer, value));
                const add = document.createElement("button");
                add.type = "button";
                add.textContent = "Add another value";
                add.addEventListener("click", () => addOtherInput(otherContainer));
                otherContainer.addEventListener("input", event => {
                    if (!attribute.multiSelect && event.target.matches("[data-role='other']")
                            && event.target.value.trim()) {
                        propertyCard.querySelectorAll("[data-role='option']")
                            .forEach(option => option.checked = false);
                    }
                });
                otherContainer.appendChild(add);
                propertyCard.appendChild(otherContainer);
            }
            if (attribute.type === "COLOR") {
                const hexContainer = document.createElement("div");
                hexContainer.dataset.role = "hex-container";
                (state.valueHexes || []).forEach(value => addHexInput(hexContainer, value));
                const addHex = document.createElement("button");
                addHex.type = "button";
                addHex.textContent = "Add HEX color";
                addHex.addEventListener("click", () => {
                    if (!attribute.multiSelect) {
                        propertyCard.querySelectorAll("[data-role='option']")
                            .forEach(option => option.checked = false);
                    }
                    addHexInput(hexContainer);
                });
                hexContainer.appendChild(addHex);
                propertyCard.appendChild(hexContainer);
            }
        }
        card.appendChild(propertyCard);
    }

    function addHexInput(container, value = "") {
        const input = document.createElement("input");
        input.type = "color";
        input.dataset.role = "hex";
        input.value = /^#[0-9a-f]{6}$/i.test(value) ? value : "#000000";
        container.insertBefore(input, container.lastChild);
    }

    function renderCard(card) {
        let state = captureState(card);
        const container = card.querySelector(".part-attributes");
        if (!container) return;
        const applicableIds = new Set(attributes.map(attribute => String(attribute.id)));
        for (const id of state.keys()) if (!applicableIds.has(id)) state.delete(id);
        container.replaceChildren();
        const heading = document.createElement("h5");
        heading.textContent = "Part Properties";
        container.appendChild(heading);
        if (attributes.length === 0) {
            const empty = document.createElement("p");
            empty.textContent = "No Part properties are available for the selected categories.";
            container.appendChild(empty);
            return;
        }
        attributes.forEach(attribute => renderProperty(container, attribute,
            state.get(String(attribute.id)) || {}));
    }

    async function loadAttributes() {
        const currentRequest = ++requestSequence;
        const params = new URLSearchParams();
        categories().forEach(id => params.append("categoryIds", id));
        document.querySelectorAll(".part-card").forEach(captureState);
        document.querySelectorAll(".part-card [data-field='propertiesSubmitted']")
            .forEach(input => input.value = "false");
        document.querySelectorAll(".part-attributes").forEach(container => {
            container.textContent = "Loading Part properties...";
        });
        try {
            const response = await fetch(`${endpoint}?${params}`);
            if (!response.ok) throw new Error("Unable to load Part properties.");
            const loaded = await response.json();
            if (currentRequest !== requestSequence) return;
            attributes = loaded;
            document.querySelectorAll(".part-card").forEach(renderCard);
            document.querySelectorAll(".part-card [data-field='propertiesSubmitted']")
                .forEach(input => input.value = "true");
        } catch (error) {
            if (currentRequest !== requestSequence) return;
            document.querySelectorAll(".part-attributes").forEach(container => {
                container.textContent = "Unable to load Part properties. Please try again.";
            });
        }
    }

    function assignPropertyNames() {
        const cards = Array.from(form.querySelectorAll(".part-card"));
        cards.forEach((card, partIndex) => {
            const marker = card.querySelector("[data-field='propertiesSubmitted']");
            if (marker) {
                marker.name = `parts[${partIndex}].propertiesSubmitted`;
            }
            let propertyIndex = 0;
            card.querySelectorAll(".part-property-card").forEach(propertyCard => {
                const id = propertyCard.dataset.attributeId;
                const options = Array.from(propertyCard.querySelectorAll("[data-role='option']:checked"));
                const others = Array.from(propertyCard.querySelectorAll("[data-role='other']"))
                    .filter(input => input.value.trim());
                const text = propertyCard.querySelector("[data-role='text']");
                const number = propertyCard.querySelector("[data-role='number']");
                const hexes = Array.from(propertyCard.querySelectorAll("[data-role='hex']"))
                    .filter(input => input.value.trim());
                const unit = propertyCard.querySelector("[data-role='unit']");
                const hasValue = options.length || others.length || (text && text.value.trim())
                    || (number && number.value !== "") || hexes.length;
                if (!hasValue) return;
                const prefix = `parts[${partIndex}].attributeValues[${propertyIndex}]`;
                const attributeId = document.createElement("input");
                attributeId.type = "hidden";
                attributeId.name = `${prefix}.attributeId`;
                attributeId.value = id;
                propertyCard.appendChild(attributeId);
                options.forEach(input => input.name = `${prefix}.optionIds`);
                others.forEach((input, index) => input.name = `${prefix}.otherValues[${index}]`);
                if (text) text.name = `${prefix}.valueText`;
                if (number) number.name = `${prefix}.valueNumber`;
                hexes.forEach((input, index) => input.name = `${prefix}.valueHexes[${index}]`);
                if (unit?.value) unit.name = `${prefix}.unitId`;
                propertyIndex++;
            });
        });
    }

    document.querySelectorAll(".part-card").forEach(card => {
        card.dataset.uiId = `part-${cardSequence++}`;
        loadInitialState(card);
    });
    window.addEventListener("craft-categories-changed", loadAttributes);
    window.addEventListener("craft-part-added", event => {
        const card = event.detail;
        if (!card.dataset.uiId) card.dataset.uiId = `part-${cardSequence++}`;
        stateByCard.set(card, new Map());
        if (attributes.length) renderCard(card);
        if (attributes.length) {
            const marker = card.querySelector("[data-field='propertiesSubmitted']");
            if (marker) marker.value = "true";
        }
        else loadAttributes();
    });
    form.addEventListener("submit", assignPropertyNames);
    loadAttributes();
});
