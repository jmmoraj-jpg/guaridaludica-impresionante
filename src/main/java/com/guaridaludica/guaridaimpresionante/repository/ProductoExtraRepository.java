package com.guaridaludica.guaridaimpresionante.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.guaridaludica.guaridaimpresionante.model.ProductoExtra;

public interface ProductoExtraRepository extends JpaRepository<ProductoExtra, Long> {
    void deleteByProductoId(Long productoId);

    boolean existsByExtraId(Long extraId);

}