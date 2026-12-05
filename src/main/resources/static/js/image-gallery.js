document.querySelectorAll('[data-image-gallery]').forEach(gallery => {
    const main = gallery.querySelector('[data-gallery-main]');
    if (!main) return;

    const thumbnails = [...gallery.querySelectorAll('.image-gallery-thumbnail')];
    const dialog = gallery.querySelector('dialog');
    const enlarged = dialog.querySelector('[data-gallery-enlarged]');
    const counters = gallery.querySelectorAll('[data-gallery-count]');
    let selected = 0;

    function show(index) {
        selected = (index + thumbnails.length) % thumbnails.length;
        const image = thumbnails[selected].querySelector('img');
        main.src = image.src;
        main.alt = image.alt;
        if (dialog.open) {
            enlarged.src = image.src;
            enlarged.alt = image.alt;
        }
        thumbnails.forEach((button, position) => {
            button.setAttribute('aria-pressed', String(position === selected));
        });
        counters.forEach(counter => {
            counter.textContent = `${selected + 1} / ${thumbnails.length}`;
        });
    }

    thumbnails.forEach((button, index) => button.addEventListener('click', () => show(index)));
    gallery.querySelectorAll('[data-gallery-step]').forEach(button => {
        button.addEventListener('click', () => show(selected + Number(button.dataset.galleryStep)));
    });
    gallery.querySelector('[data-gallery-open]').addEventListener('click', () => {
        dialog.showModal();
        show(selected);
    });
    dialog.addEventListener('keydown', event => {
        if (thumbnails.length < 2) return;
        if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
            event.preventDefault();
            show(selected + (event.key === 'ArrowLeft' ? -1 : 1));
        }
    });
});
