package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.dto.PerfumeriaPublicaResponseDTO;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.RecursoNoEncontradoException;
import com.catalogoperfumerias.mapper.PerfumeriaMapper;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.service.ImagenService.ImagenDescartada;
import com.catalogoperfumerias.service.ImagenService.ImagenSubida;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Configuración de la perfumería en el panel y sus datos públicos para el catálogo.
 * No crea ni da de baja perfumerías: eso va por script en el MVP (D-010).
 */
@Service
public class PerfumeriaService {

    /** Carpeta del logo dentro de la de la perfumería en Cloudinary. */
    static final String CARPETA_LOGO = "logo";

    private final PerfumeriaRepository perfumeriaRepository;
    private final PerfumeriaMapper perfumeriaMapper;
    private final ImagenService imagenService;
    private final ApplicationEventPublisher eventos;
    private final CredencialesMercadoPagoService credencialesService;

    public PerfumeriaService(PerfumeriaRepository perfumeriaRepository,
                             PerfumeriaMapper perfumeriaMapper,
                             ImagenService imagenService,
                             ApplicationEventPublisher eventos,
                             CredencialesMercadoPagoService credencialesService) {
        this.perfumeriaRepository = perfumeriaRepository;
        this.perfumeriaMapper = perfumeriaMapper;
        this.imagenService = imagenService;
        this.eventos = eventos;
        this.credencialesService = credencialesService;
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

    /**
     * Sube el logo y reemplaza el anterior, que se borra de Cloudinary cuando se confirma la transacción
     * (mismo flujo que la imagen de un producto, D-003). Siempre el de la perfumería del usuario (D-021).
     */
    @Transactional
    public PerfumeriaConfiguracionResponseDTO cambiarLogo(MultipartFile archivo, Long perfumeriaId) {
        Perfumeria perfumeria = buscar(perfumeriaId);
        String anterior = perfumeria.getLogoId();
        ImagenSubida subida = imagenService.subir(archivo, perfumeriaId, CARPETA_LOGO);
        perfumeria.setLogoUrl(subida.url());
        perfumeria.setLogoId(subida.id());
        descartarImagen(anterior);
        return perfumeriaMapper.aConfiguracion(perfumeria);
    }

    /** Sin logo, el catálogo muestra el nombre. Quitarlo dos veces no es un error. */
    @Transactional
    public PerfumeriaConfiguracionResponseDTO quitarLogo(Long perfumeriaId) {
        Perfumeria perfumeria = buscar(perfumeriaId);
        descartarImagen(perfumeria.getLogoId());
        perfumeria.setLogoUrl(null);
        perfumeria.setLogoId(null);
        return perfumeriaMapper.aConfiguracion(perfumeria);
    }

    /**
     * Catálogo público (D-004): inexistente o inactiva dan el mismo 404.
     * Dice si cobra con Mercado Pago, para mostrar u ocultar los botones de compra (D-036).
     */
    @Transactional(readOnly = true)
    public PerfumeriaPublicaResponseDTO obtenerPublica(String slug) {
        Perfumeria perfumeria = buscarPublica(slug);
        return perfumeriaMapper.aPublica(perfumeria, credencialesService.pagosHabilitados(perfumeria.getId()));
    }

    /**
     * Id de la perfumería del slug de la URL, para los services del catálogo público (productos, categorías,
     * marcas), que trabajan con el id (D-021). Misma regla y mismo 404 que obtenerPublica.
     */
    @Transactional(readOnly = true)
    public Long obtenerIdPublico(String slug) {
        return buscarPublica(slug).getId();
    }

    /** ImagenService la borra recién cuando se confirma la transacción (ImagenService.alDescartarse). */
    private void descartarImagen(String imagenId) {
        if (imagenId != null) {
            eventos.publishEvent(new ImagenDescartada(imagenId));
        }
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
