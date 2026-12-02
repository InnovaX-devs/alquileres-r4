package app.service;

import app.controller.dto.DenunciaResenaRequest;
import app.controller.dto.ResenaDeVisitaResponse;
import app.controller.dto.ResenaDenunciadaResponse;
import app.controller.dto.ResenaRequest;
import app.controller.dto.ResenaResponse;
import app.controller.dto.ResenasPropiedadResponse;
import app.controller.dto.RespuestaResenaRequest;
import app.model.DenunciaResena;
import app.model.EstadoDenuncia;
import app.model.EstadoSolicitud;
import app.model.Propiedad;
import app.model.Resena;
import app.model.SolicitudVisita;
import app.model.Usuario;
import app.repository.DenunciaResenaRepository;
import app.repository.PropiedadRepository;
import app.repository.ResenaRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Reseñas después de una visita (issue #155).
 *
 * - Reseña solo quien pidió la visita, si fue aceptada y su fecha ya pasó. Una por visita.
 * - El publicador (mismo criterio que {@link Propiedad#esPublicadaPor}) responde una vez a cada reseña.
 * - Cualquier usuario con sesión denuncia una reseña (una vez cada uno). Los administradores ven las
 *   denunciadas y las ocultan o desestiman las denuncias.
 *
 * Una reseña oculta es como si no existiera para el público: no se lista, no cuenta para el promedio,
 * y no se puede responder ni denunciar.
 */
@Service
public class ResenaService {

    private static final Logger log = LoggerFactory.getLogger(ResenaService.class);

    private final ResenaRepository resenaRepository;
    private final DenunciaResenaRepository denunciaRepository;
    private final SolicitudVisitaRepository solicitudVisitaRepository;
    private final PropiedadRepository propiedadRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public ResenaService(ResenaRepository resenaRepository,
                         DenunciaResenaRepository denunciaRepository,
                         SolicitudVisitaRepository solicitudVisitaRepository,
                         PropiedadRepository propiedadRepository,
                         UsuarioRepository usuarioRepository,
                         Clock clock) {
        this.resenaRepository = resenaRepository;
        this.denunciaRepository = denunciaRepository;
        this.solicitudVisitaRepository = solicitudVisitaRepository;
        this.propiedadRepository = propiedadRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Transactional
    public ResenaResponse crear(Long visitaId, ResenaRequest request, String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        SolicitudVisita visita = solicitudVisitaRepository.findById(visitaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visita no encontrada"));

        if (!esDe(visita, usuario)) {
            log.warn("Reseña denegada, visita ajena: visitaId={}, usuarioId={}", visitaId, usuario.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puede reseñar quien pidió la visita");
        }
        if (visita.getEstado() != EstadoSolicitud.ACEPTADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden reseñar visitas aceptadas");
        }
        if (!visita.getFechaPropuesta().isBefore(ahora())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vas a poder reseñar la propiedad después de la visita");
        }
        if (resenaRepository.existsByVisitaId(visitaId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya reseñaste esta visita");
        }

        Resena resena = new Resena();
        resena.setVisita(visita);
        resena.setCoincideConFotos(request.getCoincideConFotos());
        resena.setPuntuacionPublicador(request.getPuntuacionPublicador());
        resena.setComentario(textoOpcional(request.getComentario()));
        resena.setFecha(ahora());

        Resena guardada = resenaRepository.save(resena);
        log.info("Reseña creada: id={}, visitaId={}, propiedadId={}, puntuacion={}",
                guardada.getId(), visitaId, visita.getPropiedad().getId(), guardada.getPuntuacionPublicador());
        return ResenaResponse.from(guardada);
    }

    @Transactional
    public ResenaResponse responder(Long resenaId, RespuestaResenaRequest request, String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Resena resena = buscarVisible(resenaId);

        if (!resena.getPropiedad().esPublicadaPor(usuario)) {
            log.warn("Respuesta a reseña denegada: resenaId={}, usuarioId={}", resenaId, usuario.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el publicador puede responder la reseña");
        }
        if (resena.tieneRespuesta()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta reseña ya tiene una respuesta");
        }

        resena.setRespuesta(request.getRespuesta().trim());
        resena.setFechaRespuesta(ahora());
        Resena guardada = resenaRepository.save(resena);
        log.info("Reseña respondida: id={}, usuarioId={}", resenaId, usuario.getId());
        return ResenaResponse.from(guardada);
    }

    /** Reseñas visibles de la propiedad con el promedio y la cantidad. Es público. */
    @Transactional(readOnly = true)
    public ResenasPropiedadResponse listarDePropiedad(Long propiedadId) {
        if (!propiedadRepository.existsById(propiedadId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Propiedad no encontrada");
        }
        List<ResenaResponse> resenas = resenaRepository.findVisiblesDePropiedad(propiedadId).stream()
                .map(ResenaResponse::from)
                .toList();
        return ResenasPropiedadResponse.de(resenas);
    }

    /** Reseñas que escribió el usuario, con su visita: el front las usa en "Mis solicitudes" (issue #156). */
    @Transactional(readOnly = true)
    public List<ResenaDeVisitaResponse> listarMias(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        return resenaRepository.findEscritasPor(usuario.getId()).stream()
                .map(ResenaDeVisitaResponse::from)
                .toList();
    }

    /** Reseñas visibles de las propiedades que gestiona el usuario: "Visitas recibidas" (issue #156). */
    @Transactional(readOnly = true)
    public List<ResenaDeVisitaResponse> listarRecibidas(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Long inmobiliariaId = usuario.getInmobiliaria() == null ? null : usuario.getInmobiliaria().getId();
        return resenaRepository.findRecibidasPor(usuario.getId(), inmobiliariaId).stream()
                .map(ResenaDeVisitaResponse::from)
                .toList();
    }

    @Transactional
    public void denunciar(Long resenaId, DenunciaResenaRequest request, String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        Resena resena = buscarVisible(resenaId);

        if (denunciaRepository.existsByResenaIdAndUsuarioId(resenaId, usuario.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya denunciaste esta reseña");
        }

        DenunciaResena denuncia = new DenunciaResena();
        denuncia.setResena(resena);
        denuncia.setUsuario(usuario);
        denuncia.setMotivo(request.getMotivo().trim());
        denuncia.setFecha(ahora());
        DenunciaResena guardada = denunciaRepository.save(denuncia);
        log.info("Reseña denunciada: denunciaId={}, resenaId={}, usuarioId={}",
                guardada.getId(), resenaId, usuario.getId());
    }

    /** Reseñas visibles con denuncias sin revisar, cada una con sus denuncias (solo ADMIN). */
    @Transactional(readOnly = true)
    public List<ResenaDenunciadaResponse> listarDenunciadas() {
        List<Resena> resenas = resenaRepository.findConDenunciasPendientes();
        if (resenas.isEmpty()) {
            return List.of();
        }
        Map<Long, List<DenunciaResena>> denunciasPorResena = denunciaRepository
                .findPendientesDe(resenas.stream().map(Resena::getId).toList()).stream()
                .collect(Collectors.groupingBy(d -> d.getResena().getId()));

        return resenas.stream()
                .map(r -> ResenaDenunciadaResponse.from(r, denunciasPorResena.getOrDefault(r.getId(), List.of())))
                .toList();
    }

    /** Oculta la reseña y da por aceptadas sus denuncias pendientes (solo ADMIN). */
    @Transactional
    public void ocultar(Long resenaId) {
        Resena resena = resenaRepository.findById(resenaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reseña no encontrada"));
        if (resena.isOculta()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La reseña ya está oculta");
        }

        resena.setOculta(true);
        resenaRepository.save(resena);
        int denuncias = denunciaRepository.cerrarPendientes(resenaId, EstadoDenuncia.ACEPTADA);
        log.info("Reseña ocultada: id={}, denunciasAceptadas={}", resenaId, denuncias);
    }

    /** Deja la reseña publicada y cierra sus denuncias pendientes como desestimadas (solo ADMIN). */
    @Transactional
    public void desestimarDenuncias(Long resenaId) {
        if (!resenaRepository.existsById(resenaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reseña no encontrada");
        }
        int denuncias = denunciaRepository.cerrarPendientes(resenaId, EstadoDenuncia.DESESTIMADA);
        if (denuncias == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La reseña no tiene denuncias pendientes");
        }
        log.info("Denuncias desestimadas: resenaId={}, cantidad={}", resenaId, denuncias);
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private Resena buscarVisible(Long resenaId) {
        return resenaRepository.findById(resenaId)
                .filter(r -> !r.isOculta())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reseña no encontrada"));
    }

    private static boolean esDe(SolicitudVisita visita, Usuario usuario) {
        return visita.getUsuario() != null && usuario.getId() != null
                && usuario.getId().equals(visita.getUsuario().getId());
    }

    /** La fecha propuesta de la visita es hora local de Río Cuarto; el servidor corre en UTC. */
    private LocalDateTime ahora() {
        return LocalDateTime.now(clock.withZone(Propiedad.ZONA_HORARIA));
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
