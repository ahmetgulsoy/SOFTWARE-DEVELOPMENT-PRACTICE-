function initializeImagePicker(picker) {
    const input = picker.querySelector('[data-image-input]');
    const add = picker.querySelector('[data-image-add]');
    const count = picker.querySelector('[data-image-count]');
    const error = picker.querySelector('[data-image-error]');
    const limit = Number(picker.dataset.limit);
    const selected = new Map();
    let removing = false;

    function showError(message) {
        error.textContent = message;
        error.hidden = !message;
    }

    function update() {
        const total = picker.querySelectorAll('[data-saved-image]').length + selected.size;
        count.textContent = `${total} / ${limit} images`;
        add.hidden = total >= limit;
        add.disabled = removing;
        const transfer = new DataTransfer();
        selected.forEach((_, file) => transfer.items.add(file));
        input.files = transfer.files;
    }

    function preview(file) {
        const tile = document.createElement('div');
        tile.className = 'image-picker-thumbnail';
        tile.dataset.newImage = '';
        const image = document.createElement('img');
        const url = URL.createObjectURL(file);
        image.src = url;
        image.alt = file.name;
        const badge = document.createElement('span');
        badge.className = 'badge text-bg-light';
        badge.textContent = 'New image';
        const remove = document.createElement('button');
        remove.className = 'image-remove btn btn-light btn-sm';
        remove.type = 'button';
        remove.setAttribute('aria-label', `Remove ${file.name}`);
        remove.textContent = '×';
        remove.addEventListener('click', () => {
            selected.delete(file);
            URL.revokeObjectURL(url);
            tile.remove();
            showError('');
            update();
            add.focus();
        });
        selected.set(file, url);
        tile.append(image, badge, remove);
        add.before(tile);
    }

    add.addEventListener('click', () => input.click());
    input.addEventListener('change', () => {
        showError('');
        const files = [...input.files];
        const available = limit - picker.querySelectorAll('[data-saved-image]').length - selected.size;
        const newFiles = files.filter(file => ![...selected.keys()].some(previous =>
            previous.name === file.name && previous.size === file.size && previous.lastModified === file.lastModified));
        if (newFiles.some(file => !['image/jpeg', 'image/png'].includes(file.type))) {
            showError('Choose JPEG or PNG images.');
        } else if (newFiles.some(file => file.size === 0 || file.size > 5 * 1024 * 1024)) {
            showError('Each image must be non-empty and no larger than 5 MB.');
        } else if (newFiles.length > available) {
            showError(`You can add ${available} more image(s).`);
        } else {
            newFiles.forEach(preview);
        }
        update();
    });

    const form = input.form;
    picker.querySelectorAll('[data-delete-url]').forEach(button => {
        button.addEventListener('click', async () => {
            if (removing || !window.confirm('Remove this saved image now?')) return;

            const token = form.querySelector('input[name="_csrf"]');
            const body = new URLSearchParams({ [token.name]: token.value });
            removing = true;
            button.disabled = true;
            update();
            showError('');
            try {
                const response = await fetch(button.dataset.deleteUrl, { method: 'POST', body });
                const expected = new URL(form.action);
                expected.pathname += '/edit';
                if (!response.ok || !response.redirected || response.url !== expected.href) {
                    throw new Error('Image deletion failed');
                }
                button.closest('[data-saved-image]').remove();
            } catch {
                showError('Could not confirm that the image was removed.');
            } finally {
                removing = false;
                button.disabled = false;
                update();
                if (!button.isConnected) add.focus();
            }
        });
    });

    picker.addEventListener('image-picker-dispose', () => selected.forEach(url => URL.revokeObjectURL(url)));
    update();
}

document.querySelectorAll('[data-image-picker]').forEach(initializeImagePicker);
window.addEventListener('craft-part-added', event => {
    initializeImagePicker(event.detail.querySelector('[data-image-picker]'));
});
document.querySelector('.craft-form')?.addEventListener('submit', event => {
    const form = event.currentTarget;
    if (form.querySelector('[data-delete-url]:disabled')) {
        event.preventDefault();
        return;
    }
    const total = [...form.querySelectorAll('[data-image-input]')].flatMap(input => [...input.files])
        .reduce((bytes, file) => bytes + file.size, 0);
    if (total > 51 * 1024 * 1024) {
        event.preventDefault();
        window.alert('Selected images exceed the 51 MB total request limit.');
    }
});
