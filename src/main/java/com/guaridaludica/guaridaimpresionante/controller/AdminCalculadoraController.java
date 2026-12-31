package com.guaridaludica.guaridaimpresionante.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.guaridaludica.guaridaimpresionante.model.Extra;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.model.ProductoExtra;
import com.guaridaludica.guaridaimpresionante.repository.ExtraRepository;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;

import jakarta.transaction.Transactional;

@Controller
@RequestMapping("/admin/calculadora")
public class AdminCalculadoraController {

    private final ProductoRepository productoRepository;
    private final FilamentoRepository filamentoRepository;
    private final ExtraRepository extraRepository;

    public AdminCalculadoraController(ProductoRepository productoRepository,
            FilamentoRepository filamentoRepository,
            ExtraRepository extraRepository) {
        this.productoRepository = productoRepository;
        this.filamentoRepository = filamentoRepository;
        this.extraRepository = extraRepository;
    }

    @GetMapping
    public String mostrar(@RequestParam(required = false) Long productoId, Model model) {
        model.addAttribute("productos", productoRepository.findAll(Sort.by("nombre").ascending()));
        model.addAttribute("filamentos", filamentoRepository.findAll(Sort.by("nombre").ascending()));
        model.addAttribute("extrasCatalogo", extraRepository.findByActivoTrueOrderByNombreAsc());
        model.addAttribute("productoIdSeleccionado", productoId);

        boolean tieneExtrasInactivos = false;
        if (productoId != null) {
            Producto producto = productoRepository.findById(productoId).orElse(null);
            model.addAttribute("productoSeleccionado", producto);

            if (producto != null && producto.getExtrasUsados() != null) {
                tieneExtrasInactivos = producto.getExtrasUsados().stream()
                        .anyMatch(pe -> pe.getExtra() != null && !pe.getExtra().isActivo());
            }
        }

        model.addAttribute("avisoExtrasInactivos", tieneExtrasInactivos);

        return "admin/calculadora";
    }

    @PostMapping("/guardar-calculo")
    @Transactional
    public String guardarCalculo(@RequestParam("productoId") Long productoId,
            @RequestParam("costeProduccion") Double costeProduccion,
            @RequestParam("margenBeneficio") Double margenBeneficio,
            @RequestParam("precioSugerido") Double precioSugerido,
            @RequestParam(name = "extras", required = false, defaultValue = "0.0") Double extras,
            @RequestParam(name = "extraIds", required = false) List<Long> extraIds,
            @RequestParam(name = "extraCantidades", required = false) List<BigDecimal> extraCantidades,
            @RequestParam(name = "costeManipulacion", required = false) BigDecimal costeManipulacion,
            RedirectAttributes redirectAttributes) {

        Optional<Producto> productoOpt = productoRepository.findById(productoId);
        if (productoOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la pieza seleccionada.");
            return "redirect:/admin/calculadora";
        }

        Producto producto = productoOpt.get();
        producto.setCosteProduccion(costeProduccion != null ? Math.max(0.0, costeProduccion) : 0.0);
        producto.setMargenBeneficioAplicado(margenBeneficio != null ? Math.max(0.0, margenBeneficio) : 0.0);
        producto.setPrecioSugerido(precioSugerido != null ? Math.max(0.0, precioSugerido) : 0.0);
        producto.setExtras(extras != null ? Math.max(0.0, extras) : 0.0);
        BigDecimal manipulacionLimpia = (costeManipulacion != null && costeManipulacion.compareTo(BigDecimal.ZERO) >= 0)
                ? costeManipulacion.setScale(4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        producto.setCosteManipulacion(manipulacionLimpia);

        Map<Long, BigDecimal> cantidadesPorExtra = new LinkedHashMap<>();
        if (extraIds != null && extraCantidades != null) {
            int n = Math.min(extraIds.size(), extraCantidades.size());
            for (int i = 0; i < n; i++) {
                Long idExtra = extraIds.get(i);
                BigDecimal cant = extraCantidades.get(i);
                if (idExtra != null && cant != null && cant.compareTo(BigDecimal.ZERO) > 0) {
                    cantidadesPorExtra.merge(idExtra, cant, BigDecimal::add);
                }
            }
        }

        producto.getExtrasUsados().clear();
        productoRepository.flush();

        BigDecimal totalExtrasCatalogo = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> entry : cantidadesPorExtra.entrySet()) {
            Optional<Extra> extraOpt = extraRepository.findById(entry.getKey());
            if (extraOpt.isPresent()) {
                Extra extra = extraOpt.get();
                BigDecimal cant = entry.getValue();

                ProductoExtra pe = new ProductoExtra();
                pe.setProducto(producto);
                pe.setExtra(extra);
                pe.setCantidad(cant);
                producto.getExtrasUsados().add(pe);

                if (extra.getPrecioPorUnidad() != null) {
                    totalExtrasCatalogo = totalExtrasCatalogo.add(cant.multiply(extra.getPrecioPorUnidad()));
                }
            }
        }

        producto.setExtras(totalExtrasCatalogo.setScale(4, RoundingMode.HALF_UP).doubleValue());
        productoRepository.save(producto);

        redirectAttributes.addFlashAttribute("exito",
                "¡Cálculo y extras guardados en '" + producto.getNombre() + "'!");
        return "redirect:/admin/calculadora?productoId=" + productoId;
    }
}