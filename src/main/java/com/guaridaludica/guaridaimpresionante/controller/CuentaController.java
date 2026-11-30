package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Direccion;
import com.guaridaludica.guaridaimpresionante.model.Usuario;
import com.guaridaludica.guaridaimpresionante.repository.DireccionRepository;
import com.guaridaludica.guaridaimpresionante.repository.UsuarioRepository;
import com.guaridaludica.guaridaimpresionante.service.CloudinaryService;
import com.guaridaludica.guaridaimpresionante.service.CuentaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/perfil")
public class CuentaController {

    private final UsuarioRepository usuarioRepository;
    private final DireccionRepository direccionRepository;
    private final CuentaService cuentaService;
    private final CloudinaryService cloudinaryService;

    public CuentaController(UsuarioRepository usuarioRepository, DireccionRepository direccionRepository, CuentaService cuentaService, CloudinaryService cloudinaryService) {
        this.usuarioRepository = usuarioRepository;
        this.direccionRepository = direccionRepository;
        this.cuentaService = cuentaService;
        this.cloudinaryService = cloudinaryService;
    }

    @GetMapping
    public String cuenta(Authentication authentication, Model model) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado"));
        
        // Recuperamos también las direcciones asociadas para listarlas en la misma página
        List<Direccion> direcciones = direccionRepository.findByUsuario(usuario);

        model.addAttribute("usuario", usuario);
        model.addAttribute("direcciones", direcciones);
        
        // Si el modelo no trae ya una nuevaDireccion (por ejemplo, tras un fallo de validación), se la pasamos para el modal
        if (!model.containsAttribute("nuevaDireccion")) {
            model.addAttribute("nuevaDireccion", new Direccion());
        }

        return "perfil/cuenta";
    }

    @PostMapping("/cuenta/borrar")
    public String borrar(@RequestParam String password,
                         @RequestParam(defaultValue = "false") boolean confirmar,
                         Authentication authentication,
                         HttpServletRequest request,
                         HttpServletResponse response,
                         RedirectAttributes redirect) {

        if (!confirmar) {
            redirect.addFlashAttribute("error", "Marca la casilla para confirmar que quieres borrar tu cuenta.");
            return "redirect:/perfil";
        }

        try {
            cuentaService.borrarCuenta(authentication.getName(), password);
        } catch (BadCredentialsException e) {
            redirect.addFlashAttribute("error", "La contraseña no es correcta.");
            return "redirect:/perfil";
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/perfil";
        }

        // Cierra la sesión de la cuenta que acaba de desaparecer
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return "redirect:/login?cuentaBorrada";
    }

    private static final java.util.List<String> AVATARES_PREDEFINIDOS = java.util.List.of(
            "avatar-01", "avatar-02", "avatar-03", "avatar-04",
            "avatar-05", "avatar-06", "avatar-07", "avatar-08",
            "avatar-09", "avatar-10", "avatar-11", "avatar-12"
    );

    @PostMapping("/avatar")
    public String actualizarAvatar(@RequestParam(required = false) String avatarPredefinido,
                                   @RequestParam(required = false) MultipartFile archivoAvatar,
                                   Authentication authentication,
                                   RedirectAttributes redirect) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado"));

        try {
            if (archivoAvatar != null && !archivoAvatar.isEmpty()) {
                if (archivoAvatar.getContentType() == null || !archivoAvatar.getContentType().startsWith("image/")) {
                    redirect.addFlashAttribute("error", "El archivo del avatar debe ser una imagen.");
                    return "redirect:/perfil";
                }
                if (archivoAvatar.getSize() > 2 * 1024 * 1024) {
                    redirect.addFlashAttribute("error", "La imagen del avatar no puede superar los 2 MB.");
                    return "redirect:/perfil";
                }

                CloudinaryService.ImagenSubida subida = cloudinaryService.subir(archivoAvatar, "avatares");
                if (usuario.getAvatarPublicId() != null && !usuario.getAvatarPublicId().isBlank()) {
                    cloudinaryService.borrar(usuario.getAvatarPublicId());
                }
                usuario.setAvatarUrl(subida.url());
                usuario.setAvatarPublicId(subida.publicId());
                usuario.setAvatarPredefinido(null);
            } else if (avatarPredefinido != null && AVATARES_PREDEFINIDOS.contains(avatarPredefinido)) {
                if (usuario.getAvatarPublicId() != null && !usuario.getAvatarPublicId().isBlank()) {
                    cloudinaryService.borrar(usuario.getAvatarPublicId());
                }
                usuario.setAvatarPredefinido(avatarPredefinido);
                usuario.setAvatarUrl(null);
                usuario.setAvatarPublicId(null);
            } else {
                redirect.addFlashAttribute("error", "Selecciona uno de los avatares o sube una imagen.");
                return "redirect:/perfil";
            }

            usuarioRepository.save(usuario);
            redirect.addFlashAttribute("exito", "Avatar actualizado correctamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "No se pudo actualizar el avatar.");
        }

        return "redirect:/perfil";
    }
}