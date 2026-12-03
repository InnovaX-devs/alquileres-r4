package app.service;

import app.config.JwtUtil;
import app.controller.AuthController;
import app.controller.dto.LoginRequest;
import app.controller.dto.RegisterRequest;
import app.exception.GlobalExceptionHandler;
import app.model.Rol;
import app.model.Usuario;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Registro validado en el back y emails sin distinguir mayúsculas. */
class AuthServiceTest {

    private UsuarioRepository usuarioRepository;
    private PasswordEncoder encoder;
    private JwtUtil jwtUtil;
    private AuthService authService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        encoder = mock(PasswordEncoder.class);
        jwtUtil = mock(JwtUtil.class);
        when(encoder.encode(any())).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        authService = new AuthService(usuarioRepository, encoder, jwtUtil, mock(ConfirmacionEmailService.class));
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private RegisterRequest registro(String email) {
        RegisterRequest r = new RegisterRequest();
        r.setNombre(" Vale ");
        r.setEmail(email);
        r.setPassword("secreta123");
        return r;
    }

    // ── Validación del registro ──────────────────────────────────────────────

    private void registroDa400(String json) throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registroSinEmailDa400() throws Exception {
        registroDa400("{\"nombre\":\"Vale\",\"password\":\"secreta123\"}");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registroConEmailInvalidoDa400() throws Exception {
        registroDa400("{\"nombre\":\"Vale\",\"email\":\"no-es-un-email\",\"password\":\"secreta123\"}");
    }

    @Test
    void registroConContrasenaCortaDa400() throws Exception {
        registroDa400("{\"nombre\":\"Vale\",\"email\":\"vale@test.com\",\"password\":\"1234567\"}");
    }

    @Test
    void registroSinNombreDa400() throws Exception {
        registroDa400("{\"nombre\":\"  \",\"email\":\"vale@test.com\",\"password\":\"secreta123\"}");
    }

    @Test
    void registroValidoDa201() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Vale\",\"email\":\"vale@test.com\",\"password\":\"secreta123\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void loginSinContrasenaDa400() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"vale@test.com\"}"))
                .andExpect(status().isBadRequest());
    }

    // ── Emails sin mayúsculas ────────────────────────────────────────────────

    @Test
    void elEmailSeGuardaEnMinusculasYSinEspacios() {
        authService.register(registro("  Vale@Test.COM "));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals("vale@test.com", captor.getValue().getEmail());
        assertEquals("Vale", captor.getValue().getNombre());
    }

    @Test
    void noSePuedeRegistrarElMismoEmailConOtrasMayusculas() {
        when(usuarioRepository.existsByEmailIgnoreCase("vale@test.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(registro("VALE@test.com")));

        assertEquals(409, ex.getStatusCode().value());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void elLoginEncuentraLaCuentaAunqueSeEscribaConMayusculas() {
        Usuario usuario = new Usuario();
        usuario.setEmail("vale@test.com");
        usuario.setPasswordHash("hash");
        usuario.setRol(Rol.USER);
        when(usuarioRepository.findByEmailIgnoreCase("vale@test.com")).thenReturn(Optional.of(usuario));
        when(encoder.matches("secreta123", "hash")).thenReturn(true);
        when(jwtUtil.generateToken("vale@test.com", Rol.USER)).thenReturn("token");

        LoginRequest login = new LoginRequest();
        login.setEmail(" Vale@TEST.com");
        login.setPassword("secreta123");

        assertEquals("token", authService.login(login).getToken());
    }

    @Test
    void conCincoLoginsFallidosLaCuentaSeBloqueaAunqueDespuesPongaBienLaContrasena() {
        Usuario usuario = new Usuario();
        usuario.setEmail("vale@test.com");
        usuario.setPasswordHash("hash");
        usuario.setRol(Rol.USER);
        when(usuarioRepository.findByEmailIgnoreCase("vale@test.com")).thenReturn(Optional.of(usuario));
        when(encoder.matches("mal", "hash")).thenReturn(false);
        when(encoder.matches("secreta123", "hash")).thenReturn(true);

        LoginRequest mal = new LoginRequest();
        mal.setEmail("vale@test.com");
        mal.setPassword("mal");
        for (int i = 0; i < AuthService.LOGINS_FALLIDOS_MAXIMOS; i++) {
            assertEquals(401, assertThrows(ResponseStatusException.class, () -> authService.login(mal))
                    .getStatusCode().value());
        }

        LoginRequest bien = new LoginRequest();
        bien.setEmail("VALE@test.com");
        bien.setPassword("secreta123");
        assertEquals(429, assertThrows(ResponseStatusException.class, () -> authService.login(bien))
                .getStatusCode().value());
    }

    @Test
    void unLoginCorrectoReiniciaLosFallidos() {
        Usuario usuario = new Usuario();
        usuario.setEmail("vale@test.com");
        usuario.setPasswordHash("hash");
        usuario.setRol(Rol.USER);
        when(usuarioRepository.findByEmailIgnoreCase("vale@test.com")).thenReturn(Optional.of(usuario));
        when(encoder.matches("mal", "hash")).thenReturn(false);
        when(encoder.matches("secreta123", "hash")).thenReturn(true);
        LoginRequest mal = new LoginRequest();
        mal.setEmail("vale@test.com");
        mal.setPassword("mal");
        LoginRequest bien = new LoginRequest();
        bien.setEmail("vale@test.com");
        bien.setPassword("secreta123");

        for (int i = 0; i < AuthService.LOGINS_FALLIDOS_MAXIMOS - 1; i++) {
            assertThrows(ResponseStatusException.class, () -> authService.login(mal));
        }
        authService.login(bien);
        // vuelve a tener todos los intentos
        for (int i = 0; i < AuthService.LOGINS_FALLIDOS_MAXIMOS - 1; i++) {
            assertEquals(401, assertThrows(ResponseStatusException.class, () -> authService.login(mal))
                    .getStatusCode().value());
        }
    }
}
