package GlowLab.Backend.controller;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import GlowLab.Backend.dto.PedidoDTO;
import GlowLab.Backend.service.PedidoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Seguimiento de pedidos (público, del cliente y del admin). */
@RestController
@RequestMapping("/api")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /** Seguimiento público por código (GLW-XXXXXX). */
    @GetMapping("/pedidos/{codigoSeguimiento}")
    public PedidoDTO seguimiento(@PathVariable String codigoSeguimiento) {
        return pedidoService.pedidoPorSeguimiento(codigoSeguimiento);
    }

    @GetMapping("/clientes/yo/pedidos")
    public List<PedidoDTO> pedidosCliente(@AuthenticationPrincipal Jwt jwt) {
        return pedidoService.pedidosDeCliente(ClienteController.idCliente(jwt));
    }

    @GetMapping("/admin/pedidos")
    public List<PedidoDTO> pedidos(@RequestParam(defaultValue = "activos") String estado) {
        return pedidoService.pedidosAdmin(estado);
    }

    @GetMapping("/admin/pedidos/{id}")
    public PedidoDTO pedido(@PathVariable int id) {
        return pedidoService.pedidoAdmin(id);
    }

    @PutMapping("/admin/pedidos/{id}/estado")
    public PedidoDTO cambiarEstado(@PathVariable int id, @Valid @RequestBody PedidoDTO.EstadoDatos datos) {
        return pedidoService.cambiarEstadoPedido(id, datos);
    }
}
