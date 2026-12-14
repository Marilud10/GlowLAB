package GlowLab.Backend.observer;

import GlowLab.Backend.dto.VentaDTO;
import GlowLab.Backend.dto.VarianteProductoDTO;
import GlowLab.Backend.entity.Cliente;
import GlowLab.Backend.service.ClienteService;
import GlowLab.Backend.service.CorreoEnviadoService;
import GlowLab.Backend.service.VarianteProductoService;
import GlowLab.Backend.util.ArchivoTxtUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Observador de beneficios: cuando una venta deja un producto EXCLUSIVO en sus últimas unidades,
 * envía un correo a las clientas registradas que activaron las alertas.
 * (Beneficio real de crear una cuenta en GlowLab.)
 */
@Component
public class CorreoExclusivosObserver implements CompraObserver {

    private final VarianteProductoService varianteService;
    private final ClienteService clienteService;
    private final CorreoEnviadoService correoService;

    public CorreoExclusivosObserver(VarianteProductoService varianteService, ClienteService clienteService,
                                    CorreoEnviadoService correoService) {
        this.varianteService = varianteService;
        this.clienteService = clienteService;
        this.correoService = correoService;
    }

    @Override
    public void onCompraConfirmada(CompraEvento evento) {
        // En segundo plano: enviar correos no debe hacer esperar a quien está comprando
        CompletableFuture.runAsync(() -> procesar(evento));
    }

    private void procesar(CompraEvento evento) {
        List<VarianteProductoDTO> exclusivosPorAgotarse = evento.items().stream()
                .map(VentaDTO.ItemCarrito::getIdVariante)
                .distinct()
                .map(varianteService::buscar)
                .flatMap(Optional::stream)
                .filter(v -> v.isExclusivo() && v.isStockBajo() && !v.isAgotado())
                .toList();
        if (exclusivosPorAgotarse.isEmpty()) return;

        List<Cliente> suscritas = clienteService.suscritosAlertas();
        for (VarianteProductoDTO v : exclusivosPorAgotarse) {
            for (Cliente c : suscritas) {
                if (correoService.avisoReciente(c.getIdCliente(), v.getIdVariante())) continue;
                BigDecimal descuento = clienteService.aDTO(c).getPorcentajeDescuento();
                String asunto = "¡Quedan " + v.getStockActual() + " unidades de " + v.getProducto() + "! · GlowLab";
                String cuerpo = "Hola " + c.getNombre().split(" ")[0] + ",\n\n"
                        + "Como miembro del GlowClub te avisamos primero: el producto exclusivo\n"
                        + v.getProducto() + " · tono " + v.getTono() + " está a punto de agotarse.\n\n"
                        + "Quedan solo " + v.getStockActual() + " unidades a " + ArchivoTxtUtil.moneda(v.getPrecio()) + ".\n"
                        + "Recuerda que con tu nivel " + c.getNivel() + " tienes "
                        + descuento.movePointRight(2).intValue() + "% de descuento.\n\n"
                        + "Entra a GlowLab con tu código " + c.getCodigoUnico() + " antes de que se acabe.\n\n"
                        + "Puedes desactivar estas alertas en tu perfil.\n¡Brilla como un girasol! 🌻";
                String estado = correoService.enviarAhora(c.getEmail(), asunto, cuerpo);
                correoService.registrar(c.getIdCliente(), v.getIdVariante(), "ALERTA_EXCLUSIVO", c.getEmail(), asunto, cuerpo, estado);
            }
        }
        System.out.println("[CorreoExclusivos] Alertas procesadas para " + exclusivosPorAgotarse.size() + " producto(s) exclusivo(s)");
    }
}
