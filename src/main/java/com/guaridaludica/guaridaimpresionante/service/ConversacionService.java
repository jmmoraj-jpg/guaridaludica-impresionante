package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.model.*;
import com.guaridaludica.guaridaimpresionante.repository.ConversacionRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.repository.UsuarioRepository;
import com.guaridaludica.guaridaimpresionante.service.CloudinaryService.ImagenSubida;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ConversacionService {

    private static final int MAX_TEXTO = 2000;
    private static final List<EstadoConversacion> CERRADAS = List.of(EstadoConversacion.ENTREGADA,
            EstadoConversacion.CANCELADA);

    private final ConversacionRepository conversacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final VentaService ventaService;
    private final PushNotificationService pushNotificationService;

    public ConversacionService(ConversacionRepository conversacionRepository,
            UsuarioRepository usuarioRepository,
            ProductoRepository productoRepository,
            VentaService ventaService,
            PushNotificationService pushNotificationService) {
        this.conversacionRepository = conversacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.ventaService = ventaService;
        this.pushNotificationService = pushNotificationService;
    }

    // Devuelve la conversación abierta del usuario sobre esa pieza, o null si no
    // hay
    @Transactional(readOnly = true)
    public Conversacion buscarAbierta(String email, Long productoId) {
        List<Conversacion> abiertas = conversacionRepository.abiertasDe(email, productoId, CERRADAS);
        if (abiertas.isEmpty()) {
            return null;
        }
        return abiertas.get(0);
    }

    // Conversación en memoria, NO se guarda: solo sirve para pintar la pantalla de
    // redacción
    @Transactional(readOnly = true)
    public Conversacion borrador(String email, Long productoId) {
        return nuevaConversacion(email, productoId);
    }

    @Transactional
    public Conversacion iniciarConMensaje(String email, Long productoId, String texto,
            List<String> colores, List<Integer> cantidades) {
        Conversacion c = buscarAbierta(email, productoId);
        boolean eraNueva = (c == null);
        if (eraNueva) {
            c = nuevaConversacion(email, productoId);
        }
        if (!anadir(c, email, texto, false)) {
            return null;
        }
        if (c.getProducto() != null && !c.getProducto().isMulticolor()
                && c.getEstado() == EstadoConversacion.CONSULTA) {
            String resumenCalculado = construirResumenEncargo(c.getProducto(), colores, cantidades);
            if (resumenCalculado != null) {
                c.setResumenEncargo(resumenCalculado);
            }
        }
        Conversacion guardada = conversacionRepository.save(c);
        if (eraNueva) {
            String pieza = nombrePieza(guardada);
            String resumen = recortar(texto, 110);
            pushNotificationService.notificarNuevaActividadConversacion(
                    guardada,
                    false,
                    "Nueva consulta: " + pieza,
                    guardada.getUsuario().getNombre() + ": " + resumen);
        }
        return guardada;
    }

    @Transactional
    public boolean actualizarSeleccionUsuario(Long id, String email,
            List<String> colores, List<Integer> cantidades) {
        Conversacion c = abrirComoUsuario(id, email);
        if (c.getEstado() != EstadoConversacion.CONSULTA || c.getEstado().isCerrada()) {
            return false;
        }
        if (c.getProducto() == null || c.getProducto().isMulticolor()) {
            return false;
        }
        String resumen = construirResumenEncargo(c.getProducto(), colores, cantidades);
        if (resumen == null || resumen.isBlank()) {
            return false;
        }
        c.setResumenEncargo(resumen);
        c.setUltimaActividad(LocalDateTime.now());
        c.setSinLeerGuarida(true);
        return true;
    }

    private String construirResumenEncargo(Producto producto, List<String> colores, List<Integer> cantidades) {
        if (colores == null || cantidades == null || colores.isEmpty() || cantidades.isEmpty()) {
            return null;
        }
        int totalLineas = Math.min(colores.size(), cantidades.size());
        List<String> partes = new ArrayList<>();
        for (int i = 0; i < totalLineas; i++) {
            String color = colores.get(i) == null ? "" : colores.get(i).trim();
            Integer cant = cantidades.get(i);
            if (!color.isEmpty() && cant != null && cant > 0) {
                partes.add(cant + " × " + color);
            }
        }
        if (partes.isEmpty()) {
            return null;
        }
        String texto = String.join(", ", partes);
        return texto.length() > 200 ? texto.substring(0, 197) + "…" : texto;
    }

    private Conversacion nuevaConversacion(String email, Long productoId) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email).orElseThrow();
        Producto producto = productoRepository.findById(productoId).orElse(null);
        if (producto == null || !producto.isVisible()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Conversacion c = new Conversacion();
        c.setUsuario(usuario);
        c.setProducto(producto);
        return c;
    }

    // Solo el dueño de la conversación puede abrirla desde la parte de usuario
    @Transactional
    public Conversacion abrirComoUsuario(Long id, String email) {
        Conversacion c = conversacionRepository.findById(id)
                .filter(x -> x.getUsuario().getEmail().equalsIgnoreCase(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        c.setSinLeerUsuario(false);
        for (Mensaje m : c.getMensajes()) {
            if (m.isDeLaGuarida() && !m.isLeido()) {
                m.setLeido(true);
            }
        }
        return c;
    }

    @Transactional
    public Conversacion abrirComoGuarida(Long id) {
        Conversacion c = conversacionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        c.setSinLeerGuarida(false);
        for (Mensaje m : c.getMensajes()) {
            if (!m.isDeLaGuarida() && !m.isLeido()) {
                m.setLeido(true);
            }
        }
        return c;
    }

    @Transactional
    public boolean enviarComoUsuario(Long id, String email, String texto) {
        return anadir(abrirComoUsuario(id, email), email, texto, false);
    }

    @Transactional
    public boolean enviarComoGuarida(Long id, String email, String texto) {
        return anadir(abrirComoGuarida(id), email, texto, true);
    }

    private boolean anadir(Conversacion c, String email, String texto, boolean deLaGuarida) {
        if (c.getEstado().isCerrada()) {
            return false;
        }
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty() || limpio.length() > MAX_TEXTO) {
            return false;
        }

        LocalDateTime ahora = LocalDateTime.now();
        List<Mensaje> mensajesActuales = c.getMensajes();
        if (!mensajesActuales.isEmpty()) {
            Mensaje ultimo = mensajesActuales.get(mensajesActuales.size() - 1);
            boolean mismoRemitente = ultimo.isDeLaGuarida() == deLaGuarida
                    && ultimo.getAutor() != null
                    && ultimo.getAutor().getEmail().equalsIgnoreCase(email);
            boolean mismoTexto = limpio.equals(ultimo.getTexto());
            boolean dentroDeVentana = ultimo.getFecha() == null
                    || ultimo.getFecha().isAfter(ahora.minusSeconds(3));
            if (mismoRemitente && mismoTexto && dentroDeVentana) {
                return true;
            }
        }

        Usuario autor = usuarioRepository.findByEmailIgnoreCase(email).orElseThrow();

        Mensaje m = new Mensaje();
        m.setAutor(autor);
        m.setTexto(limpio);
        m.setDeLaGuarida(deLaGuarida);
        c.addMensaje(m);

        c.setUltimaActividad(LocalDateTime.now());
        c.setUltimoResumen(limpio.length() > 120 ? limpio.substring(0, 117) + "…" : limpio);
        if (deLaGuarida) {
            c.setSinLeerUsuario(true);
        } else {
            c.setSinLeerGuarida(true);
        }

        // Si c.getId() != null ya está persistida; si es null (conversación nueva),
        // notifica iniciarConMensaje tras save(c)
        if (c.getId() != null) {
            String pieza = nombrePieza(c);
            String titulo = deLaGuarida
                    ? "Respuesta de La Guarida (" + pieza + ")"
                    : "Nuevo mensaje de " + autor.getNombre() + " (" + pieza + ")";
            pushNotificationService.notificarNuevaActividadConversacion(
                    c,
                    deLaGuarida,
                    titulo,
                    recortar(limpio, 110));
        }
        return true;
    }

    @Transactional
    public boolean cambiarEstadoComoUsuario(Long id, String email, EstadoConversacion nuevo) {
        Conversacion c = abrirComoUsuario(id, email);
        if (!c.getEstado().usuarioPuedePasarA(nuevo)) {
            return false;
        }
        c.setEstado(nuevo);
        c.setUltimaActividad(LocalDateTime.now());
        c.setSinLeerGuarida(true);

        String pieza = nombrePieza(c);
        pushNotificationService.notificarNuevaActividadConversacion(
                c,
                false,
                "Cambio de estado (" + pieza + ")",
                c.getUsuario().getNombre() + " ha cambiado el estado a: " + nuevo.getEtiqueta());
        return true;
    }

    @Transactional
    public boolean cambiarEstadoComoGuarida(Long id, EstadoConversacion nuevo, BigDecimal precio) {
        Conversacion c = abrirComoGuarida(id);
        if (nuevo == EstadoConversacion.SOLICITADA || !c.getEstado().puedePasarA(nuevo)) {
            return false;
        }
        if (nuevo == EstadoConversacion.ACEPTADA) {
            if (precio == null || precio.compareTo(BigDecimal.ZERO) <= 0) {
                return false;
            }
            c.setPrecio(precio);
        }
        boolean pasaAEntregada = (nuevo == EstadoConversacion.ENTREGADA
                && c.getEstado() != EstadoConversacion.ENTREGADA);
        c.setEstado(nuevo);
        c.setUltimaActividad(LocalDateTime.now());
        c.setSinLeerUsuario(true);

        if (pasaAEntregada) {
            ventaService.registrarDesdeConversacionEntregada(c);

            if (c.getProducto() != null) {
                Usuario autorGuarida = resolverAutorGuarida(c);
                String textoAviso = "¡Pieza entregada! Si te ha gustado, puedes dejar tu valoración sobre «"
                        + c.getProducto().getNombre()
                        + "» desde Mis piezas (Entregadas).";

                Mensaje aviso = new Mensaje();
                aviso.setAutor(autorGuarida);
                aviso.setTexto(textoAviso);
                aviso.setDeLaGuarida(true);
                c.addMensaje(aviso);
                c.setUltimoResumen(recortar(textoAviso, 120));
            }
        }

        String pieza = nombrePieza(c);
        pushNotificationService.notificarNuevaActividadConversacion(
                c,
                true,
                "Actualización de tu pieza: " + pieza,
                "El estado de tu solicitud ahora es: " + nuevo.getEtiqueta());
        return true;
    }

    @Transactional
    public boolean actualizarResumenEncargoComoGuarida(Long id, String resumenEncargo) {
        Conversacion c = abrirComoGuarida(id);
        if (c.getEstado().isCerrada() || c.getEstado() != EstadoConversacion.CONSULTA) {
            return false;
        }
        String limpio = resumenEncargo == null ? "" : resumenEncargo.trim();
        if (limpio.length() > 200) {
            return false;
        }
        c.setResumenEncargo(limpio.isEmpty() ? null : limpio);
        c.setUltimaActividad(LocalDateTime.now());
        c.setSinLeerUsuario(true);
        return true;
    }

    private String nombrePieza(Conversacion c) {
        return c.getProducto() != null ? c.getProducto().getNombre() : "Encargo personalizado";
    }

    private String recortar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim();
        return limpio.length() > max ? limpio.substring(0, max - 1) + "…" : limpio;
    }

    @Transactional
    public Conversacion crearPersonalizada(String email, String titulo, String descripcion,
            String enlaceReferencia, List<ImagenSubida> imagenesSubidas) {
        String tituloLimpio = titulo == null ? "" : titulo.trim();
        String descLimpia = descripcion == null ? "" : descripcion.trim();
        if (tituloLimpio.isEmpty() || descLimpia.isEmpty()) {
            return null;
        }

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email).orElseThrow();
        Conversacion c = new Conversacion();
        c.setUsuario(usuario);
        c.setProducto(null);
        c.setEstado(EstadoConversacion.CONSULTA);

        String enlaceLimpio = (enlaceReferencia == null || enlaceReferencia.isBlank())
                ? null
                : enlaceReferencia.trim();
        c.setEnlaceReferencia(enlaceLimpio);

        if (imagenesSubidas != null) {
            if (!imagenesSubidas.isEmpty()) {
                c.setImagen1(imagenesSubidas.get(0).url());
                c.setImagen1PublicId(imagenesSubidas.get(0).publicId());
            }
            if (imagenesSubidas.size() > 1) {
                c.setImagen2(imagenesSubidas.get(1).url());
                c.setImagen2PublicId(imagenesSubidas.get(1).publicId());
            }
            if (imagenesSubidas.size() > 2) {
                c.setImagen3(imagenesSubidas.get(2).url());
                c.setImagen3PublicId(imagenesSubidas.get(2).publicId());
            }
        }

        String textoMensaje = "💡 Propuesta personalizada: " + tituloLimpio + "\n\n" + descLimpia;
        if (!anadir(c, email, textoMensaje, false)) {
            return null;
        }

        Conversacion guardada = conversacionRepository.save(c);
        pushNotificationService.notificarNuevaActividadConversacion(
                guardada,
                false,
                "Nueva propuesta: " + recortar(tituloLimpio, 80),
                guardada.getUsuario().getNombre() + ": " + recortar(descLimpia, 110));
        return guardada;
    }

    @Transactional
    public boolean vincularProductoComoGuarida(Long conversacionId, Long productoId) {
        Conversacion c = conversacionRepository.findById(conversacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (c.getProducto() != null || productoId == null) {
            return false;
        }
        Producto producto = productoRepository.findById(productoId).orElse(null);
        if (producto == null) {
            return false;
        }
        c.setProducto(producto);
        c.setUltimaActividad(LocalDateTime.now());
        c.setSinLeerUsuario(true);
        return true;
    }

    @Transactional
    public Conversacion crearComoGuarida(String emailRemitente, Long usuarioDestinatarioId,
            Long productoId, String texto, BigDecimal precio) {
        if (usuarioDestinatarioId == null) {
            return null;
        }
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty() || limpio.length() > MAX_TEXTO) {
            return null;
        }
        if (precio != null && precio.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        Usuario remitente = usuarioRepository.findByEmailIgnoreCase(emailRemitente).orElseThrow();
        Usuario destinatario = usuarioRepository.findById(usuarioDestinatarioId).orElse(null);
        if (destinatario == null) {
            return null;
        }

        Producto producto = null;
        if (productoId != null) {
            producto = productoRepository.findById(productoId).orElse(null);
            if (producto == null) {
                return null;
            }
        }

        Conversacion c = new Conversacion();
        c.setUsuario(destinatario);
        c.setProducto(producto);
        c.setEstado(EstadoConversacion.CONSULTA);
        c.setPrecio(precio);

        Mensaje m = new Mensaje();
        m.setAutor(remitente);
        m.setTexto(limpio);
        m.setDeLaGuarida(true);
        c.addMensaje(m);

        LocalDateTime ahora = LocalDateTime.now();
        c.setUltimaActividad(ahora);
        c.setUltimoResumen(limpio.length() > 120 ? limpio.substring(0, 117) + "…" : limpio);
        c.setSinLeerUsuario(true);
        c.setSinLeerGuarida(false);

        Conversacion guardada = conversacionRepository.save(c);

        String pieza = nombrePieza(guardada);
        pushNotificationService.notificarNuevaActividadConversacion(
                guardada,
                true,
                "Nuevo mensaje de La Guarida (" + pieza + ")",
                recortar(limpio, 110));

        return guardada;
    }

    private Usuario resolverAutorGuarida(Conversacion c) {
        for (int i = c.getMensajes().size() - 1; i >= 0; i--) {
            Mensaje m = c.getMensajes().get(i);
            if (m.isDeLaGuarida() && m.getAutor() != null) {
                return m.getAutor();
            }
        }
        return usuarioRepository.findAll().stream()
                .filter(u -> u.getRol() == Rol.ADMIN)
                .findFirst()
                .orElse(c.getUsuario());
    }
}