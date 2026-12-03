package app.service;

import app.controller.dto.HistorialAsistenciaResponse;
import app.controller.dto.MarcarAsistenciaRequest;
import app.controller.dto.SolicitudVisitaRequest;
import app.model.Asistencia;
import app.model.EstadoSolicitud;
import app.model.Propiedad;
import app.model.SolicitudVisita;
import app.model.Usuario;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Cancelar visitas, marcar asistencia y el bloqueo por ausencias. */
class VisitaAsistenciaTest {

    // 15:00 UTC = 12:00 en Río Cuarto
    private static final Instant AHORA = Instant.parse("2026-12-03T15:00:00Z");
    private static final LocalDateTime AHORA_LOCAL = LocalDateTime.of(2026, 12, 3, 12, 0);

    private SolicitudVisitaRepository solicitudRepository;
    private PropiedadRepository propiedadRepository;
    private UsuarioRepository usuarioRepository;
    private EmailService emailService;
    private VisitaService service;
    private Usuario publicador;
    private Usuario interesado;
    private Propiedad propiedad;

    @BeforeEach
    void setUp() {
        solicitudRepository = mock(SolicitudVisitaRepository.class);
        propiedadRepository = mock(PropiedadRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        emailService = mock(EmailService.class);
        service = new VisitaService(solicitudRepository, propiedadRepository, usuarioRepository, emailService,
                Clock.fixed(AHORA, ZoneOffset.UTC));

        publicador = new Usuario();
        publicador.setId(1L);
        publicador.setEmail("pub@test.com");
        publicador.setNombre("Marta");
        interesado = new Usuario();
        interesado.setId(2L);
        interesado.setEmail("vale@test.com");
        interesado.setNombre("Vale");
        interesado.setEmailVerificado(true);
        when(usuarioRepository.findByEmail("pub@test.com")).thenReturn(Optional.of(publicador));
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(interesado));

        propiedad = new Propiedad();
        propiedad.setId(10L);
        propiedad.setTitulo("Depto");
        propiedad.setUsuario(publicador);
        when(propiedadRepository.findById(10L)).thenReturn(Optional.of(propiedad));
        when(solicitudRepository.save(any(SolicitudVisita.class))).thenAnswer(inv -> inv.getArgument(0));
        when(solicitudRepository.findAusenciasDesde(anyLong(), any())).thenReturn(List.of());
    }

    private SolicitudVisita visita(EstadoSolicitud estado, LocalDateTime fecha) {
        SolicitudVisita v = new SolicitudVisita();
        v.setId(50L);
        v.setUsuario(interesado);
        v.setPropiedad(propiedad);
        v.setEstado(estado);
        v.setFechaPropuesta(fecha);
        when(solicitudRepository.findById(50L)).thenReturn(Optional.of(v));
        return v;
    }

    private static int status(Runnable accion) {
        return assertThrows(ResponseStatusException.class, accion::run).getStatusCode().value();
    }

    // ── Cancelar ─────────────────────────────────────────────────────────────

    @Test
    void cancelarUnaAceptadaConTiempoLaCancelaYAvisaAlPublicador() {
        SolicitudVisita v = visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.plusHours(4));

        SolicitudVisita cancelada = service.cancelar(50L, "vale@test.com");

        assertEquals(AHORA_LOCAL, cancelada.getCanceladaEn());
        assertEquals("CANCELADA", cancelada.getEstadoVisible());
        verify(emailService).enviarVisitaCancelada(eq("pub@test.com"), eq("Marta"), eq("Depto"), eq("Vale"), eq(v.getFechaPropuesta()));
    }

    @Test
    void unaAceptadaNoSeCancelaConMenosDe3Horas() {
        visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.plusHours(2));

        assertEquals(409, status(() -> service.cancelar(50L, "vale@test.com")));
    }

    @Test
    void unaPendienteSeCancelaAunqueFalteMenosDe3Horas() {
        visita(EstadoSolicitud.PENDIENTE, AHORA_LOCAL.plusHours(1));

        assertNotNull(service.cancelar(50L, "vale@test.com").getCanceladaEn());
    }

    @Test
    void noSeCancelaUnaVisitaAjenaNiUnaYaPasada() {
        visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.plusDays(2));
        assertEquals(403, status(() -> service.cancelar(50L, "pub@test.com")));

        visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.minusHours(1));
        assertEquals(409, status(() -> service.cancelar(50L, "vale@test.com")));
    }

    @Test
    void elPublicadorNoPuedeCambiarElEstadoDeUnaCancelada() {
        SolicitudVisita v = visita(EstadoSolicitud.PENDIENTE, AHORA_LOCAL.plusDays(2));
        v.setCanceladaEn(AHORA_LOCAL.minusHours(1));
        app.controller.dto.CambiarEstadoVisitaRequest request = new app.controller.dto.CambiarEstadoVisitaRequest();
        request.setEstado(EstadoSolicitud.ACEPTADA);

        assertEquals(409, status(() -> service.cambiarEstado(50L, request, "pub@test.com")));
    }

    // ── Marcar asistencia ────────────────────────────────────────────────────

    private static MarcarAsistenciaRequest marcar(Asistencia asistencia) {
        MarcarAsistenciaRequest r = new MarcarAsistenciaRequest();
        r.setAsistencia(asistencia);
        return r;
    }

    @Test
    void elPublicadorMarcaLaAusenciaDeUnaVisitaAceptadaQueYaPaso() {
        visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.minusDays(1));

        SolicitudVisita marcada = service.marcarAsistencia(50L, marcar(Asistencia.AUSENTE), "pub@test.com");

        assertEquals(Asistencia.AUSENTE, marcada.getAsistencia());
        assertEquals(AHORA_LOCAL, marcada.getAsistenciaMarcadaEn());
    }

    @Test
    void noSeMarcaAntesDeLaVisitaNiEnUnaPendienteNiSiNoEsElPublicador() {
        visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.plusDays(1));
        assertEquals(409, status(() -> service.marcarAsistencia(50L, marcar(Asistencia.PRESENTE), "pub@test.com")));

        visita(EstadoSolicitud.PENDIENTE, AHORA_LOCAL.minusDays(1));
        assertEquals(409, status(() -> service.marcarAsistencia(50L, marcar(Asistencia.PRESENTE), "pub@test.com")));

        visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.minusDays(1));
        assertEquals(403, status(() -> service.marcarAsistencia(50L, marcar(Asistencia.PRESENTE), "vale@test.com")));
    }

    @Test
    void noSeMarcaUnaVisitaCancelada() {
        SolicitudVisita v = visita(EstadoSolicitud.ACEPTADA, AHORA_LOCAL.minusDays(1));
        v.setCanceladaEn(AHORA_LOCAL.minusDays(2));

        assertEquals(409, status(() -> service.marcarAsistencia(50L, marcar(Asistencia.AUSENTE), "pub@test.com")));
    }

    // ── Pedir visitas: email confirmado y bloqueo ────────────────────────────

    private static SolicitudVisitaRequest pedido() {
        SolicitudVisitaRequest r = new SolicitudVisitaRequest();
        r.setPropiedadId(10L);
        r.setFechaPropuesta(AHORA_LOCAL.plusDays(2));
        return r;
    }

    @Test
    void sinEmailConfirmadoNoPuedePedirVisitas() {
        interesado.setEmailVerificado(false);

        assertEquals(403, status(() -> service.solicitarVisita(pedido(), "vale@test.com")));
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void conTresAusenciasEn90DiasQuedaBloqueado30DiasDesdeLaUltima() {
        LocalDateTime ultima = AHORA_LOCAL.minusDays(5);
        when(solicitudRepository.findAusenciasDesde(eq(2L), any()))
                .thenReturn(List.of(ultima, AHORA_LOCAL.minusDays(40), AHORA_LOCAL.minusDays(80)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.solicitarVisita(pedido(), "vale@test.com"));

        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains(ultima.plusDays(30).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
        assertEquals(ultima.plusDays(30), service.bloqueadoHasta(2L));
    }

    @Test
    void tresAusenciasMuySeparadasNoBloquean() {
        // la última y la primera están a más de 90 días
        when(solicitudRepository.findAusenciasDesde(eq(2L), any()))
                .thenReturn(List.of(AHORA_LOCAL.minusDays(5), AHORA_LOCAL.minusDays(50), AHORA_LOCAL.minusDays(100)));

        assertNull(service.bloqueadoHasta(2L));
    }

    @Test
    void pasados30DiasDeLaUltimaAusenciaSePuedeDeNuevo() {
        when(solicitudRepository.findAusenciasDesde(eq(2L), any()))
                .thenReturn(List.of(AHORA_LOCAL.minusDays(31), AHORA_LOCAL.minusDays(40), AHORA_LOCAL.minusDays(50)));

        assertNull(service.bloqueadoHasta(2L));
    }

    @Test
    void dosAusenciasNoBloquean() {
        when(solicitudRepository.findAusenciasDesde(eq(2L), any()))
                .thenReturn(List.of(AHORA_LOCAL.minusDays(1), AHORA_LOCAL.minusDays(2)));

        assertNull(service.bloqueadoHasta(2L));
    }

    // ── Historial ────────────────────────────────────────────────────────────

    @Test
    void cuentaPresentesYAusenciasPorUsuario() {
        List<Object[]> filas = new ArrayList<>();
        filas.add(new Object[]{2L, Asistencia.PRESENTE, 5L});
        filas.add(new Object[]{2L, Asistencia.AUSENTE, 1L});
        filas.add(new Object[]{3L, Asistencia.AUSENTE, 2L});
        when(solicitudRepository.contarAsistencias(any())).thenReturn(filas);

        Map<Long, HistorialAsistenciaResponse> historiales = service.historiales(List.of(2L, 3L));

        assertEquals(new HistorialAsistenciaResponse(5, 1, null), historiales.get(2L));
        assertEquals(new HistorialAsistenciaResponse(0, 2, null), historiales.get(3L));
    }

    @Test
    void miHistorialIncluyeElBloqueo() {
        when(solicitudRepository.contarAsistencias(any())).thenReturn(List.<Object[]>of(new Object[]{2L, Asistencia.AUSENTE, 3L}));
        LocalDateTime ultima = AHORA_LOCAL.minusDays(2);
        when(solicitudRepository.findAusenciasDesde(eq(2L), any()))
                .thenReturn(List.of(ultima, AHORA_LOCAL.minusDays(3), AHORA_LOCAL.minusDays(4)));

        HistorialAsistenciaResponse historial = service.miHistorial("vale@test.com");

        assertEquals(3, historial.ausencias());
        assertEquals(ultima.plusDays(30), historial.bloqueadoHasta());
    }
}
