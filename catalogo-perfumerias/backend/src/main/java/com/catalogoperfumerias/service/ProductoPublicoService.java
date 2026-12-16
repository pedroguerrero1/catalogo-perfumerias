package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.FiltroCatalogoDTO;
import com.catalogoperfumerias.dto.ProductoPublicoResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.ProductoMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.ProductoSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Productos del catálogo público (D-004): sin login, la perfumería sale del slug de la URL.
 * Va separado de ProductoService (panel) porque las reglas son otras: solo productos activos
 * de perfumerías activas, y sin datos internos como el stock exacto (D-031).
 */
@Service
public class ProductoPublicoService {

    private final PerfumeriaRepository perfumeriaRepository;
    private final ProductoRepository productoRepository;
    private final ProductoMapper productoMapper;

    public ProductoPublicoService(PerfumeriaRepository perfumeriaRepository,
                                  ProductoRepository productoRepository,
                                  ProductoMapper productoMapper) {
        this.perfumeriaRepository = perfumeriaRepository;
        this.productoRepository = productoRepository;
        this.productoMapper = productoMapper;
    }

    /** Listado con filtros opcionales. Página y orden los arma el controller (D-025). */
    @Transactional(readOnly = true)
    public Page<ProductoPublicoResponseDTO> listar(String slugPerfumeria, FiltroCatalogoDTO filtro,
                                                   Pageable pageable) {
        Long perfumeriaId = buscarPerfumeria(slugPerfumeria).getId();
        return productoRepository.findAll(ProductoSpecifications.catalogoPublico(perfumeriaId, filtro), pageable)
                .map(productoMapper::aPublico);
    }

    /**
     * Detalle por slug. Inexistente, inactivo o de otra perfumería dan el mismo 404: el slug se busca
     * solo dentro de la perfumería de la URL, así dos perfumerías pueden tener el mismo slug (D-014).
     */
    @Transactional(readOnly = true)
    public ProductoPublicoResponseDTO obtener(String slugPerfumeria, String slugProducto) {
        Long perfumeriaId = buscarPerfumeria(slugPerfumeria).getId();
        return productoRepository.findByPerfumeriaIdAndSlugAndActivoTrue(perfumeriaId, slugProducto)
                .map(productoMapper::aPublico)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado: " + slugProducto));
    }

    /** Inexistente o inactiva: el mismo 404 que da PerfumeriaService.obtenerPublica. */
    private Perfumeria buscarPerfumeria(String slug) {
        return perfumeriaRepository.findBySlugAndActivaTrue(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Perfumería no encontrada: " + slug));
    }
}
