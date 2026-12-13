document.addEventListener("DOMContentLoaded", () => {
    const elemento = document.getElementById("heroCarrusel");
    if (!elemento || !window.bootstrap?.Carousel) return;

    bootstrap.Carousel.getOrCreateInstance(elemento, {
        interval: 5000,
        ride: "carousel",
        pause: "hover",
        touch: true,
        wrap: true
    });
});