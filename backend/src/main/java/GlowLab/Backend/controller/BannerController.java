package GlowLab.Backend.controller;

import jakarta.validation.Valid;
import GlowLab.Backend.dto.BannerDTO;
import GlowLab.Backend.service.BannerService;
import org.springframework.web.bind.annotation.*;

/** Banner de bienvenida (público) y su edición (admin). */
@RestController
@RequestMapping("/api")
public class BannerController {

    private final BannerService bannerService;

    public BannerController(BannerService bannerService) {
        this.bannerService = bannerService;
    }

    @GetMapping("/banner")
    public BannerDTO banner() {
        return bannerService.banner();
    }

    @PutMapping("/admin/banner")
    public BannerDTO guardar(@Valid @RequestBody BannerDTO banner) {
        return bannerService.guardarBanner(banner);
    }
}
