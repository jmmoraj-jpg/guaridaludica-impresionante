package com.guaridaludica.guaridaimpresionante.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.guaridaludica.guaridaimpresionante.model.HistorialFilamento;

@Repository
public interface HistorialFilamentoRepository extends JpaRepository<HistorialFilamento, Long> {

    List<HistorialFilamento> findTop20ByFilamentoIdOrderByFechaDescIdDesc(Long filamentoId);

    List<HistorialFilamento> findTop30ByOrderByFechaDescIdDesc();
}