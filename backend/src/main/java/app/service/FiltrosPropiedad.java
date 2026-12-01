package app.service;

import app.model.Garantia;
import app.model.Moneda;
import app.model.TipoAlojamiento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Filtros del listado público de propiedades (issues #58, #154 y #147). Todos son opcionales:
 * los que vienen null (o vacíos) se ignoran y el resto se combina con AND.
 *
 * @param tiposAlojamiento   una o varias: la propiedad tiene que ser de alguno de esos tipos
 * @param amoblado           true / false; null = no filtra
 * @param serviciosIncluidos true / false; null = no filtra
 * @param garantias          una o varias: la propiedad tiene que aceptar al menos una de esas garantías
 */
public record FiltrosPropiedad(
        BigDecimal precioMin,
        BigDecimal precioMax,
        Moneda moneda,
        Integer habitacionesMin,
        String calle,
        LocalDate disponibleAntesDe,
        Set<TipoAlojamiento> tiposAlojamiento,
        Boolean amoblado,
        Boolean serviciosIncluidos,
        Set<Garantia> garantias
) {

    /** Sin ningún filtro: todas las disponibles. */
    public static FiltrosPropiedad ninguno() {
        return new FiltrosPropiedad(null, null, null, null, null, null, null, null, null, null);
    }

    /** Los filtros que existían antes del #147 (precio, moneda, habitaciones, calle y disponibilidad). */
    public static FiltrosPropiedad basicos(BigDecimal precioMin, BigDecimal precioMax, Moneda moneda,
                                           Integer habitacionesMin, String calle, LocalDate disponibleAntesDe) {
        return new FiltrosPropiedad(precioMin, precioMax, moneda, habitacionesMin, calle, disponibleAntesDe,
                null, null, null, null);
    }
}
