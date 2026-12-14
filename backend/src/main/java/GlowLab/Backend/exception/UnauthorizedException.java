package GlowLab.Backend.exception;

/**
 * Credenciales incorrectas o sesión vencida/inválida (admin o clienta). Se responde 401 Unauthorized;
 * el frontend usa ese código para cerrar la sesión guardada y pedir que ingrese de nuevo.
 */
public class UnauthorizedException extends DomainException {

    public UnauthorizedException(String mensaje) {
        super(mensaje);
    }
}
