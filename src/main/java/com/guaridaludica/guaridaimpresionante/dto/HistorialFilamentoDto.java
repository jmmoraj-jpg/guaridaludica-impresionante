package com.guaridaludica.guaridaimpresionante.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class HistorialFilamentoDto {

    private HistorialFilamentoDto() {}

    public record Item(
            Long id,
            String filamentoNombre,
            String tipoMovimiento,
            BigDecimal gramos,
            BigDecimal precioKgAnterior,
            BigDecimal precioKgNuevo
    ) {}

    public record Grupo(
            String claveGrupo,
            String loteId,
            LocalDateTime fecha,
            String tipoMovimiento,
            String motivo,
            BigDecimal totalGramos,
            List<Item> items
    ) {}
}