package app.service;

import app.config.JwtUtil;
import app.controller.dto.AuthResponse;
import app.controller.dto.LoginRequest;
import app.controller.dto.RegisterRequest;
import app.model.Rol;
import app.model.Usuario;
import app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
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
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.getNombre());
        usuario.setEmail(request.getEmail());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(Rol.USER);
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
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login fallido: usuario inexistente");
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
                });

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPasswordHash())) {
            log.warn("Login fallido: contraseña incorrecta, usuarioId={}", usuario.getId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }

        String token = jwtUtil.generateToken(usuario.getEmail(), usuario.getRol());
        log.info("Login exitoso: usuarioId={}", usuario.getId());
        return new AuthResponse(token);
    }
}