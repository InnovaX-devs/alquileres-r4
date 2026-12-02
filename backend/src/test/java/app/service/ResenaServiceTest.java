package app.service;

import app.controller.dto.DenunciaResenaRequest;
import app.controller.dto.ResenaRequest;
import app.controller.dto.ResenaResponse;
import app.controller.dto.ResenasPropiedadResponse;
import app.controller.dto.RespuestaResenaRequest;
import app.model.CoincidenciaFotos;
import app.model.DenunciaResena;
import app.model.EstadoDenuncia;
import app.model.EstadoSolicitud;
import app.model.Propiedad;
import app.model.Resena;
import app.model.SolicitudVisita;
import app.model.Usuario;
import app.repository.DenunciaResenaRepository;
import app.repository.PropiedadRepository;
import app.repository.ResenaRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reseñas después de la visita (issue #155): quién puede reseñar, responder, denunciar y moderar. */
class ResenaServiceTest {

    /** 2030-01-10 12:00 en Río Cuarto (UTC-3). */
    private static final LocalDateTime AHORA = LocalDateTime.of(2030, 1, 10, 12, 0);
    private static final Clock CLOCK = Clock.fixed(AHORA.toInstant(ZoneOffset.ofHours(-3)), ZoneOffset.UTC);

    private ResenaRepository resenaRepository;
    private DenunciaResenaRepository denunciaRepository;
    private SolicitudVisitaRepository visitaRepository;
    private PropiedadRepository propiedadRepository;
    private ResenaService service;

    private Usuario visitante;
    private Usuario publicador;
    private Usuario otro;
    private Propiedad propiedad;
    private SolicitudVisita visita;

    @BeforeEach
    void setUp() {
        resenaRepository = mock(ResenaRepository.class);
        denunciaRepository = mock(DenunciaResenaRepository.class);
        visitaRepository = mock(SolicitudVisitaRepository.class);
        propiedadRepository = mock(PropiedadRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        service = new ResenaService(resenaRepository, denunciaRepository, visitaRepository,
                propiedadRepository, usuarioRepository, CLOCK);

        visitante = usuario(1L, "visitante@test.com", "María José Pérez");
        visitante.setTelefono("3584000000");
        publicador = usuario(2L, "publicador@test.com", "Carlos");
        otro = usuario(3L, "otro@test.com", "Ana");
        for (Usuario u : List.of(visitante, publicador, otro)) {
            when(usuarioRepository.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        }

        propiedad = new Propiedad();
        propiedad.setId(10L);
        propiedad.setTitulo("Depto luminoso");
        propiedad.setUsuario(publicador);

        visita = new SolicitudVisita();
        visita.setId(100L);
        visita.setUsuario(visitante);
        visita.setPropiedad(propiedad);
        visita.setEstado(EstadoSolicitud.ACEPTADA);
        visita.setFechaPropuesta(AHORA.minusDays(1));
        when(visitaRepository.findById(100L)).thenReturn(Optional.of(visita));

        when(resenaRepository.save(any(Resena.class))).thenAnswer(inv -> {
            Resena r = inv.getArgument(0);
            if (r.getId() == null) r.setId(500L);
            return r;
        });
        when(denunciaRepository.save(any(DenunciaResena.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Usuario usuario(Long id, String email, String nombre) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setNombre(nombre);
        return u;
    }

    private static ResenaRequest request(CoincidenciaFotos coincide, int puntuacion, String comentario) {
        ResenaRequest r = new ResenaRequest();
        r.setCoincideConFotos(coincide);
        r.setPuntuacionPublicador(puntuacion);
        r.setComentario(comentario);
        return r;
    }

    private ResenaRequest requestValido() {
        return request(CoincidenciaFotos.SI, 5, "Todo como en las fotos");
    }

    private Resena resenaGuardada(int puntuacion) {
        Resena r = new Resena();
        r.setId(500L);
        r.setVisita(visita);
        r.setCoincideConFotos(CoincidenciaFotos.EN_PARTE);
        r.setPuntuacionPublicador(puntuacion);
        r.setFecha(AHORA.minusHours(2));
        return r;
    }

    private static HttpStatus statusDe(ResponseStatusException e) {
        return HttpStatus.valueOf(e.getStatusCode().value());
    }

    // ── Quién puede reseñar ──────────────────────────────────────────────────

    @Test
    void visitaAceptadaYPasadaSePuedeResenar() {
        ResenaResponse resena = service.crear(100L, requestValido(), "visitante@test.com");

        assertEquals("SI", resena.coincideConFotos());
        assertEquals(5, resena.puntuacionPublicador());
        assertEquals("Todo como en las fotos", resena.comentario());
        assertEquals(AHORA, resena.fecha());
        verify(resenaRepository).save(any(Resena.class));
    }

    @Test
    void visitaRechazadaNoSePuedeResenar() {
        visita.setEstado(EstadoSolicitud.RECHAZADA);

        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "visitante@test.com"));

        assertEquals(HttpStatus.CONFLICT, statusDe(e));
        verify(resenaRepository, never()).save(any());
    }

    @Test
    void visitaPendienteNoSePuedeResenar() {
        visita.setEstado(EstadoSolicitud.PENDIENTE);

        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "visitante@test.com"));

        assertEquals(HttpStatus.CONFLICT, statusDe(e));
        verify(resenaRepository, never()).save(any());
    }

    @Test
    void visitaAjenaNoSePuedeResenar() {
        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "otro@test.com"));

        assertEquals(HttpStatus.FORBIDDEN, statusDe(e));
        verify(resenaRepository, never()).save(any());
    }

    @Test
    void elPublicadorNoPuedeResenarLaVisitaQueRecibio() {
        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "publicador@test.com"));

        assertEquals(HttpStatus.FORBIDDEN, statusDe(e));
    }

    @Test
    void visitaAceptadaQueTodaviaNoPasoNoSePuedeResenar() {
        visita.setFechaPropuesta(AHORA.plusDays(1));

        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "visitante@test.com"));

        assertEquals(HttpStatus.CONFLICT, statusDe(e));
        verify(resenaRepository, never()).save(any());
    }

    @Test
    void laHoraDeLaVisitaSeComparaEnHoraArgentina() {
        // 13:00 de Río Cuarto todavía no pasó aunque en UTC (15:00 del servidor) sí
        visita.setFechaPropuesta(AHORA.plusHours(1));

        assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "visitante@test.com"));
    }

    @Test
    void soloUnaResenaPorVisita() {
        when(resenaRepository.existsByVisitaId(100L)).thenReturn(true);

        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(100L, requestValido(), "visitante@test.com"));

        assertEquals(HttpStatus.CONFLICT, statusDe(e));
        verify(resenaRepository, never()).save(any());
    }

    @Test
    void visitaInexistenteDa404() {
        var e = assertThrows(ResponseStatusException.class,
                () -> service.crear(999L, requestValido(), "visitante@test.com"));

        assertEquals(HttpStatus.NOT_FOUND, statusDe(e));
    }

    @Test
    void elComentarioEsOpcional() {
        ResenaResponse resena = service.crear(100L, request(CoincidenciaFotos.NO, 2, "   "), "visitante@test.com");

        assertNull(resena.comentario());
    }

    // ── Privacidad del autor ─────────────────────────────────────────────────

    @Test
    void sePublicaSoloConElNombreDePila() throws Exception {
        ResenaResponse resena = service.crear(100L, requestValido(), "visitante@test.com");

        assertEquals("María", resena.nombreAutor());
        String json = new ObjectMapper().registerModule(new JavaTimeModule()).writeValueAsString(resena);
        assertFalse(json.contains("visitante@test.com"), json);
        assertFalse(json.contains("3584000000"), json);
        assertFalse(json.contains("Pérez"), json);
    }

    // ── Respuesta del publicador ─────────────────────────────────────────────

    @Test
    void elPublicadorRespondeUnaVez() {
        Resena resena = resenaGuardada(4);
        when(resenaRepository.findById(500L)).thenReturn(Optional.of(resena));
        RespuestaResenaRequest request = new RespuestaResenaRequest();
        request.setRespuesta("  ¡Gracias por venir!  ");

        ResenaResponse respondida = service.responder(500L, request, "publicador@test.com");

        assertEquals("¡Gracias por venir!", respondida.respuesta());
        assertEquals(AHORA, respondida.fechaRespuesta());

        var e = assertThrows(ResponseStatusException.class,
                () -> service.responder(500L, request, "publicador@test.com"));
        assertEquals(HttpStatus.CONFLICT, statusDe(e));
    }

    @Test
    void soloElPublicadorPuedeResponder() {
        when(resenaRepository.findById(500L)).thenReturn(Optional.of(resenaGuardada(4)));
        RespuestaResenaRequest request = new RespuestaResenaRequest();
        request.setRespuesta("Hola");

        var e = assertThrows(ResponseStatusException.class,
                () -> service.responder(500L, request, "visitante@test.com"));

        assertEquals(HttpStatus.FORBIDDEN, statusDe(e));
    }

    // ── Listado público ──────────────────────────────────────────────────────

    @Test
    void listaLasResenasConPromedioYCantidad() {
        when(propiedadRepository.existsById(10L)).thenReturn(true);
        when(resenaRepository.findVisiblesDePropiedad(10L))
                .thenReturn(List.of(resenaGuardada(5), resenaGuardada(4), resenaGuardada(4)));

        ResenasPropiedadResponse respuesta = service.listarDePropiedad(10L);

        assertEquals(3, respuesta.cantidad());
        assertEquals(4.3, respuesta.promedio());
        assertEquals(3, respuesta.resenas().size());
    }

    @Test
    void sinResenasElPromedioEsNull() {
        when(propiedadRepository.existsById(10L)).thenReturn(true);
        when(resenaRepository.findVisiblesDePropiedad(10L)).thenReturn(List.of());

        ResenasPropiedadResponse respuesta = service.listarDePropiedad(10L);

        assertEquals(0, respuesta.cantidad());
        assertNull(respuesta.promedio());
    }

    @Test
    void resenasDePropiedadInexistenteDa404() {
        var e = assertThrows(ResponseStatusException.class, () -> service.listarDePropiedad(99L));

        assertEquals(HttpStatus.NOT_FOUND, statusDe(e));
    }

    // ── Denuncias y moderación ───────────────────────────────────────────────

    @Test
    void cualquierUsuarioPuedeDenunciarUnaVez() {
        when(resenaRepository.findById(500L)).thenReturn(Optional.of(resenaGuardada(1)));
        DenunciaResenaRequest request = new DenunciaResenaRequest();
        request.setMotivo("Insultos");

        service.denunciar(500L, request, "otro@test.com");
        verify(denunciaRepository).save(any(DenunciaResena.class));

        when(denunciaRepository.existsByResenaIdAndUsuarioId(500L, 3L)).thenReturn(true);
        var e = assertThrows(ResponseStatusException.class,
                () -> service.denunciar(500L, request, "otro@test.com"));
        assertEquals(HttpStatus.CONFLICT, statusDe(e));
    }

    @Test
    void unaResenaOcultaNoSePuedeDenunciarNiResponder() {
        Resena oculta = resenaGuardada(1);
        oculta.setOculta(true);
        when(resenaRepository.findById(500L)).thenReturn(Optional.of(oculta));
        DenunciaResenaRequest denuncia = new DenunciaResenaRequest();
        denuncia.setMotivo("Spam");
        RespuestaResenaRequest respuesta = new RespuestaResenaRequest();
        respuesta.setRespuesta("Hola");

        var e1 = assertThrows(ResponseStatusException.class, () -> service.denunciar(500L, denuncia, "otro@test.com"));
        var e2 = assertThrows(ResponseStatusException.class,
                () -> service.responder(500L, respuesta, "publicador@test.com"));

        assertEquals(HttpStatus.NOT_FOUND, statusDe(e1));
        assertEquals(HttpStatus.NOT_FOUND, statusDe(e2));
    }

    @Test
    void ocultarMarcaLaResenaYAceptaLasDenuncias() {
        Resena resena = resenaGuardada(1);
        when(resenaRepository.findById(500L)).thenReturn(Optional.of(resena));

        service.ocultar(500L);

        assertTrue(resena.isOculta());
        verify(denunciaRepository).cerrarPendientes(500L, EstadoDenuncia.ACEPTADA);
    }

    @Test
    void desestimarDejaLaResenaPublicada() {
        when(resenaRepository.existsById(500L)).thenReturn(true);
        when(denunciaRepository.cerrarPendientes(500L, EstadoDenuncia.DESESTIMADA)).thenReturn(2);

        service.desestimarDenuncias(500L);

        verify(denunciaRepository).cerrarPendientes(500L, EstadoDenuncia.DESESTIMADA);
        verify(resenaRepository, never()).save(any());
    }

    @Test
    void desestimarSinDenunciasPendientesDa409() {
        when(resenaRepository.existsById(500L)).thenReturn(true);
        when(denunciaRepository.cerrarPendientes(anyLong(), any())).thenReturn(0);

        var e = assertThrows(ResponseStatusException.class, () -> service.desestimarDenuncias(500L));

        assertEquals(HttpStatus.CONFLICT, statusDe(e));
    }

    @Test
    void laListaDeDenunciadasAgrupaLasDenunciasPorResena() {
        Resena resena = resenaGuardada(1);
        DenunciaResena d1 = new DenunciaResena();
        d1.setResena(resena);
        d1.setUsuario(otro);
        d1.setMotivo("Insultos");
        DenunciaResena d2 = new DenunciaResena();
        d2.setResena(resena);
        d2.setUsuario(publicador);
        d2.setMotivo("Es falsa");
        when(resenaRepository.findConDenunciasPendientes()).thenReturn(List.of(resena));
        when(denunciaRepository.findPendientesDe(List.of(500L))).thenReturn(List.of(d1, d2));

        var lista = service.listarDenunciadas();

        assertEquals(1, lista.size());
        assertEquals(10L, lista.get(0).propiedadId());
        assertEquals(List.of("Insultos", "Es falsa"),
                lista.get(0).denuncias().stream().map(d -> d.motivo()).toList());
    }

    // ── Listados para el front (issue #156) ──────────────────────────────────

    @Test
    void misResenasTraenLaVisita() {
        when(resenaRepository.findEscritasPor(1L)).thenReturn(List.of(resenaGuardada(4)));

        var mias = service.listarMias("visitante@test.com");

        assertEquals(1, mias.size());
        assertEquals(100L, mias.get(0).visitaId());
        assertEquals(10L, mias.get(0).propiedadId());
    }

    @Test
    void lasRecibidasIncluyenLasDeLaInmobiliariaDelPublicador() {
        app.model.Inmobiliaria inmobiliaria = new app.model.Inmobiliaria();
        inmobiliaria.setId(7L);
        publicador.setInmobiliaria(inmobiliaria);
        when(resenaRepository.findRecibidasPor(2L, 7L)).thenReturn(List.of(resenaGuardada(3)));

        var recibidas = service.listarRecibidas("publicador@test.com");

        assertEquals(1, recibidas.size());
        assertEquals(100L, recibidas.get(0).visitaId());
    }

    @Test
    void lasRecibidasDeUnParticularNoFiltranPorInmobiliaria() {
        service.listarRecibidas("publicador@test.com");

        verify(resenaRepository).findRecibidasPor(2L, null);
    }
}
