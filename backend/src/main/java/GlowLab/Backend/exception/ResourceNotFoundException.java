package GlowLab.Backend.exception;

/** El recurso pedido no existe (producto, pedido, cliente, categoría…). Se responde 404 Not Found. */
public class ResourceNotFoundException extends DomainException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String mensaje) {
        super(mensaje);
    }
}
