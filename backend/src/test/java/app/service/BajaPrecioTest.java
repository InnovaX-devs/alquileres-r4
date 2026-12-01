package app.service;

import app.controller.dto.BajaPrecioResponse;
import app.controller.dto.PropiedadDetalleResponse;
import app.controller.dto.PropiedadFavoritaResponse;
import app.controller.dto.PropiedadRequest;
import app.model.EstadoPropiedad;
import app.model.FavoritoPropiedad;
import app.model.Moneda;
import app.model.Propiedad;
import app.model.Usuario;
import app.repository.FavoritoPropiedadRepository;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import app.storage.AlmacenamientoImagenes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.mail.MailSendException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Issue #153: registrar la baja de precio, avisar a quienes la guardaron y mostrarla 7 días. */
class BajaPrecioTest {

    private FavoritoPropiedadRepository favoritoRepository;
    private AvisoBajaPrecioService avisoService;
    private GestionPropiedadService service;
    private Propiedad propiedad;

    @BeforeEach
    void setUp() {
        PropiedadRepository propiedadRepository = mock(PropiedadRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        favoritoRepository = mock(FavoritoPropiedadRepository.class);
        avisoService = mock(AvisoBajaPrecioService.class);
        service = new GestionPropiedadService(propiedadRepository, usuarioRepository, favoritoRepository,
                mock(SolicitudVisitaRepository.class), mock(AlmacenamientoImagenes.class), avisoService);

        Usuario publicador = usuario(1L, "pub@test.com", "Pepe");
        when(usuarioRepository.findByEmail("pub@test.com")).thenReturn(Optional.of(publicador));

        propiedad = new Propiedad();
        propiedad.setId(10L);
        propiedad.setPrecio(new BigDecimal("100000.00"));
        propiedad.setMoneda(Moneda.ARS);
        propiedad.setUsuario(publicador);
        propiedad.setImagenes(new ArrayList<>());
        when(propiedadRepository.findById(10L)).thenReturn(Optional.of(propiedad));
        when(propiedadRepository.save(any(Propiedad.class))).thenAnswer(inv -> inv.getArgument(0));

        when(favoritoRepository.findByPropiedadId(10L)).thenReturn(List.of(
                favorito(usuario(2L, "ana@test.com", "Ana")),
                favorito(usuario(3L, "luis@test.com", "Luis"))));
    }

    private static Usuario usuario(Long id, String email, String nombre) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setNombre(nombre);
        return u;
    }

    private FavoritoPropiedad favorito(Usuario usuario) {
        FavoritoPropiedad f = new FavoritoPropiedad();
        f.setUsuario(usuario);
        f.setPropiedad(propiedad);
        return f;
    }

    private PropiedadDetalleResponse editar(String precio, Moneda moneda) {
        PropiedadRequest r = new PropiedadRequest();
        r.setTitulo("Depto");
        r.setPrecio(new BigDecimal(precio));
        r.setMoneda(moneda);
        r.setCalle("Sobremonte");
        r.setAltura("845");
        return service.editar(10L, r, "pub@test.com");
    }

    private static void assertMonto(String esperado, BajaPrecioResponse baja) {
        assertNotNull(baja);
        assertEquals(0, new BigDecimal(esperado).compareTo(baja.monto()));
    }

    // ── Registro y aviso ─────────────────────────────────────────────────────

    @Test
    void siBajaSeRegistraYSeAvisaAQuienesLaGuardaron() {
        PropiedadDetalleResponse r = editar("80000", Moneda.ARS);

        assertEquals(new BigDecimal("100000.00"), propiedad.getBajaPrecio().getPrecioAnterior());
        assertEquals(new BigDecimal("80000"), propiedad.getBajaPrecio().getPrecioNuevo());
        assertEquals(Propiedad.hoy(), propiedad.getBajaPrecio().getFecha());
        assertMonto("20000", r.getBajaPrecio());

        ArgumentCaptor<AvisoBajaPrecioService.Aviso> aviso = ArgumentCaptor.forClass(AvisoBajaPrecioService.Aviso.class);
        verify(avisoService).avisar(aviso.capture());
        assertEquals(new BigDecimal("80000"), aviso.getValue().precioNuevo());
        assertEquals(List.of("ana@test.com", "luis@test.com"), aviso.getValue().destinatarios().stream()
                .map(AvisoBajaPrecioService.Destinatario::email).toList());
    }

    @Test
    void siSubeNoSeAvisaYSeOlvidaLaBajaAnterior() {
        editar("80000", Moneda.ARS);
        PropiedadDetalleResponse r = editar("90000", Moneda.ARS);

        assertNull(r.getBajaPrecio());
        verify(avisoService).avisar(any()); // solo el de la baja
    }

    @Test
    void siElPrecioNoCambiaSeConservaLaBajaYNoSeVuelveAAvisar() {
        editar("80000", Moneda.ARS);
        PropiedadDetalleResponse r = editar("80000.00", Moneda.ARS);

        assertMonto("20000", r.getBajaPrecio());
        verify(avisoService).avisar(any());
    }

    @Test
    void unCambioDeMonedaNoCuentaComoBaja() {
        PropiedadDetalleResponse r = editar("300", Moneda.USD);

        assertNull(r.getBajaPrecio());
        verify(avisoService, never()).avisar(any());
    }

    @Test
    void sinPrecioAnteriorNoHayBaja() {
        propiedad.setPrecio(null);

        assertNull(editar("80000", Moneda.ARS).getBajaPrecio());
        verify(avisoService, never()).avisar(any());
    }

    @Test
    void unaAlquiladaNoAvisa() {
        propiedad.setEstado(EstadoPropiedad.ALQUILADA);

        editar("80000", Moneda.ARS);

        verify(avisoService, never()).avisar(any());
    }

    @Test
    void sinFavoritosNoSeAvisa() {
        when(favoritoRepository.findByPropiedadId(10L)).thenReturn(List.of());

        editar("80000", Moneda.ARS);

        verify(avisoService, never()).avisar(any());
    }

    @Test
    void siNoSePuedeAvisarLaEdicionNoFalla() {
        doThrow(new TaskRejectedException("lleno")).when(avisoService).avisar(any());

        assertDoesNotThrow(() -> editar("80000", Moneda.ARS));
    }

    @Test
    void seAvisaRecienCuandoSeConfirmaLaTransaccion() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            editar("80000", Moneda.ARS);
            verify(avisoService, never()).avisar(any());

            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            verify(avisoService).avisar(any());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    // ── Los 7 días ───────────────────────────────────────────────────────────

    private void bajarHace(int dias) {
        propiedad.setPrecio(new BigDecimal("80000"));
        LocalDate fecha = Propiedad.hoy().minusDays(dias);
        assertTrue(propiedad.registrarCambioDePrecio(new BigDecimal("100000"), Moneda.ARS, fecha));
    }

    @Test
    void seMuestraHastaElSeptimoDia() {
        bajarHace(6);

        assertMonto("20000", PropiedadDetalleResponse.from(propiedad, null).getBajaPrecio());
        assertMonto("20000", PropiedadFavoritaResponse.from(favorito(propiedad.getUsuario())).getBajaPrecio());
    }

    @Test
    void despuesDeSieteDiasNoSeMuestra() {
        bajarHace(7);

        assertNull(PropiedadDetalleResponse.from(propiedad, null).getBajaPrecio());
        assertNull(PropiedadFavoritaResponse.from(favorito(propiedad.getUsuario())).getBajaPrecio());
    }

    // ── Emails ───────────────────────────────────────────────────────────────

    @Test
    void siFallaUnEmailSeMandanLosDemas() {
        EmailService emailService = mock(EmailService.class);
        doThrow(new MailSendException("caído")).when(emailService)
                .enviarBajaPrecio(eq("ana@test.com"), any(), any(), any(), any(), any());
        AvisoBajaPrecioService aviso = new AvisoBajaPrecioService(emailService, "https://front.test/");

        aviso.avisar(new AvisoBajaPrecioService.Aviso(10L, "Depto", new BigDecimal("100000"), new BigDecimal("80000"),
                Moneda.ARS, List.of(new AvisoBajaPrecioService.Destinatario("ana@test.com", "Ana"),
                new AvisoBajaPrecioService.Destinatario("luis@test.com", "Luis"))));

        verify(emailService).enviarBajaPrecio("luis@test.com", "Luis", "Depto", "$ 100.000", "$ 80.000",
                "https://front.test/propiedades/10");
        verify(emailService, never()).enviarEmail(anyString(), anyString(), anyString());
    }
}
