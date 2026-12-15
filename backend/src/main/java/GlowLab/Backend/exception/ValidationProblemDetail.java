package GlowLab.Backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link ProblemDetail} (RFC 9457) para errores de validación de entrada (400 Bad Request).
 * <p>
 * Además de type, title, status, detail e instance, agrega {@code errors}: un objeto JSON
 * campo → lista de mensajes, por ejemplo:
 * <pre>{@code
 * {
 *   "type": "urn:glowlab:problema:validacion",
 *   "title": "Datos no válidos",
 *   "status": 400,
 *   "detail": "Revisa los datos marcados.",
 *   "instance": "urn:uuid:8f0c…",
 *   "errors": { "email": ["Escribe un correo válido."], "password": ["…", "…"] }
 * }
 * }</pre>
 */
public final class ValidationProblemDetail extends ProblemDetail {

    private static final long serialVersionUID = 1L;

    private final LinkedHashMap<String, ArrayList<String>> errors = new LinkedHashMap<>();

    public ValidationProblemDetail(String detail) {
        super(HttpStatus.BAD_REQUEST.value());
        setDetail(detail);
    }

    /** Agrega un mensaje al campo (sin repetir mensajes). */
    public ValidationProblemDetail agregar(String campo, String mensaje) {
        ArrayList<String> lista = errors.computeIfAbsent(campo, c -> new ArrayList<>());
        if (!lista.contains(mensaje)) lista.add(mensaje);
        return this;
    }

    /** Se serializa como la propiedad "errors" del JSON. */
    public Map<String, List<String>> getErrors() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, List<String>>(errors));
    }
}
