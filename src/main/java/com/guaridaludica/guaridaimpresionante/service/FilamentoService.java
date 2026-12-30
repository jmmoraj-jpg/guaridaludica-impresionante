package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.controller.FilamentoForm;
import com.guaridaludica.guaridaimpresionante.model.Filamento;
import com.guaridaludica.guaridaimpresionante.model.HistorialFilamento;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.HistorialFilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FilamentoService {

    private final FilamentoRepository filamentoRepository;
    private final HistorialFilamentoRepository historialFilamentoRepository;
    // private final PrecioAjusteService precioAjusteService;
    private final ProductoRepository productoRepository;

    public FilamentoService(FilamentoRepository filamentoRepository,
            HistorialFilamentoRepository historialFilamentoRepository,
            // PrecioAjusteService precioAjusteService,
            ProductoRepository productoRepository) {
        this.filamentoRepository = filamentoRepository;
        this.historialFilamentoRepository = historialFilamentoRepository;
        // this.precioAjusteService = precioAjusteService;
        this.productoRepository = productoRepository;
    }

    public boolean nombreEnUso(String nombre, Long id) {
        Filamento existente = filamentoRepository.findByNombreIgnoreCase(nombre);
        if (existente == null) {
            return false;
        }
        return id == null || !existente.getId().equals(id);
    }

    @Transactional
    public void guardar(FilamentoForm form) {
        Filamento filamento;
        Double precioAnterior = null;
        boolean estadoAnterior = true;
        boolean esNuevo = (form.getId() == null);

        if (!esNuevo) {
            filamento = filamentoRepository.findById(form.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            precioAnterior = filamento.getPrecioPorKg();
            estadoAnterior = filamento.isActivo();
        } else {
            filamento = new Filamento();
        }

        filamento.setNombre(form.getNombre().trim());
        filamento.setColorHex(form.getColorHex().trim().toUpperCase());
        filamento.setActivo(form.isActivo());
        filamento.setPrecioPorKg(form.getPrecioPorKg());

        Filamento guardado = filamentoRepository.save(filamento);

        boolean cambioPrecio = !Objects.equals(precioAnterior, form.getPrecioPorKg());
        boolean reposicion = !esNuevo && !estadoAnterior && form.isActivo();

        if (esNuevo && form.getPrecioPorKg() != null) {
            registrarMovimiento(guardado, "ALTA_PRECIO", null, form.getPrecioPorKg(), form.getMotivo());
        } else if (cambioPrecio && reposicion) {
            registrarMovimiento(guardado, "AMBOS", precioAnterior, form.getPrecioPorKg(), form.getMotivo());
        } else if (cambioPrecio) {
            registrarMovimiento(guardado, "CAMBIO_PRECIO", precioAnterior, form.getPrecioPorKg(), form.getMotivo());
        } else if (reposicion) {
            registrarMovimiento(guardado, "REPOSICION", precioAnterior, form.getPrecioPorKg(), form.getMotivo());
        }

        // if (cambioPrecio) {
        //     precioAjusteService.recalcularPorFilamento(guardado.getId());
        // }
    }

    @Transactional
    public void cambiarEstado(Long id) {
        Filamento f = filamentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean antesActivo = f.isActivo();
        boolean ahoraActivo = !antesActivo;
        f.setActivo(ahoraActivo);
        filamentoRepository.save(f);

        if (!antesActivo && ahoraActivo) {
            registrarMovimiento(f, "REPOSICION", f.getPrecioPorKg(), f.getPrecioPorKg(),
                    "Marcado como activo / repuesto");
        }
    }

    @Transactional
    public int recalcularPiezasAfectadas(Long filamentoId) {
        List<Producto> afectadas = productoRepository.buscarPorFilamentoId(filamentoId);
        // precioAjusteService.recalcularPorFilamento(filamentoId);
        return afectadas.size();
    }

    @Transactional(readOnly = true)
    public List<HistorialFilamento> historialPorFilamento(Long filamentoId) {
        return historialFilamentoRepository.findTop20ByFilamentoIdOrderByFechaDescIdDesc(filamentoId);
    }

    @Transactional(readOnly = true)
    public List<HistorialFilamento> historialReciente() {
        return historialFilamentoRepository.findTop30ByOrderByFechaDescIdDesc();
    }

    private void registrarMovimiento(Filamento filamento, String tipo, Double anterior, Double nuevo, String motivo) {
        HistorialFilamento h = new HistorialFilamento();
        h.setFilamento(filamento);
        h.setTipoMovimiento(tipo);
        h.setPrecioKgAnterior(anterior != null ? BigDecimal.valueOf(anterior).setScale(2, RoundingMode.HALF_UP) : null);
        h.setPrecioKgNuevo(nuevo != null ? BigDecimal.valueOf(nuevo).setScale(2, RoundingMode.HALF_UP) : null);
        String motivoLimpio = (motivo == null || motivo.isBlank()) ? null : motivo.trim();
        h.setMotivo(motivoLimpio);
        h.setFecha(LocalDateTime.now());
        historialFilamentoRepository.save(h);
    }

    public void borrar(Long id) {
        if (!filamentoRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        filamentoRepository.deleteById(id);
    }
}