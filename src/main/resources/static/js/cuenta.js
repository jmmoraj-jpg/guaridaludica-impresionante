document.addEventListener("DOMContentLoaded", function () {
    const inputArchivo = document.getElementById("archivoAvatar");
    const radios = document.querySelectorAll(".avatar-radio");

    if (inputArchivo && radios.length > 0) {
        inputArchivo.addEventListener("change", function () {
            if (this.files && this.files.length > 0) {
                radios.forEach(function (radio) {
                    radio.checked = false;
                });
            }
        });
    }
});