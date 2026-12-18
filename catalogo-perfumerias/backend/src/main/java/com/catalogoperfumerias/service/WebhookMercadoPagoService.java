package com.catalogoperfumerias.service;

import com.catalogoperfumerias.service.ClienteMercadoPago.PagoMercadoPago;
import com.catalogoperfumerias.service.CredencialesMercadoPagoService.ParaWebhook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Un aviso de Mercado Pago al webhook (modelo-datos.md, paso 3; D-038, D-039). Decide qué se responde:
 * - sin credenciales para esa perfumería, aviso que no es de un pago o pago que no existe en su cuenta → nada que
 *   hacer: el controller responde 200 y Mercado Pago no reintenta;
 * - firma inválida → FirmaWebhookInvalidaException (401);
 * - Mercado Pago no responde → ServicioPagosException (502) y Mercado Pago reintenta.
 *
 * Sin transacción: la consulta a Mercado Pago no debe tener una conexión a la base tomada mientras espera.
 * La parte con la base (pedido bloqueado, pago y stock) está en RegistroPagoService, en su propia transacción.
 */
@Service
public class WebhookMercadoPagoService {

    private static final Logger log = LoggerFactory.getLogger(WebhookMercadoPagoService.class);

    /** El único tipo de aviso que se procesa: los demás (planes, suscripciones...) no son de Checkout Pro. */
    static final String TIPO_PAGO = "payment";

    private final CredencialesMercadoPagoService credencialesService;
    private final ValidadorFirmaWebhook validadorFirma;
    private final ClienteMercadoPago clienteMercadoPago;
    private final RegistroPagoService registroPagoService;

    public WebhookMercadoPagoService(CredencialesMercadoPagoService credencialesService,
                                     ValidadorFirmaWebhook validadorFirma,
                                     ClienteMercadoPago clienteMercadoPago,
                                     RegistroPagoService registroPagoService) {
        this.credencialesService = credencialesService;
        this.validadorFirma = validadorFirma;
        this.clienteMercadoPago = clienteMercadoPago;
        this.registroPagoService = registroPagoService;
    }

    /**
     * Lo que trae el aviso y se usa. Del body no se usa nada (D-016): el estado del pago se consulta a la API.
     *
     * @param firma       header x-signature
     * @param idSolicitud header x-request-id (entra en la firma)
     * @param dataId      parámetro data.id de la URL: el id del pago
     * @param tipo        parámetro type de la URL ("payment" para pagos)
     */
    public record AvisoWebhook(String firma, String idSolicitud, String dataId, String tipo) {
    }

    /**
     * @param perfumeriaId la perfumería de la URL del webhook: define qué secreto y qué token se usan (D-018)
     * @throws com.catalogoperfumerias.exception.FirmaWebhookInvalidaException firma ausente o inválida
     * @throws com.catalogoperfumerias.exception.ServicioPagosException       Mercado Pago no respondió
     */
    public void procesar(Long perfumeriaId, AvisoWebhook aviso) {
        Optional<ParaWebhook> encontradas = credencialesService.paraWebhook(perfumeriaId);
        if (encontradas.isEmpty()) {
            // Sin secreto no se puede validar la firma, y sin token no se puede consultar el pago.
            log.warn("Aviso de Mercado Pago para la perfumería {}, que no tiene credenciales: no se procesa", perfumeriaId);
            return;
        }
        ParaWebhook credenciales = encontradas.get();

        // Antes que cualquier otra cosa: sin una firma válida, el aviso no es de Mercado Pago.
        validadorFirma.validar(aviso.firma(), aviso.idSolicitud(), aviso.dataId(), credenciales.webhookSecret());

        if (!TIPO_PAGO.equals(aviso.tipo())) {
            log.info("Aviso de Mercado Pago de tipo {} para la perfumería {}: no se procesa", aviso.tipo(), perfumeriaId);
            return;
        }
        Long idPago = idPago(aviso.dataId());
        if (idPago == null) {
            log.warn("Aviso de pago para la perfumería {} con un data.id que no es un id de pago: {}",
                    perfumeriaId, aviso.dataId());
            return;
        }

        Optional<PagoMercadoPago> pago = clienteMercadoPago.obtenerPago(idPago, credenciales.accessToken());
        if (pago.isEmpty()) {
            log.warn("El pago {} no existe en la cuenta de Mercado Pago de la perfumería {}: no se procesa",
                    idPago, perfumeriaId);
            return;
        }
        registroPagoService.registrar(perfumeriaId, pago.get());
    }

    /** Los ids de pago de Mercado Pago son numéricos. null si falta o no lo es. */
    private static Long idPago(String dataId) {
        if (dataId == null) {
            return null;
        }
        try {
            return Long.valueOf(dataId.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
