document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("discovery-form");
    const filtersContainer = document.getElementById("property-filters");
    const categoryInputs = Array.from(document.querySelectorAll(".category-filter"));
    const pageInput = document.getElementById("page-parameter");
    const paramsAtLoad = new URLSearchParams(window.location.search);

    function selectedCategories() {
        return categoryInputs.filter(input => input.checked).map(input => input.value);
    }

    function selectedPropertyValues() {
        const result = new Map();
        filtersContainer.querySelectorAll("input[type=hidden][name^='pv.']")
            .forEach(input => {
                const attributeId = input.name.substring(3);
                if (!result.has(attributeId)) result.set(attributeId, []);
                result.get(attributeId).push(input.value);
            });
        return result;
    }

    function addSelectedValue(group, attributeId, value) {
        const selectedContainer = group.querySelector(".selected-filter-values");
        const existing = Array.from(selectedContainer.querySelectorAll("input[type=hidden]"));
        if (existing.some(input => input.value.toLocaleLowerCase() === value.toLocaleLowerCase())) return;

        const chip = document.createElement("span");
        chip.className = "badge text-bg-secondary me-1 mb-1";
        chip.append(document.createTextNode(value + " "));

        const hidden = document.createElement("input");
        hidden.type = "hidden";
        hidden.name = `pv.${attributeId}`;
        hidden.value = value;

        const remove = document.createElement("button");
        remove.type = "button";
        remove.className = "btn-close btn-close-white ms-1";
        remove.setAttribute("aria-label", `Remove ${value}`);
        remove.addEventListener("click", () => {
            chip.remove();
            hidden.remove();
        });

        chip.appendChild(remove);
        selectedContainer.append(chip, hidden);
    }

    async function fetchSuggestions(attributeId, query, container, group) {
        const params = new URLSearchParams();
        params.set("attributeId", attributeId);
        params.set("q", query);
        selectedCategories().forEach(id => params.append("categoryIds", id));

        const response = await fetch(`/discovery/suggestions?${params}`);
        if (!response.ok) return;
        const values = await response.json();
        container.replaceChildren();
        values.forEach(value => {
            const button = document.createElement("button");
            button.type = "button";
            button.className = "list-group-item list-group-item-action py-1";
            button.textContent = value;
            button.addEventListener("click", () => {
                addSelectedValue(group, attributeId, value);
                container.replaceChildren();
                group.querySelector(".suggestion-query").value = "";
            });
            container.appendChild(button);
        });
    }

    async function renderFilters(preservedValues = new Map(), preservedNumeric = new Map()) {
        const params = new URLSearchParams();
        selectedCategories().forEach(id => params.append("categoryIds", id));
        filtersContainer.innerHTML = "<p class='text-muted'>Loading filters...</p>";

        const response = await fetch(`/discovery/filters?${params}`);
        if (!response.ok) {
            filtersContainer.textContent = "Unable to load property filters.";
            return;
        }

        const properties = await response.json();
        filtersContainer.replaceChildren();
        if (properties.length === 0) {
            filtersContainer.innerHTML = "<p class='text-muted'>No properties for these categories.</p>";
            return;
        }

        properties.forEach(property => {
            const group = document.createElement("fieldset");
            group.className = "mb-3 property-filter-group";
            group.dataset.attributeId = property.id;

            const legend = document.createElement("legend");
            legend.className = "fs-6 fw-semibold";
            legend.textContent = property.name;

            if (property.type === "NUMBER") {
                const state = preservedNumeric.get(String(property.id)) || {};
                const numberLabel = document.createElement("label");
                numberLabel.className = "form-label";
                numberLabel.htmlFor = `pn-${property.id}`;
                numberLabel.textContent = "Value";
                const numberInput = document.createElement("input");
                numberInput.type = "number";
                numberInput.step = "any";
                numberInput.className = "form-control mb-2";
                numberInput.id = `pn-${property.id}`;
                numberInput.name = `pn.${property.id}`;
                numberInput.value = state.value || "";
                if (property.unitBased && property.units.length === 0) numberInput.disabled = true;
                group.append(legend, numberLabel, numberInput);

                const operatorLabel = document.createElement("label");
                operatorLabel.className = "form-label";
                operatorLabel.htmlFor = `po-${property.id}`;
                operatorLabel.textContent = "Comparison";
                const operator = document.createElement("select");
                operator.className = "form-select mb-2";
                operator.id = `po-${property.id}`;
                operator.name = `po.${property.id}`;
                if (property.unitBased && property.units.length === 0) operator.disabled = true;
                [["=", "Equal to (=)"], ["<", "Less than (<)"], ["<=", "Less than or equal (<=)"],
                    [">", "Greater than (>)"], [">=", "Greater than or equal (>=)"]]
                    .forEach(([value, label]) => {
                        const option = document.createElement("option");
                        option.value = value;
                        option.textContent = label;
                        option.selected = (state.operator || "=") === value;
                        operator.appendChild(option);
                    });
                group.append(operatorLabel, operator);

                if (property.unitBased && property.units.length > 0) {
                    const unitLabel = document.createElement("label");
                    unitLabel.className = "form-label";
                    unitLabel.htmlFor = `pu-${property.id}`;
                    unitLabel.textContent = "Unit";
                    const units = document.createElement("select");
                    units.className = "form-select";
                    units.id = `pu-${property.id}`;
                    units.name = `pu.${property.id}`;
                    units.required = Boolean(numberInput.value.trim());
                    const emptyUnit = document.createElement("option");
                    emptyUnit.value = "";
                    emptyUnit.textContent = "Select unit";
                    units.appendChild(emptyUnit);
                    property.units.forEach(unit => {
                        const option = document.createElement("option");
                        option.value = unit.id;
                        option.textContent = `${unit.name} (${unit.symbol})`;
                        option.selected = String(state.unitId || "") === String(unit.id);
                        units.appendChild(option);
                    });
                    numberInput.addEventListener("input", () => {
                        units.required = Boolean(numberInput.value.trim());
                    });
                    group.append(unitLabel, units);
                } else if (property.unitBased) {
                    const noUnits = document.createElement("p");
                    noUnits.className = "form-text text-warning";
                    noUnits.textContent = "No active units are configured for this property.";
                    group.appendChild(noUnits);
                }
                filtersContainer.appendChild(group);
                return;
            }

            const query = document.createElement("input");
            query.type = "search";
            query.className = "form-control form-control-sm suggestion-query";
            query.placeholder = "Find used values...";
            query.autocomplete = "off";

            const suggestions = document.createElement("div");
            suggestions.className = "list-group mt-1 property-suggestions";

            const selected = document.createElement("div");
            selected.className = "selected-filter-values mt-2";

            group.append(legend, query, suggestions, selected);
            filtersContainer.appendChild(group);

            (preservedValues.get(String(property.id)) || []).forEach(value =>
                addSelectedValue(group, property.id, value));

            let timer;
            query.addEventListener("input", () => {
                clearTimeout(timer);
                timer = setTimeout(() => fetchSuggestions(
                    property.id, query.value.trim(), suggestions, group), 180);
            });
        });
    }

    categoryInputs.forEach(input => input.addEventListener("change", () => {
        renderFilters(selectedPropertyValues(), selectedNumericFilters());
    }));

    function selectedNumericFilters() {
        const result = new Map();
        filtersContainer.querySelectorAll("input[name^='pn.']").forEach(input => {
            const id = input.name.substring(3);
            result.set(id, {
                value: input.value,
                operator: filtersContainer.querySelector(`[name='po.${id}']`)?.value || "=",
                unitId: filtersContainer.querySelector(`[name='pu.${id}']`)?.value || ""
            });
        });
        return result;
    }

    form.addEventListener("submit", () => {
        pageInput.value = "0";
    });

    document.querySelectorAll(".view-switch").forEach(button => button.addEventListener("click", () => {
        document.getElementById("view-parameter").value = button.dataset.view;
        pageInput.value = "0";
        form.requestSubmit();
    }));

    function renderPagination() {
        const pagination = document.getElementById("pagination");
        if (!pagination) return;
        const currentPage = Number(pagination.dataset.currentPage);
        const totalPages = Number(pagination.dataset.totalPages);
        const list = pagination.querySelector("ul");
        if (totalPages < 2) {
            pagination.hidden = true;
            return;
        }

        const start = Math.max(0, Math.min(currentPage - 2, totalPages - 5));
        const end = Math.min(totalPages, start + 5);
        for (let index = start; index < end; index++) {
            const item = document.createElement("li");
            item.className = `page-item${index === currentPage ? " active" : ""}`;
            const link = document.createElement("a");
            link.className = "page-link";
            link.textContent = String(index + 1);
            const pageParams = new URLSearchParams(window.location.search);
            pageParams.set("page", String(index));
            link.href = `/discovery?${pageParams}`;
            item.appendChild(link);
            list.appendChild(item);
        }
    }

    const initialValues = new Map();
    const initialNumericValues = new Map();
    for (const [key, value] of paramsAtLoad.entries()) {
        const match = /^pv\.(\d+)$/.exec(key);
        if (match) {
            if (!initialValues.has(match[1])) initialValues.set(match[1], []);
            initialValues.get(match[1]).push(value);
        }
    }
    for (const [key, value] of paramsAtLoad.entries()) {
        const match = /^pn\.(\d+)$/.exec(key);
        if (match) {
            initialNumericValues.set(match[1], {
                value,
                operator: paramsAtLoad.get(`po.${match[1]}`) || "=",
                unitId: paramsAtLoad.get(`pu.${match[1]}`) || ""
            });
        }
    }
    renderFilters(initialValues, initialNumericValues);
    renderPagination();
});
