package GlowLab.Backend.exception;

/**
 * Los datos tienen buen formato, pero no cumplen una regla de negocio
 * (p. ej. pago contra entrega solo con envío a domicilio, plazo de devolución vencido,
 * devolver más unidades de las compradas, contraseña actual incorrecta).
 * Se responde 422 Unprocessable Content.
 */
public class BusinessRuleException extends DomainException {

    public BusinessRuleException(String mensaje) {
        super(mensaje);
    }
}
