const propertyForm = document.querySelector('#create-property');
const optionRows = propertyForm.querySelector('[data-option-rows]');
const optionTemplate = propertyForm.querySelector('[data-option-template]');

function updatePropertyFields() {
    const type = propertyForm.elements.type.value;
    const color = type === 'COLOR';
    const choice = type === 'CHOICE';
    const visible = {
        categories: propertyForm.elements.common.value === 'false',
        units: type === 'NUMBER',
        selection: choice || color,
        other: choice,
        options: choice || color
    };
    propertyForm.querySelectorAll('[data-config]').forEach(group => {
        const displayed = visible[group.dataset.config];
        group.classList.toggle('d-none', !displayed);
        group.querySelectorAll('input, select, button').forEach(control => control.disabled = !displayed);
    });
    optionRows.querySelectorAll('[data-option-color]').forEach(label => {
        label.hidden = !color;
        label.querySelector('input').disabled = !color;
    });
    optionRows.querySelectorAll('[data-option-row]').forEach((row, index) => {
        row.querySelectorAll('[data-option-field]').forEach(input => {
            input.name = `options[${index}].${input.dataset.optionField}`;
        });
    });
}

propertyForm.elements.type.addEventListener('change', updatePropertyFields);
propertyForm.elements.common.addEventListener('change', updatePropertyFields);
propertyForm.querySelector('[data-add-option]').addEventListener('click', () => {
    const row = optionTemplate.content.cloneNode(true);
    optionRows.append(row);
    optionRows.lastElementChild.querySelector('[data-option-field="value"]').focus();
    updatePropertyFields();
});
optionRows.addEventListener('click', event => {
    if (!event.target.matches('[data-remove-option]')) return;
    event.target.closest('[data-option-row]').remove();
    updatePropertyFields();
});
updatePropertyFields();
