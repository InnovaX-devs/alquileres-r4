package app.service;

import app.model.TokenConfirmacionEmail;
import app.model.Usuario;
import app.repository.TokenConfirmacionEmailRepository;
import app.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Confirmación del email de los usuarios (issue #108).
 *
 * Al registrarse se manda un enlace al front ({app.frontend-url}/confirmar-email?token=...) que vence
 * a las 24 h. El front llama a POST /auth/confirmar-email con el token. Si venció o no llegó, el
 * usuario pide otro desde su perfil (POST /auth/reenviar-confirmacion).
 */
@Service
public class ConfirmacionEmailService {

    private static final Logger log = LoggerFactory.getLogger(ConfirmacionEmailService.class);

    static final Duration VIGENCIA = Duration.ofHours(24);
    /** Tiempo mínimo entre dos reenvíos, para que no se use para mandar emails en cantidad. */
    static final Duration ESPERA_ENTRE_REENVIOS = Duration.ofMinutes(1);
    private static final int BYTES_TOKEN = 32;

    private final TokenConfirmacionEmailRepository tokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final Clock clock;
    private final String urlFront;
    private final SecureRandom random = new SecureRandom();

    public ConfirmacionEmailService(TokenConfirmacionEmailRepository tokenRepository,
                                    UsuarioRepository usuarioRepository,
                                    EmailService emailService,
                                    Clock clock,
                                    @Value("${app.frontend-url:http://localhost:5173}") String urlFront) {
        this.tokenRepository = tokenRepository;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
        this.clock = clock;
        this.urlFront = urlFront.trim().replaceAll("/+$", "");
    }

    /**
     * Crea un enlace nuevo y lo manda por email. Los enlaces anteriores sin usar dejan de servir.
     * Si el email no se puede enviar, se propaga la excepción.
     */
    @Transactional
    public void enviarConfirmacion(Usuario usuario) {
        tokenRepository.deleteByUsuarioIdAndUsadoEnIsNull(usuario.getId());

        String token = generarToken();
        Instant ahora = clock.instant();
        tokenRepository.save(new TokenConfirmacionEmail(usuario, hash(token), ahora, ahora.plus(VIGENCIA)));

        emailService.enviarConfirmacionEmail(usuario.getEmail(), usuario.getNombre(),
                urlFront + "/confirmar-email?token=" + token);
        log.info("Email de confirmación enviado: usuarioId={}", usuario.getId());
    }

    /**
     * Confirma el email del dueño del token. Un token inexistente, ya usado o vencido da 400 con un
     * mensaje distinto en cada caso, para que el front sepa qué decir.
     */
    @Transactional
    public void confirmar(String token) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace de confirmación no es válido");
        }

        TokenConfirmacionEmail guardado = tokenRepository.findByTokenHash(hash(token.trim()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El enlace de confirmación no es válido"));

        if (guardado.estaUsado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este enlace ya fue usado");
        }
        Instant ahora = clock.instant();
        if (guardado.estaVencido(ahora)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El enlace venció. Pedí uno nuevo desde tu perfil");
        }

        guardado.setUsadoEn(ahora);
        tokenRepository.save(guardado);

        Usuario usuario = guardado.getUsuario();
        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);
        log.info("Email confirmado: usuarioId={}", usuario.getId());
    }

    /** Reenvío pedido por el usuario autenticado. */
    @Transactional
    public void reenviar(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        if (usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tu email ya está confirmado");
        }

        Instant ahora = clock.instant();
        tokenRepository.findFirstByUsuarioIdOrderByCreadoEnDesc(usuario.getId())
                .filter(ultimo -> ultimo.getCreadoEn().plus(ESPERA_ENTRE_REENVIOS).isAfter(ahora))
                .ifPresent(ultimo -> {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                            "Ya te mandamos un email hace un momento. Esperá un minuto para pedir otro");
                });

        try {
            enviarConfirmacion(usuario);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("No se pudo enviar el email de confirmación: usuarioId={}", usuario.getId(), e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No pudimos enviar el email. Probá de nuevo en unos minutos");
        }
    }

    private String generarToken() {
        byte[] bytes = new byte[BYTES_TOKEN];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
