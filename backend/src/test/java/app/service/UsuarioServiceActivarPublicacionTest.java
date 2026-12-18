package app.service;

import app.model.Usuario;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** POST /usuarios/publicador: una cuenta para buscar activa la opción de publicar. */
class UsuarioServiceActivarPublicacionTest {

    @Test
    void activaLaOpcionYGuarda() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        Usuario buscador = new Usuario();
        buscador.setPublicador(false);
        when(repo.findByEmail("ana@test.com")).thenReturn(Optional.of(buscador));
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario actualizado = new UsuarioService(repo).activarPublicacion("ana@test.com");

        assertEquals(Boolean.TRUE, actualizado.getPublicador());
        verify(repo).save(buscador);
    }

    @Test
    void sinSesionValidaDa401() {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        when(repo.findByEmail("nadie@test.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> new UsuarioService(repo).activarPublicacion("nadie@test.com"));

        assertEquals(401, ex.getStatusCode().value());
        verify(repo, never()).save(any(Usuario.class));
    }
}
