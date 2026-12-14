package com.catalogoperfumerias.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;
import java.util.TreeMap;

/**
 * Documentación de la API con springdoc (D-012, D-026). springdoc arma el documento leyendo los controllers;
 * acá se agrega lo que no puede deducir: los datos generales, cómo se autentica el panel y los errores.
 *
 * Documento: /v3/api-docs · Interfaz: /swagger-ui.html (solo con el perfil dev).
 */
@Configuration
public class OpenApiConfig {

    /** Nombre con el que las operaciones del panel referencian el esquema de seguridad. */
    static final String ESQUEMA_JWT = "jwt";
    static final String ESQUEMA_ERROR = "Error";
    private static final String PROBLEM_JSON = "application/problem+json";

    @Bean
    OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API del catálogo de perfumerías")
                        .version("v1")
                        .description("""
                                Catálogo público por slug (/api/publico/**, sin login) y panel administrativo \
                                (/api/admin/**, con JWT). En el panel la perfumería sale siempre del usuario \
                                autenticado, nunca de la URL ni del body. Los errores siguen el formato \
                                ProblemDetail (RFC 9457)."""))
                .components(new Components()
                        // Habilita el botón "Authorize" de Swagger UI: se pega el token y va en Authorization: Bearer.
                        .addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }

    /**
     * Seguridad y errores de cada operación, decididos por la ruta en un solo lugar en vez de anotar cada
     * método: un controller nuevo queda documentado sin acordarse de nada. Solo se agregan los errores que
     * la ruta garantiza; los que dependen del negocio (409, el 404 de las relaciones de un producto) se
     * declaran con @ApiResponse en el controller y acá solo se les pone el formato.
     */
    @Bean
    OpenApiCustomizer seguridadYErrores() {
        return openApi -> {
            // Va acá y no en documentacionApi(): springdoc arma los schemas leyendo los DTOs y descarta los
            // que vinieran en el bean OpenAPI. El customizer corre al final, sobre el documento ya armado.
            openApi.getComponents().addSchemas(ESQUEMA_ERROR, esquemaError());
            openApi.getPaths().forEach(OpenApiConfig::documentarRuta);
        };
    }

    private static void documentarRuta(String ruta, PathItem item) {
        boolean panel = ruta.startsWith("/api/admin/");
        boolean conVariable = ruta.contains("{");
        item.readOperations().forEach(operacion -> {
            if (panel) {
                // Igual que la regla /api/admin/** de SecurityConfig.
                operacion.addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
                agregarError(operacion, "401", "Sin token, o con un token inválido o vencido");
                agregarError(operacion, "403", "El usuario no es administrador");
            }
            if (puedeRecibirDatosInvalidos(operacion)) {
                agregarError(operacion, "400", "Datos inválidos: el detalle por campo viene en errores");
            }
            if (conVariable) {
                agregarError(operacion, "404", panel
                        ? "No existe o es de otra perfumería (no se revela cuál de las dos)"
                        : "La perfumería no existe o no está activa");
            }
            operacion.getResponses().forEach((codigo, respuesta) -> {
                if (!codigo.startsWith("2") && respuesta.getContent() == null) {
                    respuesta.setContent(contenidoError());
                }
            });
            ordenarPorCodigo(operacion);
        });
    }

    /** Swagger UI muestra las respuestas en el orden del documento: primero el éxito, después los errores. */
    private static void ordenarPorCodigo(Operation operacion) {
        ApiResponses ordenadas = new ApiResponses();
        new TreeMap<>(operacion.getResponses()).forEach(ordenadas::addApiResponse);
        operacion.setResponses(ordenadas);
    }

    /**
     * Un body o un parámetro de query pueden fallar la validación; una variable de ruta, solo si no es texto
     * (/marcas/abc → 400). Un {slug} siempre se convierte: si no existe es un 404, nunca un 400.
     */
    private static boolean puedeRecibirDatosInvalidos(Operation operacion) {
        if (operacion.getRequestBody() != null) {
            return true;
        }
        return operacion.getParameters() != null && operacion.getParameters().stream()
                .anyMatch(parametro -> !("path".equals(parametro.getIn()) && esTexto(parametro.getSchema())));
    }

    /** En OpenAPI 3.1 el tipo puede venir en type o en types, según cómo lo haya armado springdoc. */
    private static boolean esTexto(Schema<?> esquema) {
        return esquema != null && ("string".equals(esquema.getType())
                || (esquema.getTypes() != null && esquema.getTypes().equals(Set.of("string"))));
    }

    /** No pisa un error declarado en el controller, que tiene una descripción más precisa. */
    private static void agregarError(Operation operacion, String codigo, String descripcion) {
        if (!operacion.getResponses().containsKey(codigo)) {
            operacion.getResponses().addApiResponse(codigo, new ApiResponse().description(descripcion));
        }
    }

    private static Content contenidoError() {
        return new Content().addMediaType(PROBLEM_JSON,
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ESQUEMA_ERROR)));
    }

    /** El formato de ManejadorGlobalErrores (D-023), con la propiedad propia errores. */
    @SuppressWarnings("rawtypes")
    private static Schema esquemaError() {
        return new ObjectSchema()
                .description("Error con el formato RFC 9457")
                .addProperty("type", new StringSchema().example("about:blank"))
                .addProperty("title", new StringSchema().example("Datos inválidos"))
                .addProperty("status", new IntegerSchema().example(400))
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema().example("/api/admin/marcas"))
                .addProperty("errores", new MapSchema()
                        .description("Solo en los 400 de validación: campo → primer mensaje de error")
                        .additionalProperties(new StringSchema()));
    }
}
