document.addEventListener('DOMContentLoaded', () => {
    const prefiereMenosMovimiento = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefiereMenosMovimiento) return;

    const formas = Array.from(document.querySelectorAll('.forma-fondo'));
    if (!formas.length) return;

    let ticking = false;

    const actualizarPosiciones = () => {
        const scrollY = window.scrollY || window.pageYOffset || 0;

        formas.forEach((el) => {
            const velocidad = parseFloat(el.dataset.velocidad || '0.1');
            const rotacionBase = parseFloat(el.dataset.rotacion || '0');
            const desplazamientoY = Math.round(scrollY * velocidad);
            const rotacion = rotacionBase + scrollY * (velocidad * 0.08);

            el.style.transform = `translate3d(0, ${desplazamientoY}px, 0) rotate(${rotacion.toFixed(2)}deg)`;
        });

        ticking = false;
    };

    window.addEventListener('scroll', () => {
        if (!ticking) {
            window.requestAnimationFrame(actualizarPosiciones);
            ticking = true;
        }
    }, { passive: true });

    actualizarPosiciones();
});