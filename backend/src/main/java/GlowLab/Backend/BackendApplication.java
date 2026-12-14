package GlowLab.Backend;

import GlowLab.Backend.service.AdministradorService;
import GlowLab.Backend.service.BannerService;
import GlowLab.Backend.service.ClienteService;
import GlowLab.Backend.service.ProductoService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Punto de entrada de GlowLab.
 * Ejecuta esta clase desde IntelliJ (botón ▶) y la API queda en http://localhost:8081/api
 *
 * Capas: Controller -> Service -> Repository (Spring Data JPA) -> Entity (Hibernate) -> MySQL
 */
@SpringBootApplication
public class BackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
        System.out.println("✨ GlowLab API lista en http://localhost:8081/api");
    }

    /**
     * Al arrancar: crea el administrador inicial (si no hay ninguno), el cliente técnico INVITADO,
     * el banner por defecto y la ficha de los productos iniciales que aún no la tienen.
     */
    @Bean
    ApplicationRunner datosIniciales(AdministradorService adminService, ClienteService clienteService,
                                     BannerService bannerService, ProductoService productoService) {
        return args -> {
            adminService.crearAdminInicial();
            clienteService.asegurarInvitado();
            bannerService.asegurarBanner();
            productoService.fichasIniciales();
        };
    }
}
