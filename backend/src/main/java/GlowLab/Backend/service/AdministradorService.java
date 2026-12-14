package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessRuleException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.UnauthorizedException;
import GlowLab.Backend.dto.VarianteProductoDTO;
import GlowLab.Backend.entity.Administrador;
import GlowLab.Backend.entity.Venta;
import GlowLab.Backend.repository.AdministradorRepository;
import GlowLab.Backend.repository.AlertaStockRepository;
import GlowLab.Backend.repository.DevolucionRepository;
import GlowLab.Backend.repository.PedidoRepository;
import GlowLab.Backend.repository.SugerenciaRepository;
import GlowLab.Backend.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Administrador: cuenta inicial, cambio de contraseña (BCrypt) y estadísticas del panel.
 * El inicio de sesión y el token JWT los maneja AuthService (no hay sesiones guardadas en memoria).
 */
@Service
public class AdministradorService {

    /** Sesión de administrador guardada en memoria (token -> usuario + vencimiento). */

    private final AdministradorRepository adminRepository;
    private final VarianteProductoService varianteService;
    private final VentaRepository ventaRepository;
    private final AlertaStockRepository alertaRepository;
    private final PedidoRepository pedidoRepository;
    private final DevolucionRepository devolucionRepository;
    private final SugerenciaRepository sugerenciaRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${glowlab.admin.usuario:admin}")
    private String adminUsuarioInicial;
    @Value("${glowlab.admin.password:GlowLab2026*}")
    private String adminPasswordInicial;
    @Value("${glowlab.admin.nombre:Administradora GlowLab}")
    private String adminNombreInicial;

    public AdministradorService(AdministradorRepository adminRepository, VarianteProductoService varianteService,
                                VentaRepository ventaRepository, AlertaStockRepository alertaRepository,
                                PedidoRepository pedidoRepository, DevolucionRepository devolucionRepository,
                                SugerenciaRepository sugerenciaRepository, PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.adminRepository = adminRepository;
        this.varianteService = varianteService;
        this.ventaRepository = ventaRepository;
        this.alertaRepository = alertaRepository;
        this.pedidoRepository = pedidoRepository;
        this.devolucionRepository = devolucionRepository;
        this.sugerenciaRepository = sugerenciaRepository;
    }

    /** Al arrancar, si no hay administradores, crea el inicial definido en application.properties. */
    @Transactional
    public void crearAdminInicial() {
        if (adminRepository.count() == 0) {
            Administrador a = new Administrador();
            a.setUsuario(adminUsuarioInicial);
            a.setPasswordHash(passwordEncoder.encode(adminPasswordInicial));
            a.setNombre(adminNombreInicial);
            adminRepository.save(a);
            System.out.println("[Admin] Usuario inicial creado: " + adminUsuarioInicial
                    + " (cambia la contraseña desde el panel)");
        }
    }

    /** Cambia la contraseña del administrador identificado por el token JWT (claim sub). */
    @Transactional
    public void cambiarPassword(String usuario, String actual, String nueva) {
        Administrador admin = adminRepository.findByUsuario(usuario)
                .orElseThrow(() -> new UnauthorizedException("Sesión no válida."));
        if (actual == null || !passwordEncoder.matches(actual, admin.getPasswordHash())) {
            throw new BusinessRuleException("La contraseña actual no es correcta.");
        }
        if (nueva == null || nueva.length() < 8) {
            throw new InvalidDataException("La nueva contraseña debe tener al menos 8 caracteres.");
        }
        admin.setPasswordHash(passwordEncoder.encode(nueva));
    }

    /** Estadísticas del panel calculadas con lambdas (count, sum, average). */
    @Transactional(readOnly = true)
    public Map<String, Object> resumenAdmin() {
        List<VarianteProductoDTO> inv = varianteService.inventario();
        List<Venta> ventas = ventaRepository.findAll();

        BigDecimal valorInventario = inv.stream()
                .map(v -> v.getPrecio().multiply(BigDecimal.valueOf(v.getStockActual())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalVendido = ventas.stream().map(Venta::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        double ticketPromedio = ventas.stream().mapToDouble(v -> v.getTotal().doubleValue()).average().orElse(0);
        double precioPromedio = inv.stream().mapToDouble(v -> v.getPrecio().doubleValue()).average().orElse(0);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("alertasPendientes", alertaRepository.countByAtendidaFalse());
        r.put("pedidosActivos", pedidoRepository.countByEstadoNotIn(PedidoService.ESTADOS_CERRADOS));
        r.put("devolucionesPendientes", devolucionRepository.countByEstadoIn(List.of("SOLICITADA", "APROBADA")));
        r.put("sugerenciasNuevas", sugerenciaRepository.countByEstado("NUEVA"));
        r.put("totalVariantes", inv.size());
        r.put("variantesStockBajo", inv.stream().filter(VarianteProductoDTO::isStockBajo).count());
        r.put("variantesAgotadas", inv.stream().filter(VarianteProductoDTO::isAgotado).count());
        r.put("proximasAVencer", inv.stream()
                .filter(v -> v.getFechaVencimiento() != null && v.getFechaVencimiento().isBefore(LocalDate.now().plusMonths(6)))
                .count());
        r.put("valorInventario", valorInventario);
        r.put("cantidadVentas", ventas.size());
        r.put("totalVendido", totalVendido);
        r.put("ticketPromedio", BigDecimal.valueOf(ticketPromedio).setScale(0, RoundingMode.HALF_UP));
        r.put("precioPromedio", BigDecimal.valueOf(precioPromedio).setScale(0, RoundingMode.HALF_UP));
        return r;
    }
}
