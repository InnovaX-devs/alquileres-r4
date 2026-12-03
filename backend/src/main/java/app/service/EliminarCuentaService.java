package app.service;

import app.model.Propiedad;
import app.model.Rol;
import app.model.RolInmobiliaria;
import app.model.Usuario;
import app.repository.AlertaRepository;
import app.repository.FavoritoInmobiliariaRepository;
import app.repository.FavoritoPropiedadRepository;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.TokenConfirmacionEmailRepository;
import app.repository.TokenRestablecerContrasenaRepository;
import app.repository.UsuarioRepository;
import app.util.TokensSeguros;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Eliminar la propia cuenta (DELETE /usuarios/me), confirmando con la contraseña.
 *
 * Se borra todo lo que es del usuario: sus propiedades de particular (con fotos, visitas y reseñas),
 * favoritos, alertas, enlaces pendientes y pedidos de visita. Sus reseñas quedan publicadas a nombre de
 * "Usuario": la fila del usuario no se borra, se vacía (nombre, email, teléfono, documento y contraseña)
 * para que las reseñas y las denuncias sigan apuntando a algo.
 *
 * Las propiedades de su inmobiliaria son de la inmobiliaria y quedan. Si es su administrador, primero
 * tiene que dejarla a cargo de otra persona.
 */
@Service
public class EliminarCuentaService {

    private static final Logger log = LoggerFactory.getLogger(EliminarCuentaService.class);

    static final String NOMBRE_ELIMINADO = "Usuario eliminado";

    private final UsuarioRepository usuarioRepository;
    private final PropiedadRepository propiedadRepository;
    private final GestionPropiedadService gestionPropiedadService;
    private final FavoritoPropiedadRepository favoritoPropiedadRepository;
    private final FavoritoInmobiliariaRepository favoritoInmobiliariaRepository;
    private final AlertaRepository alertaRepository;
    private final SolicitudVisitaRepository solicitudVisitaRepository;
    private final TokenConfirmacionEmailRepository tokenConfirmacionRepository;
    private final TokenRestablecerContrasenaRepository tokenRestablecerRepository;
    private final PasswordEncoder passwordEncoder;

    public EliminarCuentaService(UsuarioRepository usuarioRepository,
                                 PropiedadRepository propiedadRepository,
                                 GestionPropiedadService gestionPropiedadService,
                                 FavoritoPropiedadRepository favoritoPropiedadRepository,
                                 FavoritoInmobiliariaRepository favoritoInmobiliariaRepository,
                                 AlertaRepository alertaRepository,
                                 SolicitudVisitaRepository solicitudVisitaRepository,
                                 TokenConfirmacionEmailRepository tokenConfirmacionRepository,
                                 TokenRestablecerContrasenaRepository tokenRestablecerRepository,
                                 PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.propiedadRepository = propiedadRepository;
        this.gestionPropiedadService = gestionPropiedadService;
        this.favoritoPropiedadRepository = favoritoPropiedadRepository;
        this.favoritoInmobiliariaRepository = favoritoInmobiliariaRepository;
        this.alertaRepository = alertaRepository;
        this.solicitudVisitaRepository = solicitudVisitaRepository;
        this.tokenConfirmacionRepository = tokenConfirmacionRepository;
        this.tokenRestablecerRepository = tokenRestablecerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void eliminar(String email, String password) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        if (password == null || !passwordEncoder.matches(password, usuario.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La contraseña no es correcta");
        }
        if (usuario.getRol() == Rol.ADMIN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Las cuentas de administrador de la plataforma no se eliminan desde acá");
        }
        if (usuario.getInmobiliaria() != null && usuario.getRolInmobiliaria() == RolInmobiliaria.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Sos el administrador de " + usuario.getInmobiliaria().getNombre()
                            + ". Antes de eliminar tu cuenta, dejá la inmobiliaria a cargo de otra persona");
        }

        Long id = usuario.getId();

        // Sus propiedades de particular, con fotos, visitas y reseñas (mismo camino que eliminarlas a mano)
        List<Propiedad> propias = propiedadRepository.findByUsuarioIdAndInmobiliariaIsNullOrderByIdDesc(id);
        propias.forEach(propiedad -> gestionPropiedadService.eliminar(propiedad.getId(), email));

        favoritoPropiedadRepository.deleteByUsuarioId(id);
        favoritoInmobiliariaRepository.deleteByUsuarioId(id);
        alertaRepository.deleteByUsuarioId(id);
        tokenConfirmacionRepository.deleteByUsuarioId(id);
        tokenRestablecerRepository.deleteByUsuarioId(id);
        int visitas = solicitudVisitaRepository.deleteSinResenaDelUsuario(id);

        // Se vacían los datos personales. El email cambia y la contraseña es una que nadie conoce:
        // no se puede volver a entrar, y el token que tenía deja de servir (el filtro no lo encuentra).
        usuario.setNombre(NOMBRE_ELIMINADO);
        usuario.setEmail("eliminado-" + id + "@cuenta-eliminada.invalid");
        usuario.setPasswordHash(passwordEncoder.encode(TokensSeguros.generar()));
        usuario.setTelefono(null);
        usuario.setDocumento(null);
        usuario.setDescripcionPerfil(null);
        usuario.setEmailVerificado(false);
        usuario.setInmobiliaria(null);
        usuario.setRolInmobiliaria(null);
        usuarioRepository.save(usuario);

        log.info("Cuenta eliminada: usuarioId={}, propiedades={}, visitas={}", id, propias.size(), visitas);
    }
}
