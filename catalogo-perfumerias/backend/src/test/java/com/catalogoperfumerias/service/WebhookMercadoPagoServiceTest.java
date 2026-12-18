package com.catalogoperfumerias.service;

import com.catalogoperfumerias.entity.EstadoPago;
import com.catalogoperfumerias.exception.FirmaWebhookInvalidaException;
import com.catalogoperfumerias.exception.ServicioPagosException;
import com.catalogoperfumerias.service.ClienteMercadoPago.PagoMercadoPago;
import com.catalogoperfumerias.service.CredencialesMercadoPagoService.ParaWebhook;
import com.catalogoperfumerias.service.WebhookMercadoPagoService.AvisoWebhook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de WebhookMercadoPagoService: qué avisos llegan a registrarse y cuáles se descartan o fallan
 * (D-038). Credenciales, validador, ClienteMercadoPago y RegistroPagoService mockeados: el validador real se prueba
 * en ValidadorFirmaWebhookTest y el registro en RegistroPagoServiceTest.
 */
@ExtendWith(MockitoExtension.class)
class WebhookMercadoPagoServiceTest {

    private static final Long PERFUMERIA_A = 1L;
    private static final Long PERFUMERIA_B = 2L;
    private static final String TOKEN_A = "APP_USR-token-de-lumiere";
    private static final String SECRETO_A = "secreto-de-lumiere";
    private static final String FIRMA = "ts=1765981800,v1=abc";
    private static final String ID_SOLICITUD = "solicitud-1";
    private static final AvisoWebhook AVISO_DE_PAGO = new AvisoWebhook(FIRMA, ID_SOLICITUD, "123456789", "payment");
    private static final PagoMercadoPago PAGO = new PagoMercadoPago("123456789", EstadoPago.APROBADO, "accredited",
            new BigDecimal("301001.00"), "visa", null, "K7MQ4XHT2P");

    @Mock
    private CredencialesMercadoPagoService credencialesService;

    @Mock
    private ValidadorFirmaWebhook validadorFirma;

    @Mock
    private ClienteMercadoPago clienteMercadoPago;

    @Mock
    private RegistroPagoService registroPagoService;

    private WebhookMercadoPagoService servicio;

    @BeforeEach
    void crearServicio() {
        servicio = new WebhookMercadoPagoService(credencialesService, validadorFirma, clienteMercadoPago,
                registroPagoService);
    }

    @Test
    void unAvisoValidoConsultaElPagoConElTokenDeLaPerfumeriaYLoRegistra() {
        conCredencialesDeA();
        when(clienteMercadoPago.obtenerPago(123456789L, TOKEN_A)).thenReturn(Optional.of(PAGO));

        servicio.procesar(PERFUMERIA_A, AVISO_DE_PAGO);

        verify(validadorFirma).validar(FIRMA, ID_SOLICITUD, "123456789", SECRETO_A);
        verify(registroPagoService).registrar(PERFUMERIA_A, PAGO);
    }

    @Test
    void conLaFirmaInvalidaNoConsultaNiRegistraNada() {
        conCredencialesDeA();
        doThrow(new FirmaWebhookInvalidaException("Firma del webhook inválida: SIGNATURE_MISMATCH"))
                .when(validadorFirma).validar(any(), any(), any(), any());

        assertThatThrownBy(() -> servicio.procesar(PERFUMERIA_A, AVISO_DE_PAGO))
                .isInstanceOf(FirmaWebhookInvalidaException.class);
        verifyNoInteractions(clienteMercadoPago, registroPagoService);
    }

    @Test
    void unaPerfumeriaSinCredencialesSeDescartaSinValidarNiConsultar() {
        when(credencialesService.paraWebhook(PERFUMERIA_B)).thenReturn(Optional.empty());

        servicio.procesar(PERFUMERIA_B, AVISO_DE_PAGO);

        verifyNoInteractions(validadorFirma, clienteMercadoPago, registroPagoService);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"merchant_order", "subscription_preapproval", ""})
    void unAvisoQueNoEsDeUnPagoSeDescartaDespuesDeValidarLaFirma(String tipo) {
        conCredencialesDeA();

        servicio.procesar(PERFUMERIA_A, new AvisoWebhook(FIRMA, ID_SOLICITUD, "123456789", tipo));

        verify(validadorFirma).validar(FIRMA, ID_SOLICITUD, "123456789", SECRETO_A);
        verifyNoInteractions(clienteMercadoPago, registroPagoService);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"abc", "", "12.5"})
    void unDataIdQueNoEsUnIdDePagoSeDescarta(String dataId) {
        conCredencialesDeA();

        servicio.procesar(PERFUMERIA_A, new AvisoWebhook(FIRMA, ID_SOLICITUD, dataId, "payment"));

        verifyNoInteractions(clienteMercadoPago, registroPagoService);
    }

    @Test
    void unPagoQueNoExisteEnLaCuentaDeLaPerfumeriaSeDescarta() {
        // Mercado Pago responde 404 con el token de A: no es un pago de su cuenta.
        conCredencialesDeA();
        when(clienteMercadoPago.obtenerPago(123456789L, TOKEN_A)).thenReturn(Optional.empty());

        servicio.procesar(PERFUMERIA_A, AVISO_DE_PAGO);

        verifyNoInteractions(registroPagoService);
    }

    @Test
    void siMercadoPagoNoRespondeLanzaParaQueReintente() {
        conCredencialesDeA();
        when(clienteMercadoPago.obtenerPago(123456789L, TOKEN_A))
                .thenThrow(new ServicioPagosException("No se pudo conectar con Mercado Pago para consultar el pago",
                        new RuntimeException()));

        assertThatThrownBy(() -> servicio.procesar(PERFUMERIA_A, AVISO_DE_PAGO))
                .isInstanceOf(ServicioPagosException.class);
        verifyNoInteractions(registroPagoService);
    }

    private void conCredencialesDeA() {
        when(credencialesService.paraWebhook(PERFUMERIA_A)).thenReturn(Optional.of(new ParaWebhook(TOKEN_A, SECRETO_A)));
    }
}
