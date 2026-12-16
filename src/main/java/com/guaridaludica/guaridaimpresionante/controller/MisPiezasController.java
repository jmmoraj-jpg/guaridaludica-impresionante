package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Conversacion;
import com.guaridaludica.guaridaimpresionante.model.EstadoConversacion;
import com.guaridaludica.guaridaimpresionante.repository.ConversacionRepository;
import com.guaridaludica.guaridaimpresionante.service.ValoracionService;
import com.guaridaludica.guaridaimpresionante.util.Paginas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Controller
public class MisPiezasController {

    private static final int POR_PAGINA = 6;

    private final ConversacionRepository conversacionRepository;
    private final ValoracionService valoracionService;

    public MisPiezasController(ConversacionRepository conversacionRepository, ValoracionService valoracionService) {
        this.conversacionRepository = conversacionRepository;
        this.valoracionService = valoracionService;
    }

    @GetMapping("/mis-piezas")
    public String verMisPiezas(
            @RequestParam(defaultValue = "todas") String filtro,
            @RequestParam(defaultValue = "1") int pagina,
            Principal principal,
            Model model) {

        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            return "redirect:/login";
        }

        String filtroNormalizado = normalizarFiltro(filtro);
        List<Conversacion> todas = conversacionRepository.findParaMisPiezas(principal.getName());

        List<Conversacion> enCurso = todas.stream()
                .filter(c -> c.getEstado() != EstadoConversacion.ENTREGADA)
                .toList();

        List<Conversacion> entregadas = todas.stream()
                .filter(c -> c.getEstado() == EstadoConversacion.ENTREGADA)
                .toList();

        List<Conversacion> filtradas = switch (filtroNormalizado) {
            case "en-curso" -> enCurso;
            case "entregadas" -> entregadas;
            default -> {
                List<Conversacion> combinadas = new ArrayList<>(enCurso.size() + entregadas.size());
                combinadas.addAll(enCurso);
                combinadas.addAll(entregadas);
                yield combinadas;
            }
        };

        Page<Conversacion> page = Paginas.pedir(pagina, i -> paginarEnMemoria(filtradas, i, POR_PAGINA));

        List<Conversacion> paginaItems = page.getContent();
        List<Conversacion> paginaEnCurso = "entregadas".equals(filtroNormalizado)
                ? List.of()
                : paginaItems.stream().filter(c -> c.getEstado() != EstadoConversacion.ENTREGADA).toList();
        List<Conversacion> paginaEntregadas = "en-curso".equals(filtroNormalizado)
                ? List.of()
                : paginaItems.stream().filter(c -> c.getEstado() == EstadoConversacion.ENTREGADA).toList();

        String extraFiltro = "todas".equals(filtroNormalizado)
                ? ""
                : "&filtro=" + URLEncoder.encode(filtroNormalizado, StandardCharsets.UTF_8);

        List<Long> idsEntregadas = paginaEntregadas.stream()
                .map(Conversacion::getId)
                .toList();

        model.addAttribute("filtroActual", filtroNormalizado);
        model.addAttribute("extraFiltro", extraFiltro);
        model.addAttribute("totalEnCurso", enCurso.size());
        model.addAttribute("totalEntregadas", entregadas.size());
        model.addAttribute("piezasEnCurso", paginaEnCurso);
        model.addAttribute("piezasEntregadas", paginaEntregadas);
        model.addAttribute("sinPiezasTotales", enCurso.isEmpty() && entregadas.isEmpty());
        model.addAttribute("valoracionesPorConv", valoracionService.mapaPorConversaciones(idsEntregadas));
        Paginas.atributos(model, page);

        return "mis-piezas";
    }

    private String normalizarFiltro(String filtro) {
        if (filtro == null) {
            return "todas";
        }
        return switch (filtro.trim().toLowerCase(Locale.ROOT)) {
            case "en-curso", "curso", "activas" -> "en-curso";
            case "entregadas", "historial" -> "entregadas";
            default -> "todas";
        };
    }

    private <T> Page<T> paginarEnMemoria(List<T> items, int indicePagina, int tamano) {
        int total = items.size();
        int desde = Math.min(indicePagina * tamano, total);
        int hasta = Math.min(desde + tamano, total);
        List<T> sublista = items.subList(desde, hasta);
        return new PageImpl<>(sublista, PageRequest.of(indicePagina, tamano), total);
    }
}