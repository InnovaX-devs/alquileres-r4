package app.service;

import app.config.JwtUtil;
import app.controller.dto.ActualizarPerfilRequest;
import app.controller.dto.RegisterRequest;
import app.model.Usuario;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Issue #108: el registro deja al usuario sin verificar y completar el perfil ya no verifica solo. */
class VerificacionUsuarioTest {

    private UsuarioRepository usuarioRepository;
    private ConfirmacionEmailService confirmacionEmailService;
    private AuthService authService;
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        confirmacionEmailService = mock(ConfirmacionEmailService.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        authService = new AuthService(usuarioRepository, encoder, mock(JwtUtil.class), confirmacionEmailService);
        usuarioService = new UsuarioService(usuarioRepository);
    }

    private RegisterRequest registro() {
        RegisterRequest r = new RegisterRequest();
        r.setNombre("Vale");
        r.setEmail("vale@test.com");
        r.setPassword("secreta123");
        return r;
    }

    @Test
    void alRegistrarseQuedaSinVerificarYRecibeElEmail() {
        authService.register(registro());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertFalse(captor.getValue().isEmailVerificado());
        assertFalse(captor.getValue().isVerificado());
        verify(confirmacionEmailService).enviarConfirmacion(captor.getValue());
    }

    @Test
    void siElEmailFallaElRegistroIgualQuedaHecho() {
        doThrow(new RuntimeException("SMTP caído")).when(confirmacionEmailService).enviarConfirmacion(any());

        authService.register(registro()); // no lanza

        verify(usuarioRepository).save(any(Usuario.class));
    }

    private Usuario usuarioConEmail(boolean emailVerificado) {
        Usuario u = new Usuario();
        u.setNombre("Vale");
        u.setEmail("vale@test.com");
        u.setEmailVerificado(emailVerificado);
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(u));
        return u;
    }

    private ActualizarPerfilRequest perfilCompleto() {
        ActualizarPerfilRequest r = new ActualizarPerfilRequest();
        r.setTelefono("3584333333");
        r.setDocumento("30111222");
        return r;
    }

    @Test
    void completarElPerfilSinEmailConfirmadoNoVerifica() {
        usuarioConEmail(false);

        Usuario actualizado = usuarioService.actualizarPerfil("vale@test.com", perfilCompleto());

        assertTrue(actualizado.isPerfilCompleto());
        assertFalse(actualizado.isVerificado());
    }

    @Test
    void conEmailConfirmadoYPerfilCompletoQuedaVerificado() {
        usuarioConEmail(true);

        assertTrue(usuarioService.actualizarPerfil("vale@test.com", perfilCompleto()).isVerificado());
    }
}
