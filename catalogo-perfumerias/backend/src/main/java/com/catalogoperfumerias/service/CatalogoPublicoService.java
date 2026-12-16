package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.MarcaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Categorías y marcas del catálogo público: el menú, las opciones de los filtros y la página de categoría.
 * Sin login: la perfumería sale del slug de la URL (D-004). Las del panel siguen en CategoriaService y MarcaService.
 */
@Service
public class CatalogoPublicoService {

    private final PerfumeriaRepository perfumeriaRepository;
    private final CategoriaRepository categoriaRepository;
    private final MarcaRepository marcaRepository;
    private final CategoriaMapper categoriaMapper;
    private final MarcaMapper marcaMapper;

    public CatalogoPublicoService(PerfumeriaRepository perfumeriaRepository,
                                  CategoriaRepository categoriaRepository,
                                  MarcaRepository marcaRepository,
                                  CategoriaMapper categoriaMapper,
                                  MarcaMapper marcaMapper) {
        this.perfumeriaRepository = perfumeriaRepository;
        this.categoriaRepository = categoriaRepository;
        this.marcaRepository = marcaRepository;
        this.categoriaMapper = categoriaMapper;
        this.marcaMapper = marcaMapper;
    }

    /** Solo las que tienen algún producto activo: el menú no lleva a listados vacíos. */
    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> listarCategorias(String slugPerfumeria) {
        return categoriaRepository.buscarConProductosActivos(buscarPerfumeria(slugPerfumeria).getId()).stream()
                .map(categoriaMapper::aResponse)
                .toList();
    }

    /**
     * Página de categoría por slug. Una categoría sin productos activos igual se devuelve: su URL puede estar
     * compartida o indexada, y es mejor mostrarla vacía que dar 404 hasta que vuelva a tener stock.
     */
    @Transactional(readOnly = true)
    public CategoriaResponseDTO obtenerCategoria(String slugPerfumeria, String slugCategoria) {
        return categoriaRepository.findByPerfumeriaIdAndSlug(buscarPerfumeria(slugPerfumeria).getId(), slugCategoria)
                .map(categoriaMapper::aResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada: " + slugCategoria));
    }

    @Transactional(readOnly = true)
    public List<MarcaResponseDTO> listarMarcas(String slugPerfumeria) {
        return marcaRepository.buscarConProductosActivos(buscarPerfumeria(slugPerfumeria).getId()).stream()
                .map(marcaMapper::aResponse)
                .toList();
    }

    /** Inexistente o inactiva: el mismo 404 que en PerfumeriaService y ProductoPublicoService. */
    private Perfumeria buscarPerfumeria(String slug) {
        return perfumeriaRepository.findBySlugAndActivaTrue(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Perfumería no encontrada: " + slug));
    }
}
