package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.controller.FilamentoForm;
import com.guaridaludica.guaridaimpresionante.dto.HistorialFilamentoDto.Grupo;
import com.guaridaludica.guaridaimpresionante.dto.HistorialFilamentoDto.Item;
import com.guaridaludica.guaridaimpresionante.model.Filamento;
import com.guaridaludica.guaridaimpresionante.model.HistorialFilamento;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.HistorialFilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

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
        // precioAjusteService.recalcularPorFilamento(guardado.getId());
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

    @Transactional(readOnly = true)
    public Map<Long, Double> calcularGramosMermasPorFilamento() {
        Map<Long, Double> mermas = new HashMap<>();
        for (Object[] fila : historialFilamentoRepository.sumarGramosMermasPorFilamento()) {
            Long id = ((Number) fila[0]).longValue();
            Number suma = (Number) fila[1];
            mermas.put(id, suma != null ? suma.doubleValue() : 0.0);
        }
        return mermas;
    }

    @Transactional
    public void registrarMermaLote(List<Long> filamentoIds, List<BigDecimal> gramosList, String motivo) {
        if (filamentoIds == null || gramosList == null || filamentoIds.isEmpty()
                || filamentoIds.size() != gramosList.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debes indicar al menos un filamento y sus gramos");
        }

        String loteId = UUID.randomUUID().toString();
        String motivoLimpio = (motivo == null || motivo.isBlank()) ? "Prueba / merma" : motivo.trim();
        LocalDateTime ahora = LocalDateTime.now();
        boolean guardadoAlguna = false;

        for (int i = 0; i < filamentoIds.size(); i++) {
            Long filamentoId = filamentoIds.get(i);
            BigDecimal gramos = gramosList.get(i);
            if (filamentoId == null || gramos == null || gramos.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            Filamento f = filamentoRepository.findById(filamentoId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

            BigDecimal precioActual = f.getPrecioPorKg() != null
                    ? BigDecimal.valueOf(f.getPrecioPorKg()).setScale(2, RoundingMode.HALF_UP)
                    : null;

            HistorialFilamento h = new HistorialFilamento();
            h.setFilamento(f);
            h.setTipoMovimiento("MERMA_PRUEBA");
            h.setLoteId(loteId);
            h.setGramos(gramos.setScale(2, RoundingMode.HALF_UP));
            h.setPrecioKgAnterior(precioActual);
            h.setPrecioKgNuevo(precioActual);
            h.setMotivo(motivoLimpio);
            h.setFecha(ahora);
            historialFilamentoRepository.save(h);
            guardadoAlguna = true;
        }

        if (!guardadoAlguna) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los gramos deben ser mayores que 0");
        }
    }

    @Transactional
    public void eliminarLoteMerma(String loteId) {
        if (loteId == null || loteId.isBlank()) {
            return;
        }
        historialFilamentoRepository.deleteMermaByLoteId(loteId);
    }

    @Transactional
    public boolean eliminarLineaMerma(Long historialId) {
        HistorialFilamento h = historialFilamentoRepository.findById(historialId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!"MERMA_PRUEBA".equals(h.getTipoMovimiento())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se pueden eliminar mermas");
        }

        String loteId = h.getLoteId();
        historialFilamentoRepository.delete(h);
        historialFilamentoRepository.flush();

        if (loteId != null && !loteId.isBlank()) {
            return historialFilamentoRepository.countByLoteIdAndTipoMovimiento(loteId, "MERMA_PRUEBA") == 0;
        }
        return true;
    }

    public List<Grupo> agruparHistorial(List<HistorialFilamento> registros) {
    Map<String, List<HistorialFilamento>> porGrupo = new LinkedHashMap<>();

    for (HistorialFilamento h : registros) {
        boolean esMermaConLote = "MERMA_PRUEBA".equals(h.getTipoMovimiento())
                && h.getLoteId() != null
                && !h.getLoteId().isBlank();

        String clave = esMermaConLote ? "lote:" + h.getLoteId() : "row:" + h.getId();
        porGrupo.computeIfAbsent(clave, k -> new ArrayList<>()).add(h);
    }

    List<Grupo> resultado = new ArrayList<>();
    for (Map.Entry<String, List<HistorialFilamento>> entry : porGrupo.entrySet()) {
        List<HistorialFilamento> grupo = entry.getValue();
        HistorialFilamento primero = grupo.get(0);

        boolean esLote = "MERMA_PRUEBA".equals(primero.getTipoMovimiento())
                && primero.getLoteId() != null
                && !primero.getLoteId().isBlank();

        BigDecimal totalGramos = grupo.stream()
                .map(h -> h.getGramos() != null ? h.getGramos() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Item> items = grupo.stream()
                .map(h -> new Item(
                        h.getId(),
                        h.getFilamento() != null ? h.getFilamento().getNombre() : "Filamento eliminado",
                        h.getTipoMovimiento(),
                        h.getGramos(),
                        h.getPrecioKgAnterior(),
                        h.getPrecioKgNuevo()
                ))
                .toList();

        resultado.add(new Grupo(
                entry.getKey(),
                esLote ? primero.getLoteId() : null,
                primero.getFecha(),
                primero.getTipoMovimiento(),
                primero.getMotivo(),
                totalGramos,
                items
        ));
    }
    return resultado;
}
}