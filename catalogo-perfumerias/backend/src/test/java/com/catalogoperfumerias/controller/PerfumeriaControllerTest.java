package com.catalogoperfumerias.controller;

import com.catalogoperfumerias.dto.PerfumeriaConfiguracionRequestDTO;
import com.catalogoperfumerias.dto.PerfumeriaConfiguracionResponseDTO;
import com.catalogoperfumerias.security.SeguridadDePrueba;
import com.catalogoperfumerias.security.UsuarioDePrueba;
import com.catalogoperfumerias.service.PerfumeriaService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Configuración de la perfumería en el panel. El service está mockeado (tiene sus propios tests):
 * acá se prueban la ruta, la validación del formulario, los permisos y que la perfumería salga del usuario.
 */
@WebMvcTest(PerfumeriaController.class)
@SeguridadDePrueba
class PerfumeriaControllerTest {

    private static final String URL = "/api/admin/perfumeria";
    private static final Long PERFUMERIA_ID = 1L;

    private static final String BODY_VALIDO = """
            {
              "nombre": "Lumière",
              "descripcion": "Perfumes importados",
              "colorPrincipal": "#1A2B3C",
              "whatsapp": "5491122334455",
              "instagram": "lumiere.perfumes",
              "direccion": "Av. Siempre Viva 742",
              "emailContacto": "hola@lumiere.test",
              "seoTitulo": "Lumière | Perfumes importados",
              "seoDescripcion": "Perfumes originales con envío"
            }
            """;

    private static final PerfumeriaConfiguracionRequestDTO REQUEST_VALIDO = new PerfumeriaConfiguracionRequestDTO(
            "Lumière", "Perfumes importados", "#1A2B3C", "5491122334455", "lumiere.perfumes",
            "Av. Siempre Viva 742", "hola@lumiere.test",
            "Lumière | Perfumes importados", "Perfumes originales con envío");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PerfumeriaService perfumeriaService;

    @Test
    void obtenerDevuelveLaConfiguracionDeLaPerfumeriaDelUsuario() throws Exception {
        given(perfumeriaService.obtenerConfiguracion(PERFUMERIA_ID)).willReturn(configuracion());

        mockMvc.perform(get(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("lumiere"))
                .andExpect(jsonPath("$.nombre").value("Lumière"));
    }

    @Nested
    class Actualizar {

        @Test
        void responde200ConLaConfiguracionGuardada() throws Exception {
            given(perfumeriaService.actualizarConfiguracion(REQUEST_VALIDO, PERFUMERIA_ID))
                    .willReturn(configuracion());

            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(BODY_VALIDO))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Lumière"));
        }

        @Test
        void ignoraPerfumeriaSlugYActivaEnviadosEnElBody() throws Exception {
            // Ni otra perfumería, ni cambiar el slug (D-004), ni darse de baja (D-010): esos campos no existen en el DTO.
            given(perfumeriaService.actualizarConfiguracion(any(), anyLong())).willReturn(configuracion());

            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "nombre": "Lumière",
                                      "perfumeriaId": 2,
                                      "id": 2,
                                      "slug": "otra",
                                      "activa": false
                                    }
                                    """))
                    .andExpect(status().isOk());

            verify(perfumeriaService).actualizarConfiguracion(
                    new PerfumeriaConfiguracionRequestDTO("Lumière", null, null, null, null, null, null, null, null),
                    PERFUMERIA_ID);
        }

        @Test
        void aceptaCamposOpcionalesVaciosParaBorrarlos() throws Exception {
            // "" pasa los patrones a propósito: es como el admin vacía un campo desde el formulario.
            given(perfumeriaService.actualizarConfiguracion(any(), anyLong())).willReturn(configuracion());

            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "nombre": "Lumière",
                                      "colorPrincipal": "",
                                      "whatsapp": "",
                                      "instagram": "",
                                      "emailContacto": ""
                                    }
                                    """))
                    .andExpect(status().isOk());
        }

        @Test
        void sinLosCamposObligatoriosResponde400ConCadaError() throws Exception {
            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nombre": " "}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"));

            verifyNoInteractions(perfumeriaService);
        }

        @Test
        void conFormatosInvalidosResponde400ConCadaError() throws Exception {
            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "nombre": "Lumière",
                                      "colorPrincipal": "rojo",
                                      "whatsapp": "+54 9 11 2233-4455",
                                      "instagram": "@lumiere",
                                      "emailContacto": "no-es-un-email"
                                    }
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.colorPrincipal").value("El color tiene que tener el formato #RRGGBB"))
                    .andExpect(jsonPath("$.errores.whatsapp")
                            .value("El WhatsApp tiene que tener solo números, con código de país"))
                    .andExpect(jsonPath("$.errores.instagram")
                            .value("El Instagram tiene que ser solo el usuario, sin @ ni URL"))
                    .andExpect(jsonPath("$.errores.emailContacto").value("El email de contacto no es válido"));

            verifyNoInteractions(perfumeriaService);
        }

        @Test
        void conTextosSeoDemasiadoLargosResponde400() throws Exception {
            String body = """
                    {
                      "nombre": "Lumière",
                      "seoTitulo": "%s",
                      "seoDescripcion": "%s"
                    }
                    """.formatted("a".repeat(71), "a".repeat(161));

            mockMvc.perform(put(URL).with(UsuarioDePrueba.admin(PERFUMERIA_ID))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.seoTitulo").value("El título SEO no puede superar los 70 caracteres"))
                    .andExpect(jsonPath("$.errores.seoDescripcion")
                            .value("La descripción SEO no puede superar los 160 caracteres"));
        }
    }

    @Test
    void sinAutenticarResponde401SinLlamarAlService() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(perfumeriaService);
    }

    @Nested
    class Logo {

        private final MockMultipartFile logo = new MockMultipartFile("archivo", "logo.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G'});

        @Test
        void subirResponde200ConLaConfiguracionDeLaPerfumeriaDelUsuario() throws Exception {
            given(perfumeriaService.cambiarLogo(any(), eq(PERFUMERIA_ID))).willReturn(configuracion());

            mockMvc.perform(multipart(URL + "/logo").file(logo).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.slug").value("lumiere"));

            verify(perfumeriaService).cambiarLogo(any(), eq(PERFUMERIA_ID));
        }

        @Test
        void sinLaParteArchivoResponde400SinLlamarAlService() throws Exception {
            MockMultipartFile otraParte = new MockMultipartFile("logo", "logo.png", "image/png", new byte[]{1});

            mockMvc.perform(multipart(URL + "/logo").file(otraParte).with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Elegí una imagen para subir"));

            verifyNoInteractions(perfumeriaService);
        }

        @Test
        void quitarResponde200ConLaConfiguracion() throws Exception {
            given(perfumeriaService.quitarLogo(PERFUMERIA_ID)).willReturn(configuracion());

            mockMvc.perform(delete(URL + "/logo").with(UsuarioDePrueba.admin(PERFUMERIA_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.logoUrl").isEmpty());
        }

        @Test
        void sinAutenticarNoPuedeSubirUnLogo() throws Exception {
            mockMvc.perform(multipart(URL + "/logo").file(logo))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(perfumeriaService);
        }
    }

    @Test
    void sinRolAdminResponde403SinLlamarAlService() throws Exception {
        mockMvc.perform(put(URL).with(UsuarioDePrueba.sinRol(PERFUMERIA_ID))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY_VALIDO))
                .andExpect(status().isForbidden());

        verifyNoInteractions(perfumeriaService);
    }

    private static PerfumeriaConfiguracionResponseDTO configuracion() {
        return new PerfumeriaConfiguracionResponseDTO(1L, "lumiere", "Lumière", "Perfumes importados", null,
                "#1A2B3C", "5491122334455", "lumiere.perfumes", "Av. Siempre Viva 742", "hola@lumiere.test",
                "Lumière | Perfumes importados",
                "Perfumes originales con envío");
    }
}
