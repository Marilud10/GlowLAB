package GlowLab.Backend.config;

import GlowLab.Backend.repository.AdministradorRepository;
import GlowLab.Backend.repository.ClienteRepository;
import GlowLab.Backend.security.CuentaUserDetailsService;
import GlowLab.Backend.security.CuentaVigenteValidator;
import GlowLab.Backend.security.SecurityProblemHandlers;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static GlowLab.Backend.security.CuentaUserDetailsService.ADMIN;
import static GlowLab.Backend.security.CuentaUserDetailsService.CLIENTE;

/**
 * Seguridad perimetral de la API (Spring Security + OAuth2 Resource Server con JWT HS256).
 *
 * <pre>
 *  Login (público)  ── usuario + contraseña ──► AuthenticationManager ─► DaoAuthenticationProvider
 *                                                   (UserDetailsService + BCrypt)
 *                   ◄── TokenResponse (JWT firmado con JwtEncoder) ──
 *
 *  Ruta protegida   ── Authorization: Bearer &lt;jwt&gt; ──► BearerTokenAuthenticationFilter
 *                        └─ JwtDecoder: formato, firma HMAC-SHA256 y vigencia (exp)
 *                        └─ identidad en SecurityContext ─► controlador
 * </pre>
 *
 * Sin estado: el servidor no guarda sesiones en memoria (STATELESS); todo lo que necesita viaja
 * firmado en el token. Los datos del negocio siguen en MySQL vía JpaRepository.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** HS256 necesita una clave de al menos 256 bits. */
    private static final int BYTES_MINIMOS_HS256 = 32;

    // =====================================================================
    //  Contraseñas y autenticación
    // =====================================================================

    /**
     * BCrypt genera un salt aleatorio distinto en cada {@code encode()} y lo guarda dentro del propio hash
     * ($2a$10$&lt;salt&gt;&lt;hash&gt;), así que dos contraseñas iguales producen hashes diferentes.
     * {@code matches()} toma el salt del hash guardado para comparar. La contraseña nunca se guarda en texto plano.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Cuentas de GlowLab (administradores y clientas) leídas de MySQL.
     * Valida al arrancar las credenciales configuradas del administrador inicial
     * ({@code glowlab.admin.usuario} / {@code glowlab.admin.password}), que AdministradorService registra
     * cifradas con BCrypt la primera vez, con la autoridad ADMIN.
     */
    @Bean
    public UserDetailsService userDetailsService(@Value("${glowlab.admin.usuario:}") String adminUsuario,
                                                 @Value("${glowlab.admin.password:}") String adminPassword,
                                                 AdministradorRepository adminRepository,
                                                 ClienteRepository clienteRepository) {
        if (adminUsuario == null || adminUsuario.isBlank()) {
            throw new IllegalArgumentException("Falta glowlab.admin.usuario en application.properties.");
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalArgumentException("Falta glowlab.admin.password en application.properties.");
        }
        return new CuentaUserDetailsService(adminRepository, clienteRepository);
    }

    /** Valida usuario + contraseña: busca la cuenta con el UserDetailsService y compara el hash con BCrypt. */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(userDetailsService);
        proveedor.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(proveedor);
    }

    // =====================================================================
    //  JWT (HS256)
    // =====================================================================

    /**
     * Clave HMAC compartida para firmar y verificar los tokens.
     * Se usan los bytes UTF-8 de {@code commerce.jwt.secret} tal cual (sin Base64 ni trim).
     */
    @Bean
    public SecretKey jwtKey(@Value("${commerce.jwt.secret:}") String secreto) {
        if (secreto == null || secreto.isEmpty() || secreto.isBlank()) {
            throw new IllegalArgumentException("commerce.jwt.secret no puede estar vacío.");
        }
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < BYTES_MINIMOS_HS256) {
            throw new IllegalArgumentException("commerce.jwt.secret debe tener al menos " + BYTES_MINIMOS_HS256
                    + " bytes (256 bits) para HS256; tiene " + bytes.length + ".");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    /** Firma los tokens al iniciar sesión (lo usa JwtService). */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey));
    }

    /**
     * Verifica cada token recibido: formato, firma HMAC-SHA256, vigencia (exp/nbf, con 60 s de tolerancia)
     * y que la cuenta siga existiendo con la misma contraseña (CuentaVigenteValidator).
     */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtKey, AdministradorRepository adminRepository, ClienteRepository clienteRepository) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), new CuentaVigenteValidator(adminRepository, clienteRepository)));
        return decoder;
    }

    /** El claim "scope" (ADMIN o CLIENTE) se convierte en la autoridad, sin prefijo. */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("scope");
        autoridades.setAuthorityPrefix("");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(autoridades);
        return conversor;
    }

    // =====================================================================
    //  Cadena de filtros
    // =====================================================================

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProblemHandlers problemas,
                                                   JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)          // API con Bearer token: sin cookies de sesión, sin CSRF
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Públicas: inicio de sesión, registro y cierre de sesión
                        .requestMatchers(HttpMethod.POST, "/api/admin/login", "/api/admin/logout",
                                "/api/clientes", "/api/clientes/login", "/api/clientes/primera-clave",
                                "/api/clientes/logout").permitAll()
                        // Protegidas: panel del administrador y cuenta de la clienta
                        .requestMatchers("/api/admin/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/clientes/yo", "/api/clientes/yo/**").hasAuthority(CLIENTE)
                        // Públicas: catálogo, carrito, compra, seguimiento, buzón… (con token opcional)
                        .requestMatchers("/api/**").permitAll()
                        .requestMatchers("/uploads/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(problemas)
                        .accessDeniedHandler(problemas))
                .exceptionHandling(e -> e.authenticationEntryPoint(problemas).accessDeniedHandler(problemas));
        return http.build();
    }

    /** CORS para el frontend (Live Server, IntelliJ o el .html abierto directo). Permite el encabezado Authorization. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(List.of("*"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Content-Disposition", "WWW-Authenticate"));
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", cors);
        return fuente;
    }
}
