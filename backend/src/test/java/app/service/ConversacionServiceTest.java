package app.service;

import app.controller.dto.ConversacionResponse;
import app.controller.dto.MensajeResponse;
import app.model.Conversacion;
import app.model.EstadoPropiedad;
import app.model.LadoConversacion;
import app.model.Mensaje;
import app.model.Propiedad;
import app.model.Usuario;
import app.repository.ConversacionRepository;
import app.repository.MensajeRepository;
import app.repository.PropiedadRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

class ConversacionServiceTest {

    private static final Instant AHORA = Instant.parse("2026-12-03T15:00:00Z");

    private ConversacionRepository conversacionRepository;
    private MensajeRepository mensajeRepository;
    private PropiedadRepository propiedadRepository;
    private UsuarioRepository usuarioRepository;
    private EmailService emailService;
    private ConversacionService service;
    private Usuario dueno;
    private Usuario interesado;
    private Usuario otro;
    private Propiedad propiedad;

    @BeforeEach
    void setUp() {
        conversacionRepository = mock(ConversacionRepository.class);
        mensajeRepository = mock(MensajeRepository.class);
        propiedadRepository = mock(PropiedadRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        emailService = mock(EmailService.class);
        service = new ConversacionService(conversacionRepository, mensajeRepository, propiedadRepository,
                usuarioRepository, emailService, Clock.fixed(AHORA, ZoneOffset.UTC), "https://alkilea.app");

        dueno = usuario(1L, "dueno@test.com", "Marta Gómez");
        interesado = usuario(2L, "vale@test.com", "Vale Pérez");
        otro = usuario(3L, "otro@test.com", "Otro");

        propiedad = new Propiedad();
        propiedad.setId(10L);
        propiedad.setTitulo("Depto en el centro");
        propiedad.setUsuario(dueno);
        when(propiedadRepository.findById(10L)).thenReturn(Optional.of(propiedad));
        when(conversacionRepository.save(any(Conversacion.class))).thenAnswer(inv -> {
            Conversacion c = inv.getArgument(0);
            if (c.getId() == null) c.setId(100L);
            return c;
        });
        when(mensajeRepository.save(any(Mensaje.class))).thenAnswer(inv -> {
            Mensaje m = inv.getArgument(0);
            m.setId(500L);
            return m;
        });
        when(mensajeRepository.findFirstByConversacionIdOrderByIdDesc(anyLong())).thenReturn(Optional.empty());
    }

    private Usuario usuario(Long id, String email, String nombre) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setNombre(nombre);
        u.setEmailVerificado(true);
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.of(u));
        return u;
    }

    private Conversacion conversacionExistente() {
        Conversacion c = new Conversacion(propiedad, interesado, AHORA.minusSeconds(3600));
        c.setId(100L);
        when(conversacionRepository.findById(100L)).thenReturn(Optional.of(c));
        when(conversacionRepository.findByPropiedadIdAndInteresadoId(10L, 2L)).thenReturn(Optional.of(c));
        return c;
    }

    private static int status(Runnable accion) {
        return assertThrows(ResponseStatusException.class, accion::run).getStatusCode().value();
    }

    // ── Empezar ──────────────────────────────────────────────────────────────

    @Test
    void elInteresadoEmpiezaLaConversacionYSeLeAvisaAlDueno() {
        when(conversacionRepository.findByPropiedadIdAndInteresadoId(10L, 2L)).thenReturn(Optional.empty());

        ConversacionResponse respuesta = service.iniciar("vale@test.com", 10L, "  Hola, ¿sigue disponible?  ");

        ArgumentCaptor<Mensaje> mensaje = ArgumentCaptor.forClass(Mensaje.class);
        verify(mensajeRepository).save(mensaje.capture());
        assertEquals("Hola, ¿sigue disponible?", mensaje.getValue().getTexto());
        assertEquals(LadoConversacion.INTERESADO, mensaje.getValue().getLado());
        assertEquals("Marta", respuesta.contraparte());
        assertFalse(respuesta.soyPublicador());
        verify(emailService).enviarNuevoMensaje(eq("dueno@test.com"), eq("Marta Gómez"), eq("Vale"),
                eq("Depto en el centro"), eq("Hola, ¿sigue disponible?"), eq("https://alkilea.app/mensajes/100"));
    }

    @Test
    void siYaHabiaUnaConversacionLaUsa() {
        conversacionExistente();

        service.iniciar("vale@test.com", 10L, "Otra pregunta");

        verify(conversacionRepository, never()).save(org.mockito.ArgumentMatchers.<Conversacion>argThat(c -> c.getId() == null));
    }

    @Test
    void sinEmailConfirmadoNoPuedeEscribir() {
        interesado.setEmailVerificado(false);

        assertEquals(403, status(() -> service.iniciar("vale@test.com", 10L, "Hola")));
    }

    @Test
    void noPuedeEscribirseEnSuPropiaPropiedad() {
        assertEquals(400, status(() -> service.iniciar("dueno@test.com", 10L, "Hola")));
    }

    @Test
    void noSeEmpiezaUnaConversacionNuevaSobreUnaAlquilada() {
        propiedad.setEstado(EstadoPropiedad.ALQUILADA);
        when(conversacionRepository.findByPropiedadIdAndInteresadoId(10L, 2L)).thenReturn(Optional.empty());

        assertEquals(409, status(() -> service.iniciar("vale@test.com", 10L, "Hola")));
    }

    // ── Escribir ─────────────────────────────────────────────────────────────

    @Test
    void elDuenoRespondeDelLadoDelPublicador() {
        conversacionExistente();

        MensajeResponse mensaje = service.enviar("dueno@test.com", 100L, "Sí, sigue disponible");

        assertTrue(mensaje.mio());
        assertEquals("Marta", mensaje.autor());
        verify(emailService).enviarNuevoMensaje(eq("vale@test.com"), eq("Vale Pérez"), eq("Marta"), anyString(), anyString(), anyString());
    }

    @Test
    void alguienAjenoNoVeNiEscribe() {
        conversacionExistente();

        assertEquals(404, status(() -> service.enviar("otro@test.com", 100L, "Hola")));
        assertEquals(404, status(() -> service.mensajes("otro@test.com", 100L, 0L)));
    }

    @Test
    void siElOtroYaTeniaMensajesSinLeerNoSeLeMandaOtroEmail() {
        Conversacion c = conversacionExistente();
        // el dueño todavía no leyó nada y ya hay 1 mensaje del interesado
        when(mensajeRepository.countByConversacionIdAndLado(100L, LadoConversacion.INTERESADO)).thenReturn(1L);

        service.enviar("vale@test.com", 100L, "¿Hola?");

        verify(emailService, never()).enviarNuevoMensaje(anyString(), anyString(), anyString(), anyString(), anyString(), anyString());
        assertEquals(AHORA, c.getUltimoMensajeEn());
    }

    @Test
    void enUnaConversacionBloqueadaNadieEscribe() {
        Conversacion c = conversacionExistente();
        c.setBloqueadaPor(LadoConversacion.PUBLICADOR);

        assertEquals(409, status(() -> service.enviar("vale@test.com", 100L, "Hola")));
        assertEquals(409, status(() -> service.enviar("dueno@test.com", 100L, "Hola")));
    }

    @Test
    void soloQuienBloqueoPuedeDesbloquear() {
        Conversacion c = conversacionExistente();
        service.bloquear("dueno@test.com", 100L, true);
        assertEquals(LadoConversacion.PUBLICADOR, c.getBloqueadaPor());

        assertEquals(403, status(() -> service.bloquear("vale@test.com", 100L, false)));

        service.bloquear("dueno@test.com", 100L, false);
        assertEquals(null, c.getBloqueadaPor());
    }

    @Test
    void unMensajeVacioDa400() {
        conversacionExistente();

        assertEquals(400, status(() -> service.enviar("vale@test.com", 100L, "   ")));
    }

    @Test
    void conDemasiadosMensajesPorMinutoDa429() {
        conversacionExistente();
        for (int i = 0; i < ConversacionService.MENSAJES_POR_MINUTO; i++) {
            service.enviar("vale@test.com", 100L, "mensaje " + i);
        }

        assertEquals(429, status(() -> service.enviar("vale@test.com", 100L, "uno más")));
    }

    // ── Leer ─────────────────────────────────────────────────────────────────

    @Test
    void leerLosMensajesLosMarcaComoLeidosHastaElUltimo() {
        Conversacion c = conversacionExistente();
        Instant enviado = AHORA.minusSeconds(30);
        Mensaje m = new Mensaje(c, interesado, LadoConversacion.INTERESADO, "Hola", enviado);
        m.setId(7L);
        when(mensajeRepository.findDesde(100L, 0L)).thenReturn(List.of(m));

        List<MensajeResponse> mensajes = service.mensajes("dueno@test.com", 100L, 0L);

        assertEquals(1, mensajes.size());
        assertFalse(mensajes.get(0).mio());
        assertEquals("Vale", mensajes.get(0).autor());
        assertEquals(enviado, c.getLeidoPublicadorHasta());
    }

    @Test
    void cuentaLosNoLeidosDeMisConversaciones() {
        Conversacion c = conversacionExistente();
        c.marcarLeido(LadoConversacion.PUBLICADOR, AHORA.minusSeconds(600));
        when(conversacionRepository.findDelUsuario(1L, null)).thenReturn(List.of(c));
        when(mensajeRepository.countByConversacionIdAndLadoAndEnviadoEnAfter(eq(100L), eq(LadoConversacion.INTERESADO), any()))
                .thenReturn(2L);

        assertEquals(2, service.noLeidos("dueno@test.com"));
    }
}
