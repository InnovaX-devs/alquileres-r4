package app.service;

import app.controller.dto.ActualizarPerfilRequest;
import app.model.Usuario;
import app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /** Usuario autenticado. Si el token es válido pero el usuario ya no existe, se responde 401. */
    public Usuario obtenerPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    /** Activa la opción de publicar en una cuenta creada para buscar. Si ya puede publicar, no cambia nada. */
    public Usuario activarPublicacion(String email) {
        Usuario usuario = obtenerPorEmail(email);
        usuario.setPublicador(true);
        return usuarioRepository.save(usuario);
    }

    public Usuario actualizarPerfil(String email, ActualizarPerfilRequest request) {
        Usuario usuario = obtenerPorEmail(email);

        if (request.getNombre() != null) {
            usuario.setNombre(request.getNombre());
        }
        if (request.getTelefono() != null) {
            usuario.setTelefono(request.getTelefono());
        }
        if (request.getDocumento() != null) {
            usuario.setDocumento(request.getDocumento());
        }
        if (request.getDescripcionPerfil() != null) {
            usuario.setDescripcionPerfil(request.getDescripcionPerfil());
        }

        // Completar el perfil ya no verifica por sí solo: además tiene que haber confirmado el email
        // (Usuario#isVerificado, issue #108).
        return usuarioRepository.save(usuario);
    }
}