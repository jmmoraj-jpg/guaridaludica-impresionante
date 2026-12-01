document.addEventListener("DOMContentLoaded", () => {
    const selectProducto = document.getElementById("productoId");
    const inputUnidades = document.getElementById("unidades");
    const inputPrecioTotal = document.getElementById("precioTotal");

    if (!selectProducto || !inputUnidades || !inputPrecioTotal) {
        return;
    }

    function actualizarImporte() {
        const opcion = selectProducto.options[selectProducto.selectedIndex];
        if (!opcion || !opcion.value) {
            inputPrecioTotal.value = "";
            return;
        }

        const precioUnitario = parseFloat(opcion.dataset.precioSugerido);
        const base = isNaN(precioUnitario) ? 0 : precioUnitario;
        const unidades = Math.max(1, parseInt(inputUnidades.value, 10) || 1);

        inputPrecioTotal.value = (base * unidades).toFixed(2);
    }

    selectProducto.addEventListener("change", actualizarImporte);
    inputUnidades.addEventListener("input", actualizarImporte);
});
