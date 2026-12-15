package GlowLab.Backend.service;

import GlowLab.Backend.dto.CategoriaDTO;
import GlowLab.Backend.entity.Categoria;
import GlowLab.Backend.exception.BusinessConflictException;
import GlowLab.Backend.repository.CategoriaRepository;
import GlowLab.Backend.repository.ProductoRepository;
import GlowLab.Backend.repository.VarianteProductoRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Código automático de los tonos: GL-{prefijo}-{número} con el contador de la categoría. */
class CodigoCategoriaTest {

    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final VarianteProductoRepository variantes = mock(VarianteProductoRepository.class);
    private final CategoriaService service = new CategoriaService(categorias, mock(ProductoRepository.class), variantes);

    @Test
    void lasLetrasSeSacanDelNombreSinTildesNiEnie() {
        assertEquals("UNAS", CategoriaService.letrasDe("Uñas"));
        assertEquals("CUIDADOFACIAL", CategoriaService.letrasDe("Cuidado facial"));
        assertEquals("CAT", CategoriaService.letrasDe("3"));
    }

    @Test
    void elNumeroTieneAlMenosDosCifras() {
        assertEquals("GL-UNA-01", CategoriaService.armarCodigo("UNA", 1));
        assertEquals("GL-UNA-10", CategoriaService.armarCodigo("UNA", 10));
        assertEquals("GL-UNA-100", CategoriaService.armarCodigo("UNA", 100));
    }

    @Test
    void crearUnasLeAsignaElPrefijoUNA() {
        when(categorias.existsByNombreAndIdCategoriaNot("Uñas", 0)).thenReturn(false);
        when(categorias.existsByPrefijoAndIdCategoriaNot(anyString(), anyInt())).thenReturn(false);

        service.crearCategoria(new CategoriaDTO.Datos("Uñas", "esmalte"));

        ArgumentCaptor<Categoria> guardada = ArgumentCaptor.forClass(Categoria.class);
        verify(categorias).saveAndFlush(guardada.capture());
        assertEquals("UNA", guardada.getValue().getPrefijo());
    }

    @Test
    void siElPrefijoEstaOcupadoUsaDosLetrasYUnNumero() {
        when(categorias.existsByNombreAndIdCategoriaNot("Labiales", 0)).thenReturn(false);
        when(categorias.existsByPrefijoAndIdCategoriaNot("LAB", 0)).thenReturn(true);
        when(categorias.existsByPrefijoAndIdCategoriaNot("LA2", 0)).thenReturn(false);

        service.crearCategoria(new CategoriaDTO.Datos("Labiales", null));

        ArgumentCaptor<Categoria> guardada = ArgumentCaptor.forClass(Categoria.class);
        verify(categorias).saveAndFlush(guardada.capture());
        assertEquals("LA2", guardada.getValue().getPrefijo());
    }

    @Test
    void unPrefijoEscritoQueYaUsaOtraCategoriaEsConflicto() {
        when(categorias.existsByPrefijoAndIdCategoriaNot("LAB", 0)).thenReturn(true);
        assertThrows(BusinessConflictException.class,
                () -> service.crearCategoria(new CategoriaDTO.Datos("Labiales", null, "lab")));
    }

    @Test
    void reservarSubeElContadorEnLaBaseYSaltaCodigosQueYaExisten() {
        Categoria unas = new Categoria();
        unas.setIdCategoria(7);
        unas.setNombre("Uñas");
        unas.setPrefijo("UNA");
        // El contador en la base va 1, 2, 3...; GL-UNA-01 ya existe (escrito a mano)
        when(categorias.ultimoCodigo(7)).thenReturn(1, 2);
        when(variantes.existsByCodigoSku("GL-UNA-01")).thenReturn(true);
        when(variantes.existsByCodigoSku("GL-UNA-02")).thenReturn(false);

        assertEquals("GL-UNA-02", service.reservarCodigo(unas));
        verify(categorias, times(2)).incrementarCodigo(7);
    }

    @Test
    void laVistaPreviaNoReservaElNumero() {
        Categoria unas = new Categoria();
        unas.setIdCategoria(7);
        unas.setNombre("Uñas");
        unas.setPrefijo("UNA");
        unas.setUltimoCodigo(4);
        when(categorias.findByNombre("Uñas")).thenReturn(Optional.of(unas));

        assertEquals("GL-UNA-05", service.siguienteCodigo("Uñas").codigo());
        verify(categorias, never()).incrementarCodigo(anyInt());
    }
}
