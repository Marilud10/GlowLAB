package GlowLab.Backend.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Emite los JWT de GlowLab con {@link JwtEncoder}.
 * <p>
 * Estructura del token ({@code header.payload.signature}, cada parte en Base64URL):
 * <ul>
 *   <li><b>Header</b>: {@code {"alg":"HS256","typ":"JWT"}}</li>
 *   <li><b>Payload</b>: {@code sub} (usuario del admin o código GLOW-1042 de la clienta), {@code iat} (emitido),
 *       {@code exp} (vence), {@code scope} (ADMIN o CLIENTE), {@code pwd} (huella de la contraseña vigente)
 *       y, para clientas, {@code id_cliente}</li>
 *   <li><b>Signature</b>: HMAC-SHA256(header + "." + payload, commerce.jwt.secret)</li>
 * </ul>
 * El payload solo está codificado, no cifrado: cualquiera puede leerlo, por eso no lleva datos sensibles.
 * Leerlo tampoco prueba nada: la validez la da la firma y {@code exp}, que verifica JwtDecoder en cada petición.
 * No hay refresh tokens: al vencer, se inicia sesión de nuevo.
 */
@Service
public class JwtService {

    public static final String CLAIM_TIPO = "scope";
    public static final String CLAIM_ID_CLIENTE = "id_cliente";
    /** Huella del hash de la contraseña vigente (ver CuentaVigenteValidator). */
    public static final String CLAIM_HUELLA = "pwd";

    /** Token firmado y su vencimiento. */
    public record TokenEmitido(String valor, Instant expira, long segundos) { }

    private final JwtEncoder jwtEncoder;
    private final Duration duracionAdmin;
    private final Duration duracionCliente;
    private final Clock reloj;

    @Autowired
    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${commerce.jwt.minutos-admin:480}") long minutosAdmin,
                      @Value("${commerce.jwt.minutos-cliente:10080}") long minutosCliente) {
        this(jwtEncoder, Duration.ofMinutes(minutosAdmin), Duration.ofMinutes(minutosCliente), Clock.systemUTC());
    }

    /** Constructor con reloj y duraciones explícitas (las pruebas lo usan para fabricar tokens vencidos). */
    public JwtService(JwtEncoder jwtEncoder, Duration duracionAdmin, Duration duracionCliente, Clock reloj) {
        this.jwtEncoder = jwtEncoder;
        this.duracionAdmin = duracionAdmin;
        this.duracionCliente = duracionCliente;
        this.reloj = reloj;
    }

    /** Firma un token para la cuenta ya autenticada. */
    public TokenEmitido emitir(CuentaUserDetailsService.Cuenta cuenta) {
        boolean esAdmin = CuentaUserDetailsService.ADMIN.equals(cuenta.tipo());
        Duration duracion = esAdmin ? duracionAdmin : duracionCliente;
        Instant ahora = Instant.now(reloj);
        Instant vence = ahora.plus(duracion);

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject(cuenta.sujeto())
                .issuedAt(ahora)
                .expiresAt(vence)
                .claim(CLAIM_TIPO, cuenta.tipo());
        if (cuenta.idCliente() != null) claims.claim(CLAIM_ID_CLIENTE, cuenta.idCliente());
        claims.claim(CLAIM_HUELLA, huella(cuenta.hash()));

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String valor = jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new TokenEmitido(valor, vence, duracion.toSeconds());
    }

    /** Id de la clienta del token, o null si no hay token (rutas con sesión opcional) o es del admin. */
    public static Integer idCliente(Jwt jwt) {
        if (jwt == null || !CuentaUserDetailsService.CLIENTE.equals(jwt.getClaimAsString(CLAIM_TIPO))) return null;
        Object id = jwt.getClaim(CLAIM_ID_CLIENTE);
        return id instanceof Number n ? n.intValue() : null;
    }

    /**
     * Huella corta del hash BCrypt: los primeros 16 caracteres (96 bits) del SHA-256 en Base64URL.
     * No permite recuperar la contraseña ni el hash; solo sirve para notar que cambió.
     */
    public static String huella(String hashPassword) {
        if (hashPassword == null) return "";
        try {
            byte[] sha = MessageDigest.getInstance("SHA-256").digest(hashPassword.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sha).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    /** true si el token es de un administrador. */
    public static boolean esAdmin(Jwt jwt) {
        return jwt != null && CuentaUserDetailsService.ADMIN.equals(jwt.getClaimAsString(CLAIM_TIPO));
    }
}
