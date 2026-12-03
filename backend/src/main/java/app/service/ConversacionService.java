package app.service;

import app.controller.dto.ConversacionResponse;
import app.controller.dto.MensajeResponse;
import app.model.Conversacion;
import app.model.ImagenPropiedad;
import app.model.LadoConversacion;
import app.model.Mensaje;
import app.model.Propiedad;
import app.model.Usuario;
import app.repository.ConversacionRepository;
import app.repository.MensajeRepository;
import app.repository.PropiedadRepository;
import app.repository.UsuarioRepository;
import app.util.LimitadorIntentos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Chat entre quien busca y quien publica. Cada conversación es de una propiedad: la empieza el
 * interesado desde el detalle y responde el dueño o cualquier miembro de la inmobiliaria.
 *
 * El front consulta los mensajes nuevos cada pocos segundos (GET .../mensajes?despuesDe=id). Si el otro
 * lado no tenía mensajes sin leer, se le avisa por email; mientras no los lea, no se le mandan más.
 */
@Service
public class ConversacionService {

    private static final Logger log = LoggerFactory.getLogger(ConversacionService.class);

    /** Mensajes por minuto por usuario: frena el spam sin molestar una charla normal. */
    static final int MENSAJES_POR_MINUTO = 30;
    private static final int LARGO_VISTA_PREVIA = 140;

    private final ConversacionRepository conversacionRepository;
    private final MensajeRepository mensajeRepository;
    private final PropiedadRepository propiedadRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final Clock clock;
    private final String urlFront;
    private final LimitadorIntentos limitador;

    public ConversacionService(ConversacionRepository conversacionRepository,
                               MensajeRepository mensajeRepository,
                               PropiedadRepository propiedadRepository,
                               UsuarioRepository usuarioRepository,
                               EmailService emailService,
                               Clock clock,
                               @Value("${app.frontend-url:http://localhost:5173}") String urlFront) {
        this.conversacionRepository = conversacionRepository;
        this.mensajeRepository = mensajeRepository;
        this.propiedadRepository = propiedadRepository;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
        this.clock = clock;
        this.urlFront = urlFront.trim().replaceAll("/+$", "");
        this.limitador = new LimitadorIntentos(MENSAJES_POR_MINUTO, Duration.ofMinutes(1), clock);
    }

    /** El interesado escribe desde el detalle: crea la conversación (o usa la que ya tenía) y manda el mensaje. */
    @Transactional
    public ConversacionResponse iniciar(String email, Long propiedadId, String texto) {
        Usuario usuario = usuario(email);
        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Confirmá tu email para mandar mensajes. Podés reenviar el enlace desde tu perfil");
        }
        Propiedad propiedad = propiedadRepository.findById(propiedadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propiedad no encontrada"));
        if (propiedad.esPublicadaPor(usuario)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Es tu propia propiedad");
        }

        Conversacion conversacion = conversacionRepository.findByPropiedadIdAndInteresadoId(propiedadId, usuario.getId())
                .orElseGet(() -> {
                    if (propiedad.estaAlquilada()) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta propiedad ya fue alquilada");
                    }
                    log.info("Conversación nueva: propiedadId={}, interesadoId={}", propiedadId, usuario.getId());
                    return conversacionRepository.save(new Conversacion(propiedad, usuario, clock.instant()));
                });

        guardarMensaje(conversacion, usuario, LadoConversacion.INTERESADO, texto);
        return respuesta(conversacion, usuario);
    }

    /** Mis conversaciones (como interesado o como publicador), la más reciente primero. */
    @Transactional(readOnly = true)
    public List<ConversacionResponse> listar(String email) {
        Usuario usuario = usuario(email);
        return conversacionesDe(usuario).stream()
                .map(conversacion -> respuesta(conversacion, usuario))
                .sorted(Comparator.comparing(ConversacionResponse::ultimoMensajeEn).reversed())
                .toList();
    }

    /**
     * Los mensajes con id mayor a despuesDe (0 = todos). Los marca como leídos hasta el último devuelto
     * (no hasta "ahora": un mensaje que llega en ese instante no queda leído sin haberse visto).
     */
    @Transactional
    public List<MensajeResponse> mensajes(String email, Long conversacionId, Long despuesDe) {
        Usuario usuario = usuario(email);
        Conversacion conversacion = conversacion(conversacionId);
        LadoConversacion lado = ladoOFalla(conversacion, usuario);

        List<Mensaje> mensajes = mensajeRepository.findDesde(conversacionId, despuesDe == null ? 0L : despuesDe);
        if (!mensajes.isEmpty()) {
            Instant ultimo = mensajes.get(mensajes.size() - 1).getEnviadoEn();
            Instant anterior = conversacion.leidoHasta(lado);
            if (anterior == null || ultimo.isAfter(anterior)) {
                conversacion.marcarLeido(lado, ultimo);
                conversacionRepository.save(conversacion);
            }
        }
        return mensajes.stream().map(m -> mensaje(m, lado)).toList();
    }

    @Transactional
    public MensajeResponse enviar(String email, Long conversacionId, String texto) {
        Usuario usuario = usuario(email);
        Conversacion conversacion = conversacion(conversacionId);
        LadoConversacion lado = ladoOFalla(conversacion, usuario);
        return mensaje(guardarMensaje(conversacion, usuario, lado, texto), lado);
    }

    /** Total de mensajes sin leer (contador de la barra). */
    @Transactional(readOnly = true)
    public long noLeidos(String email) {
        Usuario usuario = usuario(email);
        return conversacionesDe(usuario).stream()
                .mapToLong(conversacion -> noLeidos(conversacion, conversacion.ladoDe(usuario)))
                .sum();
    }

    /** Cualquiera de los dos lados puede bloquear: nadie puede escribir hasta que ese lado la desbloquee. */
    @Transactional
    public ConversacionResponse bloquear(String email, Long conversacionId, boolean bloquear) {
        Usuario usuario = usuario(email);
        Conversacion conversacion = conversacion(conversacionId);
        LadoConversacion lado = ladoOFalla(conversacion, usuario);

        if (bloquear) {
            if (conversacion.getBloqueadaPor() == null) conversacion.setBloqueadaPor(lado);
        } else {
            if (conversacion.getBloqueadaPor() != null && conversacion.getBloqueadaPor() != lado) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien bloqueó la conversación puede desbloquearla");
            }
            conversacion.setBloqueadaPor(null);
        }
        conversacionRepository.save(conversacion);
        log.info("Conversación {}: id={}, lado={}", bloquear ? "bloqueada" : "desbloqueada", conversacionId, lado);
        return respuesta(conversacion, usuario);
    }

    // ── Internos ─────────────────────────────────────────────────────────────

    private Mensaje guardarMensaje(Conversacion conversacion, Usuario autor, LadoConversacion lado, String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribí un mensaje");
        }
        if (limpio.length() > Mensaje.LARGO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El mensaje no puede superar los 1000 caracteres");
        }
        if (conversacion.getBloqueadaPor() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, conversacion.getBloqueadaPor() == lado
                    ? "Bloqueaste esta conversación. Desbloqueala para escribir"
                    : "No podés escribir en esta conversación");
        }
        if (!limitador.intentar("usuario-" + autor.getId())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Estás mandando muchos mensajes. Esperá un minuto");
        }

        // Si el otro lado no tenía nada sin leer, este mensaje le genera un aviso por email
        boolean otroAlDia = noLeidos(conversacion, lado.otro()) == 0;

        Instant ahora = clock.instant();
        Mensaje mensaje = mensajeRepository.save(new Mensaje(conversacion, autor, lado, limpio, ahora));
        conversacion.setUltimoMensajeEn(ahora);
        conversacion.marcarLeido(lado, ahora);
        conversacionRepository.save(conversacion);

        if (otroAlDia) avisarPorEmail(conversacion, autor, lado, limpio);
        return mensaje;
    }

    /** Mensajes que el lado {@code lado} todavía no leyó (los que escribió el otro lado después). */
    private long noLeidos(Conversacion conversacion, LadoConversacion lado) {
        if (lado == null) return 0;
        Instant hasta = conversacion.leidoHasta(lado);
        return hasta == null
                ? mensajeRepository.countByConversacionIdAndLado(conversacion.getId(), lado.otro())
                : mensajeRepository.countByConversacionIdAndLadoAndEnviadoEnAfter(conversacion.getId(), lado.otro(), hasta);
    }

    private void avisarPorEmail(Conversacion conversacion, Usuario autor, LadoConversacion ladoAutor, String texto) {
        Propiedad propiedad = conversacion.getPropiedad();
        String email;
        String nombre;
        if (ladoAutor == LadoConversacion.INTERESADO) {
            email = propiedad.getInmobiliaria() != null ? propiedad.getInmobiliaria().getEmail()
                    : propiedad.getUsuario() != null ? propiedad.getUsuario().getEmail() : null;
            nombre = propiedad.getInmobiliaria() != null ? propiedad.getInmobiliaria().getNombre()
                    : propiedad.getUsuario() != null ? propiedad.getUsuario().getNombre() : null;
        } else {
            email = conversacion.getInteresado().getEmail();
            nombre = conversacion.getInteresado().getNombre();
        }
        if (email == null || email.isBlank()) return;
        try {
            emailService.enviarNuevoMensaje(email, nombre, nombreDe(conversacion, ladoAutor, autor),
                    propiedad.getTitulo(), vistaPrevia(texto), urlFront + "/mensajes/" + conversacion.getId());
        } catch (Exception e) {
            log.error("No se pudo avisar el mensaje nuevo por email: conversacionId={}", conversacion.getId(), e);
        }
    }

    private ConversacionResponse respuesta(Conversacion conversacion, Usuario usuario) {
        LadoConversacion lado = conversacion.ladoDe(usuario);
        Propiedad propiedad = conversacion.getPropiedad();
        String imagen = propiedad.getImagenes() == null ? null : propiedad.getImagenes().stream()
                .findFirst().map(ImagenPropiedad::getUrl).orElse(null);
        String ultimo = mensajeRepository.findFirstByConversacionIdOrderByIdDesc(conversacion.getId())
                .map(m -> vistaPrevia(m.getTexto())).orElse(null);
        LadoConversacion otro = lado == null ? null : lado.otro();
        return new ConversacionResponse(
                conversacion.getId(),
                propiedad.getId(),
                propiedad.getTitulo(),
                imagen,
                otro == null ? null : nombreDe(conversacion, otro, null),
                lado == LadoConversacion.PUBLICADOR,
                ultimo,
                conversacion.getUltimoMensajeEn(),
                noLeidos(conversacion, lado),
                conversacion.getBloqueadaPor() != null,
                conversacion.getBloqueadaPor() != null && conversacion.getBloqueadaPor() == lado);
    }

    private MensajeResponse mensaje(Mensaje m, LadoConversacion miLado) {
        return new MensajeResponse(m.getId(), m.getTexto(), m.getEnviadoEn(), m.getLado() == miLado,
                primerNombre(m.getAutor().getNombre()));
    }

    /** Cómo se ve un lado: el interesado por su nombre de pila; quien publica, la inmobiliaria o el dueño. */
    private static String nombreDe(Conversacion conversacion, LadoConversacion lado, Usuario autor) {
        if (lado == LadoConversacion.INTERESADO) return primerNombre(conversacion.getInteresado().getNombre());
        Propiedad propiedad = conversacion.getPropiedad();
        if (propiedad.getInmobiliaria() != null) return propiedad.getInmobiliaria().getNombre();
        Usuario dueno = autor != null ? autor : propiedad.getUsuario();
        return dueno != null ? primerNombre(dueno.getNombre()) : "Quien publica";
    }

    private static String primerNombre(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim();
        return limpio.isEmpty() ? "Usuario" : limpio.split("\\s+")[0];
    }

    private static String vistaPrevia(String texto) {
        String limpio = texto.replaceAll("\\s+", " ").trim();
        return limpio.length() <= LARGO_VISTA_PREVIA ? limpio : limpio.substring(0, LARGO_VISTA_PREVIA - 1) + "…";
    }

    private List<Conversacion> conversacionesDe(Usuario usuario) {
        Long inmobiliariaId = usuario.getInmobiliaria() != null ? usuario.getInmobiliaria().getId() : null;
        return conversacionRepository.findDelUsuario(usuario.getId(), inmobiliariaId);
    }

    private Usuario usuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    private Conversacion conversacion(Long id) {
        return conversacionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversación no encontrada"));
    }

    /** Solo los participantes ven y escriben: los demás reciben 404, para no revelar que existe. */
    private static LadoConversacion ladoOFalla(Conversacion conversacion, Usuario usuario) {
        LadoConversacion lado = conversacion.ladoDe(usuario);
        if (lado == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversación no encontrada");
        }
        return lado;
    }
}
