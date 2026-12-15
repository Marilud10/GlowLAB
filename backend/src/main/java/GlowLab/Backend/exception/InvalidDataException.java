package GlowLab.Backend.exception;

/**
 * Dato de entrada inválido detectado dentro del service: validaciones que dependen de otro campo
 * o de la sesión (p. ej. el celular solo se exige si se paga con Nequi) o que no se pueden expresar
 * con anotaciones de Jakarta Validation. Es validación de formato/entrada: se responde 400 Bad Request.
 */
public class InvalidDataException extends DomainException {

    private static final long serialVersionUID = 1L;

    public InvalidDataException(String mensaje) {
        super(mensaje);
    }
}
