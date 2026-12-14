package GlowLab.Backend.security;

import GlowLab.Backend.entity.Administrador;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.repository.AdministradorRepository;
import GlowLab.Backend.repository.ClienteRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

/**
 * Validación extra del JWT, después de la firma y de {@code exp}: la cuenta debe seguir existiendo en MySQL
 * y su contraseña no debe haber cambiado desde que se emitió el token.
 * <p>
 * El token lleva en el claim {@code pwd} una huella (SHA-256 recortado) del hash BCrypt vigente al emitirlo.
 * Si el admin restablece la contraseña de una clienta, si la cuenta cambia su contraseña o si se elimina,
 * la huella ya no coincide y el token deja de valer (401). Así se recupera el "cerrar sesiones" sin guardar
 * sesiones en memoria: el servidor sigue siendo STATELESS y el dato vive en MySQL.
 */
public class CuentaVigenteValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error CUENTA_CAMBIO = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN,
            "La cuenta ya no existe o cambió su contraseña después de emitir el token", null);

    private final AdministradorRepository adminRepository;
    private final ClienteRepository clienteRepository;

    public CuentaVigenteValidator(AdministradorRepository adminRepository, ClienteRepository clienteRepository) {
        this.adminRepository = adminRepository;
        this.clienteRepository = clienteRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String huella = jwt.getClaimAsString(JwtService.CLAIM_HUELLA);
        Optional<String> hashActual;
        if (JwtService.esAdmin(jwt)) {
            hashActual = adminRepository.findByUsuario(jwt.getSubject()).map(Administrador::getPasswordHash);
        } else {
            Integer id = JwtService.idCliente(jwt);
            hashActual = id == null ? Optional.empty() : clienteRepository.findById(id).map(Cliente::getPasswordHash);
        }
        boolean vigente = huella != null && hashActual.map(JwtService::huella).filter(huella::equals).isPresent();
        return vigente ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(CUENTA_CAMBIO);
    }
}
