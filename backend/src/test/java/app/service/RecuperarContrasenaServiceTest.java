package app.service;

import app.model.TokenRestablecerContrasena;
import app.model.Usuario;
import app.repository.TokenRestablecerContrasenaRepository;
import app.repository.UsuarioRepository;
import app.util.TokensSeguros;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

class RecuperarContrasenaServiceTest {

    private static final Instant AHORA = Instant.parse("2026-12-03T15:00:00Z");

    private TokenRestablecerContrasenaRepository tokenRepository;
    private UsuarioRepository usuarioRepository;
    private EmailService emailService;
    private PasswordEncoder encoder;
    private AuthService authService;
    private RecuperarContrasenaService service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        tokenRepository = mock(TokenRestablecerContrasenaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        emailService = mock(EmailService.class);
        encoder = mock(PasswordEncoder.class);
        authService = mock(AuthService.class);
        service = new RecuperarContrasenaService(tokenRepository, usuarioRepository, emailService, encoder,
                authService, Clock.fixed(AHORA, ZoneOffset.UTC), "https://alkilea.app");

        usuario = new Usuario();
        usuario.setId(3L);
        usuario.setNombre("Vale");
        usuario.setEmail("vale@test.com");
        usuario.setPasswordHash("viejo");
    }

    private TokenRestablecerContrasena token(String crudo, Instant creado) {
        return new TokenRestablecerContrasena(usuario, TokensSeguros.hash(crudo), creado,
                creado.plus(RecuperarContrasenaService.VIGENCIA));
    }

    // ── Pedir el enlace ──────────────────────────────────────────────────────

    @Test
    void conCuentaExistenteMandaElEnlaceYGuardaSoloElHash() {
        when(usuarioRepository.findByEmailIgnoreCase("vale@test.com")).thenReturn(Optional.of(usuario));

        service.solicitar(" Vale@Test.com ");

        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarRestablecerContrasena(eq("vale@test.com"), eq("Vale"), enlace.capture());
        String prefijo = "https://alkilea.app/restablecer-contrasena?token=";
        assertTrue(enlace.getValue().startsWith(prefijo));
        String crudo = enlace.getValue().substring(prefijo.length());

        ArgumentCaptor<TokenRestablecerContrasena> guardado = ArgumentCaptor.forClass(TokenRestablecerContrasena.class);
        verify(tokenRepository).save(guardado.capture());
        assertEquals(TokensSeguros.hash(crudo), guardado.getValue().getTokenHash());
        assertEquals(AHORA.plusSeconds(3600), guardado.getValue().getVenceEn());
        verify(tokenRepository).deleteByUsuarioIdAndUsadoEnIsNull(3L);
    }

    @Test
    void conEmailSinCuentaNoHaceNadaNiLanzaError() {
        when(usuarioRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.solicitar("nadie@test.com"));

        verify(emailService, never()).enviarRestablecerContrasena(anyString(), anyString(), anyString());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void pedidoRepetidoEnMenosDeUnMinutoNoMandaOtro() {
        when(usuarioRepository.findByEmailIgnoreCase("vale@test.com")).thenReturn(Optional.of(usuario));
        when(tokenRepository.findFirstByUsuarioIdOrderByCreadoEnDesc(3L))
                .thenReturn(Optional.of(token("x", AHORA.minusSeconds(20))));

        assertDoesNotThrow(() -> service.solicitar("vale@test.com"));

        verify(emailService, never()).enviarRestablecerContrasena(anyString(), anyString(), anyString());
    }

    @Test
    void siElEmailNoSaleNoSeLeCuentaAQuienPidio() {
        when(usuarioRepository.findByEmailIgnoreCase("vale@test.com")).thenReturn(Optional.of(usuario));
        doThrow(new RuntimeException("SMTP caído"))
                .when(emailService).enviarRestablecerContrasena(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> service.solicitar("vale@test.com"));
    }

    // ── Restablecer ──────────────────────────────────────────────────────────

    @Test
    void tokenValidoCambiaLaContrasenaConfirmaElEmailYDesbloqueaElLogin() {
        TokenRestablecerContrasena t = token("abc", AHORA.minusSeconds(600));
        when(tokenRepository.findByTokenHash(TokensSeguros.hash("abc"))).thenReturn(Optional.of(t));
        when(encoder.encode("nueva12345")).thenReturn("hash-nuevo");

        service.restablecer("abc", "nueva12345");

        assertEquals("hash-nuevo", usuario.getPasswordHash());
        assertTrue(usuario.isEmailVerificado());
        assertEquals(AHORA, t.getUsadoEn());
        verify(usuarioRepository).save(usuario);
        verify(authService).desbloquearLogin("vale@test.com");
    }

    @Test
    void tokenInexistenteDa400() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.restablecer("otro", "nueva12345")).getStatusCode().value());
        assertEquals("viejo", usuario.getPasswordHash());
    }

    @Test
    void tokenVencidoDa400() {
        TokenRestablecerContrasena t = token("abc", AHORA.minus(RecuperarContrasenaService.VIGENCIA));
        when(tokenRepository.findByTokenHash(TokensSeguros.hash("abc"))).thenReturn(Optional.of(t));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.restablecer("abc", "nueva12345"));

        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("venció"));
        assertEquals("viejo", usuario.getPasswordHash());
    }

    @Test
    void tokenYaUsadoDa400() {
        TokenRestablecerContrasena t = token("abc", AHORA.minusSeconds(600));
        t.setUsadoEn(AHORA.minusSeconds(60));
        when(tokenRepository.findByTokenHash(TokensSeguros.hash("abc"))).thenReturn(Optional.of(t));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.restablecer("abc", "nueva12345"));

        assertTrue(ex.getReason().contains("ya fue usado"));
        verify(usuarioRepository, never()).save(any());
    }
}
