package GlowLab.Backend.exception;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.jspecify.annotations.Nullable;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.lang.reflect.RecordComponent;
import java.net.URI;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manejo centralizado de errores de toda la API con el estándar RFC 9457 ({@link ProblemDetail}).
 * <p>
 * Toda respuesta de error es {@code application/problem+json} con:
 * <ul>
 *   <li>{@code type}: URN que identifica la clase de problema (p. ej. {@code urn:glowlab:problema:recurso-no-encontrado})</li>
 *   <li>{@code title}: resumen corto en español según el código HTTP</li>
 *   <li>{@code status}: código HTTP</li>
 *   <li>{@code detail}: mensaje para mostrar al usuario (nunca SQL, stacktrace ni nombres de clases)</li>
 *   <li>{@code instance}: {@code urn:uuid:<uuid>} único por respuesta; en los 500 es el mismo código que queda en el log</li>
 *   <li>{@code errors} (solo en validaciones, ver {@link ValidationProblemDetail}): campo → lista de mensajes</li>
 * </ul>
 * Extiende {@link ResponseEntityExceptionHandler} para que los fallos propios de Spring MVC
 * (JSON mal formado, tipos incorrectos, parámetros faltantes, 405, 415, 413…) sigan el mismo flujo
 * estándar y conserven sus encabezados (p. ej. {@code Allow} en el 405) a través de
 * {@link #handleExceptionInternal}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TIPO = "urn:glowlab:problema:";

    // =====================================================================
    //  1) Fallos de entrada de Spring MVC (400)
    // =====================================================================

    /** {@code @Valid} sobre un {@code @RequestBody}: un mensaje por cada anotación que no se cumple. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        ValidationProblemDetail body = new ValidationProblemDetail("Revisa los datos marcados.");
        // Orden estable: campos en el orden en que están declarados en el DTO y, dentro de cada campo,
        // primero "obligatorio", luego longitud/rango y al final el patrón.
        Object objetivo = ex.getBindingResult().getTarget();
        List<String> ordenCampos = objetivo == null ? List.of() : ordenDeCampos(objetivo.getClass());
        ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.<FieldError>comparingInt(fe -> posicion(ordenCampos, fe.getField()))
                        .thenComparingInt(fe -> posicion(ORDEN_RESTRICCIONES, fe.getCode())))
                .forEach(fe -> body.agregar(fe.getField(), mensaje(fe.getDefaultMessage())));
        ex.getBindingResult().getGlobalErrors().forEach(ge -> body.agregar(ge.getObjectName(), mensaje(ge.getDefaultMessage())));
        return handleExceptionInternal(ex, completar(body, "validacion", request), headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Validación de parámetros del método (p. ej. {@code @Positive} en un {@code @PathVariable}). */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex, HttpHeaders headers,
                                                                            HttpStatusCode status, WebRequest request) {
        ValidationProblemDetail body = new ValidationProblemDetail("Revisa los datos marcados.");
        ex.getParameterValidationResults().forEach(r -> {
            String campo = r.getMethodParameter().getParameterName() != null ? r.getMethodParameter().getParameterName() : "parametro";
            r.getResolvableErrors().forEach(e -> body.agregar(campo, mensaje(e.getDefaultMessage())));
        });
        return handleExceptionInternal(ex, completar(body, "validacion", request), headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Cuerpo vacío, JSON mal formado o un valor con tipo equivocado ("cantidad": "dos"). */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        ValidationProblemDetail body;
        if (ex.getCause() instanceof MismatchedInputException mie && !mie.getPath().isEmpty()) {
            body = new ValidationProblemDetail("Algún dato no tiene el tipo esperado.");
            body.agregar(ruta(mie.getPath()), "Tipo de dato no válido.");
        } else if (ex.getCause() == null || ex.getMessage() == null || ex.getMessage().startsWith("Required request body is missing")) {
            body = new ValidationProblemDetail("Falta el cuerpo de la solicitud (JSON).");
        } else {
            body = new ValidationProblemDetail("El cuerpo de la solicitud no es un JSON válido.");
        }
        return handleExceptionInternal(ex, completar(body, "json-no-valido", request), headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Parámetro de ruta o de consulta con tipo incorrecto (p. ej. /api/admin/pedidos/abc). */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {
        String campo = ex.getPropertyName() != null ? ex.getPropertyName() : "parametro";
        String esperado = ex.getRequiredType() != null && Number.class.isAssignableFrom(primitivaAObjeto(ex.getRequiredType()))
                ? "Debe ser un número." : "Valor no válido.";
        ValidationProblemDetail body = new ValidationProblemDetail("El parámetro '" + campo + "' no tiene un valor válido.");
        body.agregar(campo, esperado);
        return handleExceptionInternal(ex, completar(body, "parametro-no-valido", request), headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Falta un parámetro obligatorio de la URL (?nombre=...). */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex, HttpHeaders headers,
                                                                          HttpStatusCode status, WebRequest request) {
        ValidationProblemDetail body = new ValidationProblemDetail("Falta el parámetro obligatorio '" + ex.getParameterName() + "'.");
        body.agregar(ex.getParameterName(), "Es obligatorio.");
        return handleExceptionInternal(ex, completar(body, "parametro-faltante", request), headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Archivo más grande que spring.servlet.multipart.max-file-size. */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex, HttpHeaders headers,
                                                                          HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "El archivo es demasiado grande (máx. 5 MB).");
        return handleExceptionInternal(ex, completar(body, "archivo-muy-grande", request), headers, status, request);
    }

    // =====================================================================
    //  2) Excepciones de dominio (lanzadas por los services)
    // =====================================================================

    @ExceptionHandler(InvalidDataException.class)
    @ApiResponse(responseCode = "400", description = "Datos de entrada no válidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class)))
    public ResponseEntity<Object> datosInvalidos(InvalidDataException ex, WebRequest request) {
        return dominio(ex, HttpStatus.BAD_REQUEST, "datos-no-validos", request);
    }

    @ExceptionHandler(UnauthorizedException.class)
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas o sesión vencida",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> noAutorizado(UnauthorizedException ex, WebRequest request) {
        return dominio(ex, HttpStatus.UNAUTHORIZED, "no-autorizado", request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ApiResponse(responseCode = "404", description = "El recurso no existe",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> noEncontrado(ResourceNotFoundException ex, WebRequest request) {
        return dominio(ex, HttpStatus.NOT_FOUND, "recurso-no-encontrado", request);
    }

    /** Cuenta antigua sin contraseña: 409 con un type propio y el código para que el frontend muestre "crear contraseña". */
    @ExceptionHandler(RequiereCrearPasswordException.class)
    @ApiResponse(responseCode = "409", description = "La cuenta aún no tiene contraseña (propiedad 'codigo')",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> requiereCrearPassword(RequiereCrearPasswordException ex, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        body.setProperty("codigo", ex.getCodigo());
        return handleExceptionInternal(ex, completar(body, "requiere-crear-password", request), new HttpHeaders(), HttpStatus.CONFLICT, request);
    }

    @ExceptionHandler(BusinessConflictException.class)
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado actual de los datos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> conflicto(BusinessConflictException ex, WebRequest request) {
        return dominio(ex, HttpStatus.CONFLICT, "conflicto", request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    @ApiResponse(responseCode = "422", description = "No se cumple una regla de negocio",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> reglaNegocio(BusinessRuleException ex, WebRequest request) {
        return dominio(ex, HttpStatus.UNPROCESSABLE_CONTENT, "regla-de-negocio", request);
    }

    /** Restricción de la base de datos (UNIQUE/FK) que se escapó a las validaciones: 409 sin mostrar el SQL. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ApiResponse(responseCode = "409", description = "Conflicto con datos existentes",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> integridad(DataIntegrityViolationException ex, WebRequest request) {
        log.warn("Restricción de base de datos en {} {}: {}", metodo(request), ruta(request), ex.getClass().getSimpleName());
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "La operación choca con datos que ya existen. Actualiza la página e inténtalo de nuevo.");
        return handleExceptionInternal(ex, completar(body, "conflicto", request), new HttpHeaders(), HttpStatus.CONFLICT, request);
    }

    // =====================================================================
    //  3) Respaldo: cualquier otro error -> 500 con UUID
    // =====================================================================

    /**
     * Error no previsto. Se genera un UUID, se registra en el log del servidor con el stacktrace
     * (solo método y ruta, sin parámetros, encabezados ni cuerpo para no guardar tokens, contraseñas
     * o códigos de seguimiento) y la respuesta solo lleva un mensaje genérico con ese código.
     */
    @ExceptionHandler(Exception.class)
    @ApiResponse(responseCode = "500", description = "Error interno (el detalle queda en el log con el UUID de 'instance')",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Object> errorInterno(Exception ex, WebRequest request) {
        UUID id = UUID.randomUUID();
        log.error("Error interno [{}] en {} {}", id, metodo(request), ruta(request), ex);
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado. Si continúa, comunícate con GlowLab e indica el código " + id + ".");
        body.setType(URI.create(TIPO + "error-interno"));
        body.setInstance(URI.create("urn:uuid:" + id));
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    // =====================================================================
    //  Punto común: toda respuesta pasa por aquí (también 405, 415, 404 de rutas inexistentes…)
    // =====================================================================

    /**
     * Completa cualquier {@link ProblemDetail}: título en español, type URN e instance {@code urn:uuid}.
     * Si Spring no trae cuerpo propio (excepciones estándar de MVC que no sobrescribimos), se crea uno
     * con un detalle genérico en español para no exponer los mensajes internos en inglés.
     * Luego delega en {@code super.handleExceptionInternal(...)} para conservar encabezados y el flujo estándar.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        if (body == null && ex instanceof ErrorResponse) {
            body = completar(ProblemDetail.forStatusAndDetail(statusCode, detallePorDefecto(statusCode)), slug(statusCode), request);
        }
        if (body instanceof ProblemDetail pd) {
            pd.setTitle(titulo(statusCode));
            if (pd.getInstance() == null) pd.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
            if (pd.getType() == null || "about:blank".equals(pd.getType().toString())) pd.setType(URI.create(TIPO + slug(statusCode)));
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    // =====================================================================
    //  Ayudas
    // =====================================================================

    private ResponseEntity<Object> dominio(DomainException ex, HttpStatus status, String tipo, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        return handleExceptionInternal(ex, completar(body, tipo, request), new HttpHeaders(), status, request);
    }

    private static <T extends ProblemDetail> T completar(T body, String tipo, WebRequest request) {
        body.setType(URI.create(TIPO + tipo));
        body.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
        return body;
    }

    private static final List<String> ORDEN_RESTRICCIONES = List.of("NotNull", "NotBlank", "NotEmpty", "Positive",
            "PositiveOrZero", "Size", "Email", "Pattern");

    private static List<String> ordenDeCampos(Class<?> tipo) {
        if (tipo.isRecord()) return Arrays.stream(tipo.getRecordComponents()).map(RecordComponent::getName).toList();
        return Arrays.stream(tipo.getDeclaredFields()).map(java.lang.reflect.Field::getName).toList();
    }

    private static int posicion(List<String> orden, String valor) {
        int i = orden.indexOf(valor);
        return i < 0 ? Integer.MAX_VALUE : i;
    }

    private static String mensaje(String m) {
        return m == null || m.isBlank() ? "Valor no válido." : m;
    }

    /** Ruta del campo dentro del JSON: items[0].cantidad */
    private static String ruta(List<JacksonException.Reference> path) {
        StringBuilder sb = new StringBuilder();
        for (JacksonException.Reference r : path) {
            if (r.getPropertyName() != null) {
                if (!sb.isEmpty()) sb.append('.');
                sb.append(r.getPropertyName());
            } else if (r.getIndex() >= 0) {
                sb.append('[').append(r.getIndex()).append(']');
            }
        }
        return sb.isEmpty() ? "cuerpo" : sb.toString();
    }

    private static Class<?> primitivaAObjeto(Class<?> c) {
        if (!c.isPrimitive()) return c;
        return Map.<Class<?>, Class<?>>of(int.class, Integer.class, long.class, Long.class, double.class, Double.class,
                float.class, Float.class, short.class, Short.class, byte.class, Byte.class).getOrDefault(c, c);
    }

    private static String metodo(WebRequest request) {
        return request instanceof ServletWebRequest swr ? swr.getRequest().getMethod() : "?";
    }

    /** Solo la ruta, sin la query string (puede traer códigos de seguimiento). */
    private static String ruta(WebRequest request) {
        if (request instanceof ServletWebRequest swr) {
            HttpServletRequest r = swr.getRequest();
            return r.getRequestURI();
        }
        return "?";
    }

    private static String titulo(HttpStatusCode s) {
        return switch (s.value()) {
            case 400 -> "Datos no válidos";
            case 401 -> "No autorizado";
            case 403 -> "Acceso denegado";
            case 404 -> "Recurso no encontrado";
            case 405 -> "Método no permitido";
            case 406 -> "Formato de respuesta no disponible";
            case 409 -> "Conflicto con el estado actual";
            case 413 -> "Archivo demasiado grande";
            case 415 -> "Tipo de contenido no soportado";
            case 422 -> "Regla de negocio no cumplida";
            case 503 -> "Servicio no disponible";
            default -> s.is5xxServerError() ? "Error interno del servidor" : "Solicitud no válida";
        };
    }

    private static String detallePorDefecto(HttpStatusCode s) {
        return switch (s.value()) {
            case 400 -> "La solicitud no es válida.";
            case 404 -> "La ruta solicitada no existe.";
            case 405 -> "Esta ruta no admite ese método HTTP.";
            case 406 -> "No se puede responder en el formato pedido.";
            case 413 -> "El archivo es demasiado grande (máx. 5 MB).";
            case 415 -> "El tipo de contenido enviado no es compatible con esta ruta.";
            case 503 -> "El servicio no está disponible en este momento. Inténtalo más tarde.";
            default -> s.is5xxServerError() ? "Ocurrió un error inesperado." : "La solicitud no se pudo procesar.";
        };
    }

    private static String slug(HttpStatusCode s) {
        return switch (s.value()) {
            case 400 -> "solicitud-no-valida";
            case 401 -> "no-autorizado";
            case 404 -> "recurso-no-encontrado";
            case 405 -> "metodo-no-permitido";
            case 409 -> "conflicto";
            case 413 -> "archivo-muy-grande";
            case 415 -> "tipo-de-contenido-no-soportado";
            case 422 -> "regla-de-negocio";
            default -> s.is5xxServerError() ? "error-interno" : "solicitud-no-valida";
        };
    }
}
