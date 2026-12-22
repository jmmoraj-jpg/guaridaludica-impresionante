document.addEventListener('DOMContentLoaded', () => {
    const btn = document.getElementById('btnVolverCatalogo');
    const catalogo = document.getElementById('catalogo');
    if (!btn || !catalogo) return;

    const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const actualizarVisibilidad = () => {
        const rect = catalogo.getBoundingClientRect();
        btn.classList.toggle('visible', rect.top < -120);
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
    document.addEventListener('catalogo:actualizado', actualizarVisibilidad);
    actualizarVisibilidad();
});