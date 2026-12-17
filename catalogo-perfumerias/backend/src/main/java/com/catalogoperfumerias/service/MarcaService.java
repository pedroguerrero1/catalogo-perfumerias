package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.MarcaRequestDTO;
import com.catalogoperfumerias.dto.MarcaResponseDTO;
import com.catalogoperfumerias.entity.Marca;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.MarcaMapper;
import com.catalogoperfumerias.repository.MarcaRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD de marcas del panel. Cada método recibe la perfumería del usuario autenticado (D-021)
 * y nunca toca marcas de otra perfumería.
 */
@Service
public class MarcaService {

    private final MarcaRepository marcaRepository;
    private final ProductoRepository productoRepository;
    private final PerfumeriaRepository perfumeriaRepository;
    private final MarcaMapper marcaMapper;

    public MarcaService(MarcaRepository marcaRepository,
                        ProductoRepository productoRepository,
                        PerfumeriaRepository perfumeriaRepository,
                        MarcaMapper marcaMapper) {
        this.marcaRepository = marcaRepository;
        this.productoRepository = productoRepository;
        this.perfumeriaRepository = perfumeriaRepository;
        this.marcaMapper = marcaMapper;
    }

    @Transactional(readOnly = true)
    public List<MarcaResponseDTO> listar(Long perfumeriaId) {
        return marcaRepository.findByPerfumeriaIdOrderByNombreAsc(perfumeriaId).stream()
                .map(marcaMapper::aResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MarcaResponseDTO obtener(Long id, Long perfumeriaId) {
        return marcaMapper.aResponse(buscar(id, perfumeriaId));
    }

    @Transactional
    public MarcaResponseDTO crear(MarcaRequestDTO request, Long perfumeriaId) {
        String nombre = request.nombre().strip();
        if (marcaRepository.existsByPerfumeriaIdAndNombre(perfumeriaId, nombre)) {
            throw new ConflictoException("Ya existe una marca con el nombre " + nombre);
        }
        Marca marca = new Marca();
        // getReferenceById no consulta la base: solo hace falta el id para la FK.
        marca.setPerfumeria(perfumeriaRepository.getReferenceById(perfumeriaId));
        marcaMapper.actualizar(marca, request);
        return marcaMapper.aResponse(marcaRepository.save(marca));
    }

    @Transactional
    public MarcaResponseDTO actualizar(Long id, MarcaRequestDTO request, Long perfumeriaId) {
        Marca marca = buscar(id, perfumeriaId);
        String nombre = request.nombre().strip();
        // IdNot: guardar la marca con su mismo nombre no es un conflicto.
        if (marcaRepository.existsByPerfumeriaIdAndNombreAndIdNot(perfumeriaId, nombre, id)) {
            throw new ConflictoException("Ya existe una marca con el nombre " + nombre);
        }
        marcaMapper.actualizar(marca, request);
        // Sin save: la entidad está dentro de la transacción y Hibernate guarda el cambio al terminar.
        return marcaMapper.aResponse(marca);
    }

    @Transactional
    public void eliminar(Long id, Long perfumeriaId) {
        Marca marca = buscar(id, perfumeriaId);
        if (productoRepository.existsByMarcaId(id)) {
            throw new ConflictoException("No se puede eliminar la marca porque tiene productos asignados");
        }
        marcaRepository.delete(marca);
    }

    /** Vacío si no existe o si es de otra perfumería: en los dos casos 404 (D-013). */
    private Marca buscar(Long id, Long perfumeriaId) {
        return marcaRepository.findByIdAndPerfumeriaId(id, perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Marca", id));
    }
}
