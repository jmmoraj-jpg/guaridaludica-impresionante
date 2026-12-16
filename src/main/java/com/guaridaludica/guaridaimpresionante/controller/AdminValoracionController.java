package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.EstadoValoracion;
import com.guaridaludica.guaridaimpresionante.model.Valoracion;
import com.guaridaludica.guaridaimpresionante.service.ValoracionService;
import com.guaridaludica.guaridaimpresionante.util.Paginas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Controller
@RequestMapping("/admin/valoraciones")
public class AdminValoracionController {

    private static final int POR_PAGINA = 10;

    private final ValoracionService valoracionService;

    public AdminValoracionController(ValoracionService valoracionService) {
        this.valoracionService = valoracionService;
    }

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "todas") String estado,
            @RequestParam(defaultValue = "1") int pagina,
            Model model) {

        String estadoNorm = normalizarFiltro(estado);
        Page<Valoracion> page = Paginas.pedir(pagina,
                i -> valoracionService.listarParaAdmin(estadoNorm, PageRequest.of(i, POR_PAGINA)));

        String extra = "todas".equals(estadoNorm)
                ? ""
                : "&estado=" + URLEncoder.encode(estadoNorm, StandardCharsets.UTF_8);

        model.addAttribute("valoraciones", page.getContent());
        model.addAttribute("estadoFiltro", estadoNorm);
        model.addAttribute("extraPaginacion", extra);
        model.addAttribute("pendientesCount", valoracionService.contarPendientesAdmin());
        Paginas.atributos(model, page);
        return "admin/valoraciones";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "todas") String estado,
            @RequestParam(defaultValue = "1") int pagina,
            RedirectAttributes redirectAttributes) {

        valoracionService.moderarEstado(id, EstadoValoracion.APROBADA);
        redirectAttributes.addFlashAttribute("mensaje", "Valoración aprobada y visible en la ficha de la pieza.");
        return redirigir(estado, pagina);
    }

    @PostMapping("/{id}/ocultar")
    public String ocultar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "todas") String estado,
            @RequestParam(defaultValue = "1") int pagina,
            RedirectAttributes redirectAttributes) {

        valoracionService.moderarEstado(id, EstadoValoracion.OCULTA);
        redirectAttributes.addFlashAttribute("mensaje", "Valoración ocultada. El usuario ya no podrá editarla.");
        return redirigir(estado, pagina);
    }

    @PostMapping("/{id}/borrar")
    public String borrar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "todas") String estado,
            @RequestParam(defaultValue = "1") int pagina,
            RedirectAttributes redirectAttributes) {

        valoracionService.borrarDefinitivamente(id);
        redirectAttributes.addFlashAttribute("mensaje", "Valoración eliminada definitivamente.");
        return redirigir(estado, pagina);
    }

    private String normalizarFiltro(String estado) {
        if (estado == null) return "todas";
        return switch (estado.trim().toLowerCase(Locale.ROOT)) {
            case "pendiente", "pendientes" -> "PENDIENTE";
            case "aprobada", "aprobadas" -> "APROBADA";
            case "oculta", "ocultas" -> "OCULTA";
            default -> "todas";
        };
    }

    private String redirigir(String estado, int pagina) {
        String norm = normalizarFiltro(estado);
        StringBuilder sb = new StringBuilder("redirect:/admin/valoraciones?pagina=").append(Math.max(pagina, 1));
        if (!"todas".equals(norm)) {
            sb.append("&estado=").append(URLEncoder.encode(norm, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }
}