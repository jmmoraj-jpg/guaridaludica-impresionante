package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Filamento;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.model.ProductoFilamento;
import com.guaridaludica.guaridaimpresionante.model.Venta;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.repository.VentaRepository;
import com.guaridaludica.guaridaimpresionante.service.FilamentoService;
import com.guaridaludica.guaridaimpresionante.util.Paginas;

import jakarta.validation.Valid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/filamentos")
public class AdminFilamentoController {
    private static final int POR_PAGINA = 15;

    private final FilamentoRepository filamentoRepository;
    private final FilamentoService filamentoService;
    private final ProductoRepository productoRepository;
    private final VentaRepository ventaRepository;

    public AdminFilamentoController(FilamentoRepository filamentoRepository,
            FilamentoService filamentoService,
            ProductoRepository productoRepository,
            VentaRepository ventaRepository) {
        this.filamentoRepository = filamentoRepository;
        this.filamentoService = filamentoService;
        this.productoRepository = productoRepository;
        this.ventaRepository = ventaRepository;
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "1") int pagina,
            @RequestParam(required = false) String q,
            Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new FilamentoForm());
        }
        cargarListado(model, pagina, q);
        return "admin/filamentos";
    }

    private void cargarListado(Model model, int pagina, String q) {
        String busqueda = (q == null || q.isBlank()) ? null : q.trim();

        Page<Filamento> page = Paginas.pedir(pagina, i -> {
            Pageable pageable = PageRequest.of(i, POR_PAGINA,
                    Sort.by("nombre").ascending());
            return busqueda == null
                    ? filamentoRepository.findAll(pageable)
                    : filamentoRepository.findByNombreContainingIgnoreCase(busqueda, pageable);
        });

        List<Filamento> todosFilamentos = filamentoRepository.findAll(Sort.by("nombre").ascending());
        Map<Long, Double> gastadosMap = calcularGramosGastadosPorFilamento();
        Map<Long, Double> costeGastadoMap = new HashMap<>();

        double totalGramosGastados = 0.0;
        double totalCosteGastado = 0.0;
        long filamentosConConsumo = 0;
        long filamentosAlertaReposicion = 0;

        for (Filamento f : todosFilamentos) {
            double g = gastadosMap.getOrDefault(f.getId(), 0.0);
            totalGramosGastados += g;
            if (g > 0.0) {
                filamentosConConsumo++;
            }
            if (g >= 800.0) {
                filamentosAlertaReposicion++;
            }
            double precioKg = f.getPrecioPorKg() != null ? f.getPrecioPorKg() : 0.0;
            double coste = (g / 1000.0) * precioKg;
            costeGastadoMap.put(f.getId(), coste);
            totalCosteGastado += coste;
        }

        model.addAttribute("filamentos", page.getContent());
        model.addAttribute("todosFilamentosResumen", todosFilamentos);
        model.addAttribute("gramosGastados", gastadosMap);
        model.addAttribute("costeGastado", costeGastadoMap);
        model.addAttribute("totalGramosGastados", totalGramosGastados);
        model.addAttribute("totalCosteGastado", totalCosteGastado);
        model.addAttribute("filamentosConConsumo", filamentosConConsumo);
        model.addAttribute("filamentosAlertaReposicion", filamentosAlertaReposicion);
        model.addAttribute("historialReciente", filamentoService.historialReciente());
        Paginas.atributos(model, page);
        model.addAttribute("q", busqueda);
        model.addAttribute("extraPaginacion", Paginas.extraBusqueda(busqueda));
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(required = false) String q,
            Model model) {

        Filamento f = filamentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        model.addAttribute("form", FilamentoForm.desde(f));
        model.addAttribute("filamentoSeleccionado", f);
        model.addAttribute("historialFilamento", filamentoService.historialPorFilamento(id));
        model.addAttribute("piezasAfectadas", productoRepository.buscarPorFilamentoId(id));

        cargarListado(model, pagina, q);
        return "admin/filamentos";
    }

    // @PostMapping("/{id}/recalcular")
    // public String recalcular(@PathVariable Long id, RedirectAttributes redirect) {
    //     int total = filamentoService.recalcularPiezasAfectadas(id);
    //     redirect.addFlashAttribute("mensaje",
    //             "Recalculadas " + total + " piezas vinculadas al filamento.");
    //     return "redirect:/admin/filamentos/" + id + "/editar";
    // }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") FilamentoForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {

        if (!result.hasFieldErrors("nombre")
                && filamentoService.nombreEnUso(form.getNombre(), form.getId())) {
            result.rejectValue("nombre", "duplicado", "Ya existe un filamento con ese nombre");
        }

        if (result.hasErrors()) {
            cargarListado(model, 1, null);
            return "admin/filamentos";
        }

        filamentoService.guardar(form);
        redirect.addFlashAttribute("mensaje", "Filamento guardado correctamente");
        return "redirect:/admin/filamentos";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id) {
        filamentoService.cambiarEstado(id);
        return "redirect:/admin/filamentos";
    }

    private Map<Long, Double> calcularGramosGastadosPorFilamento() {
        Map<Long, Integer> unidadesVendidasPorProducto = new HashMap<>();
        for (Venta v : ventaRepository.findAll()) {
            if (v.getProducto() != null && v.getProducto().getId() != null) {
                int uds = v.getUnidades() != null ? v.getUnidades() : 0;
                unidadesVendidasPorProducto.merge(v.getProducto().getId(), uds, Integer::sum);
            }
        }

        Map<Long, Double> consumidos = new HashMap<>();
        for (Producto p : productoRepository.findAll()) {
            if (p.getFilamentosUsados() == null || p.getFilamentosUsados().isEmpty()) {
                continue;
            }
            int stock = p.getStock() != null ? Math.max(0, p.getStock()) : 0;
            int vendidas = unidadesVendidasPorProducto.getOrDefault(p.getId(), 0);
            int unidadesConsumidas = stock + vendidas;
            if (unidadesConsumidas <= 0) {
                continue;
            }

            for (ProductoFilamento pf : p.getFilamentosUsados()) {
                if (pf.getFilamento() != null && pf.getFilamento().getId() != null && pf.getGramos() != null) {
                    double gramos = pf.getGramos() * unidadesConsumidas;
                    consumidos.merge(pf.getFilamento().getId(), gramos, Double::sum);
                }
            }
        }
        return consumidos;
    }
}