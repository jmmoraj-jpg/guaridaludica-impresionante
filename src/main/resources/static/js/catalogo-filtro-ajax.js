document.addEventListener("DOMContentLoaded", () => {
    const catalogo = document.getElementById("catalogo");
    if (!catalogo) return;

    let controladorActual = null;

    function esEnlaceFiltroCategoria(enlace) {
        if (!enlace) return false;
        const navFiltros = enlace.closest("nav.filtros");
        if (!navFiltros || !catalogo.contains(navFiltros)) return false;

        if (enlace.target && enlace.target !== "_self") return false;
        if (enlace.hasAttribute("download")) return false;

        const href = enlace.getAttribute("href");
        if (!href || href.startsWith("#") || href.startsWith("javascript:")) return false;

        const url = new URL(enlace.href, window.location.origin);
        if (url.origin !== window.location.origin) return false;

        // Solo enlaces de la portada ("/" o "/?categoria=...")
        return url.pathname === "/" || url.pathname === "";
    }

    async function cargarCatalogo(urlCompleta, { guardarHistorial = true } = {}) {
        if (controladorActual) {
            controladorActual.abort();
        }
        controladorActual = new AbortController();

        catalogo.style.opacity = "0.65";
        catalogo.style.pointerEvents = "none";

        try {
            const resp = await fetch(urlCompleta, {
                method: "GET",
                headers: { "X-Requested-With": "XMLHttpRequest" },
                credentials: "same-origin",
                signal: controladorActual.signal
            });

            if (!resp.ok) {
                window.location.href = urlCompleta;
                return;
            }

            const html = await resp.text();
            const doc = new DOMParser().parseFromString(html, "text/html");
            const nuevoCatalogo = doc.getElementById("catalogo");

            if (!nuevoCatalogo) {
                window.location.href = urlCompleta;
                return;
            }

            // Reemplaza el contenido del catálogo sin tocar el scroll
            catalogo.innerHTML = nuevoCatalogo.innerHTML;
            document.dispatchEvent(new CustomEvent('catalogo:actualizado'));

            if (guardarHistorial) {
                const urlObj = new URL(urlCompleta, window.location.origin);
                const nuevaUrl = urlObj.pathname + urlObj.search + urlObj.hash;
                window.history.pushState({ catalogoUrl: nuevaUrl }, "", nuevaUrl);
            }
        } catch (err) {
            if (err.name === "AbortError") return;
            window.location.href = urlCompleta;
        } finally {
            catalogo.style.opacity = "";
            catalogo.style.pointerEvents = "";
        }
    }

    // Delegación para filtrar categorías sin recargar ni mover el scroll
    catalogo.addEventListener("click", (event) => {
        if (event.defaultPrevented || event.button !== 0) return;
        if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;

        const enlace = event.target.closest("a");
        if (!esEnlaceFiltroCategoria(enlace)) return;

        event.preventDefault();
        cargarCatalogo(enlace.href, { guardarHistorial: true });
    });

    // Delegación para el buscador dentro de "Más categorías"
    catalogo.addEventListener("input", (event) => {
        if (event.target && event.target.id === "buscarCategoria") {
            const texto = event.target.value.trim().toLowerCase();
            const lista = document.getElementById("listaCategorias");
            if (!lista) return;

            lista.querySelectorAll("li").forEach((item) => {
                const nombre = (item.textContent || "").trim().toLowerCase();
                item.style.display = !texto || nombre.includes(texto) ? "" : "none";
            });
        }
    });

    // Soporta botones Atrás / Adelante del navegador
    window.addEventListener("popstate", () => {
        cargarCatalogo(window.location.href, { guardarHistorial: false });
    });
});