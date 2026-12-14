package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Clientes: consultas derivadas, JPQL y el procedimiento almacenado del nivel. */
public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    String INVITADO = "INVITADO";

    Optional<Cliente> findByCodigoUnico(String codigoUnico);

    boolean existsByCodigoUnico(String codigoUnico);

    /** Login por correo (sin distinguir mayúsculas), nunca el cliente técnico INVITADO. */
    Optional<Cliente> findFirstByEmailIgnoreCaseAndCodigoUnicoNot(String email, String codigoExcluido);

    boolean existsByEmailIgnoreCaseAndIdClienteNot(String email, Integer idExcluido);

    /** Listado del admin (sin el cliente técnico de compras sin registro). */
    List<Cliente> findByCodigoUnicoNotOrderByFechaRegistroDesc(String codigoExcluido);

    @Query("SELECT COALESCE(MAX(c.idCliente), 0) FROM Cliente c")
    int maxIdCliente();

    /** Clientas registradas que aceptaron alertas de productos exclusivos por correo. */
    @Query("""
            SELECT c FROM Cliente c
            WHERE c.alertasCorreo = TRUE AND c.email IS NOT NULL AND c.email LIKE '%@%'
              AND c.passwordHash IS NOT NULL AND c.codigoUnico <> 'INVITADO'""")
    List<Cliente> suscritosAlertas();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Cliente c SET c.puntos = c.puntos + :puntos WHERE c.idCliente = :id")
    int sumarPuntos(@Param("id") Integer idCliente, @Param("puntos") int puntos);

    /** Resta puntos sin bajar de 0. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Cliente c SET c.puntos = CASE WHEN c.puntos - :puntos < 0 THEN 0 ELSE c.puntos - :puntos END WHERE c.idCliente = :id")
    int restarPuntos(@Param("id") Integer idCliente, @Param("puntos") int puntos);

    /** Procedimiento almacenado sp_actualizar_nivel_cliente: recalcula BRONCE / PLATA / ORO. */
    @Procedure(procedureName = "sp_actualizar_nivel_cliente")
    void actualizarNivel(@Param("p_id_cliente") Integer idCliente);
}
