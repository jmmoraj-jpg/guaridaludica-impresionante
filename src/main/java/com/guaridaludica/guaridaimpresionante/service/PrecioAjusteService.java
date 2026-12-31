package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.model.ProductoExtra;
import com.guaridaludica.guaridaimpresionante.model.ProductoFilamento;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PrecioAjusteService {

    // Parámetros base alineados con calculadora.js
    private static final BigDecimal COSTE_HORA_BASE = new BigDecimal("0.10");
    private static final BigDecimal PLUS_DESGASTE_POR_HORA = new BigDecimal("0.01");
    private static final BigDecimal TOPE_PLUS_DESGASTE = new BigDecimal("0.15");
    private static final BigDecimal FACTOR_RIESGO_DEFECTO = new BigDecimal("10"); // %
    private static final BigDecimal UMBRAL_AVISO_EUROS = new BigDecimal("0.05");

    private static final BigDecimal MIL = new BigDecimal("1000");
    private static final BigDecimal SESENTA = new BigDecimal("60");
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal PRECIO_KG_DEFECTO = new BigDecimal("20");

    public BigDecimal calcularCosteHora(Integer minutos) {
        if (minutos == null || minutos <= 0) {
            return COSTE_HORA_BASE;
        }
        BigDecimal horas = BigDecimal.valueOf(minutos).divide(SESENTA, 6, RoundingMode.HALF_UP);
        BigDecimal extraDesgaste = horas.multiply(PLUS_DESGASTE_POR_HORA).min(TOPE_PLUS_DESGASTE);
        return COSTE_HORA_BASE.add(extraDesgaste).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularCosteActual(Producto producto) {
        if (producto == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // 1. Filamentos
        BigDecimal costeMaterial = BigDecimal.ZERO;
        if (producto.getFilamentosUsados() != null) {
            for (ProductoFilamento pf : producto.getFilamentosUsados()) {
                BigDecimal gramos = pf.getGramos() != null
                        ? BigDecimal.valueOf(pf.getGramos())
                        : BigDecimal.ZERO;
                BigDecimal precioKg = (pf.getFilamento() != null && pf.getFilamento().getPrecioPorKg() != null)
                        ? BigDecimal.valueOf(pf.getFilamento().getPrecioPorKg())
                        : PRECIO_KG_DEFECTO;
                costeMaterial = costeMaterial.add(
                        gramos.divide(MIL, 6, RoundingMode.HALF_UP).multiply(precioKg));
            }
        }

        // 2. Energía y desgaste (mismo criterio que calculadora.js)
        int minutos = producto.getTiempoImpresionMinutos() != null ? producto.getTiempoImpresionMinutos() : 0;
        BigDecimal horas = BigDecimal.valueOf(minutos).divide(SESENTA, 6, RoundingMode.HALF_UP);
        BigDecimal costeHora = calcularCosteHora(minutos);
        BigDecimal costeEnergia = horas.multiply(costeHora);

        // 3. Riesgo / fallos
        BigDecimal subtotalBase = costeMaterial.add(costeEnergia);
        BigDecimal costeRiesgo = subtotalBase
                .multiply(FACTOR_RIESGO_DEFECTO)
                .divide(CIEN, 6, RoundingMode.HALF_UP);

        // 4. Extras de catálogo (ProductoExtra)
        BigDecimal costeExtras = BigDecimal.ZERO;
        if (producto.getExtrasUsados() != null) {
            for (ProductoExtra pe : producto.getExtrasUsados()) {
                BigDecimal cantidad = pe.getCantidad() != null ? pe.getCantidad() : BigDecimal.ZERO;
                BigDecimal precioUd = (pe.getExtra() != null && pe.getExtra().getPrecioPorUnidad() != null)
                        ? pe.getExtra().getPrecioPorUnidad()
                        : BigDecimal.ZERO;
                costeExtras = costeExtras.add(cantidad.multiply(precioUd));
            }
        }

        // 5. Manipulación / montaje (fuera del colchón de fallos)
        BigDecimal costeManipulacion = producto.getCosteManipulacion() != null
                ? producto.getCosteManipulacion().max(BigDecimal.ZERO)
                : BigDecimal.ZERO;

        return subtotalBase
                .add(costeRiesgo)
                .add(costeExtras)
                .add(costeManipulacion)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal diferenciaCoste(Producto producto) {
        if (producto == null || producto.getCosteProduccion() == null) {
            return null;
        }
        BigDecimal actual = calcularCosteActual(producto);
        BigDecimal guardado = BigDecimal.valueOf(producto.getCosteProduccion())
                .setScale(2, RoundingMode.HALF_UP);
        return actual.subtract(guardado).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean necesitaRevision(Producto producto) {
        BigDecimal diff = diferenciaCoste(producto);
        return diff != null && diff.abs().compareTo(UMBRAL_AVISO_EUROS) >= 0;
    }

    public Map<Long, BigDecimal> mapaDiferencias(List<Producto> productos) {
        if (productos == null || productos.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, BigDecimal> diferencias = new HashMap<>();
        for (Producto p : productos) {
            if (p.getId() != null) {
                BigDecimal diff = diferenciaCoste(p);
                if (diff != null && diff.abs().compareTo(UMBRAL_AVISO_EUROS) >= 0) {
                    diferencias.put(p.getId(), diff);
                }
            }
        }
        return diferencias;
    }
}