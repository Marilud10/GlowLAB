package GlowLab.Backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Respuestas ProblemDetail (RFC 9457) para los errores que ocurren en los filtros de Spring Security,
 * antes de llegar a un controlador (por eso no pasan por GlobalExceptionHandler):
 * <ul>
 *   <li><b>401 Unauthorized</b> ({@link AuthenticationEntryPoint}): falta el token, está mal formado,
 *       la firma no es válida o ya venció ({@code exp}).</li>
 *   <li><b>403 Forbidden</b> ({@link AccessDeniedHandler}): el token es válido pero su tipo de cuenta no
 *       tiene permiso para la ruta (p. ej. una clienta llamando a /api/admin/**).</li>
 * </ul>
 * El {@code detail} es un mensaje para el usuario; el motivo técnico solo queda en el log (nivel DEBUG).
 * Las credenciales incorrectas del login se responden con el mismo formato desde GlobalExceptionHandler.
 */
@Component
public class SecurityProblemHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(SecurityProblemHandlers.class);
    private static final String TIPO = "urn:glowlab:problema:";

    private final ObjectMapper objectMapper;

    public SecurityProblemHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) throws IOException {
        boolean admin = request.getRequestURI().startsWith("/api/admin");
        boolean conToken = ex instanceof OAuth2AuthenticationException;
        String tipo;
        String detalle;
        if (!conToken) {
            tipo = "no-autorizado";
            detalle = admin ? "Inicia sesión como administrador para continuar." : "Inicia sesión para continuar.";
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        } else {
            String motivo = ((OAuth2AuthenticationException) ex).getError().getDescription();
            boolean vencido = motivo != null && motivo.toLowerCase().contains("expired");
            tipo = vencido ? "sesion-expirada" : "token-no-valido";
            detalle = vencido
                    ? (admin ? "Tu sesión de administrador expiró. Ingresa de nuevo." : "Tu sesión expiró. Ingresa de nuevo.")
                    : "Tu sesión no es válida. Ingresa de nuevo.";
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"");
            log.debug("Token rechazado en {} {}: {}", request.getMethod(), request.getRequestURI(), motivo);
        }
        escribir(response, HttpStatus.UNAUTHORIZED, "No autorizado", tipo, detalle);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) throws IOException {
        String detalle = request.getRequestURI().startsWith("/api/admin")
                ? "Esta sección es solo para el administrador."
                : "Esta sección es solo para clientas con sesión iniciada.";
        escribir(response, HttpStatus.FORBIDDEN, "Acceso denegado", "acceso-denegado", detalle);
    }

    private void escribir(HttpServletResponse response, HttpStatus status, String titulo, String tipo, String detalle) throws IOException {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("type", TIPO + tipo);
        cuerpo.put("title", titulo);
        cuerpo.put("status", status.value());
        cuerpo.put("detail", detalle);
        cuerpo.put("instance", "urn:uuid:" + UUID.randomUUID());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}
