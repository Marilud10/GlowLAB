package GlowLab.Backend.observer;

import GlowLab.Backend.dto.VentaDTO;
import GlowLab.Backend.service.AlertaStockService;
import org.springframework.stereotype.Component;

/**
 * Observador de stock: después de cada venta revisa las variantes vendidas.
 * Si alguna quedó con stock_actual <= stock_minimo:
 *  1) Se asegura de que exista una alerta pendiente en la tabla alertas_stock
 *     (normalmente ya la creó el trigger trg_after_insert_detalle_venta; si el trigger
 *     no estuviera instalado, la crea aquí como respaldo, sin duplicar).
 *  2) Registra la alerta en el archivo reportes/alertas_log.txt (BufferedWriter).
 */
@Component
public class AlertaStockObserver implements CompraObserver {

    private final AlertaStockService alertaService;

    public AlertaStockObserver(AlertaStockService alertaService) {
        this.alertaService = alertaService;
    }

    @Override
    public void onCompraConfirmada(CompraEvento evento) {
        evento.items().stream()
                .map(VentaDTO.ItemCarrito::getIdVariante)
                .distinct()
                .forEach(alertaService::revisarDespuesDeVenta);
    }
}
