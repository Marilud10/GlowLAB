package GlowLab.Backend.service;

import GlowLab.Backend.exception.InvalidDataException;
import GlowLab.Backend.dto.BannerDTO;
import GlowLab.Backend.entity.Banner;
import GlowLab.Backend.repository.BannerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static GlowLab.Backend.util.TextoUtil.recortar;
import static GlowLab.Backend.util.TextoUtil.tieneTexto;

/** Banner de bienvenida de la página de inicio (editable por el administrador). */
@Service
public class BannerService {

    private static final int ID_BANNER = 1;

    private final BannerRepository bannerRepository;

    public BannerService(BannerRepository bannerRepository) {
        this.bannerRepository = bannerRepository;
    }

    private BannerDTO aDTO(Banner b) {
        BannerDTO d = new BannerDTO();
        d.setEtiqueta(b.getEtiqueta());
        d.setTitulo(b.getTitulo());
        d.setSubtitulo(b.getSubtitulo());
        d.setTextoBoton(b.getTextoBoton());
        d.setEnlaceBoton(b.getEnlaceBoton());
        d.setImagenUrl(b.getImagenUrl());
        d.setActivo(b.isActivo());
        d.setFechaActualizacion(b.getFechaActualizacion());
        return d;
    }

    @Transactional(readOnly = true)
    public BannerDTO banner() {
        return bannerRepository.findById(ID_BANNER).map(this::aDTO).orElseGet(BannerDTO::new);
    }

    @Transactional
    public BannerDTO guardarBanner(BannerDTO b) {
        if (!tieneTexto(b.getTitulo())) throw new InvalidDataException("El banner necesita un título.");
        Banner banner = bannerRepository.findById(ID_BANNER).orElse(null);
        if (banner == null) return new BannerDTO();
        banner.setTitulo(recortar(b.getTitulo(), 120));
        banner.setEtiqueta(recortar(b.getEtiqueta(), 60));
        banner.setSubtitulo(recortar(b.getSubtitulo(), 255));
        banner.setTextoBoton(recortar(b.getTextoBoton(), 40));
        banner.setEnlaceBoton(recortar(b.getEnlaceBoton(), 255));
        banner.setImagenUrl(ProductoService.limpiarImagen(b.getImagenUrl()));
        banner.setActivo(b.isActivo());
        bannerRepository.flush();
        return aDTO(bannerRepository.findById(ID_BANNER).orElseThrow());
    }

    /** Crea el banner por defecto si la tabla está vacía. */
    @Transactional
    public void asegurarBanner() {
        if (bannerRepository.existsById(ID_BANNER)) return;
        Banner b = new Banner();
        b.setIdBanner(ID_BANNER);
        b.setEtiqueta("Temporada Girasol");
        b.setTitulo("Bienvenida a GlowLab");
        b.setSubtitulo("Maquillaje cálido que ilumina tu día. Descubre tus tonos favoritos y suma puntos en cada compra.");
        b.setTextoBoton("Ver catálogo");
        b.setEnlaceBoton("catalogo.html");
        b.setActivo(true);
        bannerRepository.save(b);
    }
}
