package GlowLab.Backend.exception;

/** El recurso pedido no existe (producto, pedido, cliente, categoría…). Se responde 404 Not Found. */
public class ResourceNotFoundException extends DomainException {

    public ResourceNotFoundException(String mensaje) {
        super(mensaje);
    }
}
