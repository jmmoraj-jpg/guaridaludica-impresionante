package com.guaridaludica.guaridaimpresionante.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "historial_filamento", schema = "guarida3d")
@Getter
@Setter
@NoArgsConstructor
public class HistorialFilamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filamento_id", nullable = false)
    private Filamento filamento;

    @Column(name = "tipo_movimiento", nullable = false, length = 30)
    private String tipoMovimiento;

    @Column(name = "precio_kg_anterior", precision = 8, scale = 2)
    private BigDecimal precioKgAnterior;

    @Column(name = "precio_kg_nuevo", precision = 8, scale = 2)
    private BigDecimal precioKgNuevo;

    @Column(name = "motivo", length = 255)
    private String motivo;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "gramos", precision = 8, scale = 2)
    private BigDecimal gramos;

    @Column(name = "lote_id", length = 36)
    private String loteId;
}