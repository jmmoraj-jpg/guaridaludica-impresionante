document.addEventListener("DOMContentLoaded", () => {
    // Constantes por defecto del taller (alineadas con PrecioAjusteService y calculadora.js)
    const PRECIO_KG_DEFECTO = 20;
    const GRAMOS_FILA_NUEVA_DEFECTO = 15;
    const GRAMOS_INICIAL_DEFECTO = 50;
    const MARGEN_DEFECTO = 100;
    const REDONDEO_PASO_EUROS = 0.5;
    const COSTE_HORA_DEFECTO = 0.10; // Base luz + desgaste inicial (€/h)
    const PLUS_DESGASTE_POR_HORA = 0.01; // Incremento €/h por cada hora de impresión
    const TOPE_PLUS_DESGASTE = 0.15; // Tope máximo adicional en €/h
    const FACTOR_RIESGO_DEFECTO = 10; // %

    const selectPieza = document.getElementById("selectPieza");
    const inputMinutos = document.getElementById("minutos");
    const listaFilamentos = document.getElementById("listaFilamentos");
    const btnAnadirFilamento = document.getElementById("btnAnadirFilamento");

    const listaExtras = document.getElementById("listaExtras");
    const btnAnadirExtra = document.getElementById("btnAnadirExtra");
    const inputsExtrasOcultos = document.getElementById("inputsExtrasOcultos");

    const inputCosteHora = document.getElementById("costeHora");
    const inputFactorRiesgo = document.getElementById("factorRiesgo");
    const inputMargen = document.getElementById("margenBeneficio");
    const inputExtras = document.getElementById("extras");
    const checkRedondear = document.getElementById("redondear");

    const textoHoras = document.getElementById("textoHoras");
    const resGramosTotales = document.getElementById("resGramosTotales");
    const resMaterial = document.getElementById("resMaterial");
    const resEnergia = document.getElementById("resEnergia");
    const resRiesgo = document.getElementById("resRiesgo");
    const resExtras = document.getElementById("resExtras");
    const resCosteTotal = document.getElementById("resCosteTotal");
    const resPrecioExacto = document.getElementById("resPrecioExacto");
    const resPrecioFinal = document.getElementById("resPrecioFinal");
    const resBeneficio = document.getElementById("resBeneficio");

    // Referencias para el formulario de guardado en base de datos
    const formGuardarCalculo = document.getElementById("formGuardarCalculo");
    const inputProductoId = document.getElementById("inputProductoId");
    const inputCosteProduccion = document.getElementById("inputCosteProduccion");
    const inputMargenBeneficio = document.getElementById("inputMargenBeneficio");
    const inputPrecioSugerido = document.getElementById("inputPrecioSugerido");
    const inputExtrasGuardado = document.getElementById("inputExtrasGuardado");
    const btnGuardarCalculo = document.getElementById("btnGuardarCalculo");

    // Guardamos las opciones HTML iniciales antes de alterar el DOM
    const selectFilamentoInicial = document.querySelector(".select-filamento");
    const opcionesFilamentosHtml = selectFilamentoInicial
        ? selectFilamentoInicial.innerHTML
        : `<option value="" data-precio="${PRECIO_KG_DEFECTO}">Estándar / Otro (20,00 €/kg)</option>`;

    const selectExtraInicial = listaExtras ? listaExtras.querySelector(".select-extra") : null;
    const opcionesExtrasHtml = selectExtraInicial
        ? selectExtraInicial.innerHTML
        : `<option value="" data-precio="0" selected>-- Sin extra / manual --</option>`;

    function parseNumero(valor, defecto = 0) {
        if (valor === null || valor === undefined || valor === "") return defecto;
        const n = parseFloat(String(valor).replace(",", "."));
        return Number.isFinite(n) ? n : defecto;
    }

    function formatearEuros(valor) {
        return (Number.isFinite(valor) ? valor : 0).toFixed(2).replace(".", ",") + " €";
    }

    function redondearAlAlza(valor, paso) {
        if (!paso || paso <= 0) return valor;
        const factor = 1 / paso;
        return Math.ceil(valor * factor) / factor;
    }

    function actualizarTextoHoras(minutos) {
        if (!textoHoras) return;
        const totalMin = Math.max(0, Math.floor(minutos));
        const h = Math.floor(totalMin / 60);
        const m = totalMin % 60;
        textoHoras.textContent = `Equivale a ${h} h ${m} min`;
    }

    function actualizarBotonesQuitar(contenedor, selectorFila, selectorBoton) {
        if (!contenedor) return;
        const filas = contenedor.querySelectorAll(selectorFila);
        filas.forEach((fila) => {
            const btnQuitar = fila.querySelector(selectorBoton);
            if (!btnQuitar) return;
            btnQuitar.classList.toggle("d-none", filas.length <= 1);
        });
    }

    // --- FILAMENTOS ---
    function renderizarFilaFilamento(filamentoId = "", gramos = 0, precioKg = PRECIO_KG_DEFECTO, mostrarQuitar = false) {
        const filaDiv = document.createElement("div");
        filaDiv.className = "fila-filamento border rounded-3 p-2 bg-light";
        filaDiv.innerHTML = `
            <div class="row g-2 align-items-end">
                <div class="col-md-5">
                    <label class="form-label small text-muted mb-1">Filamento</label>
                    <select class="form-select form-select-sm select-filamento">
                        ${opcionesFilamentosHtml}
                    </select>
                </div>
                <div class="col-5 col-md-3">
                    <label class="form-label small text-muted mb-1">Gramos (g)</label>
                    <input type="number" class="form-control form-control-sm input-gramos" min="0" step="0.1" value="${gramos}">
                </div>
                <div class="col-5 col-md-3">
                    <label class="form-label small text-muted mb-1">Precio (€/kg)</label>
                    <input type="number" class="form-control form-control-sm input-precio-kg" min="0" step="0.5" value="${precioKg}">
                </div>
                <div class="col-2 col-md-1 text-end">
                    <button type="button" class="btn btn-sm btn-outline-danger btn-quitar-filamento ${mostrarQuitar ? "" : "d-none"}" title="Quitar color">✕</button>
                </div>
            </div>
        `;

        listaFilamentos.appendChild(filaDiv);

        const selectAgregado = filaDiv.querySelector(".select-filamento");
        if (filamentoId) {
            selectAgregado.value = String(filamentoId);
        }
    }

    function resetearFilamentosPorDefecto(gramosDefecto = GRAMOS_INICIAL_DEFECTO) {
        listaFilamentos.innerHTML = "";
        renderizarFilaFilamento("", gramosDefecto, PRECIO_KG_DEFECTO, false);
        actualizarBotonesQuitar(listaFilamentos, ".fila-filamento", ".btn-quitar-filamento");
    }

    // --- EXTRAS DE CATÁLOGO ---
    function renderizarFilaExtra(extraId = "", cantidad = 0, precioUd = 0, mostrarQuitar = false) {
        if (!listaExtras) return;

        const filaDiv = document.createElement("div");
        filaDiv.className = "fila-extra border rounded-3 p-2 bg-light";
        filaDiv.innerHTML = `
            <div class="row g-2 align-items-end">
                <div class="col-md-6">
                    <label class="form-label small text-muted mb-1">Extra</label>
                    <select class="form-select form-select-sm select-extra">
                        ${opcionesExtrasHtml}
                    </select>
                </div>
                <div class="col-5 col-md-2">
                    <label class="form-label small text-muted mb-1">Cant.</label>
                    <input type="number" class="form-control form-control-sm input-extra-cant" min="0" step="1" value="${cantidad}">
                </div>
                <div class="col-5 col-md-3">
                    <label class="form-label small text-muted mb-1">€/ud</label>
                    <input type="number" class="form-control form-control-sm input-extra-precio" min="0" step="0.01" value="${precioUd}">
                </div>
                <div class="col-2 col-md-1 text-end">
                    <button type="button" class="btn btn-sm btn-outline-danger btn-quitar-extra ${mostrarQuitar ? "" : "d-none"}" title="Quitar extra">✕</button>
                </div>
            </div>
        `;

        listaExtras.appendChild(filaDiv);

        const selectAgregado = filaDiv.querySelector(".select-extra");
        if (extraId) {
            selectAgregado.value = String(extraId);
            if (precioUd === 0 || precioUd === "") {
                const opt = selectAgregado.options[selectAgregado.selectedIndex];
                const precioOpt = parseNumero(opt?.dataset?.precio, NaN);
                if (!Number.isNaN(precioOpt)) {
                    filaDiv.querySelector(".input-extra-precio").value = precioOpt;
                }
            }
        }
    }

    function resetearExtrasPorDefecto() {
        if (!listaExtras) return;
        listaExtras.innerHTML = "";
        renderizarFilaExtra("", 0, 0, false);
        actualizarBotonesQuitar(listaExtras, ".fila-extra", ".btn-quitar-extra");
    }

    function calcularCosteExtrasCatalogo() {
        if (!listaExtras) return 0;
        let total = 0;

        listaExtras.querySelectorAll(".fila-extra").forEach((fila) => {
            const extraId = fila.querySelector(".select-extra")?.value;
            const cant = Math.max(0, parseNumero(fila.querySelector(".input-extra-cant")?.value, 0));
            const precioUd = Math.max(0, parseNumero(fila.querySelector(".input-extra-precio")?.value, 0));

            if (extraId && cant > 0) {
                total += cant * precioUd;
            }
        });

        return total;
    }

    function sincronizarExtrasOcultos() {
        if (!inputsExtrasOcultos || !listaExtras) return;
        inputsExtrasOcultos.innerHTML = "";

        listaExtras.querySelectorAll(".fila-extra").forEach((fila) => {
            const extraId = fila.querySelector(".select-extra")?.value;
            const cant = Math.max(0, parseNumero(fila.querySelector(".input-extra-cant")?.value, 0));

            if (extraId && cant > 0) {
                const inputId = document.createElement("input");
                inputId.type = "hidden";
                inputId.name = "extraIds";
                inputId.value = extraId;

                const inputCant = document.createElement("input");
                inputCant.type = "hidden";
                inputCant.name = "extraCantidades";
                inputCant.value = String(cant);

                inputsExtrasOcultos.appendChild(inputId);
                inputsExtrasOcultos.appendChild(inputCant);
            }
        });
    }

    function calcularCosteHoraDesdeMinutos(minutos) {
        const mins = parseNumero(minutos, 0);
        if (mins <= 0) {
            return COSTE_HORA_DEFECTO;
        }
        const horas = mins / 60;
        const extraDesgaste = Math.min(horas * PLUS_DESGASTE_POR_HORA, TOPE_PLUS_DESGASTE);
        return COSTE_HORA_DEFECTO + extraDesgaste;
    }

    function aplicarCosteHoraAutomatico() {
        if (!inputCosteHora || !inputMinutos) return;
        const minutos = Math.max(0, parseNumero(inputMinutos.value, 0));
        inputCosteHora.value = calcularCosteHoraDesdeMinutos(minutos).toFixed(2);
    }

    function calcular() {
        const minutos = Math.max(0, parseNumero(inputMinutos?.value, 0));
        const costeHora = Math.max(0, parseNumero(inputCosteHora?.value, COSTE_HORA_DEFECTO));
        const factorRiesgo = Math.max(0, parseNumero(inputFactorRiesgo?.value, FACTOR_RIESGO_DEFECTO));
        const margen = Math.max(0, parseNumero(inputMargen?.value, MARGEN_DEFECTO));
        const extrasManuales = Math.max(0, parseNumero(inputExtras?.value, 0));
        const extrasCatalogo = calcularCosteExtrasCatalogo();
        const extras = extrasCatalogo + extrasManuales;
        const manipulacion = Math.max(0, parseNumero(inputManipulacion?.value, MANIPULACION_DEFECTO));

        actualizarTextoHoras(minutos);

        // 1. Filamentos
        let gramosTotales = 0;
        let costeMaterial = 0;

        listaFilamentos.querySelectorAll(".fila-filamento").forEach((fila) => {
            const gramos = Math.max(0, parseNumero(fila.querySelector(".input-gramos")?.value, 0));
            const precioKg = Math.max(0, parseNumero(fila.querySelector(".input-precio-kg")?.value, 0));

            gramosTotales += gramos;
            costeMaterial += (gramos / 1000) * precioKg;
        });

        // 2. Energía y desgaste
        const horas = minutos / 60;
        const costeEnergia = horas * costeHora;

        // 3. Riesgo / fallos (solo sobre material + energía)
        const subtotalBase = costeMaterial + costeEnergia;
        const costeRiesgo = subtotalBase * (factorRiesgo / 100);

        // 4. Coste real total (sin redondear al alza)
        const costeTotal = subtotalBase + costeRiesgo + extras + manipulacion;

        // 5. Precio con margen
        const precioExacto = costeTotal * (1 + margen / 100);
        const precioFinal = checkRedondear?.checked
            ? redondearAlAlza(precioExacto, REDONDEO_PASO_EUROS)
            : precioExacto;

        const beneficio = precioFinal - costeTotal;

        resGramosTotales.textContent = gramosTotales % 1 === 0
            ? gramosTotales.toFixed(0)
            : gramosTotales.toFixed(1).replace(".", ",");

        resMaterial.textContent = formatearEuros(costeMaterial);
        resEnergia.textContent = formatearEuros(costeEnergia);
        resRiesgo.textContent = formatearEuros(costeRiesgo);
        resExtras.textContent = formatearEuros(extras);
        if (resManipulacion) {
            resManipulacion.textContent = formatearEuros(manipulacion);
        }
        resCosteTotal.textContent = formatearEuros(costeTotal);
        resPrecioExacto.textContent = formatearEuros(precioExacto);
        resPrecioFinal.textContent = formatearEuros(precioFinal);
        resBeneficio.textContent = (beneficio >= 0 ? "+" : "") + formatearEuros(beneficio);

        // Campos ocultos para guardar en BBDD (costeProduccion siempre real, no redondeado al alza)
        if (inputProductoId) {
            inputProductoId.value = selectPieza.value;
            inputCosteProduccion.value = costeTotal.toFixed(2);
            inputMargenBeneficio.value = margen.toFixed(2);
            inputPrecioSugerido.value = precioFinal.toFixed(2);
            if (inputExtrasGuardado) {
                inputExtrasGuardado.value = extras.toFixed(4);
            }
            if (inputManipulacionGuardado) {
                inputManipulacionGuardado.value = manipulacion.toFixed(4);
            }

            if (btnGuardarCalculo) {
                btnGuardarCalculo.disabled = !selectPieza.value;
            }
        }
    }

    // --- EVENTOS FILAMENTOS ---
    btnAnadirFilamento.addEventListener("click", () => {
        renderizarFilaFilamento("", GRAMOS_FILA_NUEVA_DEFECTO, PRECIO_KG_DEFECTO, true);
        actualizarBotonesQuitar(listaFilamentos, ".fila-filamento", ".btn-quitar-filamento");
        calcular();
    });

    listaFilamentos.addEventListener("change", (e) => {
        if (e.target.classList.contains("select-filamento")) {
            const fila = e.target.closest(".fila-filamento");
            const opcion = e.target.options[e.target.selectedIndex];
            const precio = parseNumero(opcion?.dataset?.precio, NaN);
            if (!Number.isNaN(precio)) {
                fila.querySelector(".input-precio-kg").value = precio;
            }
            calcular();
        }
    });

    listaFilamentos.addEventListener("input", (e) => {
        if (e.target.classList.contains("input-gramos") || e.target.classList.contains("input-precio-kg")) {
            calcular();
        }
    });

    listaFilamentos.addEventListener("click", (e) => {
        const btnQuitar = e.target.closest(".btn-quitar-filamento");
        if (btnQuitar) {
            const filas = listaFilamentos.querySelectorAll(".fila-filamento");
            if (filas.length > 1) {
                btnQuitar.closest(".fila-filamento").remove();
                actualizarBotonesQuitar(listaFilamentos, ".fila-filamento", ".btn-quitar-filamento");
                calcular();
            }
        }
    });

    // --- EVENTOS EXTRAS ---
    if (btnAnadirExtra && listaExtras) {
        btnAnadirExtra.addEventListener("click", () => {
            renderizarFilaExtra("", 1, 0, true);
            actualizarBotonesQuitar(listaExtras, ".fila-extra", ".btn-quitar-extra");
            calcular();
        });

        listaExtras.addEventListener("change", (e) => {
            if (e.target.classList.contains("select-extra")) {
                const fila = e.target.closest(".fila-extra");
                const opcion = e.target.options[e.target.selectedIndex];
                const precio = parseNumero(opcion?.dataset?.precio, NaN);
                const inputPrecio = fila.querySelector(".input-extra-precio");
                const inputCant = fila.querySelector(".input-extra-cant");

                if (inputPrecio && !Number.isNaN(precio)) {
                    inputPrecio.value = precio;
                }
                if (inputCant && e.target.value && parseNumero(inputCant.value, 0) === 0) {
                    inputCant.value = 1;
                }
                calcular();
            }
        });

        listaExtras.addEventListener("input", (e) => {
            if (e.target.classList.contains("input-extra-cant") || e.target.classList.contains("input-extra-precio")) {
                calcular();
            }
        });

        listaExtras.addEventListener("click", (e) => {
            const btnQuitar = e.target.closest(".btn-quitar-extra");
            if (btnQuitar) {
                const filas = listaExtras.querySelectorAll(".fila-extra");
                if (filas.length > 1) {
                    btnQuitar.closest(".fila-extra").remove();
                    actualizarBotonesQuitar(listaExtras, ".fila-extra", ".btn-quitar-extra");
                    calcular();
                }
            }
        });
    }

    // --- CARGA DE PIEZA DEL CATÁLOGO ---
    selectPieza.addEventListener("change", () => {
        const opcion = selectPieza.options[selectPieza.selectedIndex];

        if (!selectPieza.value) {
            inputMargen.value = MARGEN_DEFECTO;
            if (inputExtras) inputExtras.value = 0;
            resetearFilamentosPorDefecto(GRAMOS_INICIAL_DEFECTO);
            resetearExtrasPorDefecto();
            aplicarCosteHoraAutomatico();
            calcular();
            return;
        }

        const tiempo = parseInt(opcion.dataset.tiempo, 10);
        inputMinutos.value = Number.isFinite(tiempo) ? tiempo : 0;
        aplicarCosteHoraAutomatico();

        const margenGuardado = parseNumero(opcion.dataset.margen, MARGEN_DEFECTO);
        inputMargen.value = margenGuardado;

        // Filamentos guardados de la pieza
        const filamentosData = opcion.dataset.filamentos;
        if (filamentosData && filamentosData.trim() !== "") {
            listaFilamentos.innerHTML = "";
            const items = filamentosData.split(",");
            const mostrarQuitar = items.length > 1;
            items.forEach((item) => {
                const [filamentoId, gramos, precioKg] = item.split(":");
                renderizarFilaFilamento(
                    filamentoId || "",
                    parseNumero(gramos, 0),
                    parseNumero(precioKg, PRECIO_KG_DEFECTO),
                    mostrarQuitar
                );
            });
            actualizarBotonesQuitar(listaFilamentos, ".fila-filamento", ".btn-quitar-filamento");
        } else {
            resetearFilamentosPorDefecto(0);
        }

        // Extras guardados de la pieza
        const extrasDetalle = opcion.dataset.extrasDetalle;
        const extrasTotalGuardado = parseNumero(opcion.dataset.extras, 0);

        if (listaExtras && extrasDetalle && extrasDetalle.trim() !== "") {
            listaExtras.innerHTML = "";
            const items = extrasDetalle.split(",");
            const mostrarQuitar = items.length > 1;
            let sumaDetalle = 0;

            items.forEach((item) => {
                const [extraId, cant, precioUd] = item.split(":");
                const cantidadNum = parseNumero(cant, 0);
                const precioNum = parseNumero(precioUd, 0);
                sumaDetalle += cantidadNum * precioNum;
                renderizarFilaExtra(extraId || "", cantidadNum, precioNum, mostrarQuitar);
            });
            actualizarBotonesQuitar(listaExtras, ".fila-extra", ".btn-quitar-extra");

            if (inputExtras) {
                const remanenteManual = extrasTotalGuardado - sumaDetalle;
                inputExtras.value = remanenteManual > 0.005 ? remanenteManual.toFixed(2) : 0;
            }
        } else {
            resetearExtrasPorDefecto();
            if (inputExtras) {
                inputExtras.value = extrasTotalGuardado;
            }
        }

        calcular();
    });

    // --- OTROS PARÁMETROS ---
    inputMinutos.addEventListener("input", () => {
        aplicarCosteHoraAutomatico();
        calcular();
    });

    [inputCosteHora, inputFactorRiesgo, inputMargen, inputExtras, checkRedondear]
        .filter(Boolean)
        .forEach((el) => {
            el.addEventListener("input", calcular);
            el.addEventListener("change", calcular);
        });

    if (formGuardarCalculo) {
        formGuardarCalculo.addEventListener("submit", () => {
            calcular();
            sincronizarExtrasOcultos();
        });
    }

    // Preselección inicial si viene ?productoId=...
    const preseleccionado = selectPieza.dataset.preseleccionado;
    if (preseleccionado) {
        const existeOpcion = Array.from(selectPieza.options).some((opt) => opt.value === preseleccionado);
        if (existeOpcion) {
            selectPieza.value = preseleccionado;
            selectPieza.dispatchEvent(new Event("change"));
        }
    }

    aplicarCosteHoraAutomatico();
    actualizarBotonesQuitar(listaFilamentos, ".fila-filamento", ".btn-quitar-filamento");
    actualizarBotonesQuitar(listaExtras, ".fila-extra", ".btn-quitar-extra");
    calcular();
});