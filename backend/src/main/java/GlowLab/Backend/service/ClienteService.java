package GlowLab.Backend.service;

import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.exception.BusinessRuleException;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.exception.ResourceNotFoundException;
import GlowLab.Backend.exception.UnauthorizedException;
import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.entity.Devolucion;
import GlowLab.Backend.entity.Pedido;
import GlowLab.Backend.entity.Venta;
import GlowLab.Backend.repository.ClienteRepository;
import GlowLab.Backend.repository.CorreoEnviadoRepository;
import GlowLab.Backend.repository.DetalleVentaRepository;
import GlowLab.Backend.repository.DevolucionItemRepository;
import GlowLab.Backend.repository.DevolucionRepository;
import GlowLab.Backend.repository.PedidoHistorialRepository;
import GlowLab.Backend.repository.PedidoRepository;
import GlowLab.Backend.repository.SugerenciaRepository;
import GlowLab.Backend.repository.VentaRepository;
import GlowLab.Backend.util.ArchivoTxtUtil;
import GlowLab.Backend.util.CorreoUtil;
import jakarta.persistence.EntityManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/**
 * Clientes: cuenta con código único + contraseña (BCrypt; el login y el token JWT los maneja AuthService),
 * perfil, puntos y nivel, y la gestión de clientes del administrador.
 */
@Service
public class ClienteService {

    public static final String INVITADO = ClienteRepository.INVITADO;

    /** Sesión de cliente (token -> id del cliente + vencimiento). */

    private final ClienteRepository clienteRepository;
    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleRepository;
    private final PedidoRepository pedidoRepository;
    private final PedidoHistorialRepository historialRepository;
    private final DevolucionRepository devolucionRepository;
    private final DevolucionItemRepository devolucionItemRepository;
    private final SugerenciaRepository sugerenciaRepository;
    private final CorreoEnviadoRepository correoRepository;
    private final CorreoEnviadoService correoService;
    private final ArchivoTxtUtil archivoTxt;
    private final EntityManager em;

    private final PasswordEncoder passwordEncoder;

    public ClienteService(ClienteRepository clienteRepository, VentaRepository ventaRepository,
                          DetalleVentaRepository detalleRepository, PedidoRepository pedidoRepository,
                          PedidoHistorialRepository historialRepository, DevolucionRepository devolucionRepository,
                          DevolucionItemRepository devolucionItemRepository, SugerenciaRepository sugerenciaRepository,
                          CorreoEnviadoRepository correoRepository, CorreoEnviadoService correoService,
                          ArchivoTxtUtil archivoTxt, EntityManager em, PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.clienteRepository = clienteRepository;
        this.ventaRepository = ventaRepository;
        this.detalleRepository = detalleRepository;
        this.pedidoRepository = pedidoRepository;
        this.historialRepository = historialRepository;
        this.devolucionRepository = devolucionRepository;
        this.devolucionItemRepository = devolucionItemRepository;
        this.sugerenciaRepository = sugerenciaRepository;
        this.correoRepository = correoRepository;
        this.correoService = correoService;
        this.archivoTxt = archivoTxt;
        this.em = em;
    }

    // =====================================================================
    //  Conversión entidad -> DTO (lo que recibe el frontend)
    // =====================================================================

    public ClienteDTO aDTO(Cliente c) {
        ClienteDTO d = new ClienteDTO(c.getIdCliente(), c.getCodigoUnico(), c.getNombre(), c.getContacto(),
                c.getPuntos(), c.getNivel(), c.getFechaRegistro());
        d.setAvatarUrl(c.getAvatarUrl());
        d.setEmail(c.getEmail());
        d.setAlertasCorreo(c.isAlertasCorreo());
        d.setTienePassword(c.getPasswordHash() != null);
        return d;
    }

    // =====================================================================
    //  Registro y primera contraseña (el token lo emite AuthService)
    // =====================================================================

    /** synchronized: evita que dos registros simultáneos generen el mismo código. Devuelve la cuenta creada. */
    public synchronized ClienteDTO registrarCliente(ClienteDTO.Registro d) {
        if (d == null || d.nombre() == null || d.nombre().isBlank()) {
            throw new InvalidDataException("El nombre es obligatorio para inscribirte.");
        }
        String nombreLimpio = d.nombre().trim();
        if (nombreLimpio.length() > 100) {
            throw new InvalidDataException("El nombre no puede superar 100 caracteres.");
        }
        validarPasswordNueva(d.password());
        String email = limpiarEmail(d.email(), 0);
        boolean alertas = d.alertasCorreo() == null || d.alertasCorreo();
        if (alertas && email == null) alertas = false;
        String contactoLimpio = (d.contacto() == null || d.contacto().isBlank()) ? null : recortar(d.contacto(), 100);

        int numero = 1000 + clienteRepository.maxIdCliente() + 1;
        String codigo = "GLOW-" + numero;
        while (clienteRepository.existsByCodigoUnico(codigo)) {      // garantiza que no se repita
            numero++;
            codigo = "GLOW-" + numero;
        }
        Cliente c = new Cliente();
        c.setCodigoUnico(codigo);
        c.setNombre(nombreLimpio);
        c.setContacto(contactoLimpio);
        c.setEmail(email);
        c.setPasswordHash(passwordEncoder.encode(d.password()));
        c.setAlertasCorreo(alertas);
        c.setNivel("BRONCE");
        c = clienteRepository.save(c);
        if (email != null) {
            correoService.enviarAsync(c.getIdCliente(), null, "BIENVENIDA", email, "¡Bienvenida al GlowClub, " + nombreLimpio.split(" ")[0] + "! 🌻",
                    "Hola " + nombreLimpio.split(" ")[0] + ",\n\nTu cuenta GlowLab está lista.\nTu código único es: " + codigo
                            + "\n\nCon tu cuenta sumas puntos en cada compra, subes a PLATA (5%) u ORO (10%),"
                            + "\nhaces seguimiento de tus pedidos, pides devoluciones y recibes alertas de productos"
                            + "\nexclusivos a punto de agotarse.\n\n¡Brilla como un girasol!");
        }
        return aDTO(c);
    }

    /**
     * Cuenta antigua (de antes de las contraseñas) que todavía no tiene contraseña:
     * devuelve su código para que cree una. Vacío si no existe o ya tiene contraseña.
     */
    @Transactional(readOnly = true)
    public Optional<String> codigoSinPassword(String identificador) {
        if (!tieneTexto(identificador)) return Optional.empty();
        String id = identificador.trim();
        Optional<Cliente> c = id.contains("@") ? clienteRepository.findFirstByEmailIgnoreCaseAndCodigoUnicoNot(id, INVITADO)
                : clienteRepository.findByCodigoUnico(id.toUpperCase());
        return c.filter(x -> !INVITADO.equals(x.getCodigoUnico()) && x.getPasswordHash() == null).map(Cliente::getCodigoUnico);
    }

    /** Clientes antiguos (de antes de las contraseñas) crean su contraseña la primera vez que entran. */
    @Transactional
    public ClienteDTO crearPasswordInicial(String codigo, String password) {
        Cliente c = buscarPorCodigo(codigo);
        if (INVITADO.equals(c.getCodigoUnico()) || c.getPasswordHash() != null) {
            throw new BusinessConflictException("Esta cuenta ya tiene contraseña. Inicia sesión normalmente.");
        }
        validarPasswordNueva(password);
        c.setPasswordHash(passwordEncoder.encode(password));
        return aDTO(c);
    }

    // =====================================================================
    //  Consultas
    // =====================================================================

    /** Entidad del cliente con sesión (lanza error si ya no existe). */
    @Transactional(readOnly = true)
    public Cliente entidad(int idCliente) {
        return clienteRepository.findById(idCliente)
                .orElseThrow(() -> new UnauthorizedException("Tu sesión ya no es válida. Ingresa de nuevo."));
    }

    @Transactional(readOnly = true)
    public ClienteDTO clientePorId(int idCliente) {
        return aDTO(entidad(idCliente));
    }

    @Transactional(readOnly = true)
    public Optional<Cliente> buscarEntidad(int idCliente) {
        return clienteRepository.findById(idCliente);
    }

    @Transactional(readOnly = true)
    public Cliente buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new InvalidDataException("Ingresa tu código único (ej. GLOW-1042).");
        }
        String c = codigo.trim().toUpperCase();
        return clienteRepository.findByCodigoUnico(c)
                .orElseThrow(() -> new ResourceNotFoundException("No encontramos el código " + c + ". Revisa que esté bien escrito."));
    }

    /** Cliente técnico que se usa en las compras sin registro. */
    @Transactional(readOnly = true)
    public Cliente invitado() {
        return clienteRepository.findByCodigoUnico(INVITADO).orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<Cliente> suscritosAlertas() {
        return clienteRepository.suscritosAlertas();
    }

    // =====================================================================
    //  Perfil, contraseña y alertas
    // =====================================================================

    @Transactional
    public void cambiarPasswordCliente(int idCliente, String actual, String nueva) {
        Cliente c = entidad(idCliente);
        boolean ok = c.getPasswordHash() != null && actual != null && passwordEncoder.matches(actual, c.getPasswordHash());
        if (!ok) throw new BusinessRuleException("La contraseña actual no es correcta.");
        validarPasswordNueva(nueva);
        c.setPasswordHash(passwordEncoder.encode(nueva));
    }

    @Transactional
    public ClienteDTO cambiarAlertas(int idCliente, boolean activas) {
        Cliente c = entidad(idCliente);
        if (activas && !CorreoUtil.esCorreoValido(c.getEmail())) {
            throw new BusinessRuleException("Agrega un correo válido en tu perfil para recibir las alertas.");
        }
        c.setAlertasCorreo(activas);
        return aDTO(c);
    }

    @Transactional
    public ClienteDTO actualizarPerfil(int idCliente, ClienteDTO.Perfil d) {
        Cliente c = entidad(idCliente);
        if (d == null || !tieneTexto(d.nombre())) throw new InvalidDataException("El nombre es obligatorio.");
        if (d.nombre().trim().length() > 100) throw new InvalidDataException("El nombre no puede superar 100 caracteres.");
        String email = limpiarEmail(d.email(), idCliente);
        boolean teniaAlertas = c.isAlertasCorreo();
        c.setNombre(d.nombre().trim());
        c.setContacto(recortar(d.contacto(), 100));
        c.setEmail(email);
        c.setAvatarUrl(limpiarAvatar(d.avatarUrl()));
        if (email == null && teniaAlertas) c.setAlertasCorreo(false);
        return aDTO(c);
    }

    @Transactional
    public ClienteDTO subirAvatar(int idCliente, MultipartFile imagen) {
        Cliente c = entidad(idCliente);
        c.setAvatarUrl(archivoTxt.guardarImagen(imagen));
        return aDTO(c);
    }

    /** Avatar: vacío, "preset:<icono>" o una imagen subida (/uploads/...). */
    private String limpiarAvatar(String valor) {
        if (!tieneTexto(valor)) return null;
        String v = valor.trim();
        if (v.startsWith("preset:")) {
            if (!CategoriaService.ICONOS.contains(v.substring(7))) throw new InvalidDataException("Avatar no válido.");
            return v;
        }
        if (v.startsWith("/uploads/") && v.length() <= 500) return v;
        throw new InvalidDataException("Avatar no válido.");
    }

    private void validarPasswordNueva(String password) {
        if (password == null || password.length() < 8) {
            throw new InvalidDataException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (!password.matches(".*[A-Za-zÁÉÍÓÚáéíóúÑñ].*") || !password.matches(".*\\d.*")) {
            throw new InvalidDataException("La contraseña debe tener letras y números.");
        }
        if (password.length() > 72) throw new InvalidDataException("La contraseña es demasiado larga (máx. 72).");
    }

    /** Valida y normaliza un correo; null si viene vacío. Revisa que no esté usado por otra cuenta. */
    private String limpiarEmail(String email, int idClienteActual) {
        if (!tieneTexto(email)) return null;
        String e = email.trim().toLowerCase();
        if (!CorreoUtil.esCorreoValido(e) || e.length() > 120) throw new InvalidDataException("Escribe un correo válido.");
        if (clienteRepository.existsByEmailIgnoreCaseAndIdClienteNot(e, idClienteActual)) {
            throw new BusinessConflictException("Ese correo ya está registrado en otra cuenta.");
        }
        return e;
    }

    // =====================================================================
    //  Puntos y nivel (procedimiento almacenado sp_actualizar_nivel_cliente)
    // =====================================================================

    @Transactional
    public void sumarPuntos(int idCliente, int puntos) {
        clienteRepository.sumarPuntos(idCliente, puntos);
        clienteRepository.actualizarNivel(idCliente);
    }

    @Transactional
    public void restarPuntos(int idCliente, int puntos) {
        clienteRepository.restarPuntos(idCliente, puntos);
        clienteRepository.actualizarNivel(idCliente);
    }

    // =====================================================================
    //  Administrador: clientes
    // =====================================================================

    @Transactional(readOnly = true)
    public List<ClienteDTO> listarClientes() {
        Map<Integer, Long> compras = ventaRepository.comprasPorCliente().stream()
                .collect(Collectors.toMap(f -> (Integer) f[0], f -> (Long) f[1]));
        return clienteRepository.findByCodigoUnicoNotOrderByFechaRegistroDesc(INVITADO).stream()
                .map(c -> {
                    ClienteDTO d = aDTO(c);
                    d.setCantidadCompras(compras.getOrDefault(c.getIdCliente(), 0L).intValue());
                    return d;
                })
                .toList();
    }

    @Transactional
    public ClienteDTO actualizarCliente(int idCliente, ClienteDTO.DatosAdmin d) {
        if (!tieneTexto(d.nombre())) throw new InvalidDataException("El nombre es obligatorio.");
        if (d.nombre().trim().length() > 100) throw new InvalidDataException("El nombre no puede superar 100 caracteres.");
        if (d.puntos() == null || d.puntos() < 0) throw new InvalidDataException("Los puntos deben ser 0 o más.");
        String contacto = tieneTexto(d.contacto()) ? d.contacto().trim() : null;
        String email = limpiarEmail(d.email(), idCliente);
        Cliente c = clienteRepository.findById(idCliente)
                .orElseThrow(() -> new ResourceNotFoundException("El cliente #" + idCliente + " no existe."));
        c.setNombre(d.nombre().trim());
        c.setContacto(contacto);
        c.setEmail(email);
        c.setPuntos(d.puntos());
        if (tieneTexto(d.nuevaPassword())) {   // el admin restablece la contraseña de la clienta
            validarPasswordNueva(d.nuevaPassword());
            c.setPasswordHash(passwordEncoder.encode(d.nuevaPassword()));
        }
        clienteRepository.flush();
        clienteRepository.actualizarNivel(idCliente);   // recalcula BRONCE/PLATA/ORO
        em.refresh(c);
        return aDTO(c);
    }

    /** Elimina el cliente y su historial de compras, devoluciones y correos (todo en una sola transacción). */
    @Transactional
    public String eliminarCliente(int idCliente) {
        Cliente c = clienteRepository.findById(idCliente)
                .filter(x -> !INVITADO.equals(x.getCodigoUnico()))
                .orElseThrow(() -> new ResourceNotFoundException("El cliente #" + idCliente + " no existe."));
        String codigo = c.getCodigoUnico();
        long compras = ventaRepository.countByClienteIdCliente(idCliente);

        for (Devolucion d : devolucionRepository.findByClienteIdCliente(idCliente)) {
            devolucionItemRepository.deleteAll(d.getItems());
            devolucionRepository.delete(d);
        }
        devolucionRepository.flush();
        correoRepository.eliminarDeCliente(idCliente);
        sugerenciaRepository.desvincularCliente(idCliente);
        for (Pedido p : pedidoRepository.findByVentaClienteIdCliente(idCliente)) {
            historialRepository.deleteAll(p.getHistorial());
            pedidoRepository.delete(p);
        }
        pedidoRepository.flush();
        for (Venta v : ventaRepository.findByClienteIdCliente(idCliente)) {
            detalleRepository.deleteAll(v.getDetalles());
            ventaRepository.delete(v);
        }
        ventaRepository.flush();
        clienteRepository.deleteById(idCliente);
        return "Cliente " + codigo + " eliminado" + (compras > 0 ? " junto con sus " + compras + " compras." : ".");
    }

    // =====================================================================
    //  Datos iniciales
    // =====================================================================

    /** Cliente técnico para las compras sin registro (no puede iniciar sesión). */
    @Transactional
    public void asegurarInvitado() {
        if (clienteRepository.existsByCodigoUnico(INVITADO)) return;
        Cliente c = new Cliente();
        c.setCodigoUnico(INVITADO);
        c.setNombre("Compra sin registro");
        c.setNivel("BRONCE");
        c.setAlertasCorreo(false);
        clienteRepository.save(c);
    }
}
