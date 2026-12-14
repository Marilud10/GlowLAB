package GlowLab.Backend.controller;

import GlowLab.Backend.dto.AlertaStockDTO;
import GlowLab.Backend.service.AlertaStockService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Alertas de stock bajo (admin). */
@RestController
@RequestMapping("/api/admin/alertas")
public class AlertaStockController {

    private final AlertaStockService alertaService;

    public AlertaStockController(AlertaStockService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public List<AlertaStockDTO> alertas(@RequestParam(defaultValue = "pendientes") String estado) {
        return alertaService.alertas(estado);
    }

    @PutMapping("/{id}/atender")
    public Map<String, Object> atender(@PathVariable int id) {
        alertaService.atenderAlerta(id);
        return Map.of("ok", true, "mensaje", "Alerta #" + id + " marcada como atendida");
    }
}
