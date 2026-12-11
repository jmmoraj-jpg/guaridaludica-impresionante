package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Conversacion;
import com.guaridaludica.guaridaimpresionante.model.EstadoConversacion;
import com.guaridaludica.guaridaimpresionante.repository.ConversacionRepository;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.service.CloudinaryService;
import com.guaridaludica.guaridaimpresionante.service.CloudinaryService.ImagenSubida;
import com.guaridaludica.guaridaimpresionante.service.ConversacionService;
import com.guaridaludica.guaridaimpresionante.util.Paginas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/conversaciones")
public class ConversacionController {

    private static final int POR_PAGINA = 10;

    private final ConversacionService servicio;
    private final ConversacionRepository conversacionRepository;
    private final CloudinaryService cloudinaryService;
    private final ProductoRepository productoRepository;
    private final FilamentoRepository filamentoRepository;

    public ConversacionController(ConversacionService servicio,
            ConversacionRepository conversacionRepository, CloudinaryService cloudinaryService,
            ProductoRepository productoRepository, FilamentoRepository filamentoRepository) {
        this.servicio = servicio;
        this.conversacionRepository = conversacionRepository;
        this.cloudinaryService = cloudinaryService;
        this.productoRepository = productoRepository;
        this.filamentoRepository = filamentoRepository;
    }

    @GetMapping
    public String lista(@RequestParam(defaultValue = "1") int pagina,
            Principal principal, Model model) {
        Page<Conversacion> page = Paginas.pedir(pagina,
                i -> conversacionRepository.findByUsuarioEmailIgnoreCase(principal.getName(),
                        PageRequest.of(i, POR_PAGINA,
                                Sort.by(Sort.Order.desc("sinLeerUsuario"), Sort.Order.desc("ultimaActividad")))));
        model.addAttribute("conversaciones", page.getContent());
        Paginas.atributos(model, page);
        return "conversaciones";
    }

    @PostMapping("/nueva")
    public String nueva(@RequestParam Long productoId, Principal principal) {
        Conversacion existente = servicio.buscarAbierta(principal.getName(), productoId);
        if (existente != null) {
            return "redirect:/conversaciones/" + existente.getId();
        }
        return "redirect:/conversaciones/nueva/" + productoId;
    }

    @GetMapping("/nueva/{productoId}")
    public String redactar(@PathVariable Long productoId, Principal principal, Model model) {
        Conversacion existente = servicio.buscarAbierta(principal.getName(), productoId);
        if (existente != null) {
            return "redirect:/conversaciones/" + existente.getId();
        }
        Conversacion borrador = servicio.borrador(principal.getName(), productoId);
        model.addAttribute("conv", borrador);
        model.addAttribute("vistaGuarida", false);
        model.addAttribute("accion", "/conversaciones/nueva/" + productoId + "/mensajes");
        prepararColoresDisponibles(borrador, model);
        return "conversacion";
    }

    @PostMapping("/nueva/{productoId}/mensajes")
    public String enviarPrimero(@PathVariable Long productoId,
            @RequestParam String texto,
            @RequestParam(value = "colores", required = false) List<String> colores,
            @RequestParam(value = "cantidades", required = false) List<Integer> cantidades,
            Principal principal,
            RedirectAttributes redirect) {
        Conversacion c = servicio.iniciarConMensaje(principal.getName(), productoId, texto, colores, cantidades);
        if (c == null) {
            redirect.addFlashAttribute("error", "Escribe un mensaje (máximo 2000 caracteres).");
            return "redirect:/conversaciones/nueva/" + productoId;
        }
        return "redirect:/conversaciones/" + c.getId();
    }

    @GetMapping("/{id}")
    public String ver(@PathVariable Long id, Principal principal, Model model) {
        Conversacion conv = servicio.abrirComoUsuario(id, principal.getName());
        model.addAttribute("conv", conv);
        model.addAttribute("vistaGuarida", false);
        model.addAttribute("accion", "/conversaciones/" + id + "/mensajes");
        prepararColoresDisponibles(conv, model);
        return "conversacion";
    }

    @PostMapping("/{id}/mensajes")
    public String enviar(@PathVariable Long id, @RequestParam String texto,
            Principal principal, RedirectAttributes redirect) {
        if (!servicio.enviarComoUsuario(id, principal.getName(), texto)) {
            redirect.addFlashAttribute("error",
                    "No se pudo enviar. Comprueba que el mensaje no esté vacío (máximo 2000 caracteres) y que la conversación siga abierta.");
        }
        return "redirect:/conversaciones/" + id;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam EstadoConversacion estado,
            Principal principal, RedirectAttributes redirect) {
        if (!servicio.cambiarEstadoComoUsuario(id, principal.getName(), estado)) {
            redirect.addFlashAttribute("error", "No se puede hacer ese cambio en este momento.");
        }
        return "redirect:/conversaciones/" + id;
    }

    // Muestra el formulario para proponer una idea personalizada
    @GetMapping("/personalizada")
    public String formularioPersonalizada(
            @RequestParam(value = "referenciaId", required = false) Long referenciaId,
            Principal principal,
            Model model) {
        if (referenciaId != null) {
            productoRepository.findById(referenciaId).ifPresent(pieza -> {
                model.addAttribute("piezaReferencia", pieza);
                model.addAttribute("tituloSugerido", "Variante de " + pieza.getNombre());
                model.addAttribute("descripcionSugerida",
                        "Me gustaría pedir una variante de «" + pieza.getNombre() + "» (color o ajuste: ).");
            });
        }

        if (principal != null) {
            List<Conversacion> anteriores = conversacionRepository
                    .findTop5ByUsuarioEmailIgnoreCaseAndProductoIsNullOrderByUltimaActividadDesc(principal.getName());
            model.addAttribute("propuestasAnteriores", anteriores);
        }

        return "conversaciones/personalizada";
    }

    // Guarda la propuesta, sube las imágenes y crea la conversación
    @PostMapping("/personalizada/guardar")
    public String guardarConversacionPersonalizada(
            @RequestParam("titulo") String titulo,
            @RequestParam("descripcion") String descripcion,
            @RequestParam(value = "enlaceReferencia", required = false) String enlaceReferencia,
            @RequestParam(value = "imagenes", required = false) MultipartFile[] imagenes,
            Principal principal,
            RedirectAttributes redirect) {

        List<ImagenSubida> subidas = new ArrayList<>();
        int archivosNoVacios = 0;

        if (imagenes != null) {
            for (MultipartFile img : imagenes) {
                if (img != null && !img.isEmpty()) {
                    archivosNoVacios++;
                    if (subidas.size() < 3) {
                        try {
                            subidas.add(cloudinaryService.subir(img));
                        } catch (IOException e) {
                            redirect.addFlashAttribute("error",
                                    "No se pudo subir una de las imágenes. Inténtalo de nuevo.");
                            return "redirect:/conversaciones/personalizada";
                        }
                    }
                }
            }
        }

        if (archivosNoVacios > 3) {
            redirect.addFlashAttribute("error",
                    "Solo se admiten hasta 3 imágenes por propuesta; se han adjuntado las 3 primeras.");
        }

        Conversacion creada = servicio.crearPersonalizada(
                principal.getName(), titulo, descripcion, enlaceReferencia, subidas);

        if (creada == null) {
            redirect.addFlashAttribute("error",
                    "Indica un título y una descripción para tu idea (máximo 2000 caracteres).");
            return "redirect:/conversaciones/personalizada";
        }

        return "redirect:/conversaciones/" + creada.getId();
    }

    private void prepararColoresDisponibles(Conversacion conv, Model model) {
        boolean puedeElegirColor = conv != null
                && conv.getProducto() != null
                && !conv.getProducto().isMulticolor()
                && conv.getEstado() == EstadoConversacion.CONSULTA;
        model.addAttribute("puedeElegirColor", puedeElegirColor);

        if (!puedeElegirColor) {
            model.addAttribute("coloresDisponibles", List.of());
            return;
        }

        List<String> opciones = conv.getProducto().getFilamentosDisponibles().stream()
                .filter(f -> f != null && f.getNombre() != null && !f.getNombre().isBlank())
                .map(f -> f.getNombre().trim())
                .distinct()
                .toList();

        if (opciones.isEmpty() && filamentoRepository != null) {
            opciones = filamentoRepository.findAll().stream()
                    .filter(f -> f != null && f.isActivo() && f.getNombre() != null && !f.getNombre().isBlank())
                    .map(f -> f.getNombre().trim())
                    .distinct()
                    .toList();
        }

        model.addAttribute("coloresDisponibles", opciones);
    }

    @PostMapping("/{id}/detalle-encargo")
    public String guardarSeleccionUsuario(@PathVariable Long id,
            @RequestParam(value = "colores", required = false) List<String> colores,
            @RequestParam(value = "cantidades", required = false) List<Integer> cantidades,
            Principal principal,
            RedirectAttributes redirect) {
        if (!servicio.actualizarSeleccionUsuario(id, principal.getName(), colores, cantidades)) {
            redirect.addFlashAttribute("error",
                    "Solo puedes elegir cantidad y color en Consulta y para piezas no multicolor.");
        }
        return "redirect:/conversaciones/" + id;
    }
}