package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Extra;
import com.guaridaludica.guaridaimpresionante.repository.ExtraRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoExtraRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Controller
@RequestMapping("/admin/extras")
public class AdminExtraController {

    private final ExtraRepository extraRepository;
    private final ProductoExtraRepository productoExtraRepository;

    public AdminExtraController(ExtraRepository extraRepository, ProductoExtraRepository productoExtraRepository) {
        this.extraRepository = extraRepository;
        this.productoExtraRepository = productoExtraRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Long editarId, Model model) {
        model.addAttribute("extras", extraRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")));

        Extra extraForm = new Extra();
        extraForm.setActivo(true);
        if (editarId != null) {
            extraForm = extraRepository.findById(editarId).orElse(extraForm);
        }
        model.addAttribute("extraForm", extraForm);
        return "admin/extras";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute("extraForm") Extra form,
            RedirectAttributes redirect) {
        String nombre = form.getNombre() != null ? form.getNombre().trim() : "";
        if (nombre.isEmpty()) {
            redirect.addFlashAttribute("error", "El nombre del extra es obligatorio.");
            return "redirect:/admin/extras";
        }

        int unidades = (form.getUnidadesPack() != null && form.getUnidadesPack() > 0)
                ? form.getUnidadesPack()
                : 1;

        String unidadMedida = (form.getUnidadMedida() != null && !form.getUnidadMedida().isBlank())
                ? form.getUnidadMedida().trim()
                : "ud";

        BigDecimal precioPack = form.getPrecioPack();
        BigDecimal precioUnidad = form.getPrecioPorUnidad();

        if (precioPack != null && precioPack.compareTo(BigDecimal.ZERO) < 0) {
            precioPack = BigDecimal.ZERO;
        }
        if (precioUnidad != null && precioUnidad.compareTo(BigDecimal.ZERO) < 0) {
            precioUnidad = BigDecimal.ZERO;
        }

        if (precioPack != null && precioPack.compareTo(BigDecimal.ZERO) > 0) {
            // Compra por pack -> calcula precio por unidad
            precioUnidad = precioPack.divide(
                    BigDecimal.valueOf(unidades), 4, RoundingMode.HALF_UP);
        } else if (precioUnidad != null && precioUnidad.compareTo(BigDecimal.ZERO) > 0) {
            // Compra suelta (o precio unitario directo) -> calcula precioPack para cumplir
            // NOT NULL
            precioPack = precioUnidad.multiply(BigDecimal.valueOf(unidades));
        } else {
            // Ambos nulos o 0: si venían a 0 explícitamente, evita null en BD
            precioPack = (precioPack != null) ? precioPack : BigDecimal.ZERO;
            precioUnidad = (precioUnidad != null) ? precioUnidad : BigDecimal.ZERO;
        }

        Extra extra = (form.getId() != null)
                ? extraRepository.findById(form.getId()).orElse(new Extra())
                : new Extra();

        extra.setNombre(nombre);
        extra.setUnidadesPack(unidades);
        extra.setUnidadMedida(unidadMedida);
        extra.setPrecioPack(precioPack);
        extra.setPrecioPorUnidad(precioUnidad);
        extra.setActivo(form.isActivo());

        extraRepository.save(extra);
        redirect.addFlashAttribute("mensaje",
                form.getId() != null ? "Extra actualizado." : "Extra dado de alta.");
        return "redirect:/admin/extras";
    }

    @PostMapping("/{id}/toggle")
    public String toggleActivo(@PathVariable Long id, RedirectAttributes redirect) {
        extraRepository.findById(id).ifPresent(extra -> {
            extra.setActivo(!extra.isActivo());
            extraRepository.save(extra);
        });
        redirect.addFlashAttribute("mensaje", "Estado del extra actualizado.");
        return "redirect:/admin/extras";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes redirect) {
        if (!extraRepository.existsById(id)) {
            redirect.addFlashAttribute("error", "El extra no existe.");
            return "redirect:/admin/extras";
        }

        if (productoExtraRepository.existsByExtraId(id)) {
            redirect.addFlashAttribute(
                    "error",
                    "No se puede eliminar porque está asignado a una o más piezas. Desactívalo en su lugar.");
            return "redirect:/admin/extras";
        }

        try {
            extraRepository.deleteById(id);
            redirect.addFlashAttribute("mensaje", "Extra eliminado.");
        } catch (DataIntegrityViolationException ex) {
            // Red de seguridad si en Supabase hay FK / carrera concurrente
            redirect.addFlashAttribute(
                    "error",
                    "No se pudo eliminar el extra porque tiene referencias activas.");
        }

        return "redirect:/admin/extras";
    }
}