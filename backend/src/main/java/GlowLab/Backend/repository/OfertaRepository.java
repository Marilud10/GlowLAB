package GlowLab.Backend.repository;

import GlowLab.Backend.entity.Oferta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfertaRepository extends JpaRepository<Oferta, Integer> {

    List<Oferta> findByActivaTrueOrderByFechaCreacionDescIdOfertaDesc();

    List<Oferta> findAllByOrderByFechaCreacionDescIdOfertaDesc();
}
