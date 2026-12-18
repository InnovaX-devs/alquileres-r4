package app.service;

import app.controller.dto.PropiedadRequest;
import app.model.Moneda;
import app.model.Propiedad;
import app.model.Usuario;
import app.repository.PropiedadRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Solo publican las cuentas verificadas: email confirmado y perfil completo (nombre, teléfono y documento). */
class PropiedadServiceVerificadoTest {

    private PropiedadRepository propiedadRepository;
    private UsuarioRepository usuarioRepository;
    private PropiedadService service;

    @BeforeEach
    void setUp() {
        propiedadRepository = mock(PropiedadRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        service = new PropiedadService(propiedadRepository, usuarioRepository, mock(AlertaService.class));
        when(propiedadRepository.save(any(Propiedad.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void usuario(boolean emailConfirmado, boolean perfilCompleto) {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setEmail("pub@test.com");
        u.setNombre("Ana");
        if (perfilCompleto) {
            u.setTelefono("358-0000");
            u.setDocumento("30111222");
        }
        u.setEmailVerificado(emailConfirmado);
        when(usuarioRepository.findByEmail("pub@test.com")).thenReturn(Optional.of(u));
    }

    private static PropiedadRequest request() {
        PropiedadRequest r = new PropiedadRequest();
        r.setTitulo("Depto");
        r.setPrecio(new BigDecimal("350000"));
        r.setMoneda(Moneda.ARS);
        r.setCalle("Sobremonte");
        r.setAltura("845");
        return r;
    }

    @Test
    void sinEmailConfirmadoNoPuedePublicar() {
        usuario(false, true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.publicar(request(), "pub@test.com"));

        assertEquals(403, ex.getStatusCode().value());
        verify(propiedadRepository, never()).save(any(Propiedad.class));
    }

    @Test
    void conElPerfilIncompletoNoPuedePublicar() {
        usuario(true, false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.publicar(request(), "pub@test.com"));

        assertEquals(403, ex.getStatusCode().value());
        verify(propiedadRepository, never()).save(any(Propiedad.class));
    }

    @Test
    void conLaCuentaVerificadaPublica() {
        usuario(true, true);

        assertNotNull(service.publicar(request(), "pub@test.com"));
        verify(propiedadRepository).save(any(Propiedad.class));
    }
}
