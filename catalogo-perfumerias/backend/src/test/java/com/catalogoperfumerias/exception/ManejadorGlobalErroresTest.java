package com.catalogoperfumerias.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba el formato de error con un controller de prueba que lanza cada excepción.
 * Así el manejador se prueba una sola vez acá, y los tests de cada controller solo verifican el status.
 *
 * addFilters = false apaga los filtros de Spring Security: acá se prueba el formato de los errores,
 * no el acceso. Los 401 y 403 se prueban en SecurityConfigTest.
 */
@WebMvcTest(controllers = ManejadorGlobalErroresTest.ControladorDePrueba.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ManejadorGlobalErroresTest.ControladorDePrueba.class)
class ManejadorGlobalErroresTest {

    private static final String PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void recursoNoEncontradoResponde404ConProblemDetail() throws Exception {
        mockMvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.detail").value("Marca con id 7 no encontrado"))
                .andExpect(jsonPath("$.instance").value("/prueba/no-encontrado"));
    }

    @Test
    void conflictoResponde409() throws Exception {
        mockMvc.perform(get("/prueba/conflicto"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ya existe una marca con el nombre Dior"));
    }

    @Test
    void unaRestriccionDeLaBaseResponde409SinExponerElSql() throws Exception {
        mockMvc.perform(get("/prueba/integridad"))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("uk_productos_perfumeria_slug"))));
    }

    @Test
    void unErrorInesperadoResponde500SinDetallesInternos() throws Exception {
        mockMvc.perform(get("/prueba/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Error interno"))
                .andExpect(content().string(not(containsString("NullPointerException"))));
    }

    @Test
    void unaImagenInvalidaResponde400ConElMotivo() throws Exception {
        mockMvc.perform(get("/prueba/imagen-invalida"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Imagen inválida"))
                .andExpect(jsonPath("$.detail").value("La imagen tiene que ser JPG, PNG o WEBP"));
    }

    @Test
    void unaFallaDeCloudinaryResponde502SinExponerLaCausa() throws Exception {
        mockMvc.perform(get("/prueba/servicio-imagenes"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Servicio de imágenes no disponible"))
                .andExpect(content().string(not(containsString("api_secret_filtrado"))));
    }

    @Test
    void unaFirmaDeWebhookInvalidaResponde401SinDecirQueFallo() throws Exception {
        mockMvc.perform(get("/prueba/firma-webhook"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Firma inválida"))
                .andExpect(content().string(not(containsString("SIGNATURE_MISMATCH"))));
    }

    @Test
    void unArchivoDemasiadoGrandeResponde413ConElLimite() throws Exception {
        mockMvc.perform(get("/prueba/archivo-grande"))
                .andExpect(status().isContentTooLarge())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("La imagen no puede superar los 5 MB"));
    }

    @Test
    void validacionResponde400ConCadaCampoInvalido() throws Exception {
        mockMvc.perform(post("/prueba/validacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "", "stock": -1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"))
                .andExpect(jsonPath("$.errores.stock").value("El stock no puede ser negativo"));
    }

    @Test
    void unaReglaEntreCamposResponde400ConElMismoFormatoDeErrores() throws Exception {
        mockMvc.perform(get("/prueba/datos-invalidos"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errores.direccionEntrega").value("La dirección es obligatoria para envíos"));
    }

    @Test
    void unParametroInvalidoResponde400ConElMismoFormatoDeErrores() throws Exception {
        // Las reglas sobre @RequestParam (como ?tamanio= del listado paginado) salen igual que las del body.
        mockMvc.perform(get("/prueba/parametro").param("cantidad", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.errores.cantidad").value("La cantidad tiene que ser al menos 1"));
    }

    @Test
    void unJsonMalFormadoResponde400() throws Exception {
        mockMvc.perform(post("/prueba/validacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Cuerpo de la petición inválido"));
    }

    @Test
    void unMetodoNoPermitidoTambienUsaProblemDetail() throws Exception {
        // Lo resuelve la clase base: confirma que los errores de Spring MVC salen con el mismo formato.
        mockMvc.perform(post("/prueba/conflicto"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(405));
    }

    record PedidoDePrueba(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 10, message = "El nombre no puede superar los 10 caracteres")
            String nombre,

            @PositiveOrZero(message = "El stock no puede ser negativo")
            Integer stock
    ) {
    }

    @RestController
    @RequestMapping("/prueba")
    static class ControladorDePrueba {

        @GetMapping("/no-encontrado")
        void noEncontrado() {
            throw new RecursoNoEncontradoException("Marca", 7L);
        }

        @GetMapping("/conflicto")
        void conflicto() {
            throw new ConflictoException("Ya existe una marca con el nombre Dior");
        }

        @GetMapping("/integridad")
        void integridad() {
            throw new DataIntegrityViolationException(
                    "Duplicate entry 'dior-sauvage' for key 'productos.uk_productos_perfumeria_slug'");
        }

        @GetMapping("/inesperado")
        void inesperado() {
            throw new NullPointerException("detalle interno");
        }

        @GetMapping("/imagen-invalida")
        void imagenInvalida() {
            throw new ImagenInvalidaException("La imagen tiene que ser JPG, PNG o WEBP");
        }

        @GetMapping("/servicio-imagenes")
        void servicioImagenes() {
            throw new ServicioImagenesException("No se pudo subir la imagen a Cloudinary",
                    new RuntimeException("Invalid Signature api_secret_filtrado"));
        }

        @GetMapping("/firma-webhook")
        void firmaWebhook() {
            throw new FirmaWebhookInvalidaException("Firma del webhook inválida: SIGNATURE_MISMATCH");
        }

        @GetMapping("/archivo-grande")
        void archivoGrande() {
            throw new MaxUploadSizeExceededException(5 * 1024 * 1024);
        }

        @GetMapping("/datos-invalidos")
        void datosInvalidos() {
            throw new DatosInvalidosException("direccionEntrega", "La dirección es obligatoria para envíos");
        }

        @PostMapping("/validacion")
        void validacion(@Valid @RequestBody PedidoDePrueba pedido) {
        }

        @GetMapping("/parametro")
        void parametro(@RequestParam @Min(value = 1, message = "La cantidad tiene que ser al menos 1") int cantidad) {
        }
    }
}
