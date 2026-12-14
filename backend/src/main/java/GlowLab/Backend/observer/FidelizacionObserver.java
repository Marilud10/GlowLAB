package GlowLab.Backend.observer;

import GlowLab.Backend.service.ClienteService;
import org.springframework.stereotype.Component;

/**
 * Observador de fidelización: suma los puntos ganados y recalcula el nivel
 * del cliente con el procedimiento almacenado sp_actualizar_nivel_cliente.
 */
@Component
public class FidelizacionObserver implements CompraObserver {

    private final ClienteService clienteService;

    public FidelizacionObserver(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @Override
    public void onCompraConfirmada(CompraEvento evento) {
        if (ClienteService.INVITADO.equals(evento.cliente().getCodigoUnico())) return; // compras sin cuenta no suman puntos
        clienteService.sumarPuntos(evento.cliente().getIdCliente(), evento.puntosGanados());
        System.out.printf("[Fidelización] %s ganó %d puntos (venta #%d)%n",
                evento.cliente().getCodigoUnico(), evento.puntosGanados(), evento.idVenta());
    }
}
