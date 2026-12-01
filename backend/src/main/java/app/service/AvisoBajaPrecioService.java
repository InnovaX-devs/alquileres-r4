package app.service;

import app.model.Moneda;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** Emails a quienes tienen en favoritos una propiedad que bajó de precio (issue #153). */
@Service
public class AvisoBajaPrecioService {

    private static final Logger log = LoggerFactory.getLogger(AvisoBajaPrecioService.class);

    private final EmailService emailService;
    private final String urlFront;

    public AvisoBajaPrecioService(EmailService emailService,
                                  @Value("${app.frontend-url:http://localhost:5173}") String urlFront) {
        this.emailService = emailService;
        this.urlFront = urlFront.trim().replaceAll("/+$", "");
    }

    public record Destinatario(String email, String nombre) {}

    /** Datos ya leídos de la base: se usan en otro hilo, fuera de la transacción. */
    public record Aviso(Long propiedadId, String titulo, BigDecimal precioAnterior, BigDecimal precioNuevo,
                        Moneda moneda, List<Destinatario> destinatarios) {}

    /** Un email por persona (no se ven entre sí). Si falla uno, se sigue con los demás. */
    @Async
    public void avisar(Aviso aviso) {
        int enviados = 0;
        for (Destinatario destinatario : aviso.destinatarios()) {
            try {
                emailService.enviarBajaPrecio(
                        destinatario.email(),
                        destinatario.nombre(),
                        aviso.titulo(),
                        CompartirPropiedadService.formatearPrecio(aviso.precioAnterior(), aviso.moneda()),
                        CompartirPropiedadService.formatearPrecio(aviso.precioNuevo(), aviso.moneda()),
                        urlFront + "/propiedades/" + aviso.propiedadId());
                enviados++;
            } catch (Exception e) {
                log.error("Error al enviar el email de baja de precio: propiedadId={}", aviso.propiedadId(), e);
            }
        }
        log.info("Baja de precio avisada: propiedadId={}, enviados={}/{}",
                aviso.propiedadId(), enviados, aviso.destinatarios().size());
    }
}
