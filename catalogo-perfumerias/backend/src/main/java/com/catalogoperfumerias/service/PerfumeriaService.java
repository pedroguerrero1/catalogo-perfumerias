package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Configuración de la perfumería en el panel y sus datos públicos para el catálogo.
 * No crea ni da de baja perfumerías: eso va por script en el MVP (D-010).
 */
@Service
public class PerfumeriaService {

    private final PerfumeriaRepository perfumeriaRepository;
    private final PerfumeriaMapper perfumeriaMapper;

    public PerfumeriaService(PerfumeriaRepository perfumeriaRepository, PerfumeriaMapper perfumeriaMapper) {
        this.perfumeriaRepository = perfumeriaRepository;
        this.perfumeriaMapper = perfumeriaMapper;
    }

    /** Panel: la perfumería del usuario autenticado (D-021). */
    @Transactional(readOnly = true)
    public PerfumeriaConfiguracionResponseDTO obtenerConfiguracion(Long perfumeriaId) {
        return perfumeriaMapper.aConfiguracion(buscar(perfumeriaId));
    }

    @Transactional
    public PerfumeriaConfiguracionResponseDTO actualizarConfiguracion(PerfumeriaConfiguracionRequestDTO request,
                                                                      Long perfumeriaId) {
        Perfumeria perfumeria = buscar(perfumeriaId);
        perfumeriaMapper.actualizar(perfumeria, request);
        return perfumeriaMapper.aConfiguracion(perfumeria);
    }

    /** Catálogo público (D-004): inexistente o inactiva dan el mismo 404. */
    @Transactional(readOnly = true)
    public PerfumeriaPublicaResponseDTO obtenerPublica(String slug) {
        return perfumeriaMapper.aPublica(buscarPublica(slug));
    }

    /**
     * Id de la perfumería del slug de la URL, para los services del catálogo público (productos, categorías,
     * marcas), que trabajan con el id (D-021). Misma regla y mismo 404 que obtenerPublica.
     */
    @Transactional(readOnly = true)
    public Long obtenerIdPublico(String slug) {
        return buscarPublica(slug).getId();
    }

    /** Qué perfumería se ve en el catálogo se decide solo acá: existe y está activa. */
    private Perfumeria buscarPublica(String slug) {
        return perfumeriaRepository.findBySlugAndActivaTrue(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Perfumería no encontrada: " + slug));
    }

    /**
     * Acá findById es correcto: el id es el de la propia perfumería del usuario, no un id que mandó
     * el cliente. Si no existe es un estado inconsistente (usuario sin perfumería), pero se responde igual 404.
     */
    private Perfumeria buscar(Long perfumeriaId) {
        return perfumeriaRepository.findById(perfumeriaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Perfumería", perfumeriaId));
    }
}
