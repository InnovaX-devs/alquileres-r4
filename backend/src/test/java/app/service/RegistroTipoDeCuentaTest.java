package app.service;

import app.controller.dto.RegisterRequest;
import app.model.Usuario;
import app.repository.UsuarioRepository;
import app.config.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Al registrarse se elige si la cuenta es para buscar (por defecto) o para publicar. */
class RegistroTipoDeCuentaTest {

    private UsuarioRepository usuarioRepository;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        when(usuarioRepository.existsByEmailIgnoreCase(any())).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        authService = new AuthService(usuarioRepository, mock(PasswordEncoder.class), mock(JwtUtil.class),
                mock(ConfirmacionEmailService.class));
    }

    private Usuario registrar(Boolean quierePublicar) {
        RegisterRequest request = new RegisterRequest();
        request.setNombre("Ana");
        request.setEmail("ana@test.com");
        request.setPassword("clave-larga-123");
        request.setQuierePublicar(quierePublicar);

        authService.register(request);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void quienEligePublicarQuedaComoPublicador() {
        assertEquals(Boolean.TRUE, registrar(true).getPublicador());
    }

    @Test
    void quienEligeBuscarQuedaConUnaCuentaParaBuscar() {
        assertEquals(Boolean.FALSE, registrar(false).getPublicador());
    }

    @Test
    void sinElDatoLaCuentaEsParaBuscar() {
        assertEquals(Boolean.FALSE, registrar(null).getPublicador());
    }
}
