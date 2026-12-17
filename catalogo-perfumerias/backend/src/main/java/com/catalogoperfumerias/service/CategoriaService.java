package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CategoriaRequestDTO;
import com.catalogoperfumerias.dto.CategoriaResponseDTO;
import com.catalogoperfumerias.entity.Categoria;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.CategoriaMapper;
import com.catalogoperfumerias.repository.CategoriaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD de categorías del panel. Mismo patrón que MarcaService (perfumería por parámetro, D-021),
 * más el slug: se genera al crear y no cambia al editar (D-014).
 */
@Service
public class CategoriaService {

    /** Largo de categorias.slug en la V1. */
    static final int LARGO_MAXIMO_SLUG = 90;

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final PerfumeriaRepository perfumeriaRepository;
    private final CategoriaMapper categoriaMapper;

    public CategoriaService(CategoriaRepository categoriaRepository,
                            ProductoRepository productoRepository,
                            PerfumeriaRepository perfumeriaRepository,
                            CategoriaMapper categoriaMapper) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.perfumeriaRepository = perfumeriaRepository;
        this.categoriaMapper = categoriaMapper;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> listar(Long perfumeriaId) {
        return categoriaRepository.findByPerfumeriaIdOrderByNombreAsc(perfumeriaId).stream()
                .map(categoriaMapper::aResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponseDTO obtener(Long id, Long perfumeriaId) {
        return categoriaMapper.aResponse(buscar(id, perfumeriaId));
    }

    @Transactional
    public CategoriaResponseDTO crear(CategoriaRequestDTO request, Long perfumeriaId) {
        String nombre = request.nombre().strip();
        if (categoriaRepository.existsByPerfumeriaIdAndNombre(perfumeriaId, nombre)) {
            throw new ConflictoException("Ya existe una categoría con el nombre " + nombre);
        }
        Categoria categoria = new Categoria();
        categoria.setPerfumeria(perfumeriaRepository.getReferenceById(perfumeriaId));
        categoriaMapper.actualizar(categoria, request);
        // Aunque los nombres no se repiten, dos nombres distintos pueden dar el mismo slug
        // ("Body Splash" y "Body-Splash"), o el slug viejo de una categoría renombrada puede seguir en uso.
        categoria.setSlug(GeneradorSlug.generarUnico(nombre, LARGO_MAXIMO_SLUG,
                slug -> categoriaRepository.existsByPerfumeriaIdAndSlug(perfumeriaId, slug)));
        return categoriaMapper.aResponse(categoriaRepository.save(categoria));
    }

    /** Cambia nombre y descripción. El slug queda igual para no romper la URL indexada (D-014). */
    @Transactional
    public CategoriaResponseDTO actualizar(Long id, CategoriaRequestDTO request, Long perfumeriaId) {
        Categoria categoria = buscar(id, perfumeriaId);
        String nombre = request.nombre().strip();
        if (categoriaRepository.existsByPerfumeriaIdAndNombreAndIdNot(perfumeriaId, nombre, id)) {
            throw new ConflictoException("Ya existe una categoría con el nombre " + nombre);
        }
        categoriaMapper.actualizar(categoria, request);
        return categoriaMapper.aResponse(categoria);
    }

    @Transactional
    public void eliminar(Long id, Long perfumeriaId) {
        Categoria categoria = buscar(id, perfumeriaId);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar la categoría porque tiene productos asignados");
        }
        categoriaRepository.delete(categoria);
    }

    /** Vacío si no existe o si es de otra perfumería: en los dos casos 404 (D-013). */
    private Categoria buscar(Long id, Long perfumeriaId) {
        return categoriaRepository.findByIdAndPerfumeriaId(id, perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría", id));
    }
}
