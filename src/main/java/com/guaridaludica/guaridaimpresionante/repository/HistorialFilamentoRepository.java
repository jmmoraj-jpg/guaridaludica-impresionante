package com.guaridaludica.guaridaimpresionante.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.guaridaludica.guaridaimpresionante.model.HistorialFilamento;

@Repository
public interface HistorialFilamentoRepository extends JpaRepository<HistorialFilamento, Long> {

    List<HistorialFilamento> findTop20ByFilamentoIdOrderByFechaDescIdDesc(Long filamentoId);

    List<HistorialFilamento> findTop30ByOrderByFechaDescIdDesc();

    @Query("""
            SELECT h.filamento.id, COALESCE(SUM(h.gramos), 0)
            FROM HistorialFilamento h
            WHERE h.tipoMovimiento = 'MERMA_PRUEBA'
              AND h.gramos IS NOT NULL
            GROUP BY h.filamento.id
            """)
    List<Object[]> sumarGramosMermasPorFilamento();

    long countByLoteIdAndTipoMovimiento(String loteId, String tipoMovimiento);

    @Modifying
    @Query("DELETE FROM HistorialFilamento h WHERE h.loteId = :loteId AND h.tipoMovimiento = 'MERMA_PRUEBA'")
    int deleteMermaByLoteId(@Param("loteId") String loteId);
}