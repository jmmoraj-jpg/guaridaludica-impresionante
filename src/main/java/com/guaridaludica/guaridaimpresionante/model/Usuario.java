package com.guaridaludica.guaridaimpresionante.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false)
    private String password; // siempre cifrada (BCrypt)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol = Rol.USUARIO;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    // Cuándo aceptó la política de privacidad (vacío en los usuarios anteriores a
    // este cambio)
    private LocalDateTime fechaAceptacionPrivacidad;

    @Column(length = 30)
    private String avatarPredefinido = "avatar-01";

    @Column(length = 500)
    private String avatarUrl;

    @Column(length = 255)
    private String avatarPublicId;

    public String getAvatarEfectivoUrl() {
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            return avatarUrl;
        }
        String clave = (avatarPredefinido != null && !avatarPredefinido.isBlank())
                ? avatarPredefinido
                : "avatar-01";
        return "/img/avatares/" + clave + ".jpg";
    }
}