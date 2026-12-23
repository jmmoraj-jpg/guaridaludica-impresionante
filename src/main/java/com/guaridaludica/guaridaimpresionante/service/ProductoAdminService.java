package com.guaridaludica.guaridaimpresionante.service;

import com.guaridaludica.guaridaimpresionante.controller.ProductoForm;
import com.guaridaludica.guaridaimpresionante.model.Filamento;
import com.guaridaludica.guaridaimpresionante.model.ImagenProducto;
import com.guaridaludica.guaridaimpresionante.model.Producto;
import com.guaridaludica.guaridaimpresionante.model.ProductoFilamento;
import com.guaridaludica.guaridaimpresionante.repository.CategoriaRepository;
import com.guaridaludica.guaridaimpresionante.repository.ConversacionRepository;
import com.guaridaludica.guaridaimpresionante.repository.FavoritoRepository;
import com.guaridaludica.guaridaimpresionante.repository.FilamentoRepository;
import com.guaridaludica.guaridaimpresionante.repository.ImpresionRepository;
import com.guaridaludica.guaridaimpresionante.repository.ProductoRepository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import java.time.LocalDateTime;

@Service
public class ProductoAdminService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ConversacionRepository conversacionRepository;
    private final FavoritoRepository favoritoRepository;
    private final ImpresionRepository impresionRepository;
    private final FilamentoRepository filamentoRepository;
    private final CloudinaryService cloudinaryService;

    public ProductoAdminService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
            ConversacionRepository conversacionRepository, FavoritoRepository favoritoRepository,
            ImpresionRepository impresionRepository, FilamentoRepository filamentoRepository,
            CloudinaryService cloudinary) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.conversacionRepository = conversacionRepository;
        this.favoritoRepository = favoritoRepository;
        this.impresionRepository = impresionRepository;
        this.filamentoRepository = filamentoRepository;
        this.cloudinaryService = cloudinary;
    }

    @Transactional
    public Producto guardar(ProductoForm form, List<MultipartFile> nuevas,
            List<Long> eliminar, String portada) {

        boolean eraNueva = (form.getId() == null);
        Producto p = eraNueva
                ? new Producto()
                : productoRepository.findWithImagenesById(form.getId()).orElseThrow();

        boolean eraNovedad = !eraNueva && p.isNovedad();

        if (eraNueva) {
            Integer minOrden = productoRepository.findAll(Sort.by(Sort.Direction.ASC, "orden")).stream()
                    .map(Producto::getOrden)
                    .filter(o -> o != null)
                    .min(Integer::compareTo)
                    .orElse(1);
            p.setOrden(minOrden - 1);
        }

        p.setNombre(form.getNombre().trim());
        p.setDescripcion(vacioANulo(form.getDescripcion()));
        // Categorías
        p.getCategorias().clear();
        if (form.getCategoriaIds() != null && !form.getCategoriaIds().isEmpty()) {
            p.getCategorias().addAll(categoriaRepository.findAllById(form.getCategoriaIds()));
        }
        // Filamentos y gramos usados
        p.getFilamentosUsados().clear();
        if (form.getFilamentosForm() != null && !form.getFilamentosForm().isEmpty()) {
            for (ProductoForm.FilamentoAsignadoForm faf : form.getFilamentosForm()) {
                if (faf.getFilamentoId() != null && faf.getGramos() != null && faf.getGramos() > 0) {
                    Filamento filamento = filamentoRepository.findById(faf.getFilamentoId()).orElse(null);
                    if (filamento != null) {
                        ProductoFilamento pf = new ProductoFilamento();
                        pf.setProducto(p);
                        pf.setFilamento(filamento);
                        pf.setGramos(faf.getGramos());

                        pf.getId().setProductoId(p.getId() != null ? p.getId() : null);
                        pf.getId().setFilamentoId(filamento.getId());

                        p.getFilamentosUsados().add(pf);
                    }
                }
            }
        }
        p.setTiempoImpresionMinutos(form.getTiempoImpresionMinutos());
        p.setAltoCm(form.getAltoCm());
        p.setAnchoCm(form.getAnchoCm());
        p.setFondoCm(form.getFondoCm());
        p.setStock(form.getStock() != null ? form.getStock() : 0);
        p.setVisible(form.isVisible());
        p.setNovedad(form.isNovedad());
        p.setMulticolor(form.isMulticolor());

        if (p.isNovedad()) {
            if (eraNueva || !eraNovedad || p.getFechaNovedad() == null) {
                p.setFechaNovedad(LocalDateTime.now());
            }
        } else {
            p.setFechaNovedad(null);
        }

        // 1. Imágenes marcadas para eliminar
        if (eliminar != null && !eliminar.isEmpty()) {
            List<ImagenProducto> aBorrar = new ArrayList<>();
            for (ImagenProducto i : p.getImagenes()) {
                if (eliminar.contains(i.getId())) {
                    aBorrar.add(i);
                }
            }
            for (ImagenProducto i : aBorrar) {
                cloudinaryService.borrar(i.getPublicId());
            }
            p.getImagenes().removeAll(aBorrar);
        }

        // 2. Imágenes nuevas (se guarda la posición de cada una para poder elegirla
        // como portada)
        List<ImagenProducto> porIndice = new ArrayList<>();
        int orden = p.getImagenes().stream().mapToInt(ImagenProducto::getOrden).max().orElse(-1) + 1;
        if (nuevas != null) {
            for (MultipartFile archivo : nuevas) {
                String tipo = archivo.getContentType();
                if (archivo.isEmpty() || tipo == null || !tipo.startsWith("image/")) {
                    porIndice.add(null);
                    continue;
                }
                try {
                    CloudinaryService.ImagenSubida subida = cloudinaryService.subir(archivo);
                    ImagenProducto img = new ImagenProducto();
                    img.setUrl(subida.url());
                    img.setPublicId(subida.publicId());
                    img.setOrden(orden++);
                    p.addImagen(img);
                    porIndice.add(img);
                } catch (IOException e) {
                    throw new UncheckedIOException("No se pudo subir la imagen", e);
                }
            }
        }

        // 3. Portada
        ImagenProducto elegida = resolverPortada(portada, p, porIndice);
        if (elegida != null) {
            p.getImagenes().forEach(i -> i.setPortada(false));
            elegida.setPortada(true);
        } else if (!p.getImagenes().isEmpty()
                && p.getImagenes().stream().noneMatch(ImagenProducto::isPortada)) {
            p.getImagenes().get(0).setPortada(true);
        }

        return productoRepository.save(p);
    }

    @Transactional
    public void cambiarVisibilidad(Long id) {
        productoRepository.findById(id).ifPresent(p -> p.setVisible(!p.isVisible()));
    }

    @Transactional
    public boolean borrar(Long id) {
        if (conversacionRepository.existsByProductoId(id)) {
            return false; // con conversaciones no se borra: se puede ocultar
        }
        favoritoRepository.deleteByProductoId(id);
        impresionRepository.deleteByProductoId(id);

        Producto p = productoRepository.findWithImagenesById(id).orElse(null);
        if (p != null) {
            for (ImagenProducto i : p.getImagenes()) {
                cloudinaryService.borrar(i.getPublicId());
            }
            productoRepository.delete(p);
        }
        return true;
    }

    // "nueva-2" = tercer archivo subido ahora; "15" = imagen ya existente con id 15
    private ImagenProducto resolverPortada(String portada, Producto p, List<ImagenProducto> porIndice) {
        if (portada == null || portada.isBlank()) {
            return null;
        }
        try {
            if (portada.startsWith("nueva-")) {
                int idx = Integer.parseInt(portada.substring("nueva-".length()));
                return (idx >= 0 && idx < porIndice.size()) ? porIndice.get(idx) : null;
            }
            Long id = Long.valueOf(portada);
            return p.getImagenes().stream()
                    .filter(i -> id.equals(i.getId()))
                    .findFirst()
                    .orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String vacioANulo(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    @Transactional
    public boolean moverOrden(Long id, boolean subir) {
        Producto actual = productoRepository.findById(id).orElse(null);
        if (actual == null) {
            return false;
        }

        int ordenActual = actual.getOrden() != null ? actual.getOrden() : 0;
        Pageable uno = PageRequest.of(0, 1);

        Producto vecina = subir
                ? productoRepository.buscarAnteriorEnOrden(ordenActual, actual.getId(), uno).stream().findFirst()
                        .orElse(null)
                : productoRepository.buscarSiguienteEnOrden(ordenActual, actual.getId(), uno).stream().findFirst()
                        .orElse(null);

        if (vecina == null) {
            return false;
        }

        // Si ambas tienen exactamente el mismo 'orden', renumeramos la lista global
        // para que el intercambio de posición sea inequívoco
        int ordenVecina = vecina.getOrden() != null ? vecina.getOrden() : 0;
        if (ordenActual == ordenVecina) {
            List<Producto> todas = productoRepository.findAll(
                    Sort.by(Sort.Direction.ASC, "orden").and(Sort.by(Sort.Direction.DESC, "id")));
            for (int i = 0; i < todas.size(); i++) {
                todas.get(i).setOrden(i * 10);
            }
            productoRepository.saveAll(todas);
            productoRepository.flush();

            int idxActual = -1;
            for (int i = 0; i < todas.size(); i++) {
                if (todas.get(i).getId().equals(id)) {
                    idxActual = i;
                    break;
                }
            }
            int idxDestino = subir ? idxActual - 1 : idxActual + 1;
            if (idxActual < 0 || idxDestino < 0 || idxDestino >= todas.size()) {
                return false;
            }
            Producto a = todas.get(idxActual);
            Producto b = todas.get(idxDestino);
            int tmp = a.getOrden();
            a.setOrden(b.getOrden());
            b.setOrden(tmp);
            return true;
        }

        actual.setOrden(ordenVecina);
        vecina.setOrden(ordenActual);
        return true;
    }
}