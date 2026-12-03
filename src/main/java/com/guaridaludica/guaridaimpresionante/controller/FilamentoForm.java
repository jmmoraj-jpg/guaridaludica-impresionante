package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Filamento;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FilamentoForm {
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "El color HEX es obligatorio")
    @Pattern(regexp = "^#([A-Fa-f0-9]{6})$", message = "Debe ser un código HEX válido (ej. #212529)")
    private String colorHex;

    private boolean activo = true;

    @DecimalMin(value = "0.0", message = "No puede ser negativo")
    private Double precioPorKg;

    @Size(max = 255, message = "Máximo 255 caracteres")
    private String motivo;

    // Constructores
    public FilamentoForm() {
    }

    public static FilamentoForm desde(Filamento f) {
        FilamentoForm form = new FilamentoForm();
        form.setId(f.getId());
        form.setNombre(f.getNombre());
        form.setColorHex(f.getColorHex());
        form.setActivo(f.isActivo());
        form.setPrecioPorKg(f.getPrecioPorKg());
        return form;
    }

}
