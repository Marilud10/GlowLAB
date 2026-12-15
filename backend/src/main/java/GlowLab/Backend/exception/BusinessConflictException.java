package GlowLab.Backend.exception;

/**
 * La operación choca con el estado actual de los datos: duplicados (SKU, correo, categoría),
 * transiciones no permitidas (estado del pedido o de la devolución), stock que ya no alcanza,
 * registros que no se pueden borrar porque tienen historial. Se responde 409 Conflict.
 */
public class BusinessConflictException extends DomainException {

    private static final long serialVersionUID = 1L;

    public BusinessConflictException(String mensaje) {
        super(mensaje);
    }
}
