document.addEventListener("DOMContentLoaded", function () {
    const inputArchivo = document.getElementById("archivoAvatar");
    const radios = document.querySelectorAll(".avatar-radio");
    const previewWrap = document.getElementById("vistaPreviaAvatarWrap");
    const previewImg = document.getElementById("vistaPreviaAvatarImg");

    function actualizarEstilosSeleccion() {
        radios.forEach(function (radio) {
            const label = document.querySelector('label[for="' + radio.id + '"]');
            if (!label) {
                return;
            }
            if (radio.checked) {
                label.classList.add("active", "border-2");
                label.style.borderColor = "var(--lila)";
                label.style.backgroundColor = "var(--lila-claro)";
            } else {
                label.classList.remove("active", "border-2");
                label.style.borderColor = "";
                label.style.backgroundColor = "";
            }
        });
    }

    radios.forEach(function (radio) {
        radio.addEventListener("change", function () {
            if (this.checked) {
                if (inputArchivo) {
                    inputArchivo.value = "";
                }
                if (previewWrap && previewImg) {
                    previewImg.src = "";
                    previewWrap.classList.add("d-none");
                    previewWrap.classList.remove("d-flex");
                }
                actualizarEstilosSeleccion();
            }
        });
    });

    if (inputArchivo) {
        inputArchivo.addEventListener("change", function () {
            if (this.files && this.files.length > 0) {
                radios.forEach(function (radio) {
                    radio.checked = false;
                });
                actualizarEstilosSeleccion();

                if (previewWrap && previewImg) {
                    const reader = new FileReader();
                    reader.onload = function (evento) {
                        previewImg.src = evento.target.result;
                        previewWrap.classList.remove("d-none");
                        previewWrap.classList.add("d-flex");
                    };
                    reader.readAsDataURL(this.files[0]);
                }
            } else if (previewWrap && previewImg) {
                previewImg.src = "";
                previewWrap.classList.add("d-none");
                previewWrap.classList.remove("d-flex");
            }
        });
    }

    actualizarEstilosSeleccion();
});