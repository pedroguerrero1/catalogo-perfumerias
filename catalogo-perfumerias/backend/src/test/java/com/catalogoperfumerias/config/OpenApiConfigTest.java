package com.catalogoperfumerias.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Documento OpenAPI con springdoc prendido, como en el perfil dev (D-026).
 * Contexto completo: springdoc no se carga en @WebMvcTest y lo que se prueba es cómo lee los controllers reales.
 */
@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiConfigTest {

    private static final String DOCS = "/v3/api-docs";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void elDocumentoSeVeSinTokenConLosDatosGenerales() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API del catálogo de perfumerías"))
                .andExpect(jsonPath("$.components.securitySchemes.jwt.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.jwt.bearerFormat").value("JWT"));
    }

    @Test
    void lasOperacionesDelPanelPidenJwtYLasPublicasNo() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.paths['/api/admin/marcas'].get.security[0].jwt").isArray())
                .andExpect(jsonPath("$.paths['/api/admin/productos/{id}'].delete.security[0].jwt").isArray())
                .andExpect(jsonPath("$.paths['/api/publico/{slug}'].get.security").doesNotExist());
    }

    @Test
    void lasAltasDocumentan201YLasBajas204() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.paths['/api/admin/marcas'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/admin/marcas'].post.responses['200']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/admin/marcas/{id}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/admin/marcas/{id}'].delete.responses['200']").doesNotExist())
                // El PUT declara su 409: el 200 tiene que seguir estando, con el DTO de respuesta.
                .andExpect(jsonPath("$.paths['/api/admin/marcas/{id}'].put.responses['200'].content['application/json']")
                        .exists());
    }

    @Test
    void losErroresUsanElFormatoProblemDetail() throws Exception {
        String error = "$.paths['/api/admin/marcas/{id}'].delete.responses['%s'].content['application/problem+json'].schema.$ref";
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.components.schemas.Error.properties.errores").exists())
                // Los que agrega OpenApiConfig por la ruta...
                .andExpect(jsonPath(error.formatted("401")).value("#/components/schemas/Error"))
                .andExpect(jsonPath(error.formatted("404")).value("#/components/schemas/Error"))
                // ...y el 409 declarado en el controller.
                .andExpect(jsonPath(error.formatted("409")).value("#/components/schemas/Error"));
    }

    @Test
    void lasOperacionesPublicasNoDocumentan401Ni400() throws Exception {
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.paths['/api/publico/{slug}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/publico/{slug}'].get.responses['401']").doesNotExist())
                // Un slug es texto: nunca falla al convertirse, así que no hay 400 (un {id} no numérico sí).
                .andExpect(jsonPath("$.paths['/api/publico/{slug}'].get.responses['400']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/admin/marcas/{id}'].get.responses['400']").exists());
    }

    @Test
    void elUsuarioAutenticadoNoApareceComoParametro() throws Exception {
        // UsuarioActual sale del token (@AuthenticationPrincipal): no es algo que el cliente pueda mandar.
        mockMvc.perform(get(DOCS))
                .andExpect(jsonPath("$.paths['/api/admin/productos'].get.parameters[*].name",
                        hasItems("pagina", "tamanio", "orden")))
                .andExpect(jsonPath("$.paths['/api/admin/productos'].get.parameters[*].name",
                        not(hasItem("usuario"))));
    }

    @Test
    void swaggerUiSeVeSinToken() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
    }
}
