function bindBackstoryForm(section) {
    const form = section.querySelector('#add-backstory-form');
    if (!form) return;

    const openButton = section.querySelector('[data-backstory-open]');
    const cancelButton = form.querySelector('[data-backstory-cancel]');
    const submitButton = form.querySelector('button[type="submit"]');
    const input = form.elements.content;
    const error = form.querySelector('[data-backstory-error]');

    function showError(message) {
        error.textContent = message;
        error.hidden = !message;
    }

    openButton.addEventListener('click', () => {
        form.hidden = false;
        openButton.setAttribute('aria-expanded', 'true');
        input.focus();
    });
    cancelButton.addEventListener('click', () => {
        input.value = '';
        showError('');
        form.hidden = true;
        openButton.setAttribute('aria-expanded', 'false');
        openButton.focus();
    });
    input.addEventListener('input', () => showError(''));

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!input.value.trim()) {
            showError('Enter a backstory.');
            input.focus();
            return;
        }

        const body = new URLSearchParams(new FormData(form));
        submitButton.disabled = true;
        cancelButton.disabled = true;
        input.readOnly = true;
        showError('');
        try {
            const response = await fetch(form.action, { method: 'POST', body });
            if (!response.ok) throw new Error('Backstory request failed');

            const page = new DOMParser().parseFromString(await response.text(), 'text/html');
            const updated = page.querySelector('#backstories');
            const updatedForm = updated?.querySelector('#add-backstory-form');
            if (!updatedForm) throw new Error('Backstory form unavailable');

            if (!updatedForm.hidden) {
                showError(updatedForm.querySelector('[data-backstory-error]').textContent);
                input.focus();
                return;
            }

            section.replaceWith(updated);
            bindBackstoryForm(updated);
            updated.querySelector('[data-backstory-open]').focus();
        } catch {
            showError('Could not confirm that your backstory was saved. Your text is still here.');
            input.focus();
        } finally {
            submitButton.disabled = false;
            cancelButton.disabled = false;
            input.readOnly = false;
        }
    });
}

const backstorySection = document.querySelector('#backstories');
if (backstorySection) bindBackstoryForm(backstorySection);
