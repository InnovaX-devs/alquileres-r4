package app.service;

import app.model.TokenRestablecerContrasena;
import app.model.Usuario;
import app.repository.TokenRestablecerContrasenaRepository;
import app.repository.UsuarioRepository;
import app.util.Emails;
import app.util.TokensSeguros;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Recuperar la contraseña con un enlace por email ({app.frontend-url}/restablecer-contrasena?token=...).
 *
 * Pedir el enlace responde siempre igual, exista o no la cuenta, para no revelar qué emails están
 * registrados. El enlace vence en 1 hora y sirve una vez.
 */
@Service
public class RecuperarContrasenaService {

    private static final Logger log = LoggerFactory.getLogger(RecuperarContrasenaService.class);

    static final Duration VIGENCIA = Duration.ofHours(1);
    static final Duration ESPERA_ENTRE_PEDIDOS = Duration.ofMinutes(1);

    private final TokenRestablecerContrasenaRepository tokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final Clock clock;
    private final String urlFront;

    public RecuperarContrasenaService(TokenRestablecerContrasenaRepository tokenRepository,
                                      UsuarioRepository usuarioRepository,
                                      EmailService emailService,
                                      PasswordEncoder passwordEncoder,
                                      AuthService authService,
                                      Clock clock,
                                      @Value("${app.frontend-url:http://localhost:5173}") String urlFront) {
        this.tokenRepository = tokenRepository;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.clock = clock;
        this.urlFront = urlFront.trim().replaceAll("/+$", "");
    }

    /**
     * Manda el enlace si la cuenta existe. No lanza excepciones por cuenta inexistente, pedido repetido
     * o email que no sale: quien llama siempre ve la misma respuesta.
     */
    @Transactional
    public void solicitar(String email) {
        Optional<Usuario> encontrado = usuarioRepository.findByEmailIgnoreCase(Emails.normalizar(email));
        if (encontrado.isEmpty()) {
            log.info("Recuperar contraseña pedido para un email sin cuenta");
            return;
        }
        Usuario usuario = encontrado.get();
        Instant ahora = clock.instant();

        boolean pidioHaceUnMomento = tokenRepository.findFirstByUsuarioIdOrderByCreadoEnDesc(usuario.getId())
                .map(ultimo -> ultimo.getCreadoEn().plus(ESPERA_ENTRE_PEDIDOS).isAfter(ahora))
                .orElse(false);
        if (pidioHaceUnMomento) {
            log.info("Recuperar contraseña repetido en menos de un minuto: usuarioId={}", usuario.getId());
            return;
        }

        tokenRepository.deleteByUsuarioIdAndUsadoEnIsNull(usuario.getId());
        String token = TokensSeguros.generar();
        tokenRepository.save(new TokenRestablecerContrasena(usuario, TokensSeguros.hash(token), ahora, ahora.plus(VIGENCIA)));

        try {
            emailService.enviarRestablecerContrasena(usuario.getEmail(), usuario.getNombre(),
                    urlFront + "/restablecer-contrasena?token=" + token);
            log.info("Email para restablecer contraseña enviado: usuarioId={}", usuario.getId());
        } catch (Exception e) {
            // No se le cuenta a quien pidió: revelaría que la cuenta existe
            log.error("No se pudo enviar el email para restablecer contraseña: usuarioId={}", usuario.getId(), e);
        }
    }

    /** Cambia la contraseña con el token del enlace. Token inexistente, usado o vencido: 400. */
    @Transactional
    public void restablecer(String token, String passwordNueva) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace no es válido");
        }
        TokenRestablecerContrasena guardado = tokenRepository.findByTokenHash(TokensSeguros.hash(token.trim()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace no es válido"));

        if (guardado.estaUsado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este enlace ya fue usado");
        }
        Instant ahora = clock.instant();
        if (guardado.estaVencido(ahora)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace venció. Pedí uno nuevo");
        }

        guardado.setUsadoEn(ahora);
        tokenRepository.save(guardado);

        Usuario usuario = guardado.getUsuario();
        usuario.setPasswordHash(passwordEncoder.encode(passwordNueva));
        // Llegó al enlace desde su correo: el email queda confirmado (issue #108)
        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);

        tokenRepository.deleteByUsuarioIdAndUsadoEnIsNull(usuario.getId());
        authService.desbloquearLogin(usuario.getEmail());
        log.info("Contraseña restablecida: usuarioId={}", usuario.getId());
    }
}
