package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.MarcaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Categorías y marcas del catálogo público: el menú, las opciones de los filtros y la página de categoría.
 * Sin login: la perfumería sale del slug de la URL (D-004). Las del panel siguen en CategoriaService y MarcaService.
 */
@Service
public class CatalogoPublicoService {

    private final PerfumeriaService perfumeriaService;
    private final CategoriaRepository categoriaRepository;
    private final MarcaRepository marcaRepository;
    private final CategoriaMapper categoriaMapper;
    private final MarcaMapper marcaMapper;

    public CatalogoPublicoService(PerfumeriaService perfumeriaService,
                                  CategoriaRepository categoriaRepository,
                                  MarcaRepository marcaRepository,
                                  CategoriaMapper categoriaMapper,
                                  MarcaMapper marcaMapper) {
        this.perfumeriaService = perfumeriaService;
        this.categoriaRepository = categoriaRepository;
        this.marcaRepository = marcaRepository;
        this.categoriaMapper = categoriaMapper;
        this.marcaMapper = marcaMapper;
    }

    /** Solo las que tienen algún producto activo: el menú no lleva a listados vacíos. */
    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> listarCategorias(String slugPerfumeria) {
        return categoriaRepository.buscarConProductosActivos(perfumeriaService.obtenerIdPublico(slugPerfumeria)).stream()
                .map(categoriaMapper::aResponse)
                .toList();
    }

    /**
     * Página de categoría por slug. Una categoría sin productos activos igual se devuelve: su URL puede estar
     * compartida o indexada, y es mejor mostrarla vacía que dar 404 hasta que vuelva a tener stock.
     */
    @Transactional(readOnly = true)
    public CategoriaResponseDTO obtenerCategoria(String slugPerfumeria, String slugCategoria) {
        return categoriaRepository.findByPerfumeriaIdAndSlug(perfumeriaService.obtenerIdPublico(slugPerfumeria), slugCategoria)
                .map(categoriaMapper::aResponse)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada: " + slugCategoria));
    }

    @Transactional(readOnly = true)
    public List<MarcaResponseDTO> listarMarcas(String slugPerfumeria) {
        return marcaRepository.buscarConProductosActivos(perfumeriaService.obtenerIdPublico(slugPerfumeria)).stream()
                .map(marcaMapper::aResponse)
                .toList();
    }
}
