package app.service;

import app.controller.dto.CambiarEstadoVisitaRequest;
import app.controller.dto.HistorialAsistenciaResponse;
import app.controller.dto.MarcarAsistenciaRequest;
import app.controller.dto.SolicitudVisitaRequest;
import app.model.Asistencia;
import app.model.EstadoSolicitud;
import app.model.Propiedad;
import app.model.SolicitudVisita;
import app.model.Usuario;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Service
public class VisitaService {

    private static final Logger log = LoggerFactory.getLogger(VisitaService.class);

    // ── Asistencia ──
    /** Una visita aceptada se puede cancelar sin penalidad hasta esta cantidad de horas antes. */
    static final Duration ANTICIPACION_PARA_CANCELAR = Duration.ofHours(3);
    /** Con esta cantidad de ausencias en VENTANA_AUSENCIAS, no puede pedir visitas durante BLOQUEO. */
    static final int AUSENCIAS_PARA_BLOQUEO = 3;
    static final Duration VENTANA_AUSENCIAS = Duration.ofDays(90);
    static final Duration BLOQUEO = Duration.ofDays(30);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final SolicitudVisitaRepository solicitudVisitaRepository;
    private final PropiedadRepository propiedadRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final Clock clock;

    @Autowired
    public VisitaService(SolicitudVisitaRepository solicitudVisitaRepository,
                         PropiedadRepository propiedadRepository,
                         UsuarioRepository usuarioRepository,
                         EmailService emailService,
                         Clock clock) {
        this.solicitudVisitaRepository = solicitudVisitaRepository;
        this.propiedadRepository = propiedadRepository;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
        this.clock = clock;
    }

    /** Con el reloj del sistema (tests que no dependen de la hora). */
    public VisitaService(SolicitudVisitaRepository solicitudVisitaRepository,
                         PropiedadRepository propiedadRepository,
                         UsuarioRepository usuarioRepository,
                         EmailService emailService) {
        this(solicitudVisitaRepository, propiedadRepository, usuarioRepository, emailService, Clock.systemUTC());
    }

    /** Las fechas de las visitas son hora local de Río Cuarto; el servidor corre en UTC. */
    private LocalDateTime ahora() {
        return LocalDateTime.now(clock.withZone(Propiedad.ZONA_HORARIA));
    }

        public SolicitudVisita solicitarVisita(SolicitudVisitaRequest request, String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        // Con email confirmado: frena a las cuentas descartables (issue #108)
        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Confirmá tu email para pedir visitas. Podés reenviar el enlace desde tu perfil");
        }

        // Con muchas ausencias, un tiempo sin poder pedir visitas
        LocalDateTime bloqueadoHasta = bloqueadoHasta(usuario.getId());
        if (bloqueadoHasta != null) {
            log.warn("Solicitud de visita bloqueada por ausencias: usuarioId={}", usuario.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No fuiste a " + AUSENCIAS_PARA_BLOQUEO + " visitas en los últimos " + VENTANA_AUSENCIAS.toDays()
                            + " días. Vas a poder pedir visitas de nuevo a partir del "
                            + bloqueadoHasta.format(FORMATO_FECHA));
        }

        Propiedad propiedad = propiedadRepository.findById(request.getPropiedadId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propiedad no encontrada"));

        if (propiedad.estaAlquilada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta propiedad ya fue alquilada");
        }

        // Una cancelada no cuenta: se puede volver a pedir
        boolean yaExiste = solicitudVisitaRepository
                .existsByUsuarioAndPropiedadAndCanceladaEnIsNull(usuario, propiedad);

        if (yaExiste) {
            log.warn("Solicitud de visita duplicada: usuarioId={}, propiedadId={}",
                    usuario.getId(), propiedad.getId());
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tenés una solicitud para esta propiedad");
        }

        SolicitudVisita solicitud = new SolicitudVisita();
        solicitud.setUsuario(usuario);
        solicitud.setPropiedad(propiedad);
        solicitud.setFechaPropuesta(request.getFechaPropuesta());
        solicitud.setObservaciones(request.getObservaciones());

        SolicitudVisita guardada = solicitudVisitaRepository.save(solicitud);
        log.info("Solicitud de visita creada: id={}, usuarioId={}, propiedadId={}, estado={}",
                guardada.getId(), usuario.getId(), propiedad.getId(), guardada.getEstado());

        try {
            String emailPublicador;
            String nombrePublicador;

            if (propiedad.getInmobiliaria() != null) {
                emailPublicador = propiedad.getInmobiliaria().getEmail();
                nombrePublicador = propiedad.getInmobiliaria().getNombre();
            } else {
                emailPublicador = propiedad.getUsuario().getEmail();
                nombrePublicador = propiedad.getUsuario().getNombre();
            }

            emailService.enviarNotificacionVisita(
                emailPublicador,
                nombrePublicador,
                propiedad.getTitulo(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getTelefono(),
                request.getObservaciones()
            );
            log.info("Notificación de visita enviada: solicitudId={}", guardada.getId());
        } catch (Exception e) {
            log.error("Error al enviar el email de notificación: solicitudId={}", guardada.getId(), e);
        }

        return guardada;
    }

    /** Solicitudes realizadas por el usuario autenticado (issue #56). */
    @Transactional(readOnly = true)
    public List<SolicitudVisita> listarMias(String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        return solicitudVisitaRepository.findRealizadasPorUsuario(usuario.getId());
    }

    /**
     * Solicitudes recibidas por el publicador autenticado (issue #57): las de las propiedades que creó
     * y, si pertenece a una inmobiliaria, las de las propiedades de esa inmobiliaria
     * (mismo criterio de publicador que {@link Propiedad#esPublicadaPor}).
     */
    @Transactional(readOnly = true)
    public List<SolicitudVisita> listarRecibidas(String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        return usuario.getInmobiliaria() != null
                ? solicitudVisitaRepository.findRecibidasPorUsuarioOInmobiliaria(
                        usuario.getId(), usuario.getInmobiliaria().getId())
                : solicitudVisitaRepository.findRecibidasPorUsuario(usuario.getId());
    }

    @Transactional
    public SolicitudVisita cambiarEstado(Long solicitudId, CambiarEstadoVisitaRequest request, String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        SolicitudVisita solicitud = solicitudVisitaRepository.findById(solicitudId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));

        Propiedad propiedad = solicitud.getPropiedad();

        boolean esPublicador = propiedad.esPublicadaPor(usuario);

        if (!esPublicador) {
            log.warn("Cambio de estado denegado: solicitudId={}, usuarioId={}", solicitudId, usuario.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tenés permisos para modificar esta solicitud");
        }

        if (request.getEstado() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado es obligatorio");
        }

        if (solicitud.estaCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La visita fue cancelada por quien la pidió");
        }

        if (request.getEstado() == EstadoSolicitud.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No podés volver el estado a PENDIENTE");
        }

        EstadoSolicitud anterior = solicitud.getEstado();
        solicitud.setEstado(request.getEstado());
        SolicitudVisita actualizada = solicitudVisitaRepository.save(solicitud);
        log.info("Estado de solicitud actualizado: id={}, {} -> {}, usuarioId={}",
                solicitudId, anterior, actualizada.getEstado(), usuario.getId());

        if (anterior != actualizada.getEstado()) {
            notificarSolicitante(actualizada);
        }

        return actualizada;
    }

    /**
     * Email al solicitante con la respuesta del publicador. Si falla el envío, el cambio de estado
     * ya quedó guardado: solo se registra el error.
     */
    private void notificarSolicitante(SolicitudVisita solicitud) {
        Usuario solicitante = solicitud.getUsuario();
        if (solicitante == null || solicitante.getEmail() == null || solicitante.getEmail().isBlank()) {
            log.warn("No se notificó la respuesta de la visita: el solicitante no tiene email. solicitudId={}",
                    solicitud.getId());
            return;
        }

        Propiedad propiedad = solicitud.getPropiedad();
        String direccion = String.join(" ",
                propiedad.getCalle() != null ? propiedad.getCalle() : "",
                propiedad.getAltura() != null ? propiedad.getAltura() : "").trim();
        if (propiedad.getPiso() != null && !propiedad.getPiso().isBlank()) {
            direccion += ", piso " + propiedad.getPiso();
        }

        try {
            emailService.enviarRespuestaVisita(
                    solicitante.getEmail(),
                    solicitante.getNombre(),
                    propiedad.getTitulo(),
                    direccion.isBlank() ? "No informada" : direccion,
                    solicitud.getFechaPropuesta(),
                    solicitud.getEstado() == EstadoSolicitud.ACEPTADA);
            log.info("Respuesta de visita notificada al solicitante: solicitudId={}, estado={}",
                    solicitud.getId(), solicitud.getEstado());
        } catch (Exception e) {
            log.error("Error al enviar el email de respuesta de visita: solicitudId={}", solicitud.getId(), e);
        }
    }


    // ── Asistencia y cancelación ─────────────────────────────────────────────

    /**
     * Quien pidió la visita la cancela. Una pendiente se puede cancelar siempre que no haya pasado la
     * fecha; una aceptada, hasta 3 horas antes. Cancelar no cuenta como ausencia. Se avisa al publicador.
     */
    @Transactional
    public SolicitudVisita cancelar(Long solicitudId, String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        SolicitudVisita solicitud = solicitudVisitaRepository.findById(solicitudId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));

        if (solicitud.getUsuario() == null || !solicitud.getUsuario().getId().equals(usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien pidió la visita puede cancelarla");
        }
        if (solicitud.estaCancelada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La visita ya está cancelada");
        }
        if (solicitud.getEstado() == EstadoSolicitud.RECHAZADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La visita fue rechazada: no hace falta cancelarla");
        }
        LocalDateTime ahora = ahora();
        if (!solicitud.getFechaPropuesta().isAfter(ahora)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La fecha de la visita ya pasó");
        }
        if (solicitud.getEstado() == EstadoSolicitud.ACEPTADA
                && solicitud.getFechaPropuesta().minus(ANTICIPACION_PARA_CANCELAR).isBefore(ahora)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya no se puede cancelar: faltan menos de " + ANTICIPACION_PARA_CANCELAR.toHours()
                            + " horas. Avisale a quien publica por otro medio");
        }

        solicitud.setCanceladaEn(ahora);
        SolicitudVisita guardada = solicitudVisitaRepository.save(solicitud);
        log.info("Visita cancelada por el solicitante: id={}, usuarioId={}", solicitudId, usuario.getId());
        avisarCancelacion(guardada);
        return guardada;
    }

    /** El publicador marca si quien pidió la visita se presentó. Se puede corregir. */
    @Transactional
    public SolicitudVisita marcarAsistencia(Long solicitudId, MarcarAsistenciaRequest request, String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        SolicitudVisita solicitud = solicitudVisitaRepository.findById(solicitudId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));

        if (!solicitud.getPropiedad().esPublicadaPor(usuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien publica puede marcar la asistencia");
        }
        if (request.getAsistencia() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indicá si se presentó o no");
        }
        if (solicitud.estaCancelada() || solicitud.getEstado() != EstadoSolicitud.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se marca la asistencia de visitas aceptadas");
        }
        LocalDateTime ahora = ahora();
        if (solicitud.getFechaPropuesta().isAfter(ahora)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La visita todavía no pasó");
        }

        solicitud.setAsistencia(request.getAsistencia());
        solicitud.setAsistenciaMarcadaEn(ahora);
        SolicitudVisita guardada = solicitudVisitaRepository.save(solicitud);
        log.info("Asistencia marcada: visitaId={}, asistencia={}, usuarioId={}",
                solicitudId, request.getAsistencia(), usuario.getId());
        return guardada;
    }

    /** Historial propio, con el bloqueo si lo hay (lo ve el usuario en "Mis solicitudes"). */
    @Transactional(readOnly = true)
    public HistorialAsistenciaResponse miHistorial(String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        HistorialAsistenciaResponse conteo = historiales(List.of(usuario.getId()))
                .getOrDefault(usuario.getId(), HistorialAsistenciaResponse.vacio());
        return new HistorialAsistenciaResponse(conteo.presentes(), conteo.ausencias(), bloqueadoHasta(usuario.getId()));
    }

    /** Presentes y ausencias de varios usuarios de una vez (para las visitas recibidas). Sin el bloqueo. */
    @Transactional(readOnly = true)
    public Map<Long, HistorialAsistenciaResponse> historiales(Collection<Long> usuarioIds) {
        Map<Long, long[]> conteos = new HashMap<>();
        if (usuarioIds == null || usuarioIds.isEmpty()) return Map.of();
        for (Object[] fila : solicitudVisitaRepository.contarAsistencias(usuarioIds)) {
            long[] conteo = conteos.computeIfAbsent((Long) fila[0], id -> new long[2]);
            conteo[fila[1] == Asistencia.PRESENTE ? 0 : 1] = ((Number) fila[2]).longValue();
        }
        Map<Long, HistorialAsistenciaResponse> resultado = new HashMap<>();
        conteos.forEach((id, c) -> resultado.put(id, new HistorialAsistenciaResponse(c[0], c[1], null)));
        return resultado;
    }

    /**
     * Hasta cuándo no puede pedir visitas: con 3 ausencias marcadas en 90 días, 30 días desde la última.
     * null si no está bloqueado.
     */
    LocalDateTime bloqueadoHasta(Long usuarioId) {
        LocalDateTime ahora = ahora();
        List<LocalDateTime> ausencias = solicitudVisitaRepository.findAusenciasDesde(
                usuarioId, ahora.minus(VENTANA_AUSENCIAS).minus(BLOQUEO));
        if (ausencias == null || ausencias.size() < AUSENCIAS_PARA_BLOQUEO) return null;

        LocalDateTime ultima = ausencias.get(0);
        long enLaVentana = ausencias.stream()
                .filter(fecha -> !fecha.isBefore(ultima.minus(VENTANA_AUSENCIAS)))
                .count();
        if (enLaVentana < AUSENCIAS_PARA_BLOQUEO) return null;

        LocalDateTime hasta = ultima.plus(BLOQUEO);
        return hasta.isAfter(ahora) ? hasta : null;
    }

    private void avisarCancelacion(SolicitudVisita solicitud) {
        Propiedad propiedad = solicitud.getPropiedad();
        String email = propiedad.getInmobiliaria() != null ? propiedad.getInmobiliaria().getEmail()
                : propiedad.getUsuario() != null ? propiedad.getUsuario().getEmail() : null;
        String nombre = propiedad.getInmobiliaria() != null ? propiedad.getInmobiliaria().getNombre()
                : propiedad.getUsuario() != null ? propiedad.getUsuario().getNombre() : null;
        if (email == null || email.isBlank()) return;
        try {
            emailService.enviarVisitaCancelada(email, nombre, propiedad.getTitulo(),
                    solicitud.getUsuario().getNombre(), solicitud.getFechaPropuesta());
        } catch (Exception e) {
            log.error("No se pudo avisar la cancelación de la visita: id={}", solicitud.getId(), e);
        }
    }
}
