package GlowLab.Backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

/**
 * Contrato OpenAPI 3 (Swagger UI en /swagger-ui.html).
 * <ul>
 *   <li>Esquema de seguridad {@code bearerAuth} (HTTP Bearer, formato JWT): en Swagger UI se pega el token
 *       con el botón <b>Authorize</b> y se envía como {@code Authorization: Bearer <token>}.</li>
 *   <li>Las rutas protegidas (/api/admin/** y /api/clientes/yo/**) quedan marcadas con candado y con las
 *       respuestas 401/403 documentadas; las de sesión opcional aceptan token o ninguno.</li>
 *   <li>Las respuestas de error (400, 404, 409, 422, 500) salen de GlobalExceptionHandler con el esquema ProblemDetail.</li>
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";

    /** Rutas públicas que, si llega un token de clienta, lo usan (descuento de nivel, compra con cuenta, buzón). */
    private static final Set<String> SESION_OPCIONAL = Set.of("/api/carrito/resumen", "/api/compras", "/api/sugerencias",
            "/api/ventas/{id}/comprobante");
    private static final Set<String> PUBLICAS = Set.of("/api/admin/login", "/api/admin/logout");

    @Bean
    public OpenAPI glowLabOpenApi() {
        return new OpenAPI()
                .info(new Info().title("GlowLab API").version("0.0.1")
                        .description("Tienda de maquillaje GlowLab. Inicia sesión en POST /api/admin/login o POST /api/clientes/login, "
                                + "copia el accessToken y pégalo en Authorize. Los errores siguen RFC 9457 (application/problem+json)."))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("JWT HS256 emitido por los endpoints de login (sin refresh token).")));
    }

    /** Marca cada operación como protegida, opcional o pública según la ruta, y agrega 401/403 donde aplica. */
    @Bean
    public OpenApiCustomizer seguridadPorRuta() {
        return api -> api.getPaths().forEach((ruta, item) -> item.readOperations().forEach(op -> {
            boolean protegida = (ruta.startsWith("/api/admin/") && !PUBLICAS.contains(ruta))
                    || ruta.equals("/api/clientes/yo") || ruta.startsWith("/api/clientes/yo/");
            if (protegida) {
                op.setSecurity(List.of(new SecurityRequirement().addList(BEARER)));
                agregar(op, "401", "Falta el token, está mal formado, la firma no es válida o venció");
                agregar(op, "403", "El token es válido pero su tipo de cuenta no tiene acceso a esta ruta");
            } else if (SESION_OPCIONAL.contains(ruta)) {
                op.setSecurity(List.of(new SecurityRequirement(), new SecurityRequirement().addList(BEARER)));
                agregar(op, "401", "Se envió un token vencido o no válido");
            } else {
                op.setSecurity(List.of());   // pública: sin candado
            }
        }));
    }

    private static void agregar(Operation op, String codigo, String descripcion) {
        op.getResponses().computeIfAbsent(codigo, c -> new ApiResponse().description(descripcion)
                .content(new Content().addMediaType("application/problem+json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail")))));
        op.getResponses().get(codigo).setDescription(descripcion);
    }
}
