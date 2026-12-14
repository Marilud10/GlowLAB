package GlowLab.Backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/**
 * Correos que envió la tienda (bienvenida, confirmaciones, alertas, respuestas). Contenedor de dos records de <b>salida</b>:
 * {@link DeCliente} para la clienta y {@link ParaAdmin} para el panel. No se valida: lo arma el servidor a partir de la base de datos.
 */
public final class CorreoDTO {

    private CorreoDTO() { }

    /**
     * <b>Salida</b> de GET /api/clientes/yo/correos (requiere Bearer de CLIENTE): correos que recibió la clienta.
     *
     * @param idCorreo Identificador del correo (en el JSON: {@code id_correo}). Ejemplo: {@code 31}.
     * @param tipo     Clase de correo: BIENVENIDA, CONFIRMACION, ALERTA_EXCLUSIVO, ESTADO_PEDIDO, RESPUESTA… Ejemplo: {@code "CONFIRMACION"}.
     * @param asunto   Asunto. Ejemplo: {@code "Tu pedido GLW-7K2Q9M está confirmado"}.
     * @param cuerpo   Texto del correo.
     * @param estado   {@code ENVIADO}, {@code SIMULADO} (correo desactivado en desarrollo) o {@code ERROR}.
     * @param fecha    Fecha y hora del envío. Ejemplo: {@code "2026-12-07T14:02:00"}.
     */
    public record DeCliente(@JsonProperty("id_correo") int idCorreo, String tipo, String asunto, String cuerpo, String estado, LocalDateTime fecha) { }

    /**
     * <b>Salida</b> de GET /api/admin/correos (requiere Bearer de ADMIN): registro de todos los correos.
     *
     * @param idCorreo     Identificador del correo (en el JSON: {@code id_correo}). Ejemplo: {@code 31}.
     * @param tipo         Clase de correo. Ejemplo: {@code "ALERTA_EXCLUSIVO"}.
     * @param destinatario Correo de destino. Ejemplo: {@code "laura@correo.com"}.
     * @param asunto       Asunto. Ejemplo: {@code "¡Quedan pocas unidades!"}.
     * @param estado       {@code ENVIADO}, {@code SIMULADO} o {@code ERROR}.
     * @param fecha        Fecha y hora del envío.
     * @param cliente      Nombre y código de la clienta, si el correo es de una cuenta. Ejemplo: {@code "Laura Gómez (GLOW-1042)"}.
     */
    public record ParaAdmin(@JsonProperty("id_correo") int idCorreo, String tipo, String destinatario, String asunto, String estado,
            LocalDateTime fecha, String cliente) { }
}
