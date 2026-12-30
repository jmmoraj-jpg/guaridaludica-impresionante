package com.guaridaludica.guaridaimpresionante.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.guaridaludica.guaridaimpresionante.model.Extra;

public interface ExtraRepository extends JpaRepository<Extra, Long> {
    List<Extra> findByActivoTrueOrderByNombreAsc();
}