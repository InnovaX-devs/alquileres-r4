package app.service;

import app.controller.dto.ContactoPublicadorResponse;
import app.controller.dto.PerfilInmobiliariaResponse;
import app.controller.dto.PropiedadDetalleResponse;
import app.controller.dto.ResenaResponse;
import app.controller.dto.ResenasPropiedadResponse;
import app.model.EstadoPropiedad;
import app.model.Inmobiliaria;
import app.repository.InmobiliariaRepository;
import app.repository.PropiedadRepository;
import app.repository.ResenaRepository;
import app.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Perfil público de una inmobiliaria: sus datos, su puntuación y sus propiedades disponibles.
 *
 * La puntuación sale de las reseñas (issue #155): es el promedio de la puntuación del publicador en
 * las reseñas visibles de todas sus propiedades. Así solo puntúa quien la visitó de verdad.
 */
@Service
public class PerfilInmobiliariaService {

    /** Cuántas reseñas se muestran en el perfil (el promedio y la cantidad cuentan todas). */
    static final int RESENAS_EN_PERFIL = 10;

    private final InmobiliariaRepository inmobiliariaRepository;
    private final PropiedadRepository propiedadRepository;
    private final ResenaRepository resenaRepository;
    private final UsuarioRepository usuarioRepository;

    public PerfilInmobiliariaService(InmobiliariaRepository inmobiliariaRepository,
                                     PropiedadRepository propiedadRepository,
                                     ResenaRepository resenaRepository,
                                     UsuarioRepository usuarioRepository) {
        this.inmobiliariaRepository = inmobiliariaRepository;
        this.propiedadRepository = propiedadRepository;
        this.resenaRepository = resenaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // readOnly: los DTOs de propiedades recorren las imágenes (lazy)
    @Transactional(readOnly = true)
    public PerfilInmobiliariaResponse perfil(Long id, String emailAutenticado) {
        Inmobiliaria inmobiliaria = inmobiliariaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inmobiliaria no encontrada"));

        // Las alquiladas no se muestran (las publicadas antes de que existiera el estado tienen null)
        List<PropiedadDetalleResponse> propiedades = propiedadRepository.findByInmobiliariaIdOrderByIdDesc(id).stream()
                .filter(p -> p.getEstado() == null || p.getEstado() == EstadoPropiedad.DISPONIBLE)
                .map(p -> PropiedadDetalleResponse.from(p, null))
                .toList();

        List<ResenaResponse> resenas = resenaRepository.findVisiblesDeInmobiliaria(id).stream()
                .map(ResenaResponse::from)
                .toList();
        ResenasPropiedadResponse puntuacion = ResenasPropiedadResponse.de(resenas);

        return new PerfilInmobiliariaResponse(
                inmobiliaria.getId(),
                inmobiliaria.getNombre(),
                inmobiliaria.getLogoUrl(),
                inmobiliaria.isVerificada(),
                inmobiliaria.getCreatedAt() != null ? inmobiliaria.getCreatedAt().toLocalDate() : null,
                puntuacion.promedio(),
                puntuacion.cantidad(),
                contactoPara(inmobiliaria, emailAutenticado),
                propiedades,
                resenas.stream().limit(RESENAS_EN_PERFIL).toList());
    }

    /** Mismo criterio que el contacto del detalle de una propiedad (#75, #108): solo usuarios verificados. */
    private ContactoPublicadorResponse contactoPara(Inmobiliaria inmobiliaria, String emailAutenticado) {
        if (emailAutenticado == null) return null;
        boolean verificado = usuarioRepository.findByEmail(emailAutenticado)
                .map(usuario -> usuario.isVerificado())
                .orElse(false);
        return verificado ? ContactoPublicadorResponse.fromInmobiliaria(inmobiliaria) : null;
    }
}
