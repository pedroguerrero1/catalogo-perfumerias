package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.TipoProductoRequestDTO;
import com.catalogoperfumerias.dto.TipoProductoResponseDTO;
import com.catalogoperfumerias.entity.TipoProducto;
import com.catalogoperfumerias.exception.ConflictoException;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.TipoProductoMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.repository.ProductoRepository;
import com.catalogoperfumerias.repository.TipoProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * CRUD de tipos de producto del panel. Mismo patrón que MarcaService: cada método recibe
 * la perfumería del usuario autenticado (D-021) y nunca toca tipos de otra perfumería.
 */
@Service
public class TipoProductoService {

    private final TipoProductoRepository tipoProductoRepository;
    private final ProductoRepository productoRepository;
    private final PerfumeriaRepository perfumeriaRepository;
    private final TipoProductoMapper tipoProductoMapper;

    public TipoProductoService(TipoProductoRepository tipoProductoRepository,
                               ProductoRepository productoRepository,
                               PerfumeriaRepository perfumeriaRepository,
                               TipoProductoMapper tipoProductoMapper) {
        this.tipoProductoRepository = tipoProductoRepository;
        this.productoRepository = productoRepository;
        this.perfumeriaRepository = perfumeriaRepository;
        this.tipoProductoMapper = tipoProductoMapper;
    }

    @Transactional(readOnly = true)
    public List<TipoProductoResponseDTO> listar(Long perfumeriaId) {
        return tipoProductoRepository.findByPerfumeriaIdOrderByNombreAsc(perfumeriaId).stream()
                .map(tipoProductoMapper::aResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TipoProductoResponseDTO obtener(Long id, Long perfumeriaId) {
        return tipoProductoMapper.aResponse(buscar(id, perfumeriaId));
    }

    @Transactional
    public TipoProductoResponseDTO crear(TipoProductoRequestDTO request, Long perfumeriaId) {
        String nombre = request.nombre().strip();
        if (tipoProductoRepository.existsByPerfumeriaIdAndNombre(perfumeriaId, nombre)) {
            throw new ConflictoException("Ya existe un tipo de producto con el nombre " + nombre);
        }
        TipoProducto tipo = new TipoProducto();
        tipo.setPerfumeria(perfumeriaRepository.getReferenceById(perfumeriaId));
        tipoProductoMapper.actualizar(tipo, request);
        return tipoProductoMapper.aResponse(tipoProductoRepository.save(tipo));
    }

    @Transactional
    public TipoProductoResponseDTO actualizar(Long id, TipoProductoRequestDTO request, Long perfumeriaId) {
        TipoProducto tipo = buscar(id, perfumeriaId);
        String nombre = request.nombre().strip();
        if (tipoProductoRepository.existsByPerfumeriaIdAndNombreAndIdNot(perfumeriaId, nombre, id)) {
            throw new ConflictoException("Ya existe un tipo de producto con el nombre " + nombre);
        }
        tipoProductoMapper.actualizar(tipo, request);
        return tipoProductoMapper.aResponse(tipo);
    }

    @Transactional
    public void eliminar(Long id, Long perfumeriaId) {
        TipoProducto tipo = buscar(id, perfumeriaId);
        if (productoRepository.existsByTipoProductoId(id)) {
            throw new ConflictoException("No se puede eliminar el tipo de producto porque tiene productos asignados");
        }
        tipoProductoRepository.delete(tipo);
    }

    /** Vacío si no existe o si es de otra perfumería: en los dos casos 404 (D-013). */
    private TipoProducto buscar(Long id, Long perfumeriaId) {
        return tipoProductoRepository.findByIdAndPerfumeriaId(id, perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Tipo de producto", id));
    }
}
