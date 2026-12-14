package GlowLab.Backend.observer;

import GlowLab.Backend.dto.ClienteDTO;
import GlowLab.Backend.dto.VentaDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Información de una venta confirmada que se envía a todos los observadores.
 * Es un "record" de Java: una clase inmutable con getters automáticos (idVenta(), cliente(), ...).
 */
public record CompraEvento(
        int idVenta,
        ClienteDTO cliente,
        List<VentaDTO.ItemCarrito> items,
        BigDecimal total,
        int puntosGanados,
        LocalDateTime fecha
) {
}
