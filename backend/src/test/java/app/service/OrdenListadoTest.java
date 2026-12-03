package app.service;

import app.controller.PropiedadController;
import app.exception.GlobalExceptionHandler;
import app.model.Propiedad;
import app.repository.PropiedadRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Orden del listado: más recientes (por defecto), menor precio y mayor precio. */
class OrdenListadoTest {

    private static Propiedad propiedad(long id, String precio) {
        Propiedad p = new Propiedad();
        p.setId(id);
        p.setPrecio(precio != null ? new BigDecimal(precio) : null);
        return p;
    }

    private List<Long> idsOrdenadosPor(OrdenListado orden) {
        PropiedadRepository repo = mock(PropiedadRepository.class);
        when(repo.findAll(ArgumentMatchers.<Specification<Propiedad>>any())).thenReturn(List.of(
                propiedad(1, "300000"), propiedad(2, "150000"), propiedad(3, null), propiedad(4, "150000")));
        PropiedadService service = new PropiedadService(repo, mock(UsuarioRepository.class), mock(AlertaService.class));
        return service.listar(FiltrosPropiedad.ninguno(), orden).stream().map(p -> p.getId()).toList();
    }

    @Test
    void recientesPoneLasMasNuevasPrimero() {
        assertEquals(List.of(4L, 3L, 2L, 1L), idsOrdenadosPor(OrdenListado.RECIENTES));
    }

    @Test
    void sinOrdenUsaRecientes() {
        assertEquals(List.of(4L, 3L, 2L, 1L), idsOrdenadosPor(null));
    }

    @Test
    void menorPrecioPrimeroYLasSinPrecioAlFinal() {
        // a igual precio, la más nueva primero
        assertEquals(List.of(4L, 2L, 1L, 3L), idsOrdenadosPor(OrdenListado.PRECIO_ASC));
    }

    @Test
    void mayorPrecioPrimeroYLasSinPrecioAlFinal() {
        assertEquals(List.of(1L, 4L, 2L, 3L), idsOrdenadosPor(OrdenListado.PRECIO_DESC));
    }

    @Test
    void elControllerPasaElOrden() throws Exception {
        PropiedadService service = mock(PropiedadService.class);
        when(service.listar(any(FiltrosPropiedad.class), any(OrdenListado.class))).thenReturn(List.of());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PropiedadController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        mockMvc.perform(get("/propiedades").param("orden", "PRECIO_ASC")).andExpect(status().isOk());

        verify(service).listar(any(FiltrosPropiedad.class), eq(OrdenListado.PRECIO_ASC));
    }

    @Test
    void unOrdenInexistenteDa400() throws Exception {
        PropiedadService service = mock(PropiedadService.class);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PropiedadController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        mockMvc.perform(get("/propiedades").param("orden", "ALFABETICO")).andExpect(status().isBadRequest());

        verify(service, never()).listar(any(FiltrosPropiedad.class), any(OrdenListado.class));
    }
}
