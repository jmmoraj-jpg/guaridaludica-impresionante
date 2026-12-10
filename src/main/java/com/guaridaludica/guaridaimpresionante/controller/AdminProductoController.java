package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.ImagenProducto;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.repository.CategoriaRepository;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.service.PrecioAjusteService;
import com.guaridaludica.guaridaimpresionante.service.ProductoAdminService;
import com.guaridaludica.guaridaimpresionante.util.Paginas;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
@RequestMapping("/admin/productos")
public class AdminProductoController {

    private static final int POR_PAGINA = 15;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final FilamentoRepository filamentoRepository;
    private final ProductoAdminService servicioProductoAdminService;
    private final PrecioAjusteService precioAjusteService;

    public AdminProductoController(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
            FilamentoRepository filamentoRepository, ProductoAdminService servicioProductoAdminService,
            PrecioAjusteService precioAjusteService) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.filamentoRepository = filamentoRepository;
        this.servicioProductoAdminService = servicioProductoAdminService;
        this.precioAjusteService = precioAjusteService;
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "1") int pagina,
            @RequestParam(required = false) String q,
            Model model) {
        String busqueda = (q == null || q.isBlank()) ? null : q.trim();

        Page<Producto> page = Paginas.pedir(pagina, i -> {
            Pageable pageable = PageRequest.of(i, POR_PAGINA,
                    Sort.by(Sort.Direction.ASC, "orden").and(Sort.by(Sort.Direction.DESC, "id")));
            return busqueda == null
                    ? productoRepository.findAll(pageable)
                    : productoRepository.findByNombreContainingIgnoreCase(busqueda, pageable);
        });

        model.addAttribute("productos", page.getContent());
        Paginas.atributos(model, page);
        model.addAttribute("q", busqueda);
        model.addAttribute("extraPaginacion", Paginas.extraBusqueda(busqueda));
        return "admin/productos";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararFormulario(model, new ProductoForm(), List.of());
        return "admin/producto-form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Producto p = productoRepository.findWithImagenesById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        prepararFormulario(model, ProductoForm.desde(p), p.getImagenes());
        return "admin/producto-form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") ProductoForm form,
            BindingResult result,
            @RequestParam(value = "nuevas", required = false) List<MultipartFile> nuevas,
            @RequestParam(value = "eliminar", required = false) List<Long> eliminar,
            @RequestParam(value = "portada", required = false) String portada,
            Model model,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            List<ImagenProducto> existentes = form.getId() == null
                    ? List.of()
                    : productoRepository.findWithImagenesById(form.getId())
                            .map(Producto::getImagenes).orElse(List.of());

            // Reutilizamos prepararFormulario para mantener limpio el código
            prepararFormulario(model, form, existentes);
            return "admin/producto-form";
        }
        servicioProductoAdminService.guardar(form, nuevas, eliminar, portada);
        redirect.addFlashAttribute("mensaje", "Pieza guardada");
        return "redirect:/admin/productos";
    }

    @PostMapping("/{id}/visibilidad")
    public String visibilidad(@PathVariable Long id) {
        servicioProductoAdminService.cambiarVisibilidad(id);
        return "redirect:/admin/productos";
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable Long id, RedirectAttributes redirect) {
        if (servicioProductoAdminService.borrar(id)) {
            redirect.addFlashAttribute("mensaje", "Pieza borrada");
        } else {
            redirect.addFlashAttribute("error", "No se puede borrar una pieza con conversaciones. Puedes ocultarla.");
        }
        return "redirect:/admin/productos";
    }

    private void prepararFormulario(Model model, ProductoForm form, List<ImagenProducto> imagenes) {
        model.addAttribute("form", form);
        model.addAttribute("imagenes", imagenes);
        model.addAttribute("todasCategorias", categoriaRepository.findAllByOrderByOrdenAscNombreAsc());
        model.addAttribute("todosFilamentos", filamentoRepository.findAll());
    }

    @PostMapping("/{id}/stock")
    public String actualizarStockRapido(@PathVariable Long id,
            @RequestParam int delta,
            RedirectAttributes redirect) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        int nuevoStock = (producto.getStock() != null ? producto.getStock() : 0) + delta;
        if (nuevoStock < 0) {
            nuevoStock = 0;
        }

        producto.setStock(nuevoStock);
        precioAjusteService.recalcularProducto(producto);

        redirect.addFlashAttribute("mensaje", "Stock y precio actualizados para: " + producto.getNombre());
        return "redirect:/admin/productos";
    }

    @PostMapping("/recalcular-precios")
    public String recalcularPrecios(RedirectAttributes redirect) {
        int totalRecalculadas = precioAjusteService.recalcularTodosLosProductos();
        redirect.addFlashAttribute("mensaje",
                "Precios recalculados en " + totalRecalculadas + " " + (totalRecalculadas == 1 ? "pieza" : "piezas")
                        + ".");
        return "redirect:/admin/productos";
    }

    @PostMapping("/{id}/subir")
    public String subir(@PathVariable Long id,
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(required = false) String q,
            RedirectAttributes redirect) {
        if (servicioProductoAdminService.moverOrden(id, true)) {
            redirect.addFlashAttribute("mensaje", "Orden actualizado");
        }
        return redirigirListado(id, pagina, q);
    }

    @PostMapping("/{id}/bajar")
    public String bajar(@PathVariable Long id,
            @RequestParam(defaultValue = "1") int pagina,
            @RequestParam(required = false) String q,
            RedirectAttributes redirect) {
        if (servicioProductoAdminService.moverOrden(id, false)) {
            redirect.addFlashAttribute("mensaje", "Orden actualizado");
        }
        return redirigirListado(id, pagina, q);
    }

    private String redirigirListado(Long id, int pagina, String q) {
        int paginaSegura = Math.max(1, pagina);
        StringBuilder url = new StringBuilder("redirect:/admin/productos?pagina=").append(paginaSegura);
        if (q != null && !q.isBlank()) {
            String qCodificada = UriUtils.encodeQueryParam(q.trim(), StandardCharsets.UTF_8);
            url.append("&q=").append(qCodificada);
        }
        url.append("#pieza-").append(id);
        return url.toString();
    }
}