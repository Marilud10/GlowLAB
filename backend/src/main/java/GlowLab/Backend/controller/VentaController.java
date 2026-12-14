package GlowLab.Backend.controller;

import GlowLab.Backend.security.JwtService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import jakarta.validation.Valid;
import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.dto.VentaDTO;
import GlowLab.Backend.service.AdministradorService;
import GlowLab.Backend.service.ClienteService;
import GlowLab.Backend.service.PedidoService;
import GlowLab.Backend.service.VentaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Carrito, checkout, compras, comprobante y reportes .txt. */
@RestController
@RequestMapping("/api")
public class VentaController {

    private final VentaService ventaService;
    private final ClienteService clienteService;
    private final AdministradorService adminService;
    private final PedidoService pedidoService;

    public VentaController(VentaService ventaService, ClienteService clienteService,
                           AdministradorService adminService, PedidoService pedidoService) {
        this.ventaService = ventaService;
        this.clienteService = clienteService;
        this.adminService = adminService;
        this.pedidoService = pedidoService;
    }

    /** Formas de pago, bancos PSE y dirección de la tienda para el checkout. */
    @GetMapping("/checkout/opciones")
    public Map<String, Object> opcionesCheckout() {
        return ventaService.opcionesCheckout();
    }

    /** Con token de cliente aplica su descuento de nivel y calcula sus puntos; sin token, precio sin cuenta. */
    @PostMapping("/carrito/resumen")
    public VentaDTO.ResumenCarrito resumen(@AuthenticationPrincipal Jwt jwt,
                                  @Valid @RequestBody VentaDTO.SolicitudCompra solicitud) {
        return ventaService.calcularResumen(solicitud, JwtService.idCliente(jwt));
    }

    /** Con token: compra como cliente. Sin token: compra sin registrarse (requiere nombre y correo). */
    @PostMapping("/compras")
    public VentaDTO.ResultadoCompra comprar(@AuthenticationPrincipal Jwt jwt,
                                   @Valid @RequestBody VentaDTO.SolicitudCompra solicitud) {
        // Un token vencido o alterado ya fue rechazado (401) por el filtro de seguridad antes de llegar aquí
        return ventaService.confirmarCompra(solicitud, JwtService.idCliente(jwt));
    }

    /** Comprobante: lo descarga el admin o quien tenga el código de seguimiento del pedido. */
    @GetMapping("/ventas/{id}/comprobante")
    public ResponseEntity<byte[]> comprobante(@PathVariable int id,
                                              @RequestParam(required = false) String codigo,
                                              @AuthenticationPrincipal Jwt jwt) throws IOException {
        if (!JwtService.esAdmin(jwt) && !pedidoService.codigoCorrespondeAVenta(id, codigo)) {
            throw new InvalidDataException("Para descargar el comprobante se necesita el código de seguimiento del pedido.");
        }
        return descargar(ventaService.exportarComprobante(id));
    }

    /** tipo: stock | ventas | alertas */
    @GetMapping("/admin/exportar/{tipo}")
    public ResponseEntity<byte[]> exportar(@PathVariable String tipo) throws IOException {
        return descargar(ventaService.exportarReporte(tipo));
    }

    private ResponseEntity<byte[]> descargar(Path archivo) throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + archivo.getFileName() + "\"")
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(Files.readAllBytes(archivo));
    }
}
