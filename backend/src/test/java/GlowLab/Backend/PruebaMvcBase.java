package GlowLab.Backend;

import GlowLab.Backend.config.SecurityConfig;
import GlowLab.Backend.controller.AdministradorController;
import GlowLab.Backend.controller.AuthController;
import GlowLab.Backend.controller.CategoriaController;
import GlowLab.Backend.controller.ClienteController;
import GlowLab.Backend.controller.PedidoController;
import GlowLab.Backend.controller.VarianteProductoController;
import GlowLab.Backend.entity.Administrador;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.repository.AdministradorRepository;
import GlowLab.Backend.repository.ClienteRepository;
import GlowLab.Backend.security.CuentaUserDetailsService;
import GlowLab.Backend.security.JwtService;
import GlowLab.Backend.security.SecurityProblemHandlers;
import GlowLab.Backend.service.AdministradorService;
import GlowLab.Backend.service.AuthService;
import GlowLab.Backend.service.BannerService;
import GlowLab.Backend.service.CategoriaService;
import GlowLab.Backend.service.ClienteService;
import GlowLab.Backend.service.PedidoService;
import GlowLab.Backend.service.ProductoService;
import GlowLab.Backend.service.VarianteProductoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;

/**
 * Base de las pruebas web: MockMvc sobre los controladores reales con la seguridad real
 * (SecurityConfig, JwtDecoder/JwtEncoder, AuthService, GlobalExceptionHandler, SecurityProblemHandlers).
 * Los services de negocio y los repositorios son mocks: no se necesita MySQL.
 */
@WebMvcTest(controllers = {AuthController.class, AdministradorController.class, ClienteController.class,
        CategoriaController.class, PedidoController.class, VarianteProductoController.class})
@Import({SecurityConfig.class, SecurityProblemHandlers.class, JwtService.class, AuthService.class})
public abstract class PruebaMvcBase {

    protected static final String CLAVE_ADMIN = "GlowLab2026*";
    protected static final String CLAVE_CLIENTE = "Girasol2026";
    protected static final String HASH_ADMIN = new BCryptPasswordEncoder().encode(CLAVE_ADMIN);
    protected static final String HASH_CLIENTE = new BCryptPasswordEncoder().encode(CLAVE_CLIENTE);
    protected static final int ID_CLIENTE = 5;
    protected static final String CODIGO_CLIENTE = "GLOW-1005";

    @Autowired protected MockMvc mvc;
    @Autowired protected JwtService jwtService;

    // Repositorios que usan UserDetailsService y CuentaVigenteValidator
    @MockitoBean protected AdministradorRepository adminRepository;
    @MockitoBean protected ClienteRepository clienteRepository;
    // Services de negocio (y los que usa BackendApplication al arrancar)
    @MockitoBean protected AdministradorService adminService;
    @MockitoBean protected ClienteService clienteService;
    @MockitoBean protected CategoriaService categoriaService;
    @MockitoBean protected PedidoService pedidoService;
    @MockitoBean protected VarianteProductoService varianteService;
    @MockitoBean protected BannerService bannerService;
    @MockitoBean protected ProductoService productoService;

    /** Registra el admin en el repositorio simulado. */
    protected Administrador adminExistente() {
        Administrador a = new Administrador();
        a.setUsuario("admin");
        a.setNombre("Administradora GlowLab");
        a.setPasswordHash(HASH_ADMIN);
        when(adminRepository.findByUsuario("admin")).thenReturn(Optional.of(a));
        return a;
    }

    /** Registra la clienta en el repositorio simulado. */
    protected Cliente clienteExistente() {
        Cliente c = new Cliente();
        c.setIdCliente(ID_CLIENTE);
        c.setCodigoUnico(CODIGO_CLIENTE);
        c.setNombre("Laura Gómez");
        c.setPasswordHash(HASH_CLIENTE);
        when(clienteRepository.findById(ID_CLIENTE)).thenReturn(Optional.of(c));
        when(clienteRepository.findByCodigoUnico(CODIGO_CLIENTE)).thenReturn(Optional.of(c));
        return c;
    }

    /** JWT válido de administrador, firmado con la clave real. */
    protected String tokenAdmin() {
        adminExistente();
        return jwtService.emitir(new CuentaUserDetailsService.Cuenta("admin", HASH_ADMIN,
                CuentaUserDetailsService.ADMIN, null, "Administradora GlowLab")).valor();
    }

    /** JWT válido de clienta. */
    protected String tokenCliente() {
        clienteExistente();
        return jwtService.emitir(new CuentaUserDetailsService.Cuenta(CODIGO_CLIENTE, HASH_CLIENTE,
                CuentaUserDetailsService.CLIENTE, ID_CLIENTE, "Laura Gómez")).valor();
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }
}
