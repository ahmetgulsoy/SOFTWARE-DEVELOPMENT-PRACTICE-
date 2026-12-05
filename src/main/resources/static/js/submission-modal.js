document.querySelectorAll("[data-modal-submission]").forEach(form => {
    const modal = form.closest(".modal");
    const submit = form.querySelector('button[type="submit"]');
    const error = form.querySelector("[data-modal-error]");
    const feedback = document.querySelector("[data-modal-feedback]");
    const toast = bootstrap.Toast.getOrCreateInstance(feedback, { delay: 10000 });

    modal.addEventListener("shown.bs.modal", () => {
        form.querySelector("input:not([type=hidden]), select, textarea").focus();
    });

    form.addEventListener("submit", async event => {
        event.preventDefault();
        if (submit.disabled) return;
        submit.disabled = true;
        error.hidden = true;
        toast.hide();

        try {
            const response = await fetch(form.action, {
                method: "POST",
                headers: { "X-Modal-Submission": "true" },
                body: new URLSearchParams(new FormData(form)),
                redirect: "manual"
            });
            if (response.status !== 204) {
                const result = response.headers.get("Content-Type")?.includes("application/json")
                    ? await response.json() : {};
                throw new Error(result.message || (response.type === "opaqueredirect" || response.status === 403
                    ? "Your session or permissions may have changed. Sign in again in another tab and retry."
                    : "The submission could not be completed. Please try again."));
            }
            form.reset();
            bootstrap.Modal.getInstance(modal).hide();
            feedback.querySelector(".toast-body").textContent = form.dataset.confirmation;
            toast.show();
        } catch (failure) {
            error.textContent = failure instanceof TypeError
                ? "The submission could not be completed. Please try again."
                : failure.message;
            error.hidden = false;
            if (modal.classList.contains("show")) error.focus();
        } finally {
            submit.disabled = false;
        }
    });
});
