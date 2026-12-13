package com.guaridaludica.guaridaimpresionante.config;

import com.guaridaludica.guaridaimpresionante.model.Usuario;
import com.guaridaludica.guaridaimpresionante.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    private final UsuarioRepository usuarioRepository;
    private final String dominioBase;
    private final String appBannerTitulo;
    private final String appBannerMensaje;

    public GlobalModelAttributes(
            UsuarioRepository usuarioRepository,
            @Value("${app.dominio:https://guaridaludica-maker.onrender.com/}") String dominio,
            @Value("${app.banner.titulo:}") String bannerTitulo,
            @Value("${app.banner.mensaje:}") String bannerMensaje) {
        this.usuarioRepository = usuarioRepository;
        this.dominioBase = dominio.endsWith("/")
                ? dominio.substring(0, dominio.length() - 1)
                : dominio;
        this.appBannerTitulo = bannerTitulo;
        this.appBannerMensaje = bannerMensaje;
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        return usuarioRepository.findByEmailIgnoreCase(authentication.getName()).orElse(null);
    }

    @ModelAttribute("dominioBase")
    public String dominioBase() {
        return dominioBase;
    }

    @ModelAttribute("appBannerTitulo")
    public String appBannerTitulo() {
        return appBannerTitulo;
    }

    @ModelAttribute("appBannerMensaje")
    public String appBannerMensaje() {
        return appBannerMensaje;
    }
}