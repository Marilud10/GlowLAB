package GlowLab.Backend.security;

import GlowLab.Backend.PruebaMvcBase;
import GlowLab.Backend.config.SecurityConfig;
import GlowLab.Backend.entity.Cliente;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ciclo de vida del JWT con MockMvc: emisión en el login, acceso con token válido y rechazo (401/403)
 * de credenciales incorrectas y de tokens ausentes, mal formados, con firma inválida, vencidos o
 * emitidos antes de un cambio de contraseña.
 */
class SeguridadJwtTest extends PruebaMvcBase {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final MediaType PROBLEM = MediaType.APPLICATION_PROBLEM_JSON;

    private static JsonNode parte(String jwt, int i) {
        return JSON.readTree(new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[i]), StandardCharsets.UTF_8));
    }

    private String loginAdmin(String usuario, String clave) {
        return "{\"usuario\":\"" + usuario + "\",\"password\":\"" + clave + "\"}";
    }

    // ------------------------------------------------------------------ emisión

    @Test
    void loginAdmin_conCredencialesCorrectas_emiteJwtHs256ConSubIatExp() throws Exception {
        adminExistente();
        MvcResult r = mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON).content(loginAdmin("admin", CLAVE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(28800))
                .andExpect(jsonPath("$.tipoCuenta").value("ADMIN"))
                .andExpect(jsonPath("$.nombre").value("Administradora GlowLab"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andReturn();
        String jwt = JSON.readTree(r.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("accessToken").asString();

        assertThat(jwt.split("\\.")).hasSize(3);
        JsonNode cabecera = parte(jwt, 0);
        assertThat(cabecera.get("alg").asString()).isEqualTo("HS256");
        assertThat(cabecera.get("typ").asString()).isEqualTo("JWT");
        JsonNode payload = parte(jwt, 1);
        assertThat(payload.get("sub").asString()).isEqualTo("admin");
        assertThat(payload.get("scope").asString()).isEqualTo("ADMIN");
        assertThat(payload.get("exp").asLong() - payload.get("iat").asLong()).isEqualTo(28800);
        assertThat(payload.toString()).doesNotContain(CLAVE_ADMIN, HASH_ADMIN);   // ni contraseña ni hash

        // El mismo token abre una ruta protegida
        when(adminService.resumenAdmin()).thenReturn(Map.of("ventasHoy", 3));
        mvc.perform(get("/api/admin/resumen").header("Authorization", bearer(jwt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ventasHoy").value(3));
    }

    @Test
    void loginCliente_conCodigo_emiteJwtDeClienta() throws Exception {
        Cliente c = clienteExistente();
        when(clienteService.codigoSinPassword(CODIGO_CLIENTE)).thenReturn(Optional.empty());
        mvc.perform(post("/api/clientes/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"" + CODIGO_CLIENTE + "\",\"password\":\"" + CLAVE_CLIENTE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoCuenta").value("CLIENTE"))
                .andExpect(jsonPath("$.expiresIn").value(604800));
        assertThat(c.getCodigoUnico()).isEqualTo(CODIGO_CLIENTE);
    }

    // ------------------------------------------------------------------ credenciales

    @Test
    void loginConContrasenaIncorrecta_o_usuarioInexistente_devuelve401ConElMismoMensaje() throws Exception {
        adminExistente();
        for (String cuerpo : new String[]{loginAdmin("admin", "otraClave1"), loginAdmin("nadie", CLAVE_ADMIN)}) {
            mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                    .andExpect(jsonPath("$.type").value("urn:glowlab:problema:no-autorizado"))
                    .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos."))
                    .andExpect(jsonPath("$.accessToken").doesNotExist());
        }
    }

    @Test
    void loginConCamposVacios_devuelve400ConElCampoAfectado() throws Exception {
        mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON).content(loginAdmin(" ", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.usuario[0]").value("Escribe tu usuario, código o correo."))
                .andExpect(jsonPath("$.errors.password[0]").value("Escribe tu contraseña."));
    }

    @Test
    void loginDeCuentaAntiguaSinContrasena_devuelve409ConElCodigo() throws Exception {
        when(clienteService.codigoSinPassword("GLOW-1003")).thenReturn(Optional.of("GLOW-1003"));
        mvc.perform(post("/api/clientes/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"GLOW-1003\",\"password\":\"loquesea1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:requiere-crear-password"))
                .andExpect(jsonPath("$.codigo").value("GLOW-1003"));
    }

    // ------------------------------------------------------------------ tokens rechazados (401)

    @Test
    void rutaProtegidaSinToken_devuelve401() throws Exception {
        mvc.perform(get("/api/admin/resumen"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:no-autorizado"))
                .andExpect(jsonPath("$.instance").value(org.hamcrest.Matchers.startsWith("urn:uuid:")));
    }

    @Test
    void tokenMalFormado_devuelve401() throws Exception {
        mvc.perform(get("/api/clientes/yo").header("Authorization", "Bearer esto-no-es-un-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.containsString("invalid_token")))
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:token-no-valido"));
    }

    @Test
    void tokenConFirmaInvalida_devuelve401() throws Exception {
        adminExistente();
        // Mismo contenido, firmado con otra clave: la firma HMAC-SHA256 no coincide
        var otraClave = new SecretKeySpec("otra-clave-distinta-de-al-menos-32-bytes!!".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtService falsificador = new JwtService(new NimbusJwtEncoder(new ImmutableSecret<>(otraClave)),
                Duration.ofHours(8), Duration.ofDays(7), Clock.systemUTC());
        String falso = falsificador.emitir(new CuentaUserDetailsService.Cuenta("admin", HASH_ADMIN, "ADMIN", null, "X")).valor();
        mvc.perform(get("/api/admin/resumen").header("Authorization", bearer(falso)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:token-no-valido"));
    }

    @Test
    void tokenConPayloadAlterado_devuelve401() throws Exception {
        String[] partes = tokenCliente().split("\\.");
        // Cambiar scope a ADMIN en el payload sin poder volver a firmar
        String payload = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8).replace("CLIENTE", "ADMIN");
        String alterado = partes[0] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + partes[2];
        mvc.perform(get("/api/admin/resumen").header("Authorization", bearer(alterado)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenVencido_devuelve401SesionExpirada() throws Exception {
        clienteExistente();
        // Emitido hace 2 horas con 1 hora de vigencia (supera los 60 s de tolerancia del reloj)
        JwtService delPasado = new JwtService(jwtEncoderReal(), Duration.ofHours(1), Duration.ofHours(1),
                Clock.offset(Clock.systemUTC(), Duration.ofHours(-2)));
        String vencido = delPasado.emitir(new CuentaUserDetailsService.Cuenta(CODIGO_CLIENTE, HASH_CLIENTE, "CLIENTE", ID_CLIENTE, "Laura")).valor();
        mvc.perform(get("/api/clientes/yo").header("Authorization", bearer(vencido)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:sesion-expirada"))
                .andExpect(jsonPath("$.detail").value("Tu sesión expiró. Ingresa de nuevo."));
    }

    @Test
    void tokenEmitidoAntesDeCambiarLaContrasena_dejaDeValer() throws Exception {
        String token = tokenCliente();
        Cliente c = clienteExistente();
        c.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("NuevaClave2026"));
        mvc.perform(get("/api/clientes/yo").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:token-no-valido"));
    }

    // ------------------------------------------------------------------ permisos (403) y rutas públicas

    @Test
    void tokenDeClientaEnRutaDeAdmin_devuelve403() throws Exception {
        mvc.perform(get("/api/admin/resumen").header("Authorization", bearer(tokenCliente())))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:acceso-denegado"))
                .andExpect(jsonPath("$.detail").value("Esta sección es solo para el administrador."));
    }

    @Test
    void tokenValidoDeClienta_entraASuCuenta() throws Exception {
        String token = tokenCliente();
        mvc.perform(get("/api/clientes/yo").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        org.mockito.Mockito.verify(clienteService).clientePorId(ID_CLIENTE);
    }

    @Test
    void rutaPublica_noNecesitaToken() throws Exception {
        mvc.perform(get("/api/categorias")).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ configuración

    @Test
    void claveJwtVaciaOCorta_esRechazadaAlArrancar() {
        SecurityConfig config = new SecurityConfig();
        assertThatThrownBy(() -> config.jwtKey("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> config.jwtKey("   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> config.jwtKey("solo-31-bytes-xxxxxxxxxxxxxxxxx")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
        assertThat(config.jwtKey("exactamente-32-bytes-xxxxxxxxxxx").getEncoded()).hasSize(32);
    }

    @Test
    void credencialesDelAdminInicialVacias_sonRechazadas() {
        SecurityConfig config = new SecurityConfig();
        assertThatThrownBy(() -> config.userDetailsService(" ", "x", adminRepository, clienteRepository))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> config.userDetailsService("admin", "", adminRepository, clienteRepository))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void bcryptUsaSaltAleatorio() {
        PasswordEncoder bcrypt = new SecurityConfig().passwordEncoder();
        String h1 = bcrypt.encode(CLAVE_CLIENTE);
        String h2 = bcrypt.encode(CLAVE_CLIENTE);
        assertThat(h1).isNotEqualTo(h2).startsWith("$2a$10$").doesNotContain(CLAVE_CLIENTE);
        assertThat(bcrypt.matches(CLAVE_CLIENTE, h1)).isTrue();
        assertThat(bcrypt.matches(CLAVE_CLIENTE, h2)).isTrue();
    }

    private org.springframework.security.oauth2.jwt.JwtEncoder jwtEncoderReal() {
        SecurityConfig config = new SecurityConfig();
        return config.jwtEncoder(config.jwtKey("glowlab-desarrollo-clave-hs256-cambiar-en-produccion-2026"));
    }
}
