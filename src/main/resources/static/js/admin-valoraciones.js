document.addEventListener("DOMContentLoaded", () => {
    const modalEl = document.getElementById("modalValoracion");
    if (!modalEl) return;

    const modalPieza = document.getElementById("modalValPieza");
    const modalUsuario = document.getElementById("modalValUsuario");
    const modalPuntuacion = document.getElementById("modalValPuntuacion");
    const modalEstado = document.getElementById("modalValEstado");
    const modalComentario = document.getElementById("modalValComentario");

    const formAprobar = document.getElementById("formModalAprobar");
    const formOcultar = document.getElementById("formModalOcultar");
    const formBorrar = document.getElementById("formModalBorrar");

    const estadoFiltro = modalEl.dataset.estadoFiltro || "todas";
    const pagina = modalEl.dataset.pagina || "0";

    const buildUrl = (id, accion) => {
        const params = new URLSearchParams({
            estado: estadoFiltro,
            pagina: pagina
        });
        return `/admin/valoraciones/${encodeURIComponent(id)}/${accion}?${params.toString()}`;
    };

    document.querySelectorAll(".btn-abrir-valoracion").forEach((btn) => {
        btn.addEventListener("click", () => {
            const id = btn.dataset.id;
            const pieza = btn.dataset.pieza || "Pieza";
            const usuario = btn.dataset.usuario || "Usuario";
            const puntuacion = btn.dataset.puntuacion || "-";
            const estado = btn.dataset.estado || "";
            const estadoEtiqueta = btn.dataset.estadoEtiqueta || estado;
            const comentario = btn.dataset.comentario;

            if (modalPieza) modalPieza.textContent = pieza;
            if (modalUsuario) modalUsuario.textContent = usuario;
            if (modalPuntuacion) modalPuntuacion.textContent = `${puntuacion} / 5`;
            if (modalEstado) modalEstado.textContent = estadoEtiqueta;

            if (modalComentario) {
                if (comentario && comentario.trim().length > 0) {
                    modalComentario.textContent = comentario;
                    modalComentario.classList.remove("text-muted", "fst-italic");
                } else {
                    modalComentario.textContent = "Sin comentario";
                    modalComentario.classList.add("text-muted", "fst-italic");
                }
            }

            if (formAprobar) {
                formAprobar.action = buildUrl(id, "aprobar");
                formAprobar.classList.toggle("d-none", estado === "APROBADA");
            }
            if (formOcultar) {
                formOcultar.action = buildUrl(id, "ocultar");
                formOcultar.classList.toggle("d-none", estado === "OCULTA");
            }
            if (formBorrar) {
                formBorrar.action = buildUrl(id, "borrar");
            }
        });
    });
});