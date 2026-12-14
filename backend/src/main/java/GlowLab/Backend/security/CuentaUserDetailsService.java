package GlowLab.Backend.security;

import GlowLab.Backend.entity.Administrador;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.repository.AdministradorRepository;
import GlowLab.Backend.repository.ClienteRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Carga las cuentas de GlowLab desde MySQL para el {@code AuthenticationManager}.
 * <p>
 * Hay dos tipos de cuenta y cada una tiene su propio login, así que AuthService antepone el tipo al nombre:
 * <ul>
 *   <li>{@code admin:<usuario>} → tabla administradores, autoridad {@link #ADMIN}</li>
 *   <li>{@code cliente:<código GLOW-1042 o correo>} → tabla clientes, autoridad {@link #CLIENTE}</li>
 * </ul>
 * Son autoridades simples del tipo de cuenta, no roles: no hay jerarquía ni permisos adicionales.
 * Las contraseñas solo se comparan como hash BCrypt; nunca se leen ni se devuelven en texto plano.
 */
public class CuentaUserDetailsService implements UserDetailsService {

    public static final String ADMIN = "ADMIN";
    public static final String CLIENTE = "CLIENTE";
    public static final String PREFIJO_ADMIN = "admin:";
    public static final String PREFIJO_CLIENTE = "cliente:";
    private static final String INVITADO = "INVITADO";

    /**
     * Cuenta autenticada.
     *
     * @param sujeto    valor del claim {@code sub} del JWT: usuario del admin o código único de la clienta
     * @param hash      hash BCrypt (solo lo usa DaoAuthenticationProvider para comparar)
     * @param tipo      {@link #ADMIN} o {@link #CLIENTE}
     * @param idCliente id de la clienta (null para el admin)
     * @param nombre    nombre para mostrar
     */
    public record Cuenta(String sujeto, String hash, String tipo, Integer idCliente, String nombre) implements UserDetails {
        @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority(tipo)); }
        @Override public String getPassword() { return hash; }
        @Override public String getUsername() { return sujeto; }
        @Override public String toString() { return "Cuenta[" + tipo + " " + sujeto + "]"; }   // sin el hash
    }

    private final AdministradorRepository adminRepository;
    private final ClienteRepository clienteRepository;

    public CuentaUserDetailsService(AdministradorRepository adminRepository, ClienteRepository clienteRepository) {
        this.adminRepository = adminRepository;
        this.clienteRepository = clienteRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String nombre) throws UsernameNotFoundException {
        if (nombre == null || nombre.isBlank()) throw new UsernameNotFoundException("Cuenta no encontrada");
        if (nombre.startsWith(PREFIJO_ADMIN)) {
            String usuario = nombre.substring(PREFIJO_ADMIN.length()).trim();
            Administrador a = adminRepository.findByUsuario(usuario)
                    .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada"));
            return new Cuenta(a.getUsuario(), a.getPasswordHash(), ADMIN, null, a.getNombre());
        }
        if (nombre.startsWith(PREFIJO_CLIENTE)) {
            String id = nombre.substring(PREFIJO_CLIENTE.length()).trim();
            Optional<Cliente> c = id.contains("@")
                    ? clienteRepository.findFirstByEmailIgnoreCaseAndCodigoUnicoNot(id, INVITADO)
                    : clienteRepository.findByCodigoUnico(id.toUpperCase());
            Cliente cliente = c.filter(x -> !INVITADO.equals(x.getCodigoUnico()) && x.getPasswordHash() != null)
                    .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada"));
            return new Cuenta(cliente.getCodigoUnico(), cliente.getPasswordHash(), CLIENTE, cliente.getIdCliente(), cliente.getNombre());
        }
        throw new UsernameNotFoundException("Cuenta no encontrada");
    }
}
