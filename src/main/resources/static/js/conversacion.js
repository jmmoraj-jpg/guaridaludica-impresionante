document.addEventListener('DOMContentLoaded', function () {
    // Confirmación en los formularios que la piden (cancelar, terminada...)
    const confirmables = document.querySelectorAll('form[data-confirmar]');
    for (const f of confirmables) {
        if (f.dataset.confirmacionLista) {
            continue;
        }
        f.dataset.confirmacionLista = 'si';
        f.addEventListener('submit', function (e) {
            if (!confirm(f.dataset.confirmar)) {
                e.preventDefault();
            }
        });
    }

    // Modal ampliable para imágenes de referencia en el hilo
    const modalEl = document.getElementById('modalImagenReferencia');
    if (modalEl) {
        const img = document.getElementById('imgReferenciaAmpliada');
        const label = document.getElementById('tituloModalReferencia');
        const btnCerrarRef = modalEl.querySelector('.btn-close');

        function abrirModalReferencia(btn) {
            const imgMini = btn.querySelector('img');
            const src = btn.getAttribute('data-img-src')
                || (imgMini ? (imgMini.currentSrc || imgMini.getAttribute('src')) : '')
                || '';
            const titulo = btn.getAttribute('data-img-titulo')
                || (imgMini ? imgMini.getAttribute('alt') : '')
                || 'Imagen de referencia';

            if (label) {
                label.textContent = titulo;
            }
            if (img) {
                img.alt = titulo;
                img.src = src;
            }

            modalEl.style.display = 'block';
            modalEl.style.opacity = '1';
            modalEl.classList.add('show');
            modalEl.removeAttribute('aria-hidden');
            modalEl.setAttribute('aria-modal', 'true');
            document.body.classList.add('modal-open');
        }

        function cerrarModalReferencia() {
            modalEl.classList.remove('show');
            modalEl.style.opacity = '';
            modalEl.style.display = 'none';
            modalEl.setAttribute('aria-hidden', 'true');
            modalEl.removeAttribute('aria-modal');
            document.body.classList.remove('modal-open');
            if (img) {
                img.removeAttribute('src');
            }
        }

        document.querySelectorAll('.ref-miniatura').forEach(function (btn) {
            if (btn.dataset.modalLigado) return;
            btn.dataset.modalLigado = 'si';
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                abrirModalReferencia(btn);
            });
        });

        if (btnCerrarRef) {
            btnCerrarRef.addEventListener('click', function (e) {
                e.preventDefault();
                e.stopPropagation();
                cerrarModalReferencia();
            });
        }

        modalEl.addEventListener('click', function (e) {
            if (e.target === modalEl) {
                cerrarModalReferencia();
            }
        });

        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && modalEl.classList.contains('show')) {
                cerrarModalReferencia();
            }
        });
    }

    // Selección dinámica de cantidad y color en CONSULTA (piezas no multicolor)
    const contenedor = document.getElementById('filasSeleccionColor');
    const btnAnadir = document.getElementById('btnAnadirLineaColor');
    if (contenedor && btnAnadir && !btnAnadir.dataset.ligado) {
        btnAnadir.dataset.ligado = 'si';

        function actualizarBotonesQuitar() {
            const filas = contenedor.querySelectorAll('.fila-seleccion-color');
            filas.forEach(function (fila, idx) {
                const btnQuitar = fila.querySelector('.btn-quitar-linea');
                if (btnQuitar) {
                    btnQuitar.classList.toggle('d-none', filas.length === 1 && idx === 0);
                }
            });
        }

        btnAnadir.addEventListener('click', function () {
            const primera = contenedor.querySelector('.fila-seleccion-color');
            if (!primera) return;
            const clon = primera.cloneNode(true);
            const inputCant = clon.querySelector('input[name="cantidades"]');
            const selectColor = clon.querySelector('select[name="colores"]');
            if (inputCant) inputCant.value = 1;
            if (selectColor) selectColor.selectedIndex = 0;
            contenedor.appendChild(clon);
            actualizarBotonesQuitar();
        });

        contenedor.addEventListener('click', function (e) {
            const btn = e.target.closest('.btn-quitar-linea');
            if (!btn) return;
            const fila = btn.closest('.fila-seleccion-color');
            if (fila && contenedor.querySelectorAll('.fila-seleccion-color').length > 1) {
                fila.remove();
                actualizarBotonesQuitar();
            }
        });

        actualizarBotonesQuitar();
    }

    const form = document.getElementById('formMensaje');
    if (!form) return;
    const texto = form.querySelector('textarea');
    const botonEnviar = form.querySelector('button[type="submit"]');
    let enviando = false;

    // Al entrar, baja hasta el final de la conversación
    form.scrollIntoView({ block: 'end' });

    // Ctrl+Enter (o Cmd+Enter) envía el mensaje
    if (texto) {
        texto.addEventListener('keydown', function (e) {
            if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
                e.preventDefault();
                form.requestSubmit();
            }
        });
    }

    form.addEventListener('submit', function (e) {
        if (enviando) {
            e.preventDefault();
            return;
        }

        // Si el navegador o el usuario envía algo vacío, no bloqueamos
        if (texto && texto.value.trim().length === 0) {
            return;
        }

        enviando = true;
        form.dataset.enviando = 'true';

        if (botonEnviar) {
            if (!botonEnviar.dataset.textoOriginal) {
                botonEnviar.dataset.textoOriginal = botonEnviar.textContent.trim();
            }
            botonEnviar.disabled = true;
            botonEnviar.textContent = 'Enviando…';
        }
    });

    // Si se vuelve atrás desde el historial (bfcache, p. ej. en Safari/móvil), restablece el botón
    window.addEventListener('pageshow', function () {
        enviando = false;
        delete form.dataset.enviando;
        if (botonEnviar && botonEnviar.dataset.textoOriginal) {
            botonEnviar.disabled = false;
            botonEnviar.textContent = botonEnviar.dataset.textoOriginal;
        }
    });

});