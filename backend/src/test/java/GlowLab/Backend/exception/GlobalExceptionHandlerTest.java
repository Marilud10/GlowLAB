package GlowLab.Backend.exception;

import GlowLab.Backend.PruebaMvcBase;
import GlowLab.Backend.dto.CategoriaDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas del manejo centralizado de errores (RFC 9457) sobre los endpoints reales de GlowLab.
 * No se crean endpoints de prueba: los fallos se simulan haciendo que los services (mocks) lancen
 * la excepción correspondiente. Las rutas protegidas se llaman con un JWT real (Authorization: Bearer).
 */
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest extends PruebaMvcBase {

    private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private static final MediaType PROBLEM = MediaType.APPLICATION_PROBLEM_JSON;

    @Autowired GlobalExceptionHandler manejador;

    // ------------------------------------------------------------------ 500

    @Test
    void falloInterno_devuelve500ConUuid_yLoRegistraSinExponerDetalles(CapturedOutput salida) throws Exception {
        when(categoriaService.categorias())
                .thenThrow(new IllegalStateException("Communications link failure jdbc:mysql://root:clave-secreta@db"));

        MvcResult r = mvc.perform(get("/api/categorias"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Error interno del servidor"))
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:error-interno"))
                .andExpect(jsonPath("$.instance", matchesPattern("^urn:uuid:" + UUID_RE + "$")))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andReturn();

        String cuerpo = r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(cuerpo).doesNotContain("clave-secreta", "jdbc", "IllegalStateException", "at GlowLab");

        Matcher m = Pattern.compile("urn:uuid:(" + UUID_RE + ")").matcher(cuerpo);
        assertThat(m.find()).isTrue();
        String uuid = m.group(1);
        assertThat(cuerpo).contains("indica el código " + uuid);
        // En el log del servidor sí queda el detalle (con el mismo UUID) y el stacktrace
        assertThat(salida.getOut()).contains("Error interno [" + uuid + "] en GET /api/categorias")
                .contains("java.lang.IllegalStateException");
    }

    // ------------------------------------------------------------------ 400

    @Test
    void validacionDeDto_devuelve400ConMapaDeErrores_sinLlamarAlService() throws Exception {
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"  \",\"email\":\"ana@\",\"password\":\"abcdef\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:validacion"))
                .andExpect(jsonPath("$.title").value("Datos no válidos"))
                .andExpect(jsonPath("$.instance", matchesPattern("^urn:uuid:" + UUID_RE + "$")))
                .andExpect(jsonPath("$.errors.nombre[0]").value("El nombre es obligatorio para inscribirte."))
                .andExpect(jsonPath("$.errors.email[0]").value("Escribe un correo válido."))
                .andExpect(jsonPath("$.errors.password", hasSize(2)));
        verify(clienteService, never()).registrarCliente(any());
    }

    @Test
    void jsonMalFormado_devuelve400() throws Exception {
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.detail").value("El cuerpo de la solicitud no es un JSON válido."))
                .andExpect(content().string(not(containsString("JsonParseException"))));
    }

    @Test
    void tipoIncorrectoEnElJson_devuelve400ConElCampo() throws Exception {
        String token = tokenAdmin();
        mvc.perform(put("/api/admin/variantes/7/reponer").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cantidad\":\"dos\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.cantidad[0]").value("Tipo de dato no válido."));
        verify(varianteService, never()).reponerStock(anyInt(), anyInt());
    }

    @Test
    void parametroDeRutaConTipoIncorrecto_devuelve400() throws Exception {
        String token = tokenAdmin();
        mvc.perform(get("/api/admin/pedidos/abc").header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:parametro-no-valido"))
                .andExpect(jsonPath("$.errors.id[0]").value("Debe ser un número."));
    }

    @Test
    void parametroObligatorioFaltante_devuelve400() throws Exception {
        // Ningún endpoint actual tiene un @RequestParam obligatorio, así que se prueba el manejador directamente
        ResponseEntity<Object> r = manejador.handleException(
                new MissingServletRequestParameterException("codigo", "String"),
                new ServletWebRequest(new MockHttpServletRequest("GET", "/api/ventas/1/comprobante")));
        assertThat(r).isNotNull();
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r.getBody()).isInstanceOf(ValidationProblemDetail.class);
        ValidationProblemDetail body = (ValidationProblemDetail) r.getBody();
        assertThat(body.getErrors()).containsKey("codigo");
        assertThat(body.getInstance().toString()).matches("^urn:uuid:" + UUID_RE + "$");
    }

    @Test
    void validacionPorGrupo_alCrearUnTonoExigeLosDatosDelProducto() throws Exception {
        String token = tokenAdmin();
        String tono = "{\"tono\":\"Rosa\",\"codigoHex\":\"#FF00AA\",\"acabado\":\"Mate\",\"precio\":45000,"
                + "\"stockMinimo\":3,\"fechaVencimiento\":\"2027-12-31\"}";
        mvc.perform(post("/api/admin/variantes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(tono))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.marca[0]").value("Escribe la marca."))
                .andExpect(jsonPath("$.errors.categoria[0]").value("Escribe la categoría."))
                // El SKU ya no se pide: se genera solo con la categoría (GL-UNA-01...)
                .andExpect(jsonPath("$.errors.sku").doesNotExist());
        // Al editar esos datos no son obligatorios: pasa la validación y llega al service
        mvc.perform(put("/api/admin/variantes/7").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(tono))
                .andExpect(status().isOk());
        verify(varianteService).actualizarVariante(eq(7), any());
    }

    // ------------------------------------------------------------------ 401 / 404 / 409 / 422 / 405

    @Test
    void sinSesionDeAdmin_devuelve401() throws Exception {
        mvc.perform(get("/api/admin/pedidos"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.detail").value("Inicia sesión como administrador para continuar."));
    }

    @Test
    void recursoInexistente_devuelve404() throws Exception {
        when(pedidoService.pedidoPorSeguimiento("GLW-NOEXISTE"))
                .thenThrow(new ResourceNotFoundException("No encontramos el pedido GLW-NOEXISTE."));
        mvc.perform(get("/api/pedidos/GLW-NOEXISTE"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:recurso-no-encontrado"))
                .andExpect(jsonPath("$.title").value("Recurso no encontrado"))
                .andExpect(jsonPath("$.detail").value("No encontramos el pedido GLW-NOEXISTE."))
                .andExpect(jsonPath("$.instance", matchesPattern("^urn:uuid:" + UUID_RE + "$")));
    }

    @Test
    void conflictoDeNegocio_devuelve409() throws Exception {
        String token = tokenAdmin();
        when(categoriaService.crearCategoria(any(CategoriaDTO.Datos.class)))
                .thenThrow(new BusinessConflictException("Ya existe la categoría Labios."));
        mvc.perform(post("/api/admin/categorias").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Labios\",\"icono\":\"labial\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:glowlab:problema:conflicto"))
                .andExpect(jsonPath("$.detail").value("Ya existe la categoría Labios."));
    }

    @Test
    void reglaDeNegocio_devuelve422() throws Exception {
        String token = tokenCliente();
        doThrow(new BusinessRuleException("La contraseña actual no es correcta."))
                .when(clienteService).cambiarPasswordCliente(eq(ID_CLIENTE), anyString(), anyString());
        mvc.perform(put("/api/clientes/yo/password").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"actual\":\"vieja123\",\"nueva\":\"nueva1234\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Regla de negocio no cumplida"))
                .andExpect(jsonPath("$.detail").value("La contraseña actual no es correcta."));
    }

    @Test
    void metodoNoPermitido_devuelve405EnEspanolConservandoElEncabezadoAllow() throws Exception {
        mvc.perform(delete("/api/categorias"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(jsonPath("$.detail").value("Esta ruta no admite ese método HTTP."));
    }
}
