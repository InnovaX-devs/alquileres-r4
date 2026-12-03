package app.service;

import app.model.Inmobiliaria;
import app.model.Propiedad;
import app.model.Rol;
import app.model.RolInmobiliaria;
import app.model.Usuario;
import app.repository.AlertaRepository;
import app.repository.FavoritoInmobiliariaRepository;
import app.repository.FavoritoPropiedadRepository;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.TokenConfirmacionEmailRepository;
import app.repository.TokenRestablecerContrasenaRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EliminarCuentaServiceTest {

    private UsuarioRepository usuarioRepository;
    private PropiedadRepository propiedadRepository;
    private GestionPropiedadService gestionPropiedadService;
    private FavoritoPropiedadRepository favoritoPropiedadRepository;
    private FavoritoInmobiliariaRepository favoritoInmobiliariaRepository;
    private AlertaRepository alertaRepository;
    private SolicitudVisitaRepository solicitudVisitaRepository;
    private TokenConfirmacionEmailRepository tokenConfirmacionRepository;
    private TokenRestablecerContrasenaRepository tokenRestablecerRepository;
    private PasswordEncoder encoder;
    private EliminarCuentaService service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        propiedadRepository = mock(PropiedadRepository.class);
        gestionPropiedadService = mock(GestionPropiedadService.class);
        favoritoPropiedadRepository = mock(FavoritoPropiedadRepository.class);
        favoritoInmobiliariaRepository = mock(FavoritoInmobiliariaRepository.class);
        alertaRepository = mock(AlertaRepository.class);
        solicitudVisitaRepository = mock(SolicitudVisitaRepository.class);
        tokenConfirmacionRepository = mock(TokenConfirmacionEmailRepository.class);
        tokenRestablecerRepository = mock(TokenRestablecerContrasenaRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new EliminarCuentaService(usuarioRepository, propiedadRepository, gestionPropiedadService,
                favoritoPropiedadRepository, favoritoInmobiliariaRepository, alertaRepository, solicitudVisitaRepository,
                tokenConfirmacionRepository, tokenRestablecerRepository, encoder);

        usuario = new Usuario();
        usuario.setId(8L);
        usuario.setNombre("Vale Pérez");
        usuario.setEmail("vale@test.com");
        usuario.setTelefono("3584111111");
        usuario.setDocumento("30111222");
        usuario.setPasswordHash("hash");
        usuario.setRol(Rol.USER);
        usuario.setEmailVerificado(true);
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(usuario));
        when(encoder.matches("secreta123", "hash")).thenReturn(true);
        when(encoder.encode(anyString())).thenReturn("hash-al-azar");
        when(propiedadRepository.findByUsuarioIdAndInmobiliariaIsNullOrderByIdDesc(8L)).thenReturn(List.of());
    }

    @Test
    void conContrasenaIncorrectaNoBorraNada() {
        when(encoder.matches("mal", "hash")).thenReturn(false);

        assertEquals(403, assertThrows(ResponseStatusException.class, () -> service.eliminar("vale@test.com", "mal"))
                .getStatusCode().value());

        verify(usuarioRepository, never()).save(any());
        verify(alertaRepository, never()).deleteByUsuarioId(anyLong());
    }

    @Test
    void borraSusDatosYVaciaLosPersonales() {
        Propiedad p1 = new Propiedad();
        p1.setId(31L);
        Propiedad p2 = new Propiedad();
        p2.setId(32L);
        when(propiedadRepository.findByUsuarioIdAndInmobiliariaIsNullOrderByIdDesc(8L)).thenReturn(List.of(p1, p2));

        service.eliminar("vale@test.com", "secreta123");

        verify(gestionPropiedadService).eliminar(31L, "vale@test.com");
        verify(gestionPropiedadService).eliminar(32L, "vale@test.com");
        verify(favoritoPropiedadRepository).deleteByUsuarioId(8L);
        verify(favoritoInmobiliariaRepository).deleteByUsuarioId(8L);
        verify(alertaRepository).deleteByUsuarioId(8L);
        verify(tokenConfirmacionRepository).deleteByUsuarioId(8L);
        verify(tokenRestablecerRepository).deleteByUsuarioId(8L);
        verify(solicitudVisitaRepository).deleteSinResenaDelUsuario(8L);

        assertEquals(EliminarCuentaService.NOMBRE_ELIMINADO, usuario.getNombre());
        assertEquals("eliminado-8@cuenta-eliminada.invalid", usuario.getEmail());
        assertEquals("hash-al-azar", usuario.getPasswordHash());
        assertNull(usuario.getTelefono());
        assertNull(usuario.getDocumento());
        assertFalse(usuario.isEmailVerificado());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void unAgenteDejaLaInmobiliariaYSusPropiedadesQuedan() {
        Inmobiliaria inmobiliaria = new Inmobiliaria();
        inmobiliaria.setId(4L);
        inmobiliaria.setNombre("Centro");
        usuario.setInmobiliaria(inmobiliaria);
        usuario.setRolInmobiliaria(RolInmobiliaria.AGENTE);

        service.eliminar("vale@test.com", "secreta123");

        assertNull(usuario.getInmobiliaria());
        assertNull(usuario.getRolInmobiliaria());
        // solo se buscan las propiedades de particular
        verify(propiedadRepository, never()).findByInmobiliariaIdOrderByIdDesc(anyLong());
    }

    @Test
    void elAdministradorDeUnaInmobiliariaNoPuedeEliminarseSinDejarlaACargoDeOtro() {
        Inmobiliaria inmobiliaria = new Inmobiliaria();
        inmobiliaria.setNombre("Centro");
        usuario.setInmobiliaria(inmobiliaria);
        usuario.setRolInmobiliaria(RolInmobiliaria.ADMINISTRADOR);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar("vale@test.com", "secreta123"));

        assertEquals(409, ex.getStatusCode().value());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void unAdminDeLaPlataformaNoSeEliminaDesdeAca() {
        usuario.setRol(Rol.ADMIN);

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> service.eliminar("vale@test.com", "secreta123")).getStatusCode().value());
    }
}
