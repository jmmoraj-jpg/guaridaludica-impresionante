document.addEventListener("DOMContentLoaded", () => {
    const selectProducto = document.getElementById("productoId");
    const inputUnidades = document.getElementById("unidades");
    const inputPrecioTotal = document.getElementById("precioTotal");
    const avisoStock = document.getElementById("avisoStockVenta");

    if (!selectProducto || !inputUnidades || !inputPrecioTotal) {
        return;
    }

    function actualizarAvisoStock() {
        if (!avisoStock) {
            return;
        }

        const opcion = selectProducto.options[selectProducto.selectedIndex];
        if (!opcion || !opcion.value) {
            avisoStock.classList.add("d-none");
            return;
        }

        const stock = parseInt(opcion.dataset.stock || "0", 10);
        const unidades = Math.max(1, parseInt(inputUnidades.value, 10) || 1);

        if (isNaN(stock) || unidades > stock) {
            const disponible = isNaN(stock) ? 0 : stock;
            avisoStock.textContent = `Solo hay ${disponible} ud(s). disponibles para esta pieza.`;
            avisoStock.classList.remove("d-none");
        } else {
            avisoStock.classList.add("d-none");
        }
    }

    function actualizarImporte() {
        const opcion = selectProducto.options[selectProducto.selectedIndex];
        if (!opcion || !opcion.value) {
            inputPrecioTotal.value = "";
            actualizarAvisoStock();
            return;
        }

        const precioUnitario = parseFloat(opcion.dataset.precioSugerido);
        const base = isNaN(precioUnitario) ? 0 : precioUnitario;
        const unidades = Math.max(1, parseInt(inputUnidades.value, 10) || 1);

        inputPrecioTotal.value = (base * unidades).toFixed(2);
        actualizarAvisoStock();
    }

    selectProducto.addEventListener("change", actualizarImporte);
    inputUnidades.addEventListener("input", actualizarImporte);
    actualizarAvisoStock();
});