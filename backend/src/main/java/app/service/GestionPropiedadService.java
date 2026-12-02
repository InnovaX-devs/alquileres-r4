package app.service;

import app.controller.dto.PropiedadDetalleResponse;
import app.controller.dto.PropiedadRequest;
import app.model.EstadoPropiedad;
import app.model.ImagenPropiedad;
import app.model.Moneda;
import app.model.Propiedad;
import app.model.Usuario;
import app.repository.FavoritoPropiedadRepository;
import app.repository.PropiedadRepository;
import app.repository.SolicitudVisitaRepository;
import app.repository.UsuarioRepository;
import app.storage.AlmacenamientoImagenes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Gestión de una propiedad ya publicada: editarla, marcarla como alquilada y eliminarla.
 *
 * Solo puede hacerlo quien la publicó (o, si es de una inmobiliaria, sus miembros): mismo criterio
 * que {@link Propiedad#esPublicadaPor}. Los métodos devuelven el DTO armado dentro de la transacción
 * porque recorre la colección lazy de imágenes.
 */
@Service
public class GestionPropiedadService {

    private static final Logger log = LoggerFactory.getLogger(GestionPropiedadService.class);

    private final PropiedadRepository propiedadRepository;
    private final UsuarioRepository usuarioRepository;
    private final FavoritoPropiedadRepository favoritoPropiedadRepository;
    private final SolicitudVisitaRepository solicitudVisitaRepository;
    private final AlmacenamientoImagenes almacenamiento;
    private final AvisoBajaPrecioService avisoBajaPrecioService;

    public GestionPropiedadService(PropiedadRepository propiedadRepository,
                                   UsuarioRepository usuarioRepository,
                                   FavoritoPropiedadRepository favoritoPropiedadRepository,
                                   SolicitudVisitaRepository solicitudVisitaRepository,
                                   AlmacenamientoImagenes almacenamiento,
                                   AvisoBajaPrecioService avisoBajaPrecioService) {
        this.propiedadRepository = propiedadRepository;
        this.usuarioRepository = usuarioRepository;
        this.favoritoPropiedadRepository = favoritoPropiedadRepository;
        this.solicitudVisitaRepository = solicitudVisitaRepository;
        this.almacenamiento = almacenamiento;
        this.avisoBajaPrecioService = avisoBajaPrecioService;
    }

    /** Reemplaza los datos de la propiedad por los del formulario. No cambia el estado ni las fotos. */
    @Transactional
    public PropiedadDetalleResponse editar(Long id, PropiedadRequest request, String emailUsuario) {
        Propiedad propiedad = buscarGestionable(id, emailUsuario, "editar");

        // Se acepta la fecha que ya tenía aunque haya pasado (issue #154)
        request.validarDisponibleDesde(propiedad.getDisponibleDesde(), Propiedad.hoy());
        BigDecimal precioAnterior = propiedad.getPrecio();
        Moneda monedaAnterior = propiedad.getMoneda();
        request.aplicarA(propiedad);
        boolean bajo = propiedad.registrarCambioDePrecio(precioAnterior, monedaAnterior, Propiedad.hoy());
        Propiedad guardada = propiedadRepository.save(propiedad);
        log.info("Propiedad editada: id={}", id);

        // Una alquilada ya no se puede alquilar: se registra la baja pero no se avisa
        if (bajo && !guardada.estaAlquilada()) {
            avisarBajaDePrecio(guardada, precioAnterior);
        }

        return PropiedadDetalleResponse.paraPublicador(guardada);
    }

    /**
     * Marca la propiedad como alquilada (deja de listarse y no recibe más pedidos de visita) o la
     * vuelve a poner disponible.
     */
    @Transactional
    public PropiedadDetalleResponse cambiarEstado(Long id, EstadoPropiedad estado, String emailUsuario) {
        if (estado == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado es obligatorio");
        }

        Propiedad propiedad = buscarGestionable(id, emailUsuario, "cambiar el estado de");

        EstadoPropiedad anterior = propiedad.getEstado();
        propiedad.setEstado(estado);
        Propiedad guardada = propiedadRepository.save(propiedad);
        log.info("Estado de propiedad actualizado: id={}, {} -> {}", id, anterior, estado);

        return PropiedadDetalleResponse.paraPublicador(guardada);
    }

    /** Cambia solo las plazas disponibles de una residencia, sin tocar el resto de la publicación (issue #149). */
    @Transactional
    public PropiedadDetalleResponse actualizarPlazas(Long id, Integer plazas, String emailUsuario) {
        if (plazas == null || plazas < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Las plazas disponibles tienen que ser 0 o más");
        }

        Propiedad propiedad = buscarGestionable(id, emailUsuario, "cambiar las plazas de");
        if (!propiedad.esResidencia()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo las residencias tienen plazas disponibles");
        }

        Integer anteriores = propiedad.getPlazasDisponibles();
        propiedad.setPlazasDisponibles(plazas);
        Propiedad guardada = propiedadRepository.save(propiedad);
        log.info("Plazas actualizadas: propiedadId={}, {} -> {}", id, anteriores, plazas);

        return PropiedadDetalleResponse.paraPublicador(guardada);
    }

    /**
     * Elimina la propiedad junto con sus fotos, los favoritos que la guardaban y sus pedidos de visita.
     * Las fotos se borran del almacenamiento recién cuando la base confirmó la eliminación: si algo
     * falla antes, la propiedad sigue con sus fotos.
     */
    @Transactional
    public void eliminar(Long id, String emailUsuario) {
        Propiedad propiedad = buscarGestionable(id, emailUsuario, "eliminar");

        List<String> fotos = propiedad.getImagenes() == null ? List.of() : propiedad.getImagenes().stream()
                .map(ImagenPropiedad::getIdentificadorExterno)
                .filter(Objects::nonNull)
                .toList();

        int favoritos = favoritoPropiedadRepository.deleteByPropiedadId(id);
        // Las reseñas de esas visitas (y sus denuncias) las borra la base en cascada (issue #155)
        int visitas = solicitudVisitaRepository.deleteByPropiedadId(id);
        // Las filas de imagen_propiedad se borran en cascada con la propiedad
        propiedadRepository.delete(propiedad);
        log.info("Propiedad eliminada: id={}, favoritos={}, visitas={}, fotos={}", id, favoritos, visitas, fotos.size());

        despuesDeConfirmar(() -> fotos.forEach(this::eliminarDelAlmacenamiento));
    }

    /** Email a quienes la tienen en favoritos (issue #153), recién cuando la base confirmó el cambio. */
    private void avisarBajaDePrecio(Propiedad propiedad, BigDecimal precioAnterior) {
        List<AvisoBajaPrecioService.Destinatario> destinatarios = favoritoPropiedadRepository
                .findByPropiedadId(propiedad.getId()).stream()
                .map(favorito -> new AvisoBajaPrecioService.Destinatario(
                        favorito.getUsuario().getEmail(), favorito.getUsuario().getNombre()))
                .toList();
        if (destinatarios.isEmpty()) return;

        AvisoBajaPrecioService.Aviso aviso = new AvisoBajaPrecioService.Aviso(propiedad.getId(),
                propiedad.getTitulo(), precioAnterior, propiedad.getPrecio(), propiedad.getMoneda(), destinatarios);
        despuesDeConfirmar(() -> {
            try {
                avisoBajaPrecioService.avisar(aviso);
            } catch (RuntimeException e) {
                // El cambio ya quedó guardado: que no se pueda avisar no es un error para quien edita
                log.error("No se pudo avisar la baja de precio: propiedadId={}", aviso.propiedadId(), e);
            }
        });
    }

    private Propiedad buscarGestionable(Long id, String emailUsuario, String accion) {
        Propiedad propiedad = propiedadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propiedad no encontrada"));

        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        if (!propiedad.esPublicadaPor(usuario)) {
            log.warn("Gestión de propiedad denegada: accion={}, propiedadId={}, usuarioId={}", accion, id, usuario.getId());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo quien publicó la propiedad puede " + accion + " la propiedad");
        }
        return propiedad;
    }

    /** Si no se pudo borrar una foto del almacenamiento, queda huérfana allá pero no afecta a la app. */
    private void eliminarDelAlmacenamiento(String identificador) {
        try {
            almacenamiento.eliminar(identificador);
        } catch (RuntimeException e) {
            log.error("No se pudo eliminar la foto del almacenamiento: identificador={}", identificador, e);
        }
    }

    /** Corre la acción cuando se confirma la transacción actual, o en el momento si no hay transacción. */
    private static void despuesDeConfirmar(Runnable accion) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    accion.run();
                }
            });
        } else {
            accion.run();
        }
    }
}
