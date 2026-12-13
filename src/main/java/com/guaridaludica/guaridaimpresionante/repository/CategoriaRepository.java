package com.guaridaludica.guaridaimpresionante.repository;

import com.guaridaludica.guaridaimpresionante.model.Categoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findAllByOrderByOrdenAscNombreAsc();

    Optional<Categoria> findByNombreIgnoreCase(String nombre);

    boolean existsBySlug(String slug);

    @Query("select coalesce(max(c.orden), 0) from Categoria c")
    Integer maxOrden();

    @Query("""
            select c from Categoria c
            where c.visible = true
              and exists (select 1 from Producto p join p.categorias pc
                          where pc.id = c.id and p.visible = true)
            order by c.orden asc, c.nombre asc
            """)
    List<Categoria> visiblesConPiezas();

    Page<Categoria> findByNombreContainingIgnoreCase(String nombre, Pageable pageable);

    @Query("""
            select c from Categoria c
            where c.orden < :orden
               or (c.orden = :orden and lower(c.nombre) < lower(:nombre))
            order by c.orden desc, c.nombre desc
            """)
    List<Categoria> buscarAnteriorEnOrden(@Param("orden") int orden,
            @Param("nombre") String nombre,
            Pageable pageable);

    @Query("""
            select c from Categoria c
            where c.orden > :orden
               or (c.orden = :orden and lower(c.nombre) > lower(:nombre))
            order by c.orden asc, c.nombre asc
            """)
    List<Categoria> buscarSiguienteEnOrden(@Param("orden") int orden,
            @Param("nombre") String nombre,
            Pageable pageable);
}