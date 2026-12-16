package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.SitemapPerfumeriaDTO;
import com.catalogoperfumerias.dto.SitemapProductoDTO;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.CategoriaRepository.CategoriaParaSitemap;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.ProductoRepository.ProductoParaSitemap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

/**
 * Datos del sitemap.xml (D-034): las páginas indexables de todas las perfumerías activas.
 * Tres consultas en total, sin importar cuántas perfumerías haya: perfumerías, categorías y productos,
 * y después se agrupan por perfumería en memoria. Cada categoría y producto va solo con la suya.
 */
@Service
public class SitemapService {

    private final PerfumeriaRepository perfumeriaRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public SitemapService(PerfumeriaRepository perfumeriaRepository,
                          CategoriaRepository categoriaRepository,
                          ProductoRepository productoRepository) {
        this.perfumeriaRepository = perfumeriaRepository;
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<SitemapPerfumeriaDTO> obtener() {
        Map<Long, List<String>> categoriasPorPerfumeria = categoriaRepository.buscarParaSitemap().stream()
                .collect(groupingBy(CategoriaParaSitemap::getPerfumeriaId,
                        mapping(CategoriaParaSitemap::getSlug, toList())));
        Map<Long, List<SitemapProductoDTO>> productosPorPerfumeria = productoRepository.buscarParaSitemap().stream()
                .collect(groupingBy(ProductoParaSitemap::getPerfumeriaId,
                        mapping(producto -> new SitemapProductoDTO(producto.getSlug(),
                                producto.getActualizadoEn().toLocalDate()), toList())));

        // Una perfumería activa sin productos igual va: su inicio existe y es indexable.
        return perfumeriaRepository.findByActivaTrueOrderBySlugAsc().stream()
                .map(perfumeria -> new SitemapPerfumeriaDTO(
                        perfumeria.getSlug(),
                        categoriasPorPerfumeria.getOrDefault(perfumeria.getId(), List.of()),
                        productosPorPerfumeria.getOrDefault(perfumeria.getId(), List.of())))
                .toList();
    }
}
