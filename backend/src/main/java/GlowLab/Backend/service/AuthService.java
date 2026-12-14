package GlowLab.Backend.service;

import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.dto.LoginRequest;
import GlowLab.Backend.dto.TokenResponse;
import GlowLab.Backend.exception.RequiereCrearPasswordException;
import GlowLab.Backend.exception.UnauthorizedException;
import GlowLab.Backend.security.CuentaUserDetailsService;
import GlowLab.Backend.security.CuentaUserDetailsService.Cuenta;
import GlowLab.Backend.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

import static GlowLab.Backend.util.TextoUtil.pausaSeguridad;

/**
 * Inicio de sesión y emisión de tokens.
 * <ol>
 *   <li>Valida usuario + contraseña con el {@link AuthenticationManager} (UserDetailsService + BCrypt).</li>
 *   <li>Si son correctos, {@link JwtService} firma un JWT y se devuelve en un {@link TokenResponse}.</li>
 *   <li>Si no, 401 con un mensaje genérico (no revela si falló el usuario o la contraseña) tras una pausa
 *       corta que frena los intentos por fuerza bruta.</li>
 * </ol>
 * El registro y la primera contraseña también devuelven un token para entrar directo.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final ClienteService clienteService;

    public AuthService(AuthenticationManager authenticationManager, UserDetailsService userDetailsService,
                       JwtService jwtService, ClienteService clienteService) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.clienteService = clienteService;
    }

    public TokenResponse loginAdmin(LoginRequest req) {
        Cuenta cuenta = autenticar(CuentaUserDetailsService.PREFIJO_ADMIN + req.usuario().trim(), req.password(),
                "Usuario o contraseña incorrectos.");
        return respuesta(cuenta, null);
    }

    public TokenResponse loginCliente(LoginRequest req) {
        // Cuentas antiguas sin contraseña: se les pide crearla (comportamiento existente)
        clienteService.codigoSinPassword(req.usuario()).ifPresent(codigo -> {
            throw new RequiereCrearPasswordException(codigo);
        });
        Cuenta cuenta = autenticar(CuentaUserDetailsService.PREFIJO_CLIENTE + req.usuario().trim(), req.password(),
                "Código/correo o contraseña incorrectos.");
        return respuesta(cuenta, clienteService.clientePorId(cuenta.idCliente()));
    }

    /** Registro de una cuenta nueva: la crea y devuelve el token para que quede con la sesión iniciada. */
    public TokenResponse registrar(ClienteDTO.Registro datos) {
        ClienteDTO c = clienteService.registrarCliente(datos);
        return respuesta(cuentaCliente(c.getCodigoUnico()), c);
    }

    /** Primera contraseña de una cuenta antigua: la guarda y devuelve el token. */
    public TokenResponse crearPrimeraPassword(String codigo, String password) {
        ClienteDTO c = clienteService.crearPasswordInicial(codigo, password);
        return respuesta(cuentaCliente(c.getCodigoUnico()), c);
    }

    /**
     * Token nuevo después de que la cuenta cambia su propia contraseña: el anterior queda inválido
     * (su huella ya no coincide), así que se entrega uno nuevo para seguir con la sesión.
     */
    public TokenResponse tokenTrasCambioAdmin(String usuario) {
        return respuesta((Cuenta) userDetailsService.loadUserByUsername(CuentaUserDetailsService.PREFIJO_ADMIN + usuario), null);
    }

    public TokenResponse tokenTrasCambioCliente(String codigo) {
        Cuenta cuenta = cuentaCliente(codigo);
        return respuesta(cuenta, clienteService.clientePorId(cuenta.idCliente()));
    }

    private Cuenta autenticar(String usuario, String password, String mensajeError) {
        try {
            return (Cuenta) authenticationManager
                    .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(usuario, password))
                    .getPrincipal();
        } catch (AuthenticationException e) {
            pausaSeguridad();
            throw new UnauthorizedException(mensajeError);
        }
    }

    private Cuenta cuentaCliente(String codigo) {
        return (Cuenta) userDetailsService.loadUserByUsername(CuentaUserDetailsService.PREFIJO_CLIENTE + codigo);
    }

    private TokenResponse respuesta(Cuenta cuenta, ClienteDTO cliente) {
        JwtService.TokenEmitido t = jwtService.emitir(cuenta);
        boolean admin = CuentaUserDetailsService.ADMIN.equals(cuenta.tipo());
        return new TokenResponse(t.valor(), "Bearer", t.segundos(), t.expira(), cuenta.tipo(),
                admin ? cuenta.sujeto() : null, cuenta.nombre(), cliente);
    }
}
