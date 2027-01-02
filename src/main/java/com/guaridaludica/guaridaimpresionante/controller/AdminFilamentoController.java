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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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

        Map<Long, Double> gastadosMap = calcularGramosGastadosPorFilamento();
        Map<Long, Double> costeGastadoMap = new HashMap<>();

        List<Filamento> todosFilamentos = new ArrayList<>(
                filamentoRepository.findAll(Sort.by("nombre").ascending()));

        // Ordenar de mayor a menor consumo (y a igualdad, por nombre)
        Comparator<Filamento> porConsumoDesc = (a, b) -> {
            double ga = gastadosMap.getOrDefault(a.getId(), 0.0);
            double gb = gastadosMap.getOrDefault(b.getId(), 0.0);
            int cmp = Double.compare(gb, ga);
            if (cmp != 0) {
                return cmp;
            }
            String na = a.getNombre() != null ? a.getNombre() : "";
            String nb = b.getNombre() != null ? b.getNombre() : "";
            return na.compareToIgnoreCase(nb);
        };
        todosFilamentos.sort(porConsumoDesc);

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

        // Filtrado y paginación sobre la lista ya ordenada por consumo
        List<Filamento> filtrados = busqueda == null
                ? todosFilamentos
                : todosFilamentos.stream()
                        .filter(f -> f.getNombre() != null
                                && f.getNombre().toLowerCase().contains(busqueda.toLowerCase()))
                        .toList();

        int totalElementos = filtrados.size();
        int totalPaginas = Math.max(1, (int) Math.ceil((double) totalElementos / POR_PAGINA));
        int paginaSegura = Math.max(1, Math.min(pagina, totalPaginas));
        int inicio = (paginaSegura - 1) * POR_PAGINA;
        int fin = Math.min(inicio + POR_PAGINA, totalElementos);
        List<Filamento> contenidoPagina = inicio < fin
                ? filtrados.subList(inicio, fin)
                : List.of();

        Page<Filamento> page = new PageImpl<>(
                contenidoPagina,
                PageRequest.of(paginaSegura - 1, POR_PAGINA),
                totalElementos);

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
        model.addAttribute("historialAgrupado",
        filamentoService.agruparHistorial(filamentoService.historialReciente()));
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
    // public String recalcular(@PathVariable Long id, RedirectAttributes redirect)
    // {
    // int total = filamentoService.recalcularPiezasAfectadas(id);
    // redirect.addFlashAttribute("mensaje",
    // "Recalculadas " + total + " piezas vinculadas al filamento.");
    // return "redirect:/admin/filamentos/" + id + "/editar";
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

        filamentoService.calcularGramosMermasPorFilamento().forEach((filamentoId, gramosMerma) -> {
            consumidos.merge(filamentoId, gramosMerma, Double::sum);
        });

        return consumidos;
    }

    // @PostMapping("/merma")
    // public String merma(@RequestParam Long filamentoId, @RequestParam BigDecimal gramos,
    //         @RequestParam(required = false) String motivo) {
    //     filamentoService.registrarMerma(filamentoId, gramos, motivo);
    //     return "redirect:/admin/filamentos";
    // }

    @PostMapping("/merma")
    public String registrarMermaLote(
            @RequestParam("filamentoId") List<Long> filamentoIds,
            @RequestParam("gramos") List<BigDecimal> gramosList,
            @RequestParam(required = false) String motivo,
            RedirectAttributes redirect) {
        filamentoService.registrarMermaLote(filamentoIds, gramosList, motivo);
        redirect.addFlashAttribute("mensaje", "Merma / prueba registrada correctamente.");
        return "redirect:/admin/filamentos";
    }

    @PostMapping("/merma/{id}/eliminar")
    public String eliminarLineaMerma(@PathVariable Long id, RedirectAttributes redirect) {
        boolean loteEliminado = filamentoService.eliminarLineaMerma(id);
        redirect.addFlashAttribute("mensaje",
                loteEliminado ? "Último filamento quitado: merma eliminada por completo."
                        : "Filamento quitado de la merma.");
        return "redirect:/admin/filamentos";
    }

    @PostMapping("/merma/lote/{loteId}/eliminar")
    public String eliminarLoteMerma(@PathVariable String loteId, RedirectAttributes redirect) {
        filamentoService.eliminarLoteMerma(loteId);
        redirect.addFlashAttribute("mensaje", "Merma completa eliminada.");
        return "redirect:/admin/filamentos";
    }
}