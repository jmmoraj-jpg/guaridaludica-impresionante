document.addEventListener("DOMContentLoaded", () => {
    const vincularFiltroSelect = (inputId, selectId) => {
        const input = document.getElementById(inputId);
        const select = document.getElementById(selectId);
        if (!input || !select) return;

        const opciones = Array.from(select.options).slice(1);

        input.addEventListener("input", () => {
            const termino = input.value.trim().toLowerCase();
            opciones.forEach((opt) => {
                const coincide = !termino || opt.textContent.toLowerCase().includes(termino);
                opt.hidden = !coincide;
                opt.disabled = !coincide;
            });
            if (select.selectedOptions.length > 0 && select.selectedOptions[0].hidden) {
                select.value = "";
            }
        });
    };

    vincularFiltroSelect("buscarUsuarioNueva", "usuarioId");
    vincularFiltroSelect("buscarProductoNueva", "productoId");
});