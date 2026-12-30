package com.guaridaludica.guaridaimpresionante.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter @NoArgsConstructor
@Table(name = "extras", schema = "guarida3d")
public class Extra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(name = "unidad_medida", nullable = false, length = 30)
    private String unidadMedida = "ud";

    @Column(name = "precio_pack", nullable = false)
    private BigDecimal precioPack;

    @Column(name = "unidades_pack", nullable = false)
    private Integer unidadesPack;

    @Column(name = "precio_por_unidad", nullable = false)
    private BigDecimal precioPorUnidad;

    @Column(nullable = false)
    private boolean activo = true;

    @PrePersist @PreUpdate
    public void calcularPrecioUnitario() {
        if (precioPack != null && unidadesPack != null && unidadesPack > 0) {
            this.precioPorUnidad = precioPack.divide(
                    BigDecimal.valueOf(unidadesPack), 4, RoundingMode.HALF_UP);
        }
    }
}