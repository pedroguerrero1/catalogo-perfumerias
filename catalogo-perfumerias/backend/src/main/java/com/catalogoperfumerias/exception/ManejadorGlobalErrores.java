package com.catalogoperfumerias.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Convierte las excepciones en respuestas con el mismo formato, ProblemDetail (RFC 9457, D-023):
 * {type, title, status, detail, instance} y, en las validaciones, "errores" con campo → mensaje.
 *
 * Extiende ResponseEntityExceptionHandler: la clase base ya traduce a ProblemDetail los errores
 * propios de Spring MVC (método no permitido, ruta inexistente, tipo de contenido no soportado...).
 * Acá se agregan las excepciones del proyecto y se cambian los mensajes que ve el usuario.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    /** No existe o es de otra perfumería: el mismo 404 en los dos casos (D-013). */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail manejarNoEncontrado(RecursoNoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler(ConflictoException.class)
    public ProblemDetail manejarConflicto(ConflictoException ex) {
        return problema(HttpStatus.CONFLICT, "Conflicto con los datos existentes", ex.getMessage());
    }

    /** Una regla entre campos que valida el service: mismo 400 y mismo "errores" que @Valid. */
    @ExceptionHandler(DatosInvalidosException.class)
    public ResponseEntity<Object> manejarDatosInvalidos(DatosInvalidosException ex) {
        return datosInvalidos(Map.of(ex.getCampo(), ex.getMessage()));
    }

    /** El archivo subido no es una imagen aceptada (D-003). */
    @ExceptionHandler(ImagenInvalidaException.class)
    public ProblemDetail manejarImagenInvalida(ImagenInvalidaException ex) {
        return problema(HttpStatus.BAD_REQUEST, "Imagen inválida", ex.getMessage());
    }

    /**
     * Cloudinary falló: 502, porque la petición era válida y falló el servicio del que dependemos.
     * Se loguea como error: puede ser una caída de Cloudinary o una CLOUDINARY_URL mal configurada.
     */
    @ExceptionHandler(ServicioImagenesException.class)
    public ProblemDetail manejarServicioImagenes(ServicioImagenesException ex) {
        log.error("Falló el servicio de imágenes", ex);
        return problema(HttpStatus.BAD_GATEWAY, "Servicio de imágenes no disponible",
                "No se pudo guardar la imagen. Intentá de nuevo en unos minutos");
    }

    /**
     * Mercado Pago falló al preparar un pago: 502, igual que Cloudinary. Se loguea como error con el código HTTP
     * de Mercado Pago (un 401 suele ser un access token mal cargado en el panel). El comprador ve un mensaje
     * genérico y puede reintentar: el pedido no cambió.
     */
    @ExceptionHandler(ServicioPagosException.class)
    public ProblemDetail manejarServicioPagos(ServicioPagosException ex) {
        log.error("Falló Mercado Pago", ex);
        return problema(HttpStatus.BAD_GATEWAY, "Mercado Pago no disponible",
                "No se pudo iniciar el pago. Intentá de nuevo en unos minutos");
    }

    /**
     * Sin autenticar o con credenciales inválidas. Llega desde SecurityConfig (el filtro de seguridad
     * delega acá) para que el 401 tenga el mismo formato que el resto. El detalle es genérico a propósito:
     * no dice si el token venció, está mal firmado o falta.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail manejarNoAutenticado(AuthenticationException ex) {
        return problema(HttpStatus.UNAUTHORIZED, "No autenticado", "Tenés que iniciar sesión para acceder");
    }

    /**
     * Login fallido (D-027). 401 y no 400: los datos tienen formato válido, pero no identifican a nadie.
     * El header WWW-Authenticate es obligatorio en un 401 (RFC 9110), igual que en SecurityConfig.
     */
    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ProblemDetail> manejarCredencialesInvalidas(CredencialesInvalidasException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problema(HttpStatus.UNAUTHORIZED, "Credenciales inválidas", ex.getMessage()));
    }

    /**
     * Aviso al webhook de Mercado Pago con la firma ausente o inválida (D-038): 401 y no se procesa.
     * warn y no error: puede ser alguien probando la URL, o un secreto mal cargado en el panel (el motivo lo dice).
     */
    @ExceptionHandler(FirmaWebhookInvalidaException.class)
    public ProblemDetail manejarFirmaWebhookInvalida(FirmaWebhookInvalidaException ex) {
        log.warn(ex.getMessage());
        return problema(HttpStatus.UNAUTHORIZED, "Firma inválida", "La firma del aviso no es válida");
    }

    /** Autenticado pero sin permiso para la ruta. */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail manejarAccesoDenegado(AccessDeniedException ex) {
        return problema(HttpStatus.FORBIDDEN, "Acceso denegado", "No tenés permiso para acceder a este recurso");
    }

    /**
     * La base rechazó la operación por una restricción (UNIQUE, FK). Los services validan antes, así que
     * llegar acá es un caso borde, como dos altas simultáneas que generan el mismo slug.
     * El mensaje de MySQL no se devuelve: expone tablas y restricciones.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail manejarIntegridad(DataIntegrityViolationException ex) {
        log.warn("Restricción de la base violada: {}", ex.getMostSpecificCause().getMessage());
        return problema(HttpStatus.CONFLICT, "Conflicto con los datos existentes",
                "La operación choca con otro registro. Revisá los datos e intentá de nuevo");
    }

    /** Red de seguridad: un error no previsto es un 500 sin detalles internos; el detalle va al log. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail manejarErrorInesperado(Exception ex) {
        log.error("Error no controlado", ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ocurrió un error inesperado. Intentá de nuevo más tarde");
    }

    /** @Valid falló: un 400 con todos los campos inválidos, para que el formulario los marque de una vez. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        agregarErroresDeCampos(errores, ex.getBindingResult().getFieldErrors());
        return datosInvalidos(errores);
    }

    /**
     * Falló una regla sobre un parámetro del método, como @Max en ?tamanio= del listado paginado.
     * Mismo 400 y mismo formato "errores" que el body: el frontend no distingue de dónde vino el error.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
                                                                            HttpHeaders headers,
                                                                            HttpStatusCode status,
                                                                            WebRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ParameterValidationResult resultado : ex.getParameterValidationResults()) {
            if (resultado instanceof ParameterErrors erroresDeUnObjeto) {
                // Un @Valid @RequestBody en un método que también valida parámetros: errores por campo.
                agregarErroresDeCampos(errores, erroresDeUnObjeto.getFieldErrors());
            } else {
                String parametro = resultado.getMethodParameter().getParameterName();
                resultado.getResolvableErrors().stream().findFirst()
                        .ifPresent(error -> errores.putIfAbsent(parametro, error.getDefaultMessage()));
            }
        }
        return datosInvalidos(errores);
    }

    private static void agregarErroresDeCampos(Map<String, String> errores, List<FieldError> erroresDeCampos) {
        for (FieldError error : erroresDeCampos) {
            // Un valor que no se pudo convertir (?marca=abc, ?genero=OTRO) trae como mensaje el texto técnico
            // de Spring, con nombres de clases: se reemplaza por uno para el usuario.
            String mensaje = error.isBindingFailure() ? "Tiene un formato inválido" : error.getDefaultMessage();
            // Si un campo falla dos reglas (ej. vacío y largo), alcanza con el primer mensaje.
            errores.putIfAbsent(error.getField(), mensaje);
        }
    }

    private static ResponseEntity<Object> datosInvalidos(Map<String, String> errores) {
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "La petición tiene campos inválidos");
        problema.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(problema);
    }

    /** JSON mal formado o un valor que no se puede convertir, como un género que no existe. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Cuerpo de la petición inválido",
                "El cuerpo no es un JSON válido o tiene un valor con un formato incorrecto"));
    }

    /**
     * Archivo más grande que spring.servlet.multipart.max-file-size (5 MB, D-003). Spring lo rechaza al leer
     * la petición, antes del controller; la clase base ya responde 413, acá se cambia el mensaje.
     */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
                                                                          HttpHeaders headers,
                                                                          HttpStatusCode status,
                                                                          WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(problema(HttpStatus.CONTENT_TOO_LARGE,
                "Archivo demasiado grande", "La imagen no puede superar los 5 MB"));
    }

    /** Un multipart sin la parte que espera el controller, como subir una imagen sin elegir el archivo. */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException ex,
                                                                     HttpHeaders headers,
                                                                     HttpStatusCode status,
                                                                     WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Falta el archivo",
                "Elegí una imagen para subir"));
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
