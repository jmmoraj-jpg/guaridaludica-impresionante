document.addEventListener('DOMContentLoaded', () => {
    const btn = document.getElementById('btnVolverCatalogo');
    const catalogo = document.getElementById('catalogo');
    if (!btn || !catalogo) return;

    const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const actualizarVisibilidad = () => {
        const rect = catalogo.getBoundingClientRect();
        const mostrar = rect.top < -120 && rect.bottom > -250;
        btn.classList.toggle('visible', mostrar);
    };

    btn.addEventListener('click', (e) => {
        e.preventDefault();
        catalogo.scrollIntoView({
            behavior: prefersReduced ? 'auto' : 'smooth',
            block: 'start'
        });
    });

    window.addEventListener('scroll', actualizarVisibilidad, { passive: true });
    window.addEventListener('resize', actualizarVisibilidad, { passive: true });
    actualizarVisibilidad();
});