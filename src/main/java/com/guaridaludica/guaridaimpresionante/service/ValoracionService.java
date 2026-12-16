package com.guaridaludica.guaridaimpresionante.service;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.guaridaludica.guaridaimpresionante.model.*;
import com.guaridaludica.guaridaimpresionante.repository.ConversacionRepository;
import com.guaridaludica.guaridaimpresionante.repository.UsuarioRepository;
import com.guaridaludica.guaridaimpresionante.repository.ValoracionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ValoracionService {

    private final ValoracionRepository valoracionRepository;
    private final ConversacionRepository conversacionRepository;
    private final UsuarioRepository usuarioRepository;

    public ValoracionService(
            ValoracionRepository valoracionRepository,
            ConversacionRepository conversacionRepository,
            UsuarioRepository usuarioRepository) {
        this.valoracionRepository = valoracionRepository;
        this.conversacionRepository = conversacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public Conversacion obtenerConversacionEntregadaDeUsuario(Long conversacionId, String emailUsuario) {
        Conversacion conv = conversacionRepository.findById(conversacionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (conv.getUsuario() == null || !conv.getUsuario().getEmail().equalsIgnoreCase(emailUsuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (conv.getProducto() == null || conv.getEstado() != EstadoConversacion.ENTREGADA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se pueden valorar piezas del catálogo ya entregadas.");
        }
        return conv;
    }

    @Transactional(readOnly = true)
    public Optional<Valoracion> buscarPorConversacion(Long conversacionId) {
        return valoracionRepository.findByConversacionId(conversacionId);
    }

    @Transactional(readOnly = true)
    public Map<Long, Valoracion> mapaPorConversaciones(Collection<Long> conversacionIds) {
        if (conversacionIds == null || conversacionIds.isEmpty()) {
            return Map.of();
        }
        List<Valoracion> lista = valoracionRepository.findByConversacionIdIn(new ArrayList<>(conversacionIds));
        Map<Long, Valoracion> mapa = new HashMap<>();
        for (Valoracion v : lista) {
            if (v.getConversacion() != null) {
                mapa.put(v.getConversacion().getId(), v);
            }
        }
        return mapa;
    }

    @Transactional(readOnly = true)
    public List<Valoracion> aprobadasDeProducto(Long productoId) {
        return valoracionRepository.findAprobadasDeProducto(productoId);
    }

    @Transactional
    public Valoracion guardarOActualizarPorUsuario(
            Long conversacionId,
            String emailUsuario,
            int puntuacion,
            String comentario) {

        if (puntuacion < 1 || puntuacion > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La puntuación debe estar entre 1 y 5.");
        }

        Conversacion conv = obtenerConversacionEntregadaDeUsuario(conversacionId, emailUsuario);
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        String comentarioLimpio = (comentario == null || comentario.isBlank())
                ? null
                : comentario.trim();
        if (comentarioLimpio != null && comentarioLimpio.length() > 1000) {
            comentarioLimpio = comentarioLimpio.substring(0, 1000);
        }

        Optional<Valoracion> existenteOpt = valoracionRepository.findByConversacionId(conv.getId());
        LocalDateTime ahora = LocalDateTime.now();

        if (existenteOpt.isPresent()) {
            Valoracion existente = existenteOpt.get();
            if (!existente.puedeEditarUsuario()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Esta valoración ya ha sido moderada y no se puede editar.");
            }
            existente.setPuntuacion(puntuacion);
            existente.setComentario(comentarioLimpio);
            existente.setFechaActualizacion(ahora);
            existente.setNoLeidaAdmin(true);
            return valoracionRepository.save(existente);
        }

        Valoracion nueva = new Valoracion();
        nueva.setProducto(conv.getProducto());
        nueva.setUsuario(usuario);
        nueva.setConversacion(conv);
        nueva.setPuntuacion(puntuacion);
        nueva.setComentario(comentarioLimpio);
        nueva.setEstado(EstadoValoracion.PENDIENTE);
        nueva.setNoLeidaAdmin(true);
        nueva.setFechaCreacion(ahora);
        return valoracionRepository.save(nueva);
    }

    @Transactional(readOnly = true)
    public long contarPendientesAdmin() {
        return valoracionRepository.countByEstado(EstadoValoracion.PENDIENTE);
    }

    @Transactional(readOnly = true)
    public long contarNoLeidasAdmin() {
        return valoracionRepository.countByNoLeidaAdminTrue();
    }

    @Transactional
    public Page<Valoracion> listarParaAdmin(String filtroEstado, Pageable pageable) {
        Page<Valoracion> pagina;
        if (filtroEstado != null && !filtroEstado.isBlank() && !"todas".equalsIgnoreCase(filtroEstado)) {
            try {
                EstadoValoracion estado = EstadoValoracion.valueOf(filtroEstado.trim().toUpperCase(Locale.ROOT));
                pagina = valoracionRepository.findByEstadoOrderByFechaCreacionDescIdDesc(estado, pageable);
            } catch (IllegalArgumentException ex) {
                pagina = valoracionRepository.findAllByOrderByNoLeidaAdminDescFechaCreacionDescIdDesc(pageable);
            }
        } else {
            pagina = valoracionRepository.findAllByOrderByNoLeidaAdminDescFechaCreacionDescIdDesc(pageable);
        }

        // Marcar como leídas por administración las valoraciones mostradas
        boolean hayCambios = false;
        for (Valoracion v : pagina.getContent()) {
            if (v.isNoLeidaAdmin()) {
                v.setNoLeidaAdmin(false);
                hayCambios = true;
            }
        }
        if (hayCambios) {
            valoracionRepository.saveAll(pagina.getContent());
        }
        return pagina;
    }

    @Transactional
    public void moderarEstado(Long valoracionId, EstadoValoracion nuevoEstado) {
        if (nuevoEstado != EstadoValoracion.APROBADA && nuevoEstado != EstadoValoracion.OCULTA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de moderación no válido.");
        }
        Valoracion v = valoracionRepository.findById(valoracionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        v.setEstado(nuevoEstado);
        v.setNoLeidaAdmin(false);
        v.setFechaModeracion(LocalDateTime.now());
        valoracionRepository.save(v);
    }

    @Transactional
    public void borrarDefinitivamente(Long valoracionId) {
        if (!valoracionRepository.existsById(valoracionId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        valoracionRepository.deleteById(valoracionId);
    }
}