package com.catalogoperfumerias.service;

import com.catalogoperfumerias.dto.CredencialesMercadoPagoRequestDTO;
import com.catalogoperfumerias.dto.CredencialesMercadoPagoResponseDTO;
import com.catalogoperfumerias.entity.CredencialesMercadoPago;
import com.catalogoperfumerias.entity.Perfumeria;
import com.catalogoperfumerias.exception.DatosInvalidosException;
import com.catalogoperfumerias.mapper.CredencialesMercadoPagoMapper;
import com.catalogoperfumerias.repository.CredencialesMercadoPagoRepository;
import com.catalogoperfumerias.repository.PerfumeriaRepository;
import com.catalogoperfumerias.security.CifradorCredenciales;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Credenciales de Mercado Pago de cada perfumería (D-018): las carga el admin desde el panel y se guardan cifradas.
 * Acá está el único lugar que cifra y descifra un token. Descifrado, solo sale en ParaCobrar, rumbo a ClienteMercadoPago.
 */
@Service
public class CredencialesMercadoPagoService {

    /**
     * El access token descifrado, para llamar a Mercado Pago. toString lo oculta: si alguien loguea el record
     * por error (o aparece en un mensaje de excepción), el token no queda escrito.
     */
    public record ParaCobrar(String accessToken) {

        @Override
        public String toString() {
            return "ParaCobrar[accessToken=***]";
        }
    }

    /**
     * Lo que necesita el webhook (D-038): el secreto para validar la firma y el token para consultar el pago.
     * Descifrados, con toString oculto por lo mismo que ParaCobrar.
     */
    public record ParaWebhook(String accessToken, String webhookSecret) {

        @Override
        public String toString() {
            return "ParaWebhook[accessToken=***, webhookSecret=***]";
        }
    }

    private final CredencialesMercadoPagoRepository credencialesRepository;
    private final PerfumeriaRepository perfumeriaRepository;
    private final CredencialesMercadoPagoMapper mapper;
    private final CifradorCredenciales cifrador;

    public CredencialesMercadoPagoService(CredencialesMercadoPagoRepository credencialesRepository,
                                          PerfumeriaRepository perfumeriaRepository,
                                          CredencialesMercadoPagoMapper mapper,
                                          CifradorCredenciales cifrador) {
        this.credencialesRepository = credencialesRepository;
        this.perfumeriaRepository = perfumeriaRepository;
        this.mapper = mapper;
        this.cifrador = cifrador;
    }

    /** Panel: las de la perfumería del usuario (D-021). Sin cargar todavía no es un 404: es "sin configurar". */
    @Transactional(readOnly = true)
    public CredencialesMercadoPagoResponseDTO obtener(Long perfumeriaId) {
        return credencialesRepository.findByPerfumeriaId(perfumeriaId)
                .map(mapper::aResponse)
                .orElseGet(CredencialesMercadoPagoResponseDTO::sinConfigurar);
    }

    /**
     * Crea o actualiza las credenciales de la perfumería del usuario. La primera vez el token y el secreto
     * son obligatorios; después, uno vacío conserva el guardado (el admin no lo ve, no podría volver a escribirlo).
     */
    @Transactional
    public CredencialesMercadoPagoResponseDTO guardar(CredencialesMercadoPagoRequestDTO request, Long perfumeriaId) {
        CredencialesMercadoPago credenciales = credencialesRepository.findByPerfumeriaId(perfumeriaId)
                .orElseGet(() -> nuevas(perfumeriaId));
        boolean primeraVez = credenciales.getId() == null;

        String accessToken = textoONull(request.accessToken());
        String webhookSecret = textoONull(request.webhookSecret());
        if (primeraVez && accessToken == null) {
            throw new DatosInvalidosException("accessToken", "El access token es obligatorio");
        }
        if (primeraVez && webhookSecret == null) {
            throw new DatosInvalidosException("webhookSecret", "El secreto del webhook es obligatorio");
        }

        if (accessToken != null) {
            credenciales.setAccessTokenCifrado(cifrador.cifrar(accessToken));
        }
        if (webhookSecret != null) {
            credenciales.setWebhookSecretCifrado(cifrador.cifrar(webhookSecret));
        }
        credenciales.setModo(request.modo());
        credenciales.setActivo(request.activo());
        return mapper.aResponse(credencialesRepository.save(credenciales));
    }

    /**
     * Catálogo público (D-036): con credenciales cargadas y activas se muestran los botones de compra.
     * La perfumería pública y la creación de pedidos lo usan para saber si la perfumería puede cobrar.
     * paraCobrar aplica la misma regla (cargadas y activas) y además descifra el token.
     */
    @Transactional(readOnly = true)
    public boolean pagosHabilitados(Long perfumeriaId) {
        return credencialesRepository.existsByPerfumeriaIdAndActivoTrue(perfumeriaId);
    }

    /**
     * Para cobrar: el token descifrado, solo si las credenciales están activas (la misma regla que pagosHabilitados).
     * Vacío si la perfumería no tiene pagos habilitados: quien llama decide la respuesta (409 al pagar un pedido).
     */
    @Transactional(readOnly = true)
    public Optional<ParaCobrar> paraCobrar(Long perfumeriaId) {
        return credencialesRepository.findByPerfumeriaId(perfumeriaId)
                .filter(CredencialesMercadoPago::isActivo)
                .map(credenciales -> new ParaCobrar(cifrador.descifrar(credenciales.getAccessTokenCifrado())));
    }

    /**
     * Para el webhook: el secreto y el token descifrados, estén activas o no. Desactivar los pagos oculta los botones
     * de compra, pero los pagos que ya empezaron siguen avisando (un aprobado tardío, un reembolso, un contracargo)
     * y tienen que procesarse. Vacío si la perfumería nunca cargó credenciales: el webhook responde 200 sin procesar.
     */
    @Transactional(readOnly = true)
    public Optional<ParaWebhook> paraWebhook(Long perfumeriaId) {
        return credencialesRepository.findByPerfumeriaId(perfumeriaId)
                .map(credenciales -> new ParaWebhook(
                        cifrador.descifrar(credenciales.getAccessTokenCifrado()),
                        cifrador.descifrar(credenciales.getWebhookSecretCifrado())));
    }

    /** getReferenceById no consulta la base: el id es el de la perfumería del usuario, que existe. */
    private CredencialesMercadoPago nuevas(Long perfumeriaId) {
        Perfumeria perfumeria = perfumeriaRepository.getReferenceById(perfumeriaId);
        CredencialesMercadoPago credenciales = new CredencialesMercadoPago();
        credenciales.setPerfumeria(perfumeria);
        return credenciales;
    }

    /** Sin espacios de más: al copiar el token del panel de Mercado Pago es fácil arrastrar uno. */
    private static String textoONull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
