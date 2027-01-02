document.addEventListener("DOMContentLoaded", function () {
    const colorPicker = document.getElementById("inputColorPicker");
    const colorText = document.getElementById("inputColorText");

    if (colorPicker && colorText) {
        if (colorText.value.match(/^#([A-Fa-f0-9]{6})$/)) {
            colorPicker.value = colorText.value;
        }

        colorPicker.addEventListener("input", function () {
            colorText.value = colorPicker.value;
        });

        colorText.addEventListener("input", function () {
            const val = colorText.value;
            if (val.match(/^#([A-Fa-f0-9]{6})$/)) {
                colorPicker.value = val;
            }
        });
    }

    const container = document.getElementById("filasMermaContainer");
    const btnAdd = document.getElementById("btnAddFilaMerma");

    if (!container || !btnAdd) {
        return;
    }

    function actualizarBotonesQuitar() {
        const filas = container.querySelectorAll(".fila-merma");
        filas.forEach(function (fila) {
            const btn = fila.querySelector(".btn-quitar-fila");
            if (btn) {
                btn.disabled = filas.length === 1;
            }
        });
    }

    btnAdd.addEventListener("click", function () {
        const primeraFila = container.querySelector(".fila-merma");
        if (!primeraFila) {
            return;
        }

        const nuevaFila = primeraFila.cloneNode(true);
        const select = nuevaFila.querySelector("select");
        const input = nuevaFila.querySelector("input[type='number']");

        if (select) {
            select.selectedIndex = 0;
        }
        if (input) {
            input.value = "";
        }

        container.appendChild(nuevaFila);
        actualizarBotonesQuitar();
    });

    container.addEventListener("click", function (event) {
        const btn = event.target.closest(".btn-quitar-fila");
        if (!btn || btn.disabled) {
            return;
        }

        const fila = btn.closest(".fila-merma");
        if (fila && container.querySelectorAll(".fila-merma").length > 1) {
            fila.remove();
            actualizarBotonesQuitar();
        }
    });

    actualizarBotonesQuitar();
});