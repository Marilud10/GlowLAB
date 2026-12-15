package GlowLab.Backend.exception;

/**
 * Base de las excepciones de dominio de GlowLab.
 * <p>
 * Es Java puro: no conoce HTTP ni Spring Web. Los services la lanzan para expresar
 * <em>qué</em> pasó en el negocio; {@link GlobalExceptionHandler} decide <em>cómo</em> se responde
 * (código HTTP + {@code ProblemDetail}). El mensaje es para la clienta o el admin, así que debe
 * ser claro y no llevar datos internos (SQL, rutas, clases, credenciales).
 */
public abstract class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected DomainException(String mensaje) {
        super(mensaje);
    }
}
