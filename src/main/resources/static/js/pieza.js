(function () {
    const desc = document.getElementById('textoDescripcion');
    const btn = document.getElementById('btnToggleDescripcion');
    if (desc && btn) {
        function evaluarAltura() {
            desc.style.maxHeight = '';
            desc.classList.remove('expandida');
            desc.classList.add('colapsada');

            const esLargo = desc.scrollHeight > desc.clientHeight + 4;
            if (!esLargo) {
                desc.classList.remove('colapsada');
                btn.classList.add('d-none');
                return;
            }

            btn.classList.remove('d-none');
        }

        btn.addEventListener('click', function () {
            const expandido = desc.classList.toggle('expandida');
            desc.classList.toggle('colapsada', !expandido);
            btn.setAttribute('aria-expanded', String(expandido));
            btn.textContent = expandido ? 'Ver menos' : 'Leer más';

            if (expandido) {
                // Fijamos la altura exacta en px para que la transición CSS anime de forma fluida
                desc.style.maxHeight = desc.scrollHeight + 'px';
            } else {
                // Forzamos reflow para que la transición de cierre también se anime
                desc.style.maxHeight = desc.scrollHeight + 'px';
                void desc.offsetHeight;
                desc.style.maxHeight = '';
            }
        });

        window.addEventListener('load', evaluarAltura);
        window.addEventListener('resize', function () {
            if (!desc.classList.contains('expandida')) {
                evaluarAltura();
            } else {
                desc.style.maxHeight = desc.scrollHeight + 'px';
            }
        });
    }

    // Lightbox del carrusel con pausa/reanudación automática
    const carruselEl = document.getElementById('carruselPieza');
    const modalEl = document.getElementById('modalAmpliarImagen');
    if (!carruselEl || !modalEl || typeof bootstrap === 'undefined') return;

    const modalImg = document.getElementById('modalAmpliarImg');
    const modalTitulo = document.getElementById('modalAmpliarTitulo');
    const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
    const carrusel = bootstrap.Carousel.getOrCreateInstance(carruselEl);

    let pausadoPorModal = false;

    function prepararAccesibilidadImagenActiva() {
        carruselEl.querySelectorAll('.carousel-item .carrusel-marco img').forEach((img) => {
            const esActiva = Boolean(img.closest('.carousel-item.active'));
            img.style.cursor = esActiva ? 'zoom-in' : '';
            if (esActiva) {
                img.setAttribute('role', 'button');
                img.setAttribute('tabindex', '0');
            } else {
                img.removeAttribute('role');
                img.removeAttribute('tabindex');
            }
        });
    }

    function abrirModalConImagenActiva() {
        const imgActiva = carruselEl.querySelector('.carousel-item.active .carrusel-marco img');
        if (!imgActiva) return;

        const src = imgActiva.getAttribute('src');
        if (!src) return;

        const alt = imgActiva.getAttribute('alt') || 'Imagen de la pieza';
        if (modalImg) {
            modalImg.src = src;
            modalImg.alt = alt;
        }
        if (modalTitulo) {
            modalTitulo.textContent = alt;
        }

        carrusel.pause();
        pausadoPorModal = true;
        modal.show();
    }

    carruselEl.addEventListener('click', function (e) {
        if (e.target.closest('.carousel-control-prev, .carousel-control-next, .carousel-indicators')) {
            return;
        }
        const imgClicada = e.target.closest('.carousel-item.active .carrusel-marco img');
        if (!imgClicada) return;

        abrirModalConImagenActiva();
    });

    carruselEl.addEventListener('keydown', function (e) {
        if (e.key !== 'Enter' && e.key !== ' ') return;
        const imgClicada = e.target.closest('.carousel-item.active .carrusel-marco img');
        if (!imgClicada) return;

        e.preventDefault();
        abrirModalConImagenActiva();
    });

    carruselEl.addEventListener('slid.bs.carousel', prepararAccesibilidadImagenActiva);

    modalEl.addEventListener('hidden.bs.modal', function () {
        if (modalImg) {
            modalImg.src = '';
            modalImg.alt = '';
        }
        if (pausadoPorModal) {
            carrusel.cycle();
            pausadoPorModal = false;
        }
    });

    prepararAccesibilidadImagenActiva();
})();