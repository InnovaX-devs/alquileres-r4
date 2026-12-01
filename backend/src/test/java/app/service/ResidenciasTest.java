package app.service;

import app.controller.GestionPropiedadController;
import app.controller.dto.PropiedadDetalleResponse;
import app.controller.dto.PropiedadRequest;
import app.exception.GlobalExceptionHandler;
import app.model.Propiedad;
import app.model.TipoAlojamiento;
import app.model.TipoHabitacion;
import app.model.Usuario;
import app.repository.FavoritoPropiedadRepository;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import app.storage.AlmacenamientoImagenes;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Issue #149: plazas, habitaciones, qué incluye y reglas de las residencias. */
class ResidenciasTest {

    private PropiedadRepository propiedadRepository;
    private GestionPropiedadService service;
    private MockMvc mockMvc;
    private Propiedad residencia;
    private final UsernamePasswordAuthenticationToken principal =
            new UsernamePasswordAuthenticationToken("pub@test.com", null, List.of());

    @BeforeEach
    void setUp() {
        propiedadRepository = mock(PropiedadRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        service = new GestionPropiedadService(propiedadRepository, usuarioRepository,
                mock(FavoritoPropiedadRepository.class), mock(SolicitudVisitaRepository.class),
                mock(AlmacenamientoImagenes.class), mock(AvisoBajaPrecioService.class));
        mockMvc = MockMvcBuilders.standaloneSetup(new GestionPropiedadController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        Usuario publicador = new Usuario();
        publicador.setId(1L);
        Usuario otro = new Usuario();
        otro.setId(2L);
        when(usuarioRepository.findByEmail("pub@test.com")).thenReturn(Optional.of(publicador));
        when(usuarioRepository.findByEmail("otro@test.com")).thenReturn(Optional.of(otro));

        residencia = new Propiedad();
        residencia.setId(10L);
        residencia.setTitulo("Residencia Sur");
        residencia.setUsuario(publicador);
        residencia.setTipoAlojamiento(TipoAlojamiento.RESIDENCIA);
        residencia.setPlazasDisponibles(5);
        residencia.setReglas("Sin mascotas");
        when(propiedadRepository.findById(10L)).thenReturn(Optional.of(residencia));
        when(propiedadRepository.save(any(Propiedad.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static PropiedadRequest request(TipoAlojamiento tipo) {
        PropiedadRequest r = new PropiedadRequest();
        r.setTipoAlojamiento(tipo);
        r.setPlazasDisponibles(3);
        r.setTipoHabitacion(TipoHabitacion.AMBAS);
        r.setIncluye("Desayuno y wifi");
        r.setReglas("Silencio desde las 23");
        return r;
    }

    // ── Datos ────────────────────────────────────────────────────────────────

    @Test
    void unaResidenciaGuardaYDevuelveSusDatos() {
        Propiedad propiedad = new Propiedad();
        request(TipoAlojamiento.RESIDENCIA).aplicarA(propiedad);

        PropiedadDetalleResponse dto = PropiedadDetalleResponse.from(propiedad, null);
        assertEquals(3, dto.getPlazasDisponibles());
        assertEquals("AMBAS", dto.getTipoHabitacion());
        assertEquals("Desayuno y wifi", dto.getIncluye());
        assertEquals("Silencio desde las 23", dto.getReglas());
    }

    @Test
    void siDejaDeSerResidenciaSeBorranSusDatos() {
        request(TipoAlojamiento.RESIDENCIA).aplicarA(residencia);
        request(TipoAlojamiento.DEPARTAMENTO).aplicarA(residencia);

        assertNull(residencia.getPlazasDisponibles());
        assertNull(residencia.getTipoHabitacion());
        assertNull(residencia.getIncluye());
        assertNull(residencia.getReglas());
    }

    @Test
    void soloEstaSinPlazasSiInformoCero() {
        assertFalse(residencia.estaSinPlazas());
        residencia.setPlazasDisponibles(null);
        assertFalse(residencia.estaSinPlazas());
        residencia.setPlazasDisponibles(0);
        assertTrue(residencia.estaSinPlazas());
    }

    @Test
    void laVistaPreviaAvisaQueNoHayPlazas() {
        residencia.setPlazasDisponibles(0);
        CompartirPropiedadService compartir = new CompartirPropiedadService(propiedadRepository, "https://x.test");

        assertTrue(compartir.armar(residencia).descripcion().startsWith("Sin plazas por ahora · "));
    }

    // ── PATCH /propiedades/{id}/plazas ───────────────────────────────────────

    @Test
    void actualizaLasPlazasSinTocarElResto() throws Exception {
        mockMvc.perform(patch("/propiedades/10/plazas").principal(principal)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plazasDisponibles\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plazasDisponibles").value(0));

        assertEquals(0, residencia.getPlazasDisponibles());
        assertEquals("Residencia Sur", residencia.getTitulo());
        assertEquals("Sin mascotas", residencia.getReglas());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"plazasDisponibles\":-1}", "{\"plazasDisponibles\":null}", "{}"})
    void plazasNegativasOAusentesDan400(String body) throws Exception {
        mockMvc.perform(patch("/propiedades/10/plazas").principal(principal)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        assertEquals(5, residencia.getPlazasDisponibles());
    }

    @Test
    void quienNoPublicoNoPuedeCambiarLasPlazas() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.actualizarPlazas(10L, 2, "otro@test.com"));

        assertEquals(403, e.getStatusCode().value());
        verify(propiedadRepository, never()).save(any());
    }

    @Test
    void enUnaPropiedadQueNoEsResidenciaDa409() {
        residencia.setTipoAlojamiento(TipoAlojamiento.CASA);
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.actualizarPlazas(10L, 2, "pub@test.com"));

        assertEquals(409, e.getStatusCode().value());
        verify(propiedadRepository, never()).save(any());
    }

    // ── Listado ──────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private final Root<Propiedad> root = mock(Root.class);
    private final CriteriaBuilder cb = mock(CriteriaBuilder.class);

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void listarYAplicar(FiltrosPropiedad filtros) {
        ArgumentCaptor<Specification<Propiedad>> captor = ArgumentCaptor.forClass((Class) Specification.class);
        when(propiedadRepository.findAll(captor.capture())).thenReturn(List.of());
        new PropiedadService(propiedadRepository, mock(UsuarioRepository.class), mock(AlertaService.class))
                .listar(filtros);
        captor.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);
    }

    @Test
    @SuppressWarnings("unchecked")
    void porDefectoNoListaLasResidenciasSinPlazas() {
        Path<Integer> plazas = mock(Path.class);
        when(root.<Integer>get("plazasDisponibles")).thenReturn(plazas);

        listarYAplicar(FiltrosPropiedad.ninguno());

        // las que no informan plazas (y las que no son residencia) se siguen listando
        verify(cb).isNull(plazas);
        verify(cb).greaterThan(plazas, 0);
    }

    @Test
    void conIncluirSinPlazasNoFiltra() {
        listarYAplicar(new FiltrosPropiedad(null, null, null, null, null, null, null, null, null, null, true));

        verify(root, never()).get("plazasDisponibles");
    }
}
