package com.guaridaludica.guaridaimpresionante.repository;

import com.guaridaludica.guaridaimpresionante.model.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

        Page<Producto> findByVisibleTrue(Pageable pageable);

        @Query(value = """
                        select distinct p from Producto p join p.categorias c
                        where p.visible = true and c.slug = :slug and c.visible = true
                        """, countQuery = """
                        select count(distinct p) from Producto p join p.categorias c
                        where p.visible = true and c.slug = :slug and c.visible = true
                        """)
        Page<Producto> buscarPorCategoria(@Param("slug") String slug, Pageable pageable);

        Page<Producto> findByNombreContainingIgnoreCase(String nombre, Pageable pageable);

        @EntityGraph(attributePaths = { "imagenes" })
        Optional<Producto> findWithImagenesById(Long id);

        @Query("select p from Producto p join p.categorias c where c.id = :id")
        List<Producto> conCategoria(@Param("id") Long id);

        List<Producto> findTop3ByNovedadTrueAndVisibleTrueOrderByIdDesc();

        @Query("select distinct p from Producto p join p.filamentosUsados pf where pf.filamento.id = :filamentoId")
        List<Producto> buscarPorFilamentoId(@Param("filamentoId") Long filamentoId);

        @Query("""
                        select p from Producto p
                        where p.orden < :orden
                           or (p.orden = :orden and p.id > :id)
                        order by p.orden desc, p.id asc
                        """)
        List<Producto> buscarAnteriorEnOrden(@Param("orden") int orden, @Param("id") Long id, Pageable pageable);

        @Query("""
                        select p from Producto p
                        where p.orden > :orden
                           or (p.orden = :orden and p.id < :id)
                        order by p.orden asc, p.id desc
                        """)
        List<Producto> buscarSiguienteEnOrden(@Param("orden") int orden, @Param("id") Long id, Pageable pageable);

        @Modifying
        @Query("""
                        update Producto p
                           set p.novedad = false,
                               p.fechaNovedad = null
                         where p.novedad = true
                           and p.fechaNovedad is not null
                           and p.fechaNovedad <= :limite
                        """)
        int desactivarNovedadesCaducadas(@Param("limite") LocalDateTime limite);
}