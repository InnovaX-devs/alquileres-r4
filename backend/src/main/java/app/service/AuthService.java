package app.service;

import app.config.JwtUtil;
import app.controller.dto.AuthResponse;
import app.controller.dto.LoginRequest;
import app.controller.dto.RegisterRequest;
import app.model.Rol;
import app.model.Usuario;
import app.repository.UsuarioRepository;
import app.util.Emails;
import app.util.LimitadorIntentos;
import org.springframework.http.HttpStatus;
import java.time.Clock;
import java.time.Duration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final ConfirmacionEmailService confirmacionEmailService;

    /**
     * Logins fallidos por cuenta: con 5 en 15 minutos la cuenta no acepta más intentos hasta que pase
     * ese tiempo, aunque vengan de distintas IP. Un login correcto lo reinicia.
     */
    static final int LOGINS_FALLIDOS_MAXIMOS = 5;
    static final Duration BLOQUEO_LOGIN = Duration.ofMinutes(15);
    private final LimitadorIntentos loginsFallidos =
            new LimitadorIntentos(LOGINS_FALLIDOS_MAXIMOS, BLOQUEO_LOGIN, Clock.systemUTC());

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       ConfirmacionEmailService confirmacionEmailService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.confirmacionEmailService = confirmacionEmailService;
    }

    public void register(RegisterRequest request) {
        // El email se guarda en minúsculas; la búsqueda ignora mayúsculas por las cuentas viejas
        String email = Emails.normalizar(request.getEmail());
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.getNombre().trim());
        usuario.setEmail(email);
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(Rol.USER);
        usuario.setPublicador(Boolean.TRUE.equals(request.getQuierePublicar())); // por defecto, una cuenta para buscar
        usuario.setEmailVerificado(false); // queda sin verificar hasta confirmar el email (issue #108)

        Usuario guardado = usuarioRepository.save(usuario);
        log.info("Usuario registrado: id={}", guardado.getId());

        // Si el email no sale, el registro igual queda hecho: puede pedir el reenvío desde su perfil
        try {
            confirmacionEmailService.enviarConfirmacion(guardado);
        } catch (Exception e) {
            log.error("No se pudo enviar el email de confirmación al registrarse: usuarioId={}", guardado.getId(), e);
        }
    }

    public AuthResponse login(LoginRequest request) {
        String email = Emails.normalizar(request.getEmail());
        if (loginsFallidos.bloqueada(email)) {
            log.warn("Login bloqueado por intentos fallidos");
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Probá de nuevo en 15 minutos o recuperá tu contraseña");
        }

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> {
                    loginsFallidos.intentar(email);
                    log.warn("Login fallido: usuario inexistente");
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
                });

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPasswordHash())) {
            loginsFallidos.intentar(email);
            log.warn("Login fallido: contraseña incorrecta, usuarioId={}", usuario.getId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }

        loginsFallidos.reiniciar(email);
        String token = jwtUtil.generateToken(usuario.getEmail(), usuario.getRol());
        log.info("Login exitoso: usuarioId={}", usuario.getId());
        return new AuthResponse(token);
    }

    /** Después de elegir una contraseña nueva, la cuenta vuelve a aceptar intentos de login. */
    public void desbloquearLogin(String email) {
        loginsFallidos.reiniciar(Emails.normalizar(email));
    }
}
