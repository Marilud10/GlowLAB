package GlowLab.Backend.exception;

/**
 * La cuenta existe pero es de antes de las contraseñas y todavía no tiene una: debe crearla en
 * POST /api/clientes/primera-clave. Se responde 409 con {@code type = urn:glowlab:problema:requiere-crear-password}
 * y el código de la cuenta en la propiedad {@code codigo}, para que el frontend muestre ese formulario.
 */
public class RequiereCrearPasswordException extends BusinessConflictException {

    private static final long serialVersionUID = 1L;

    private final String codigo;

    public RequiereCrearPasswordException(String codigo) {
        super("Tu cuenta aún no tiene contraseña. Créala para entrar.");
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
