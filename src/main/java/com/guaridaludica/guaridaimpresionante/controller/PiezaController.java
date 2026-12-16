package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.ImagenProducto;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.repository.FavoritoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.service.PiezaService;
import com.guaridaludica.guaridaimpresionante.service.ValoracionService;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class PiezaController {

    private final ProductoRepository productoRepository;
    private final FavoritoRepository favoritoRepository;
    private final PiezaService piezaService;
    private final ValoracionService valoracionService;

    public PiezaController(ProductoRepository productoRepository, FavoritoRepository favoritoRepository,
            PiezaService piezaService, ValoracionService valoracionService) {
        this.productoRepository = productoRepository;
        this.favoritoRepository = favoritoRepository;
        this.piezaService = piezaService;
        this.valoracionService = valoracionService;
    }

    @GetMapping("/pieza/{id}")
    public String detalle(@PathVariable Long id, Principal principal, Model model) {
        Producto pieza = productoRepository.findWithImagenesById(id)
                .filter(Producto::isVisible)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean esFavorito = principal != null
                && favoritoRepository.existsByUsuarioEmailIgnoreCaseAndProductoId(principal.getName(), id);

        model.addAttribute("pieza", pieza);
        model.addAttribute("esFavorito", esFavorito);
        model.addAttribute("relacionadas", piezaService.buscarRelacionadas(pieza));
        model.addAttribute("valoracionesAprobadas", valoracionService.aprobadasDeProducto(id));

        if (pieza.getNombre() != null && !pieza.getNombre().isBlank()) {
            model.addAttribute("tituloOg", pieza.getNombre().trim() + " · La Guarida Maker");
        }
        if (pieza.getDescripcion() != null && !pieza.getDescripcion().isBlank()) {
            String desc = pieza.getDescripcion().trim();
            if (desc.length() > 200) {
                desc = desc.substring(0, 197).trim() + "...";
            }
            model.addAttribute("descripcionOg", desc);
        }

        ImagenProducto portada = pieza.getImagenPortada();
        if (portada != null && portada.getUrl() != null && !portada.getUrl().isBlank()) {
            model.addAttribute("imagenOg", portada.getUrlGrande());
        }

        return "pieza";
    }
}