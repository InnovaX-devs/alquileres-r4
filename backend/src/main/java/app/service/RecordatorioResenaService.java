package app.service;

import app.model.Propiedad;
import app.model.SolicitudVisita;
import app.repository.SolicitudVisitaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Recordatorio para dejar la reseña (issue #155): una vez por día busca las visitas aceptadas que ya
 * pasaron, sin reseña, y le manda un email a quien visitó. Se manda una sola vez por visita.
 *
 * Se recuerdan las visitas de hace entre 12 horas y 7 días: si el servidor estuvo apagado un día, la
 * siguiente corrida igual las encuentra, y las muy viejas ya no se recuerdan.
 */
@Service
public class RecordatorioResenaService {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioResenaService.class);

    static final Duration DESPUES_DE_LA_VISITA = Duration.ofHours(12);
    static final Duration HASTA = Duration.ofDays(7);

    private final SolicitudVisitaRepository visitaRepository;
    private final EmailService emailService;
    private final Clock clock;
    private final String urlFront;

    public RecordatorioResenaService(SolicitudVisitaRepository visitaRepository,
                                     EmailService emailService,
                                     Clock clock,
                                     @Value("${app.frontend-url:http://localhost:5173}") String urlFront) {
        this.visitaRepository = visitaRepository;
        this.emailService = emailService;
        this.clock = clock;
        this.urlFront = urlFront.trim().replaceAll("/+$", "");
    }

    /** Todos los días a las 10 de la mañana, hora de Río Cuarto. */
    @Scheduled(cron = "0 0 10 * * *", zone = "America/Argentina/Cordoba")
    public void tareaDiaria() {
        int enviados = enviarRecordatorios();
        log.info("Recordatorios de reseña enviados: {}", enviados);
    }

    /** Devuelve cuántos se mandaron. Un email que falla se reintenta en la próxima corrida. */
    public int enviarRecordatorios() {
        // fechaPropuesta es hora local de Río Cuarto; el servidor corre en UTC
        LocalDateTime ahora = LocalDateTime.now(clock.withZone(Propiedad.ZONA_HORARIA));
        List<SolicitudVisita> visitas = visitaRepository.findParaRecordarResena(
                ahora.minus(HASTA), ahora.minus(DESPUES_DE_LA_VISITA));

        int enviados = 0;
        for (SolicitudVisita visita : visitas) {
            try {
                emailService.enviarRecordatorioResena(visita.getUsuario().getEmail(), visita.getUsuario().getNombre(),
                        visita.getPropiedad().getTitulo(), urlFront + "/visitas");
                visita.setRecordatorioResenaEnviado(true);
                visitaRepository.save(visita);
                enviados++;
            } catch (Exception e) {
                log.error("No se pudo enviar el recordatorio de reseña: visitaId={}", visita.getId(), e);
            }
        }
        return enviados;
    }
}
