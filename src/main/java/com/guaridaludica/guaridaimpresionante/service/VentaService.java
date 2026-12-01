package com.guaridaludica.guaridaimpresionante.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guaridaludica.guaridaimpresionante.model.Conversacion;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.model.Venta;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;
import com.guaridaludica.guaridaimpresionante.repository.VentaRepository;

@Service
public class VentaService {

    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;

    public VentaService(VentaRepository ventaRepository, ProductoRepository productoRepository) {
        this.ventaRepository = ventaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional
    public void registrarDesdeConversacionEntregada(Conversacion conv) {
        if (conv == null || conv.getId() == null) {
            return;
        }
        if (ventaRepository.existsByConversacionId(conv.getId())) {
            return;
        }

        Producto producto = conv.getProducto();
        String concepto;
        BigDecimal costeUnitario = BigDecimal.ZERO;

        if (producto != null) {
            concepto = producto.getNombre();
            int stockActual = producto.getStock() != null ? producto.getStock() : 0;
            if (stockActual > 0) {
                producto.setStock(stockActual - 1);
                productoRepository.save(producto);
            }
            if (producto.getCosteProduccion() != null) {
                costeUnitario = BigDecimal.valueOf(producto.getCosteProduccion())
                        .setScale(2, RoundingMode.HALF_UP);
            }
        } else {
            concepto = (conv.getResumenEncargo() != null && !conv.getResumenEncargo().isBlank())
                    ? conv.getResumenEncargo()
                    : (conv.getUltimoResumen() != null ? conv.getUltimoResumen() : "Encargo personalizado");
        }

        BigDecimal precio = conv.getPrecio() != null
                ? conv.getPrecio().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Venta venta = new Venta();
        venta.setFecha(LocalDateTime.now());
        venta.setProducto(producto);
        venta.setConversacion(conv);
        venta.setConcepto(concepto);
        venta.setUnidades(1);
        venta.setPrecioTotal(precio);
        venta.setCosteEstimado(costeUnitario);
        venta.setOrigen("CONVERSACION");

        ventaRepository.save(venta);
    }

   @Transactional
    public boolean registrarVentaManual(Long productoId, String conceptoManual, int unidades,
            BigDecimal precioTotal, boolean descontarStock) {
        int uds = Math.max(1, unidades);
        Producto producto = null;
        String conceptoFinal = (conceptoManual != null && !conceptoManual.isBlank())
                ? conceptoManual.trim()
                : "Venta directa";
        BigDecimal costeUnitario = BigDecimal.ZERO;

        if (productoId != null) {
            producto = productoRepository.findById(productoId).orElse(null);
            if (producto != null) {
                int stockActual = producto.getStock() != null ? producto.getStock() : 0;
                if (descontarStock && stockActual < uds) {
                    return false;
                }
                if (conceptoManual == null || conceptoManual.isBlank()) {
                    conceptoFinal = producto.getNombre();
                }
                if (producto.getCosteProduccion() != null) {
                    costeUnitario = BigDecimal.valueOf(producto.getCosteProduccion())
                            .setScale(2, RoundingMode.HALF_UP);
                }
                if (descontarStock) {
                    producto.setStock(stockActual - uds);
                    productoRepository.save(producto);
                }
            }
        }

        BigDecimal precioFinal = precioTotal != null
                ? precioTotal.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Venta venta = new Venta();
        venta.setFecha(LocalDateTime.now());
        venta.setProducto(producto);
        venta.setConcepto(conceptoFinal);
        venta.setUnidades(uds);
        venta.setPrecioTotal(precioFinal);
        venta.setCosteEstimado(costeUnitario.multiply(BigDecimal.valueOf(uds)).setScale(2, RoundingMode.HALF_UP));
        venta.setOrigen("MANUAL");

        ventaRepository.save(venta);
        return true;
    }

    public Venta obtenerPorId(Long id) {
        return ventaRepository.findById(id).orElse(null);
    }

    @Transactional
    public boolean actualizarVenta(Long id, String conceptoManual, int unidades, BigDecimal precioTotal) {
        Venta venta = ventaRepository.findById(id).orElse(null);
        if (venta == null) {
            return false;
        }

        int nuevasUds = Math.max(1, unidades);
        int anterioresUds = Math.max(1, venta.getUnidades() != null ? venta.getUnidades() : 1);
        int diferenciaUds = nuevasUds - anterioresUds;

        String conceptoFinal = (conceptoManual != null && !conceptoManual.isBlank())
                ? conceptoManual.trim()
                : (venta.getProducto() != null ? venta.getProducto().getNombre() : "Venta");

        BigDecimal precioFinal = precioTotal != null
                ? precioTotal.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Producto producto = venta.getProducto();
        if (producto != null) {
            if (diferenciaUds > 0) {
                int stockActual = producto.getStock() != null ? producto.getStock() : 0;
                if (stockActual < diferenciaUds) {
                    return false;
                }
                producto.setStock(stockActual - diferenciaUds);
                productoRepository.save(producto);
            } else if (diferenciaUds < 0) {
                int stockActual = producto.getStock() != null ? producto.getStock() : 0;
                producto.setStock(stockActual + Math.abs(diferenciaUds));
                productoRepository.save(producto);
            }
            if (producto.getCosteProduccion() != null) {
                BigDecimal costeUnitario = BigDecimal.valueOf(producto.getCosteProduccion())
                        .setScale(2, RoundingMode.HALF_UP);
                venta.setCosteEstimado(costeUnitario.multiply(BigDecimal.valueOf(nuevasUds))
                        .setScale(2, RoundingMode.HALF_UP));
            }
        }

        venta.setConcepto(conceptoFinal);
        venta.setUnidades(nuevasUds);
        venta.setPrecioTotal(precioFinal);

        ventaRepository.save(venta);
        return true;
    }

    @Transactional
    public boolean eliminarVenta(Long id) {
        Venta venta = ventaRepository.findById(id).orElse(null);
        if (venta == null) {
            return false;
        }

        Producto producto = venta.getProducto();
        int uds = venta.getUnidades() != null ? venta.getUnidades() : 0;
        if (producto != null && uds > 0) {
            int stockActual = producto.getStock() != null ? producto.getStock() : 0;
            producto.setStock(stockActual + uds);
            productoRepository.save(producto);
        }

        ventaRepository.delete(venta);
        return true;
    }
}