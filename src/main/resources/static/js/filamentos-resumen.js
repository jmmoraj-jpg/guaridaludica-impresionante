document.addEventListener("DOMContentLoaded", () => {


    const canvas = document.getElementById("graficoConsumoFilamentos");
    if (!canvas || typeof Chart === "undefined") {
        return;
    }

    const items = Array.from(document.querySelectorAll("[data-filamento-resumen]"));
    if (items.length === 0) {
        return;
    }

    const etiquetas = items.map((el) => el.dataset.nombre || "Filamento");
    const valores = items.map((el) => {
        const g = parseFloat(el.dataset.gramos || "0");
        return isNaN(g) ? 0 : g;
    });
    const colores = items.map((el) => el.dataset.color || "#4EBA93");

    const sumaValores = valores.reduce((acc, v) => acc + v, 0);

    new Chart(canvas, {
        type: "doughnut",
        data: {
            labels: etiquetas,
            datasets: [{
                data: sumaValores > 0 ? valores : valores.map(() => 1),
                backgroundColor: colores,
                borderWidth: 2,
                borderColor: "#ffffff"
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            plugins: {
                legend: {
                    display: false
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => {
                            const realGramos = valores[ctx.dataIndex] || 0;
                            const realCoste = parseFloat(items[ctx.dataIndex]?.dataset.coste || "0") || 0;
                            return ` ${ctx.label}: ${realGramos.toFixed(1)} g (${realCoste.toFixed(2)} €)`;
                        }
                    }
                }
            }
        }
    });
});