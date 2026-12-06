document.addEventListener('DOMContentLoaded', () => {
    const tituloInput = document.getElementById('tituloIdea');
    const descTextarea = document.getElementById('descripcionIdea');
    const enlaceInput = document.getElementById('enlaceReferencia');
    if (!tituloInput || !descTextarea) return;

    const PREFIJO = /^💡?\s*Propuesta personalizada:\s*/i;

    document.querySelectorAll('.btn-usar-propuesta').forEach((btn) => {
        btn.addEventListener('click', () => {
            const raw = (btn.dataset.mensaje || '').replace(/\r\n/g, '\n').trim();
            const enlace = (btn.dataset.enlace || '').trim();

            let titulo = '';
            let descripcion = raw;

            if (PREFIJO.test(raw)) {
                const corte = raw.indexOf('\n\n');
                const primeraParte = corte !== -1 ? raw.slice(0, corte) : raw.split('\n')[0];
                titulo = primeraParte.replace(PREFIJO, '').trim();
                descripcion = corte !== -1
                    ? raw.slice(corte + 2).trim()
                    : raw.slice(primeraParte.length).trim();
            }

            if (titulo) {
                tituloInput.value = titulo.slice(0, 120);
            }
            if (descripcion) {
                descTextarea.value = descripcion.slice(0, 2000);
            }
            if (enlaceInput && enlace) {
                enlaceInput.value = enlace;
            }

            tituloInput.focus();
        });
    });
});