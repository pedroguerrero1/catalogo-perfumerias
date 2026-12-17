package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.CredencialesMercadoPagoRequestDTO;
import com.catalogoperfumerias.dto.CredencialesMercadoPagoResponseDTO;
import com.catalogoperfumerias.entity.ModoMercadoPago;
import com.catalogoperfumerias.exception.DatosInvalidosException;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.security.UsuarioDePrueba;
import com.catalogoperfumerias.service.CredencialesMercadoPagoService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Credenciales de Mercado Pago en el panel. El service está mockeado (tiene sus propios tests):
 * acá se prueban la ruta, la validación, los permisos, que la perfumería salga del usuario
 * y que la respuesta nunca traiga los secretos.
 */
@WebMvcTest(CredencialesMercadoPagoController.class)
@SeguridadDePrueba
class CredencialesMercadoPagoControllerTest {

    private static final String URL = "/api/admin/mercadopago";
    private static final Long PERFUMERIA_ID = 1L;
    private static final CredencialesMercadoPagoResponseDTO CONFIGURADAS =
            new CredencialesMercadoPagoResponseDTO(true, ModoMercadoPago.PRUEBA, true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CredencialesMercadoPagoService credencialesService;

    @Test
    void obtenerDevuelveElEstadoSinLosSecretos() throws Exception {
        given(credencialesService.obtener(PERFUMERIA_ID)).willReturn(CONFIGURADAS);

        mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configurado").value(true))
                .andExpect(jsonPath("$.modo").value("PRUEBA"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.webhookSecret").doesNotExist());
    }

    @Test
    void sinConfigurarDevuelveConfiguradoFalseYModoNulo() throws Exception {
        given(credencialesService.obtener(PERFUMERIA_ID)).willReturn(CredencialesMercadoPagoResponseDTO.sinConfigurar());

        mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configurado").value(false))
                .andExpect(jsonPath("$.modo").isEmpty())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Nested
    class Guardar {

        @Test
        void responde200YUsaLaPerfumeriaDelUsuarioAunqueElBodyTraigaOtra() throws Exception {
            given(credencialesService.guardar(any(), anyLong())).willReturn(CONFIGURADAS);

            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "accessToken": "APP_USR-token",
                                      "webhookSecret": "secreto",
                                      "modo": "PRUEBA",
                                      "activo": true,
                                      "perfumeriaId": 2
                                    }
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.configurado").value(true))
                    .andExpect(jsonPath("$.accessToken").doesNotExist());

            verify(credencialesService).guardar(
                    new CredencialesMercadoPagoRequestDTO("APP_USR-token", "secreto", ModoMercadoPago.PRUEBA, true),
                    PERFUMERIA_ID);
        }

        @Test
        void sinModoNiActivoResponde400ConCadaErrorSinLlamarAlService() throws Exception {
            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"accessToken\": \"APP_USR-token\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.modo").value("El modo es obligatorio"))
                    .andExpect(jsonPath("$.errores.activo").value("Falta indicar si los pagos quedan activos"));

            verifyNoInteractions(credencialesService);
        }

        @Test
        void unTokenDemasiadoLargoResponde400() throws Exception {
            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"accessToken": "%s", "modo": "PRUEBA", "activo": false}
                                    """.formatted("x".repeat(301))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.accessToken")
                            .value("El access token no puede superar los 300 caracteres"));

            verifyNoInteractions(credencialesService);
        }

        @Test
        void unModoInexistenteResponde400() throws Exception {
            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"modo\": \"SANDBOX\", \"activo\": true}"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(credencialesService);
        }

        @Test
        void laPrimeraVezSinTokenResponde400EnEseCampo() throws Exception {
            given(credencialesService.guardar(any(), anyLong()))
                    .willThrow(new DatosInvalidosException("accessToken", "El access token es obligatorio"));

            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"modo\": \"PRUEBA\", \"activo\": true}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.accessToken").value("El access token es obligatorio"));
        }
    }

    @Test
    void sinAutenticarResponde401SinLlamarAlService() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modo\": \"PRUEBA\", \"activo\": true}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(credencialesService);
    }

    @Test
    void sinRolAdminResponde403SinLlamarAlService() throws Exception {
        mockMvc.perform(get(URL).with(UsuarioDePrueba.sinRol(PERFUMERIA_ID)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(credencialesService);
    }
}
