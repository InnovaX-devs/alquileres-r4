package app.service;

import app.model.TokenConfirmacionEmail;
import app.model.Usuario;
import app.repository.TokenConfirmacionEmailRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Issue #108: confirmación del email con un enlace que vence a las 24 h. */
class ConfirmacionEmailServiceTest {

    private static final Instant AHORA = Instant.parse("2026-12-01T15:00:00Z");

    private TokenConfirmacionEmailRepository tokenRepository;
    private UsuarioRepository usuarioRepository;
    private EmailService emailService;
    private ConfirmacionEmailService service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(TokenConfirmacionEmailRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        emailService = mock(EmailService.class);
        service = new ConfirmacionEmailService(tokenRepository, usuarioRepository, emailService,
                Clock.fixed(AHORA, ZoneOffset.UTC), "https://alkilea.app/");

        usuario = new Usuario();
        usuario.setId(7L);
        usuario.setNombre("Vale");
        usuario.setEmail("vale@test.com");
    }

    private TokenConfirmacionEmail token(String crudo, Instant creado) {
        return new TokenConfirmacionEmail(usuario, ConfirmacionEmailService.hash(crudo), creado,
                creado.plus(ConfirmacionEmailService.VIGENCIA));
    }

    // ── Envío ────────────────────────────────────────────────────────────────

    @Test
    void enviarGuardaSoloElHashYMandaElEnlaceAlFront() {
        service.enviarConfirmacion(usuario);

        ArgumentCaptor<TokenConfirmacionEmail> guardado = ArgumentCaptor.forClass(TokenConfirmacionEmail.class);
        verify(tokenRepository).save(guardado.capture());
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarConfirmacionEmail(eq("vale@test.com"), eq("Vale"), enlace.capture());

        String prefijo = "https://alkilea.app/confirmar-email?token=";
        assertTrue(enlace.getValue().startsWith(prefijo), enlace.getValue());
        String tokenCrudo = enlace.getValue().substring(prefijo.length());

        TokenConfirmacionEmail t = guardado.getValue();
        assertNotEquals(tokenCrudo, t.getTokenHash(), "no se guarda el token en claro");
        assertEquals(ConfirmacionEmailService.hash(tokenCrudo), t.getTokenHash());
        assertEquals(AHORA.plusSeconds(24 * 3600), t.getVenceEn(), "vence a las 24 h");
        assertEquals(usuario, t.getUsuario());
    }

    @Test
    void enviarInvalidaLosEnlacesAnterioresSinUsar() {
        service.enviarConfirmacion(usuario);

        verify(tokenRepository).deleteByUsuarioIdAndUsadoEnIsNull(7L);
    }

    // ── Confirmar ────────────────────────────────────────────────────────────

    @Test
    void tokenValidoConfirmaElEmailYQuedaUsado() {
        TokenConfirmacionEmail t = token("abc", AHORA.minusSeconds(3600));
        when(tokenRepository.findByTokenHash(ConfirmacionEmailService.hash("abc"))).thenReturn(Optional.of(t));

        service.confirmar("abc");

        assertTrue(usuario.isEmailVerificado());
        assertEquals(AHORA, t.getUsadoEn());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void tokenInexistenteDa400() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.confirmar("otro"));

        assertEquals(400, ex.getStatusCode().value());
        assertFalse(usuario.isEmailVerificado());
    }

    @Test
    void tokenVacioDa400() {
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.confirmar("  "))
                .getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.confirmar(null))
                .getStatusCode().value());
    }

    @Test
    void tokenVencidoDa400YNoConfirma() {
        // creado hace 24 h justas: ya venció
        TokenConfirmacionEmail t = token("abc", AHORA.minus(ConfirmacionEmailService.VIGENCIA));
        when(tokenRepository.findByTokenHash(ConfirmacionEmailService.hash("abc"))).thenReturn(Optional.of(t));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.confirmar("abc"));

        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("venció"));
        assertFalse(usuario.isEmailVerificado());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void tokenYaUsadoDa400() {
        TokenConfirmacionEmail t = token("abc", AHORA.minusSeconds(60));
        t.setUsadoEn(AHORA.minusSeconds(30));
        when(tokenRepository.findByTokenHash(ConfirmacionEmailService.hash("abc"))).thenReturn(Optional.of(t));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.confirmar("abc"));

        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("ya fue usado"));
        verify(usuarioRepository, never()).save(any());
    }

    // ── Reenvío ──────────────────────────────────────────────────────────────

    @Test
    void reenvioMandaUnEnlaceNuevo() {
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(usuario));
        when(tokenRepository.findFirstByUsuarioIdOrderByCreadoEnDesc(7L))
                .thenReturn(Optional.of(token("viejo", AHORA.minusSeconds(3600))));

        service.reenviar("vale@test.com");

        verify(tokenRepository).deleteByUsuarioIdAndUsadoEnIsNull(7L);
        verify(tokenRepository).save(any(TokenConfirmacionEmail.class));
        verify(emailService).enviarConfirmacionEmail(eq("vale@test.com"), eq("Vale"), anyString());
    }

    @Test
    void reenvioConEmailYaConfirmadoDa409() {
        usuario.setEmailVerificado(true);
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(usuario));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reenviar("vale@test.com"));

        assertEquals(409, ex.getStatusCode().value());
        verify(emailService, never()).enviarConfirmacionEmail(anyString(), anyString(), anyString());
    }

    @Test
    void reenvioSeguidoDa429() {
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(usuario));
        when(tokenRepository.findFirstByUsuarioIdOrderByCreadoEnDesc(7L))
                .thenReturn(Optional.of(token("recien", AHORA.minusSeconds(20))));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reenviar("vale@test.com"));

        assertEquals(429, ex.getStatusCode().value());
        verify(emailService, never()).enviarConfirmacionEmail(anyString(), anyString(), anyString());
    }

    @Test
    void siElEmailNoSaleElReenvioDa503() {
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(usuario));
        when(tokenRepository.findFirstByUsuarioIdOrderByCreadoEnDesc(7L)).thenReturn(Optional.empty());
        doThrow(new RuntimeException("SMTP caído"))
                .when(emailService).enviarConfirmacionEmail(anyString(), anyString(), anyString());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reenviar("vale@test.com"));

        assertEquals(503, ex.getStatusCode().value());
    }
}
