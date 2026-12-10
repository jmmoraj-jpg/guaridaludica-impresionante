document.addEventListener("DOMContentLoaded", () => {
    const tbody = document.querySelector(".tabla-admin tbody");
    if (!tbody) return;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute("content");
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute("content");

    function actualizarBotonesOrden() {
        const filas = Array.from(tbody.querySelectorAll("tr[id^='pieza-']"));
        const paginaActual = Number(tbody.dataset.pagina || "1");
        const totalPaginas = Number(tbody.dataset.totalPaginas || "1");

        filas.forEach((fila, idx) => {
            const btnSubir = fila.querySelector("form[action$='/subir'] button[type='submit']");
            const btnBajar = fila.querySelector("form[action$='/bajar'] button[type='submit']");

            if (btnSubir) {
                btnSubir.disabled = (idx === 0 && paginaActual === 1);
            }
            if (btnBajar) {
                btnBajar.disabled = (idx === filas.length - 1 && paginaActual === totalPaginas);
            }
        });
    }

    tbody.addEventListener("submit", async (event) => {
        const form = event.target.closest("form");
        if (!form) return;

        const action = form.getAttribute("action") || "";
        const esSubir = action.endsWith("/subir");
        const esBajar = action.endsWith("/bajar");
        if (!esSubir && !esBajar) return;

        const fila = form.closest("tr");
        if (!fila) return;

        const filaVecina = esSubir ? fila.previousElementSibling : fila.nextElementSibling;
        // Si no hay vecina en esta página (ej. primera o última fila de la página), dejamos que haga el POST/redirect normal
        if (!filaVecina || !filaVecina.matches("tr[id^='pieza-']")) {
            return;
        }

        event.preventDefault();

        const boton = form.querySelector("button[type='submit']");
        if (boton) boton.disabled = true;

        const formData = new URLSearchParams(new FormData(form));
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
                body: formData.toString(),
                credentials: "same-origin"
            });

            if (!resp.ok) {
                window.location.reload();
                return;
            }

            if (esSubir) {
                tbody.insertBefore(fila, filaVecina);
            } else {
                tbody.insertBefore(filaVecina, fila);
            }

            actualizarBotonesOrden();
        } catch (_) {
            window.location.reload();
        }
    });
});