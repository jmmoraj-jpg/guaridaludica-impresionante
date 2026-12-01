document.addEventListener("DOMContentLoaded", () => {
    const selectProducto = document.getElementById("productoId");
    const inputUnidades = document.getElementById("unidades");
    const inputPrecioTotal = document.getElementById("precioTotal");
    const avisoStock = document.getElementById("avisoStockVenta");

    if (!selectProducto || !inputUnidades || !inputPrecioTotal) {
        return;
    }

    function parseNumero(valor, defecto = 0) {
        if (valor === undefined || valor === null || valor === "") {
            return defecto;
        }
        const normalizado = String(valor).replace(",", ".").trim();
        const num = parseFloat(normalizado);
        return Number.isNaN(num) ? defecto : num;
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
        const disponible = Number.isNaN(stock) ? 0 : stock;
        const unidades = Math.max(1, parseInt(inputUnidades.value, 10) || 1);

        if (unidades > disponible) {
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

        const precioUnitario = parseNumero(opcion.dataset.precioSugerido, 0);
        const unidades = Math.max(1, parseInt(inputUnidades.value, 10) || 1);

        inputPrecioTotal.value = (precioUnitario * unidades).toFixed(2);
        actualizarAvisoStock();
    }

    selectProducto.addEventListener("change", actualizarImporte);
    inputUnidades.addEventListener("input", actualizarImporte);
    actualizarAvisoStock();
});