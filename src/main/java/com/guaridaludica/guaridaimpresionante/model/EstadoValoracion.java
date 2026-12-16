package com.guaridaludica.guaridaimpresionante.model;

public enum EstadoValoracion {
    PENDIENTE("Pendiente de revisión"),
    APROBADA("Aprobada"),
    OCULTA("Oculta");

    private final String etiqueta;

    EstadoValoracion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean isModerada() {
        return this == APROBADA || this == OCULTA;
    }
}