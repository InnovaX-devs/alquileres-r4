package app.controller;

import app.controller.dto.PropiedadDetalleResponse;
import app.controller.dto.PropiedadRequest;
import app.exception.GlobalExceptionHandler;
import app.model.Garantia;
import app.model.Moneda;
import app.model.Propiedad;
import app.model.TipoAlojamiento;
import app.service.FiltrosPropiedad;
import app.service.PropiedadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Issue #147: datos de alojamiento para estudiantes en publicar, filtros y respuestas. */
class PropiedadEstudiantesControllerTest {

    private PropiedadService propiedadService;
    private MockMvc mockMvc;
    private final UsernamePasswordAuthenticationToken principal =
            new UsernamePasswordAuthenticationToken("user@test.com", null, List.of());

    @BeforeEach
    void setUp() {
        propiedadService = mock(PropiedadService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new PropiedadController(propiedadService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static final String BASE = """
            "titulo":"Depto","precio":350000,"moneda":"ARS","calle":"Sobremonte","altura":"845\"""";

    // ── Filtros de GET /propiedades ──────────────────────────────────────────

    @Test
    void losFiltrosLleganAlServiceSeparadosPorComa() throws Exception {
        when(propiedadService.listar(any(FiltrosPropiedad.class))).thenReturn(List.of());

        mockMvc.perform(get("/propiedades")
                        .param("tipoAlojamiento", "RESIDENCIA,PENSION")
                        .param("amoblado", "true")
                        .param("serviciosIncluidos", "false")
                        .param("garantia", "RECIBO_SUELDO,SEGURO_CAUCION"))
                .andExpect(status().isOk());

        ArgumentCaptor<FiltrosPropiedad> captor = ArgumentCaptor.forClass(FiltrosPropiedad.class);
        verify(propiedadService).listar(captor.capture());
        FiltrosPropiedad f = captor.getValue();
        assertEquals(EnumSet.of(TipoAlojamiento.RESIDENCIA, TipoAlojamiento.PENSION), f.tiposAlojamiento());
        assertEquals(Boolean.TRUE, f.amoblado());
        assertEquals(Boolean.FALSE, f.serviciosIncluidos());
        assertEquals(EnumSet.of(Garantia.RECIBO_SUELDO, Garantia.SEGURO_CAUCION), f.garantias());
    }

    @Test
    void tambienAceptaElParametroRepetido() throws Exception {
        when(propiedadService.listar(any(FiltrosPropiedad.class))).thenReturn(List.of());

        mockMvc.perform(get("/propiedades")
                        .param("garantia", "PROPIETARIA")
                        .param("garantia", "SIN_GARANTIA"))
                .andExpect(status().isOk());

        ArgumentCaptor<FiltrosPropiedad> captor = ArgumentCaptor.forClass(FiltrosPropiedad.class);
        verify(propiedadService).listar(captor.capture());
        assertEquals(EnumSet.of(Garantia.PROPIETARIA, Garantia.SIN_GARANTIA), captor.getValue().garantias());
    }

    @Test
    void seCombinanConLosFiltrosAnteriores() throws Exception {
        when(propiedadService.listar(any(FiltrosPropiedad.class))).thenReturn(List.of());

        mockMvc.perform(get("/propiedades")
                        .param("precioMax", "400000")
                        .param("moneda", "ARS")
                        .param("tipoAlojamiento", "DEPARTAMENTO"))
                .andExpect(status().isOk());

        verify(propiedadService).listar(new FiltrosPropiedad(null, new BigDecimal("400000"), Moneda.ARS,
                null, null, null, EnumSet.of(TipoAlojamiento.DEPARTAMENTO), null, null, null));
    }

    @Test
    void unTipoDeAlojamientoInexistenteDa400() throws Exception {
        mockMvc.perform(get("/propiedades").param("tipoAlojamiento", "CASTILLO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(propiedadService, never()).listar(any(FiltrosPropiedad.class));
    }

    @Test
    void unaGarantiaInexistenteDa400() throws Exception {
        mockMvc.perform(get("/propiedades").param("garantia", "AVAL"))
                .andExpect(status().isBadRequest());
    }

    // ── Publicar ─────────────────────────────────────────────────────────────

    @Test
    void publicarRecibeLosDatosDeEstudiantes() throws Exception {
        when(propiedadService.publicar(any(PropiedadRequest.class), anyString())).thenReturn(new Propiedad());
        ArgumentCaptor<PropiedadRequest> captor = ArgumentCaptor.forClass(PropiedadRequest.class);

        mockMvc.perform(post("/propiedades")
                        .principal(principal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + BASE + """
                                ,"tipoAlojamiento":"HABITACION_COMPARTIDA","amoblado":true,
                                 "serviciosIncluidos":false,"garantiasAceptadas":["RECIBO_SUELDO","PROPIETARIA"],
                                 "contratoMinimoMeses":6}"""))
                .andExpect(status().isCreated());

        verify(propiedadService).publicar(captor.capture(), anyString());
        PropiedadRequest r = captor.getValue();
        assertEquals(TipoAlojamiento.HABITACION_COMPARTIDA, r.getTipoAlojamiento());
        assertTrue(r.getAmoblado());
        assertFalse(r.getServiciosIncluidos());
        assertEquals(Set.of(Garantia.RECIBO_SUELDO, Garantia.PROPIETARIA), r.getGarantiasAceptadas());
        assertEquals(6, r.getContratoMinimoMeses());
    }

    @Test
    void sinLosCamposNuevosSePublicaIgual() throws Exception {
        when(propiedadService.publicar(any(PropiedadRequest.class), anyString())).thenReturn(new Propiedad());

        mockMvc.perform(post("/propiedades")
                        .principal(principal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + BASE + "}"))
                .andExpect(status().isCreated());
    }

    @Test
    void contratoMinimoMenorAUnMesDa400() throws Exception {
        mockMvc.perform(post("/propiedades")
                        .principal(principal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + BASE + ",\"contratoMinimoMeses\":0}"))
                .andExpect(status().isBadRequest());

        verify(propiedadService, never()).publicar(any(), anyString());
    }

    @Test
    void sinGarantiaJuntoConOtraGarantiaDa400() throws Exception {
        mockMvc.perform(post("/propiedades")
                        .principal(principal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + BASE + ",\"garantiasAceptadas\":[\"SIN_GARANTIA\",\"PROPIETARIA\"]}"))
                .andExpect(status().isBadRequest());

        verify(propiedadService, never()).publicar(any(), anyString());
    }

    @Test
    void unTipoDeAlojamientoInvalidoEnElBodyDa400() throws Exception {
        mockMvc.perform(post("/propiedades")
                        .principal(principal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" + BASE + ",\"tipoAlojamiento\":\"CASTILLO\"}"))
                .andExpect(status().isBadRequest());
    }

    // ── Copia a la entidad y respuestas ──────────────────────────────────────

    @Test
    void aplicarACopiaLosCamposYAlEditarReemplazaLasGarantias() {
        Propiedad propiedad = new Propiedad();
        propiedad.setGarantiasAceptadas(Set.of(Garantia.PROPIETARIA, Garantia.RECIBO_SUELDO));

        PropiedadRequest request = new PropiedadRequest();
        request.setTipoAlojamiento(TipoAlojamiento.RESIDENCIA);
        request.setAmoblado(true);
        request.setServiciosIncluidos(true);
        request.setGarantiasAceptadas(Set.of(Garantia.SEGURO_CAUCION));
        request.setContratoMinimoMeses(12);
        request.aplicarA(propiedad);

        assertEquals(TipoAlojamiento.RESIDENCIA, propiedad.getTipoAlojamiento());
        assertTrue(propiedad.getAmoblado());
        assertTrue(propiedad.getServiciosIncluidos());
        assertEquals(Set.of(Garantia.SEGURO_CAUCION), propiedad.getGarantiasAceptadas());
        assertEquals(12, propiedad.getContratoMinimoMeses());

        // sin garantías en el formulario, quedan vacías
        new PropiedadRequest().aplicarA(propiedad);
        assertTrue(propiedad.getGarantiasAceptadas().isEmpty());
        assertNull(propiedad.getTipoAlojamiento());
    }

    @Test
    void elListadoDevuelveLosCamposNuevos() throws Exception {
        Propiedad propiedad = new Propiedad();
        propiedad.setTipoAlojamiento(TipoAlojamiento.PENSION);
        propiedad.setAmoblado(true);
        propiedad.setServiciosIncluidos(false);
        propiedad.setGarantiasAceptadas(Set.of(Garantia.SIN_GARANTIA));
        propiedad.setContratoMinimoMeses(4);
        when(propiedadService.listar(any(FiltrosPropiedad.class)))
                .thenReturn(List.of(PropiedadDetalleResponse.from(propiedad, null)));

        mockMvc.perform(get("/propiedades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].tipoAlojamiento").value("PENSION"))
                .andExpect(jsonPath("$.data[0].amoblado").value(true))
                .andExpect(jsonPath("$.data[0].serviciosIncluidos").value(false))
                .andExpect(jsonPath("$.data[0].garantiasAceptadas", contains("SIN_GARANTIA")))
                .andExpect(jsonPath("$.data[0].contratoMinimoMeses").value(4));
    }

    @Test
    void elDetalleDeUnaPropiedadViejaDevuelveLosCamposVacios() {
        PropiedadDetalleResponse dto = PropiedadDetalleResponse.from(new Propiedad(), null);

        assertNull(dto.getTipoAlojamiento());
        assertNull(dto.getAmoblado());
        assertNull(dto.getServiciosIncluidos());
        assertTrue(dto.getGarantiasAceptadas().isEmpty());
        assertNull(dto.getContratoMinimoMeses());
    }

    @Test
    void lasGarantiasSalenEnOrdenFijo() {
        Propiedad propiedad = new Propiedad();
        propiedad.setGarantiasAceptadas(Set.of(Garantia.RECIBO_SUELDO, Garantia.PROPIETARIA, Garantia.SEGURO_CAUCION));

        assertEquals(List.of("PROPIETARIA", "SEGURO_CAUCION", "RECIBO_SUELDO"),
                PropiedadDetalleResponse.paraPublicador(propiedad).getGarantiasAceptadas());
    }
}
