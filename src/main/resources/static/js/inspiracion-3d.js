document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('formBuscarGoogle3D');
    const input = document.getElementById('inputBusqueda3D');
    const selectSitio = document.getElementById('selectSitio3D');
    if (!form || !input || !selectSitio) return;

    form.addEventListener('submit', (event) => {
        event.preventDefault();
        const termino = input.value.trim();
        if (!termino) return;

        const sitio = selectSitio.value.trim();
        const consulta = sitio ? `${sitio} ${termino}` : termino;
        const url = `https://www.google.com/search?q=${encodeURIComponent(consulta)}`;
        window.open(url, '_blank', 'noopener,noreferrer');
    });
});