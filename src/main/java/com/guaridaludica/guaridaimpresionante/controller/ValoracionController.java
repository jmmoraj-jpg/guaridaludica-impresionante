package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Conversacion;
import com.guaridaludica.guaridaimpresionante.model.Valoracion;
import com.guaridaludica.guaridaimpresionante.service.ValoracionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/valoraciones")
public class ValoracionController {

    private final ValoracionService valoracionService;

    public ValoracionController(ValoracionService valoracionService) {
        this.valoracionService = valoracionService;
    }

    @GetMapping("/conversacion/{conversacionId}")
    public String formularioValoracion(
            @PathVariable Long conversacionId,
            Principal principal,
            Model model) {

        if (principal == null || principal.getName() == null) {
            return "redirect:/login";
        }

        Conversacion conv = valoracionService.obtenerConversacionEntregadaDeUsuario(
                conversacionId, principal.getName());
        Valoracion valoracion = valoracionService.buscarPorConversacion(conversacionId)
                .orElseGet(() -> {
                    Valoracion v = new Valoracion();
                    v.setPuntuacion(5);
                    return v;
                });

        model.addAttribute("conversacion", conv);
        model.addAttribute("producto", conv.getProducto());
        model.addAttribute("valoracion", valoracion);
        model.addAttribute("yaModerada", valoracion.getId() != null && !valoracion.puedeEditarUsuario());
        return "valoracion-form";
    }

    @PostMapping("/conversacion/{conversacionId}")
    public String guardarValoracion(
            @PathVariable Long conversacionId,
            @RequestParam int puntuacion,
            @RequestParam(required = false) String comentario,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (principal == null || principal.getName() == null) {
            return "redirect:/login";
        }

        valoracionService.guardarOActualizarPorUsuario(
                conversacionId, principal.getName(), puntuacion, comentario);

        redirectAttributes.addFlashAttribute("mensajeExito",
                "¡Gracias! Tu valoración se ha guardado y queda pendiente de revisión.");
        return "redirect:/mis-piezas?filtro=entregadas";
    }
}