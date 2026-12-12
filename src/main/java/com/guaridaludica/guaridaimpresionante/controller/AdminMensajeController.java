package com.guaridaludica.guaridaimpresionante.controller;

import com.guaridaludica.guaridaimpresionante.model.Conversacion;
import com.guaridaludica.guaridaimpresionante.model.EstadoConversacion;
import com.guaridaludica.guaridaimpresionante.repository.ConversacionRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.repository.UsuarioRepository;
import com.guaridaludica.guaridaimpresionante.service.CloudinaryService;
import com.guaridaludica.guaridaimpresionante.service.ConversacionService;
import com.guaridaludica.guaridaimpresionante.util.Paginas;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/admin/mensajes")
public class AdminMensajeController {

    private static final int POR_PAGINA = 15;

    private final ConversacionService servicio;
    private final ConversacionRepository conversacionRepository;
    private final CloudinaryService cloudinaryService;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public AdminMensajeController(ConversacionService servicio,
            ConversacionRepository conversacionRepository, CloudinaryService cloudinaryService,
            ProductoRepository productoRepository, UsuarioRepository usuarioRepository) {
        this.servicio = servicio;
        this.conversacionRepository = conversacionRepository;
        this.cloudinaryService = cloudinaryService;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String bandeja(@RequestParam(defaultValue = "1") int pagina,
            @RequestParam(required = false) String filtro,
            @RequestParam(required = false) EstadoConversacion estado,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String q,
            Model model) {
        boolean pendientes = "pendientes".equals(filtro);
        boolean canceladas = "canceladas".equals(filtro);
        String filtroLimpio = (filtro == null || filtro.isBlank()) ? null : filtro.trim();
        String tipoLimpio = (tipo == null || tipo.isBlank()) ? null : tipo.trim();
        String qLimpio = (q == null || q.isBlank()) ? null : q.trim();

        Specification<Conversacion> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Solo conversaciones con al menos un mensaje
            predicates.add(cb.isNotNull(root.get("ultimoResumen")));

            if (pendientes) {
                predicates.add(cb.isTrue(root.get("sinLeerGuarida")));
            } else if (canceladas) {
                predicates.add(cb.equal(root.get("estado"), EstadoConversacion.CANCELADA));
            }

            if (estado != null) {
                predicates.add(cb.equal(root.get("estado"), estado));
            }

            if ("catalogo".equals(tipoLimpio)) {
                predicates.add(cb.isNotNull(root.get("producto")));
            } else if ("personalizada".equals(tipoLimpio)) {
                predicates.add(cb.isNull(root.get("producto")));
            }

            if (qLimpio != null) {
                String patron = "%" + qLimpio.toLowerCase() + "%";
                Join<Object, Object> usuarioJoin = root.join("usuario", JoinType.LEFT);
                Join<Object, Object> productoJoin = root.join("producto", JoinType.LEFT);

                Predicate porUsuario = cb.like(cb.lower(usuarioJoin.get("nombre")), patron);
                Predicate porEmail = cb.like(cb.lower(usuarioJoin.get("email")), patron);
                Predicate porProducto = cb.like(cb.lower(productoJoin.get("nombre")), patron);
                Predicate porResumen = cb.like(cb.lower(root.get("ultimoResumen")), patron);
                Predicate porDetalle = cb.like(cb.lower(root.get("resumenEncargo")), patron);

                // Permite buscar "personalizada" o "idea" para localizar encargos sin producto
                Predicate porTextoPersonalizada = ("personalizada".contains(qLimpio.toLowerCase())
                        || "idea".contains(qLimpio.toLowerCase()))
                                ? cb.isNull(root.get("producto"))
                                : cb.disjunction();

                predicates.add(cb.or(
                        porUsuario,
                        porEmail,
                        porProducto,
                        porResumen,
                        porDetalle,
                        porTextoPersonalizada));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Conversacion> page = Paginas.pedir(pagina, i -> {
            Pageable pageable = PageRequest.of(i, POR_PAGINA, Sort.by(Sort.Direction.DESC, "ultimaActividad"));
            return conversacionRepository.findAll(spec, pageable);
        });

        model.addAttribute("conversaciones", page.getContent());
        Paginas.atributos(model, page);
        model.addAttribute("pendientes", pendientes);
        model.addAttribute("canceladas", canceladas);
        model.addAttribute("filtro", filtroLimpio);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("estados", EstadoConversacion.values());
        model.addAttribute("tipoSeleccionado", tipoLimpio);
        model.addAttribute("q", qLimpio);

        StringBuilder extra = new StringBuilder();
        if (filtroLimpio != null) {
            extra.append("&filtro=").append(UriUtils.encodeQueryParam(filtroLimpio, StandardCharsets.UTF_8));
        }
        if (estado != null) {
            extra.append("&estado=").append(UriUtils.encodeQueryParam(estado.name(), StandardCharsets.UTF_8));
        }
        if (tipoLimpio != null) {
            extra.append("&tipo=").append(UriUtils.encodeQueryParam(tipoLimpio, StandardCharsets.UTF_8));
        }
        if (qLimpio != null) {
            extra.append("&q=").append(UriUtils.encodeQueryParam(qLimpio, StandardCharsets.UTF_8));
        }
        model.addAttribute("extraPaginacion", extra.toString());

        return "admin/mensajes";
    }

    @GetMapping("/{id}")
    public String ver(@PathVariable Long id, Model model) {
        Conversacion conv = servicio.abrirComoGuarida(id);
        model.addAttribute("conv", conv);
        model.addAttribute("vistaGuarida", true);
        model.addAttribute("accion", "/admin/mensajes/" + id + "/mensajes");
        if (conv.getProducto() == null) {
            model.addAttribute("productosCatalogo",
                    productoRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")));
        }
        return "admin/mensaje";
    }

    @PostMapping("/{id}/mensajes")
    public String enviar(@PathVariable Long id, @RequestParam String texto,
            Principal principal, RedirectAttributes redirect) {
        if (!servicio.enviarComoGuarida(id, principal.getName(), texto)) {
            redirect.addFlashAttribute("error",
                    "No se pudo enviar. Comprueba que el mensaje no esté vacío (máximo 2000 caracteres) y que la conversación siga abierta.");
        }
        return "redirect:/admin/mensajes/" + id;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam EstadoConversacion estado,
            @RequestParam(required = false) BigDecimal precio,
            RedirectAttributes redirect) {
        if (!servicio.cambiarEstadoComoGuarida(id, estado, precio)) {
            redirect.addFlashAttribute("error",
                    "No se puede hacer ese cambio. Para aceptar hay que indicar un precio mayor que 0.");
        }
        return "redirect:/admin/mensajes/" + id;
    }

    @PostMapping("/{id}/eliminar")
    public String eliminarDefinitivamente(@PathVariable Long id, RedirectAttributes redirect) {
        Conversacion conv = conversacionRepository.findById(id).orElse(null);
        if (conv != null && conv.getEstado() == EstadoConversacion.CANCELADA) {
            // Borrar imágenes de Cloudinary si existen
            if (conv.getImagen1PublicId() != null) {
                cloudinaryService.borrar(conv.getImagen1PublicId());
            }
            if (conv.getImagen2PublicId() != null) {
                cloudinaryService.borrar(conv.getImagen2PublicId());
            }
            if (conv.getImagen3PublicId() != null) {
                cloudinaryService.borrar(conv.getImagen3PublicId());
            }

            conversacionRepository.delete(conv);
            redirect.addFlashAttribute("error", "Conversación y sus imágenes eliminadas definitivamente.");
        }
        return "redirect:/admin/mensajes?filtro=canceladas";
    }

    @PostMapping("/{id}/detalle")
    public String guardarDetalle(@PathVariable Long id,
            @RequestParam(required = false) String resumenEncargo,
            RedirectAttributes redirect) {
        if (!servicio.actualizarResumenEncargoComoGuarida(id, resumenEncargo)) {
            redirect.addFlashAttribute("error",
                    "Solo puedes indicar o modificar el detalle de piezas y colores mientras la conversación esté en Consulta.");
        }
        return "redirect:/admin/mensajes/" + id;
    }

    @PostMapping("/{id}/vincular-producto")
    public String vincularProducto(@PathVariable Long id,
            @RequestParam(required = false) Long productoId,
            RedirectAttributes redirect) {
        if (!servicio.vincularProductoComoGuarida(id, productoId)) {
            redirect.addFlashAttribute("error",
                    "No se pudo asociar la pieza. Comprueba que la conversación no tenga ya una pieza asignada y que hayas elegido una válida.");
        } else {
            redirect.addFlashAttribute("mensajeOk",
                    "Conversación vinculada a la pieza del catálogo.");
        }
        return "redirect:/admin/mensajes/" + id;
    }

    @GetMapping("/nueva")
    public String nuevaConversacion(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")));
        model.addAttribute("productos", productoRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")));
        return "admin/mensaje-nueva";
    }

    @PostMapping("/nueva")
    public String crearConversacion(@RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) Long productoId,
            @RequestParam(required = false) BigDecimal precio,
            @RequestParam String texto,
            Principal principal,
            RedirectAttributes redirect) {
        Conversacion creada = servicio.crearComoGuarida(
                principal.getName(), usuarioId, productoId, texto, precio);
        if (creada == null) {
            redirect.addFlashAttribute("error",
                    "No se pudo iniciar la conversación. Revisa el destinatario, el mensaje (máx. 2000 caracteres) y el precio si lo indicas.");
            return "redirect:/admin/mensajes/nueva";
        }
        redirect.addFlashAttribute("mensajeOk", "Conversación iniciada correctamente.");
        return "redirect:/admin/mensajes/" + creada.getId();
    }
}