package com.guaridaludica.guaridaimpresionante.repository;

import com.guaridaludica.guaridaimpresionante.model.EstadoValoracion;
import com.guaridaludica.guaridaimpresionante.model.Valoracion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ValoracionRepository extends JpaRepository<Valoracion, Long> {

    Optional<Valoracion> findByConversacionId(Long conversacionId);

    List<Valoracion> findByConversacionIdIn(List<Long> conversacionIds);

    @Query("""
            select v from Valoracion v
            join fetch v.usuario u
            where v.producto.id = :productoId
              and v.estado = com.guaridaludica.guaridaimpresionante.model.EstadoValoracion.APROBADA
            order by coalesce(v.fechaModeracion, v.fechaCreacion) desc, v.id desc
            """)
    List<Valoracion> findAprobadasDeProducto(@Param("productoId") Long productoId);

    long countByNoLeidaAdminTrue();

    long countByEstado(EstadoValoracion estado);

    Page<Valoracion> findAllByOrderByNoLeidaAdminDescFechaCreacionDescIdDesc(Pageable pageable);

    Page<Valoracion> findByEstadoOrderByFechaCreacionDescIdDesc(EstadoValoracion estado, Pageable pageable);

    void deleteByUsuarioId(Long usuarioId);
}