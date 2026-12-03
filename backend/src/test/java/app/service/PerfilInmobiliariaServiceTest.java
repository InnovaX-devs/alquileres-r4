package app.service;

import app.controller.dto.PerfilInmobiliariaResponse;
import app.model.CoincidenciaFotos;
import app.model.EstadoPropiedad;
import app.model.Inmobiliaria;
import app.model.Propiedad;
import app.model.Resena;
import app.model.SolicitudVisita;
import app.model.Usuario;
import app.repository.InmobiliariaRepository;
import app.repository.PropiedadRepository;
import app.repository.ResenaRepository;
import app.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PerfilInmobiliariaServiceTest {

    private InmobiliariaRepository inmobiliariaRepository;
    private PropiedadRepository propiedadRepository;
    private ResenaRepository resenaRepository;
    private UsuarioRepository usuarioRepository;
    private PerfilInmobiliariaService service;
    private Inmobiliaria inmobiliaria;

    @BeforeEach
    void setUp() {
        inmobiliariaRepository = mock(InmobiliariaRepository.class);
        propiedadRepository = mock(PropiedadRepository.class);
        resenaRepository = mock(ResenaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        service = new PerfilInmobiliariaService(inmobiliariaRepository, propiedadRepository, resenaRepository,
                usuarioRepository);

        inmobiliaria = new Inmobiliaria();
        inmobiliaria.setId(4L);
        inmobiliaria.setNombre("Inmobiliaria Centro");
        inmobiliaria.setEmail("centro@test.com");
        inmobiliaria.setTelefono("3584000000");
        when(inmobiliariaRepository.findById(4L)).thenReturn(Optional.of(inmobiliaria));
        when(propiedadRepository.findByInmobiliariaIdOrderByIdDesc(4L)).thenReturn(List.of());
        when(resenaRepository.findVisiblesDeInmobiliaria(4L)).thenReturn(List.of());
    }

    private static Resena resena(int puntuacion) {
        Usuario autor = new Usuario();
        autor.setNombre("Vale Pérez");
        SolicitudVisita visita = new SolicitudVisita();
        visita.setUsuario(autor);
        Resena r = new Resena();
        r.setVisita(visita);
        r.setPuntuacionPublicador(puntuacion);
        r.setCoincideConFotos(CoincidenciaFotos.SI);
        return r;
    }

    private static Propiedad propiedad(long id, EstadoPropiedad estado) {
        Propiedad p = new Propiedad();
        p.setId(id);
        p.setEstado(estado);
        return p;
    }

    @Test
    void elPromedioJuntaLasResenasDeTodasSusPropiedades() {
        when(resenaRepository.findVisiblesDeInmobiliaria(4L)).thenReturn(List.of(resena(5), resena(4), resena(4)));

        PerfilInmobiliariaResponse perfil = service.perfil(4L, null);

        assertEquals(4.3, perfil.promedio());
        assertEquals(3, perfil.cantidadResenas());
        assertEquals("Inmobiliaria Centro", perfil.nombre());
    }

    @Test
    void sinResenasElPromedioEsNull() {
        PerfilInmobiliariaResponse perfil = service.perfil(4L, null);

        assertNull(perfil.promedio());
        assertEquals(0, perfil.cantidadResenas());
        assertTrue(perfil.resenas().isEmpty());
    }

    @Test
    void muestraSoloHastaDiezResenasPeroCuentaTodas() {
        List<Resena> muchas = java.util.stream.IntStream.range(0, 15).mapToObj(i -> resena(5)).toList();
        when(resenaRepository.findVisiblesDeInmobiliaria(4L)).thenReturn(muchas);

        PerfilInmobiliariaResponse perfil = service.perfil(4L, null);

        assertEquals(15, perfil.cantidadResenas());
        assertEquals(PerfilInmobiliariaService.RESENAS_EN_PERFIL, perfil.resenas().size());
    }

    @Test
    void lasAlquiladasNoSeMuestran() {
        when(propiedadRepository.findByInmobiliariaIdOrderByIdDesc(4L)).thenReturn(List.of(
                propiedad(1, EstadoPropiedad.DISPONIBLE), propiedad(2, EstadoPropiedad.ALQUILADA), propiedad(3, null)));

        PerfilInmobiliariaResponse perfil = service.perfil(4L, null);

        assertEquals(List.of(1L, 3L), perfil.propiedades().stream().map(p -> p.getId()).toList());
    }

    @Test
    void sinSesionOSinVerificarNoVeElContacto() {
        Usuario sinVerificar = new Usuario();
        sinVerificar.setEmail("visitante@test.com");
        when(usuarioRepository.findByEmail("visitante@test.com")).thenReturn(Optional.of(sinVerificar));

        assertNull(service.perfil(4L, null).contacto());
        assertNull(service.perfil(4L, "visitante@test.com").contacto());
    }

    @Test
    void unUsuarioVerificadoVeElContacto() {
        Usuario verificado = new Usuario();
        verificado.setEmail("vale@test.com");
        verificado.setNombre("Vale");
        verificado.setTelefono("3584111111");
        verificado.setDocumento("30111222");
        verificado.setEmailVerificado(true);
        when(usuarioRepository.findByEmail("vale@test.com")).thenReturn(Optional.of(verificado));

        PerfilInmobiliariaResponse perfil = service.perfil(4L, "vale@test.com");

        assertNotNull(perfil.contacto());
        assertEquals("centro@test.com", perfil.contacto().getEmail());
    }

    @Test
    void inmobiliariaInexistenteDa404() {
        when(inmobiliariaRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.perfil(99L, null))
                .getStatusCode().value());
    }
}
