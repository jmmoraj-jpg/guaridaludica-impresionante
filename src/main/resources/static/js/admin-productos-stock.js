document.addEventListener("DOMContentLoaded", () => {
    const tbody = document.querySelector(".tabla-admin tbody");
    if (!tbody) return;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute("content");
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute("content");

    tbody.addEventListener("submit", async (event) => {
        const form = event.target.closest("form");
        if (!form) return;

        const action = form.getAttribute("action") || "";
        if (!action.includes("/stock")) return;

        const filaActual = form.closest("tr[id^='pieza-']");
        if (!filaActual) return;

        event.preventDefault();

        const botones = filaActual.querySelectorAll("form[action*='/stock'] button[type='submit']");
        botones.forEach((btn) => {
            btn.disabled = true;
        });

        const params = new URLSearchParams();
        new FormData(form).forEach((value, key) => {
            if (key !== "_csrf") {
                params.append(key, value);
            }
        });

        const headers = {
            "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
            "X-Requested-With": "XMLHttpRequest"
        };
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        try {
            const resp = await fetch(action, {
                method: "POST",
                headers,
                body: params.toString(),
                credentials: "same-origin"
            });

            if (!resp.ok) {
                window.location.reload();
                return;
            }

            const html = await resp.text();
            const doc = new DOMParser().parseFromString(html, "text/html");
            const nuevaFila = doc.querySelector(`#${CSS.escape(filaActual.id)}`);

            if (!nuevaFila) {
                window.location.reload();
                return;
            }

            filaActual.replaceWith(nuevaFila);
        } catch (_) {
            window.location.reload();
        }
    });
});