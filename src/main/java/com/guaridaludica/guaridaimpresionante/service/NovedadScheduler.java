package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class NovedadScheduler {

    private static final Logger log = LoggerFactory.getLogger(NovedadScheduler.class);
    private static final int DIAS_VIGENCIA_NOVEDAD = 15;

    private final ProductoRepository productoRepository;

    public NovedadScheduler(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "Europe/Madrid")
    @Transactional
    public void limpiarNovedadesCaducadas() {
        LocalDateTime limite = LocalDateTime.now().minusDays(DIAS_VIGENCIA_NOVEDAD);
        int actualizadas = productoRepository.desactivarNovedadesCaducadas(limite);
        if (actualizadas > 0) {
            log.info("Desactivadas {} novedades caducadas (>{} días).", actualizadas, DIAS_VIGENCIA_NOVEDAD);
        }
    }
}