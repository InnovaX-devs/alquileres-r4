package app.service;

import app.model.Propiedad;
import app.model.SolicitudVisita;
import app.model.Usuario;
import app.repository.SolicitudVisitaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecordatorioResenaServiceTest {

    // 13:00 UTC = 10:00 en Río Cuarto
    private static final Instant AHORA = Instant.parse("2026-12-03T13:00:00Z");
    private static final LocalDateTime AHORA_LOCAL = LocalDateTime.of(2026, 12, 3, 10, 0);

    private SolicitudVisitaRepository repo;
    private EmailService emailService;
    private RecordatorioResenaService service;

    @BeforeEach
    void setUp() {
        repo = mock(SolicitudVisitaRepository.class);
        emailService = mock(EmailService.class);
        service = new RecordatorioResenaService(repo, emailService, Clock.fixed(AHORA, ZoneOffset.UTC), "https://alkilea.app/");
    }

    private static SolicitudVisita visita(long id) {
        Usuario u = new Usuario();
        u.setEmail("vale@test.com");
        u.setNombre("Vale");
        Propiedad p = new Propiedad();
        p.setTitulo("Depto en el centro");
        SolicitudVisita v = new SolicitudVisita();
        v.setId(id);
        v.setUsuario(u);
        v.setPropiedad(p);
        return v;
    }

    @Test
    void buscaLasVisitasDeEntre12HorasY7DiasEnHoraLocal() {
        when(repo.findParaRecordarResena(any(), any())).thenReturn(List.of());

        service.enviarRecordatorios();

        verify(repo).findParaRecordarResena(AHORA_LOCAL.minusDays(7), AHORA_LOCAL.minusHours(12));
    }

    @Test
    void mandaElEmailYLaMarcaComoRecordada() {
        SolicitudVisita v = visita(1);
        when(repo.findParaRecordarResena(any(), any())).thenReturn(List.of(v));

        assertEquals(1, service.enviarRecordatorios());

        verify(emailService).enviarRecordatorioResena("vale@test.com", "Vale", "Depto en el centro", "https://alkilea.app/visitas");
        assertTrue(v.isRecordatorioResenaEnviado());
        verify(repo).save(v);
    }

    @Test
    void siUnEmailFallaSigueConLosDemasYNoMarcaElQueFallo() {
        SolicitudVisita falla = visita(1);
        falla.getUsuario().setEmail("falla@test.com");
        SolicitudVisita bien = visita(2);
        when(repo.findParaRecordarResena(any(), any())).thenReturn(List.of(falla, bien));
        doThrow(new RuntimeException("SMTP caído"))
                .when(emailService).enviarRecordatorioResena(eq("falla@test.com"), anyString(), anyString(), anyString());

        assertEquals(1, service.enviarRecordatorios());

        assertFalse(falla.isRecordatorioResenaEnviado());
        assertTrue(bien.isRecordatorioResenaEnviado());
        verify(repo, never()).save(falla);
    }
}
