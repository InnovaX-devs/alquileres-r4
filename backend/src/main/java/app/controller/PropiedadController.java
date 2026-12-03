package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.PropiedadDetalleResponse;
import app.controller.dto.PropiedadRequest;
import app.model.Garantia;
import app.model.Moneda;
import app.model.Propiedad;
import app.model.TipoAlojamiento;
import app.model.TipoOperacion;
import app.service.FiltrosPropiedad;
import app.service.OrdenListado;
import app.service.PropiedadService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/propiedades")
public class PropiedadController {

    private final PropiedadService propiedadService;

    public PropiedadController(PropiedadService propiedadService) {
        this.propiedadService = propiedadService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PropiedadDetalleResponse>> publicar(@Valid @RequestBody PropiedadRequest request,
                                               Principal principal) {
        Propiedad propiedad = propiedadService.publicar(request, principal.getName());
        return ApiResponse.created("Propiedad publicada", PropiedadDetalleResponse.paraPublicador(propiedad));
    }

    /** Propiedades publicadas por el usuario autenticado o su inmobiliaria (issue #55). */
    @GetMapping("/mias")
    public ResponseEntity<ApiResponse<List<PropiedadDetalleResponse>>> listarMias(Authentication authentication) {
        return ApiResponse.ok("Propiedades obtenidas", propiedadService.listarMias(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PropiedadDetalleResponse>> getDetalle(
            @PathVariable Long id,
            Authentication authentication
    ) {
        String email = authentication != null ? authentication.getName() : null;
        PropiedadDetalleResponse response = propiedadService.getDetalle(id, email);
        return ApiResponse.ok("Propiedad obtenida", response);
    }

    /**
     * Listado público; todos los filtros son opcionales y combinables (issue #58).
     * {@code tipoAlojamiento} y {@code garantia} aceptan uno o varios valores, separados por coma
     * ({@code ?garantia=RECIBO_SUELDO,SEGURO_CAUCION}) o repitiendo el parámetro (issue #147).
     * Las residencias con 0 plazas solo vienen con {@code ?incluirSinPlazas=true} (issue #149).
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<PropiedadDetalleResponse>>> listar(
            @RequestParam(required = false) BigDecimal precioMin,
            @RequestParam(required = false) BigDecimal precioMax,
            @RequestParam(required = false) Moneda moneda,
            @RequestParam(required = false) Integer habitacionesMin,
            @RequestParam(required = false) String calle,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate disponibleAntesDe,
            @RequestParam(required = false) List<TipoAlojamiento> tipoAlojamiento,
            @RequestParam(required = false) Boolean amoblado,
            @RequestParam(required = false) Boolean serviciosIncluidos,
            @RequestParam(required = false) List<Garantia> garantia,
            @RequestParam(defaultValue = "false") boolean incluirSinPlazas,
            @RequestParam(required = false) OrdenListado orden,
            // ALQUILER (incluye las viejas, sin tipo) o VENTA; sin el parámetro, las dos
            @RequestParam(required = false) TipoOperacion tipoOperacion
    ) {
        FiltrosPropiedad filtros = new FiltrosPropiedad(precioMin, precioMax, moneda, habitacionesMin, calle,
                disponibleAntesDe, aSet(tipoAlojamiento, TipoAlojamiento.class), amoblado, serviciosIncluidos,
                aSet(garantia, Garantia.class), incluirSinPlazas, tipoOperacion);
        // Sin orden, el del service por defecto (más recientes)
        return ApiResponse.ok("Propiedades obtenidas",
                orden == null ? propiedadService.listar(filtros) : propiedadService.listar(filtros, orden));
    }

    /** null si no vino el parámetro; si no, los valores sin repetir (y sin vacíos, p. ej. "?garantia=A,"). */
    private static <E extends Enum<E>> Set<E> aSet(List<E> valores, Class<E> tipo) {
        if (valores == null) return null;
        EnumSet<E> set = EnumSet.noneOf(tipo);
        valores.stream().filter(v -> v != null).forEach(set::add);
        return set.isEmpty() ? null : set;
    }
}