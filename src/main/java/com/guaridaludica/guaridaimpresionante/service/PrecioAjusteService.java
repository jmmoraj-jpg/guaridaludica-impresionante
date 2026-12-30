package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.model.ProductoExtra;
import com.guaridaludica.guaridaimpresionante.model.ProductoFilamento;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PrecioAjusteService {

    // Parámetros base alineados con la calculadora de taller
    private static final double COSTE_HORA_DEFECTO = 0.25;
    private static final double FACTOR_RIESGO_DEFECTO = 10.0; // %
    private static final double UMBRAL_AVISO_EUROS = 0.05;

    public double calcularCosteActual(Producto producto) {
        if (producto == null) {
            return 0.0;
        }

        // 1. Coste de filamentos
        double costeMaterial = 0.0;
        if (producto.getFilamentosUsados() != null) {
            for (ProductoFilamento pf : producto.getFilamentosUsados()) {
                double gramos = pf.getGramos() != null ? pf.getGramos() : 0.0;
                double precioKg = (pf.getFilamento() != null && pf.getFilamento().getPrecioPorKg() != null)
                        ? pf.getFilamento().getPrecioPorKg()
                        : 20.0;
                costeMaterial += (gramos / 1000.0) * precioKg;
            }
        }

        // 2. Energía y desgaste
        int minutos = producto.getTiempoImpresionMinutos() != null ? producto.getTiempoImpresionMinutos() : 0;
        double costeEnergia = (minutos / 60.0) * COSTE_HORA_DEFECTO;

        // 3. Riesgo / fallos sobre (material + energía)
        double subtotalBase = costeMaterial + costeEnergia;
        double costeRiesgo = subtotalBase * (FACTOR_RIESGO_DEFECTO / 100.0);

        // 4. Extras de catálogo (si la entidad Producto tiene extrasUsados)
        double costeExtras = 0.0;
        if (producto.getExtrasUsados() != null) {
            for (ProductoExtra pe : producto.getExtrasUsados()) {
                BigDecimal cantidadBd = pe.getCantidad() != null ? pe.getCantidad() : BigDecimal.ZERO;
                BigDecimal precioUdBd = (pe.getExtra() != null && pe.getExtra().getPrecioPorUnidad() != null)
                        ? pe.getExtra().getPrecioPorUnidad()
                        : BigDecimal.ZERO;
                costeExtras += cantidadBd.multiply(precioUdBd).doubleValue();
            }
        }

        return redondearDosDecimales(subtotalBase + costeRiesgo + costeExtras);
    }

    public Double diferenciaCoste(Producto producto) {
        if (producto == null || producto.getCosteProduccion() == null) {
            return null;
        }
        double actual = calcularCosteActual(producto);
        return redondearDosDecimales(actual - producto.getCosteProduccion());
    }

    public boolean necesitaRevision(Producto producto) {
        Double diff = diferenciaCoste(producto);
        return diff != null && Math.abs(diff) >= UMBRAL_AVISO_EUROS;
    }

    public Map<Long, Double> mapaDiferencias(List<Producto> productos) {
        if (productos == null || productos.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Double> diferencias = new HashMap<>();
        for (Producto p : productos) {
            if (p.getId() != null && necesitaRevision(p)) {
                diferencias.put(p.getId(), diferenciaCoste(p));
            }
        }
        return diferencias;
    }

    private double redondearDosDecimales(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}