package app.service;

import app.controller.PropiedadController;
import app.controller.dto.PropiedadRequest;
import app.exception.GlobalExceptionHandler;
import app.model.Alerta;
import app.model.EstadoPropiedad;
import app.model.Garantia;
import app.model.Propiedad;
import app.model.TipoAlojamiento;
import app.model.TipoOperacion;
import app.model.Usuario;
import app.repository.AlertaRepository;
import app.repository.PropiedadRepository;
import app.repository.UsuarioRepository;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Propiedades en venta además de alquiler. */
class VentasTest {

    // ── Propiedad y formulario ───────────────────────────────────────────────

    @Test
    void lasPublicadasAntesDeLasVentasSonAlquileres() {
        Propiedad vieja = new Propiedad();
        assertEquals(TipoOperacion.ALQUILER, vieja.getTipoOperacion());
        assertFalse(vieja.esVenta());
    }

    @Test
    void elTextoDeNoDisponibleDependeDeLaOperacion() {
        Propiedad p = new Propiedad();
        assertEquals("Esta propiedad ya fue alquilada", p.textoNoDisponible());
        p.setTipoOperacion(TipoOperacion.VENTA);
        assertEquals("Esta propiedad ya fue vendida", p.textoNoDisponible());
    }

    @Test
    void enUnaVentaSeBorranLosDatosPropiosDelAlquiler() {
        PropiedadRequest r = new PropiedadRequest();
        r.setTipoOperacion(TipoOperacion.VENTA);
        r.setIncluyeImpuestos(true);
        r.setPlazoActualizacionMeses(6);
        r.setRequisitosIngreso("Recibo de sueldo");
        r.setServiciosIncluidos(true);
        r.setGarantiasAceptadas(Set.of(Garantia.PROPIETARIA));
        r.setContratoMinimoMeses(12);
        r.setAmoblado(true);

        Propiedad p = new Propiedad();
        r.aplicarA(p);

        assertTrue(p.esVenta());
        assertNull(p.getIncluyeImpuestos());
        assertNull(p.getPlazoActualizacionMeses());
        assertNull(p.getRequisitosIngreso());
        assertNull(p.getServiciosIncluidos());
        assertTrue(p.getGarantiasAceptadas().isEmpty());
        assertNull(p.getContratoMinimoMeses());
        // amoblado sí aplica a una venta
        assertEquals(Boolean.TRUE, p.getAmoblado());
    }

    @Test
    void sinTipoDeOperacionSePublicaComoAlquiler() {
        Propiedad p = new Propiedad();
        new PropiedadRequest().aplicarA(p);
        assertEquals(TipoOperacion.ALQUILER, p.getTipoOperacion());
    }

    @Test
    void residenciasPensionesYHabitacionesSoloSeAlquilan() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        PropiedadRequest r = new PropiedadRequest();
        r.setTipoOperacion(TipoOperacion.VENTA);

        r.setTipoAlojamiento(TipoAlojamiento.RESIDENCIA);
        assertFalse(r.isTipoAlojamientoValidoParaLaOperacion());
        r.setTipoAlojamiento(TipoAlojamiento.HABITACION_COMPARTIDA);
        assertFalse(r.isTipoAlojamientoValidoParaLaOperacion());
        r.setTipoAlojamiento(TipoAlojamiento.CASA);
        assertTrue(r.isTipoAlojamientoValidoParaLaOperacion());

        r.setTipoOperacion(TipoOperacion.ALQUILER);
        r.setTipoAlojamiento(TipoAlojamiento.PENSION);
        assertTrue(r.isTipoAlojamientoValidoParaLaOperacion());

        r.setTipoOperacion(TipoOperacion.VENTA);
        assertTrue(validator.validate(r).stream()
                .anyMatch(v -> v.getMessage().contains("solo se pueden publicar en alquiler")));
    }

    // ── Listado ──────────────────────────────────────────────────────────────

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Root<Propiedad> aplicarFiltro(TipoOperacion operacion, CriteriaBuilder cb) {
        PropiedadRepository repo = mock(PropiedadRepository.class);
        ArgumentCaptor<Specification<Propiedad>> captor = ArgumentCaptor.forClass((Class) Specification.class);
        when(repo.findAll(captor.capture())).thenReturn(List.of());
        new PropiedadService(repo, mock(UsuarioRepository.class), mock(AlertaService.class))
                .listar(new FiltrosPropiedad(null, null, null, null, null, null, null, null, null, null, false, operacion));
        Root<Propiedad> root = mock(Root.class);
        captor.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);
        return root;
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtrarAlquileresIncluyeLasViejasSinTipo() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<Object> tipo = mock(Path.class);
        Root<Propiedad> root = mock(Root.class);
        // se usa el root del filtro: hay que stubbear antes de aplicarlo
        PropiedadRepository repo = mock(PropiedadRepository.class);
        ArgumentCaptor<Specification<Propiedad>> captor = ArgumentCaptor.forClass((Class) Specification.class);
        when(repo.findAll(captor.capture())).thenReturn(List.of());
        new PropiedadService(repo, mock(UsuarioRepository.class), mock(AlertaService.class))
                .listar(new FiltrosPropiedad(null, null, null, null, null, null, null, null, null, null, false, TipoOperacion.ALQUILER));
        when(root.get("tipoOperacion")).thenReturn(tipo);

        captor.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);

        verify(cb).isNull(tipo);
        verify(cb).equal(tipo, TipoOperacion.ALQUILER);
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtrarVentasSoloTraeVentas() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<Object> tipo = mock(Path.class);
        Root<Propiedad> root = mock(Root.class);
        PropiedadRepository repo = mock(PropiedadRepository.class);
        ArgumentCaptor<Specification<Propiedad>> captor = ArgumentCaptor.forClass((Class) Specification.class);
        when(repo.findAll(captor.capture())).thenReturn(List.of());
        new PropiedadService(repo, mock(UsuarioRepository.class), mock(AlertaService.class))
                .listar(new FiltrosPropiedad(null, null, null, null, null, null, null, null, null, null, false, TipoOperacion.VENTA));
        when(root.get("tipoOperacion")).thenReturn(tipo);

        captor.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);

        verify(cb).equal(tipo, TipoOperacion.VENTA);
        verify(cb, never()).isNull(tipo);
    }

    @Test
    void sinOperacionNoFiltra() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Root<Propiedad> root = aplicarFiltro(null, cb);
        verify(root, never()).get("tipoOperacion");
    }

    @Test
    void elControllerPasaLaOperacion() throws Exception {
        PropiedadService service = mock(PropiedadService.class);
        when(service.listar(any(FiltrosPropiedad.class))).thenReturn(List.of());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PropiedadController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        mockMvc.perform(get("/propiedades").param("tipoOperacion", "VENTA")).andExpect(status().isOk());

        ArgumentCaptor<FiltrosPropiedad> captor = ArgumentCaptor.forClass(FiltrosPropiedad.class);
        verify(service).listar(captor.capture());
        assertEquals(TipoOperacion.VENTA, captor.getValue().tipoOperacion());

        mockMvc.perform(get("/propiedades").param("tipoOperacion", "PERMUTA")).andExpect(status().isBadRequest());
    }

    // ── Alertas ──────────────────────────────────────────────────────────────

    private static Alerta alerta(TipoOperacion operacion) {
        Usuario u = new Usuario();
        u.setEmail("vale@test.com");
        u.setNombre("Vale");
        Alerta a = new Alerta();
        a.setUsuario(u);
        a.setTipoOperacion(operacion);
        return a;
    }

    @Test
    void unaAlertaDeAlquileresNoAvisaDeVentasYViceversa() {
        AlertaRepository repo = mock(AlertaRepository.class);
        EmailService email = mock(EmailService.class);
        AlertaService service = new AlertaService(repo, mock(UsuarioRepository.class), email);
        // la vieja (sin tipo) cuenta como alquiler
        when(repo.findByActivaTrue()).thenReturn(List.of(alerta(null), alerta(TipoOperacion.VENTA)));

        Propiedad venta = new Propiedad();
        venta.setTipoOperacion(TipoOperacion.VENTA);
        venta.setEstado(EstadoPropiedad.DISPONIBLE);
        service.evaluarAlertas(venta);
        verify(email, times(1)).enviarNotificacionAlerta(anyString(), anyString(), any(), any(), any(), any(), anyString());

        Propiedad alquiler = new Propiedad();
        service.evaluarAlertas(alquiler);
        verify(email, times(2)).enviarNotificacionAlerta(anyString(), anyString(), any(), any(), any(), any(), anyString());
    }
}
