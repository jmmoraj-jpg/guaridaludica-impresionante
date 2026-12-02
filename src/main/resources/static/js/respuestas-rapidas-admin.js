(() => {
    const PLANTILLAS_RESPUESTA = [
        {
            id: 'estudiando',
            etiqueta: '🔍 Estudiando idea',
            texto: 'Vale pues lo estudio y cuando tenga algo preparado te aviso! ¡Gracias por el interés!'
        },
        {
            id: 'solicitar',
            etiqueta: '✨ Invitar a solicitar',
            texto: '¡Ya lo tengo casi a punto! Solo tienes que darle al botón de «Solicitar esta pieza» para que pueda pasarte el precio (lo justo para invitar a filamento a la impresora y que no deje de bailar mientras sigo aprendiendo).'
        },
        {
            id: 'precio',
            etiqueta: '💶 Proponer precio',
            texto: '¿Qué te parece si lo dejamos en {precio} €? Cubre material y un ratito de impresora para seguir haciendo cositas en La Guarida.'
        },
        {
            id: 'color-detalles',
            etiqueta: '🎨 Color / detalles',
            texto: '¿De qué color o material te gustaría? Ahora mismo tengo disponibles varios filamentos y podemos ajustar tamaño o detalles antes de ponerme a imprimir.'
        },
        {
            id: 'imprimiendo',
            etiqueta: '🖨️ En impresión',
            texto: '¡Marchando! Ya está en marcha; en cuanto salga de impresora y revise que no haya hecho ninguna travesura te digo algo.'
        },
        {
            id: 'lista',
            etiqueta: '✅ Pieza lista',
            texto: '¡Buenas noticias! Ya está lista y revisada para coordinar la entrega o recogida.'
        },
        {
            id: 'ajuste',
            etiqueta: '🛠️ Ajustar diseño',
            texto: 'Le he dado una vuelta y tal cual no me sale bien en impresión 3D (por [motivo]), pero si quieres lo adaptamos así: [propuesta].'
        }
    ];

    const contenedor = document.getElementById('plantillas-respuesta-admin');
    if (!contenedor) return;

    const buscarTextarea = () =>
        document.querySelector('form[action*="/mensajes/"] textarea, form textarea');

    const formatearTexto = (plantillaTexto) =>
        plantillaTexto.replace(/\{precio\}/g, '[X]');

    const renderizarBotones = () => {
        contenedor.innerHTML = '';
        const fragmento = document.createDocumentFragment();

        PLANTILLAS_RESPUESTA.forEach((item) => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'btn btn-sm btn-pill btn-borde js-plantilla-msg';
            btn.dataset.plantillaId = item.id;
            btn.textContent = item.etiqueta;
            fragmento.appendChild(btn);
        });

        contenedor.appendChild(fragmento);
    };

    contenedor.addEventListener('click', (event) => {
        const btn = event.target.closest('.js-plantilla-msg');
        if (!btn) return;

        const plantilla = PLANTILLAS_RESPUESTA.find((p) => p.id === btn.dataset.plantillaId);
        if (!plantilla) return;

        const textarea = buscarTextarea();
        if (!textarea) return;

        const textoFinal = formatearTexto(plantilla.texto);

        if (textarea.value.trim().length > 0 && textarea.value.trim() !== textoFinal) {
            const confirmarReemplazo = window.confirm(
                'Ya tienes texto escrito en el mensaje. ¿Quieres reemplazarlo por esta plantilla?'
            );
            if (!confirmarReemplazo) return;
        }

        textarea.value = textoFinal;
        textarea.focus();
        textarea.dispatchEvent(new Event('input', { bubbles: true }));
    });

    renderizarBotones();
})();