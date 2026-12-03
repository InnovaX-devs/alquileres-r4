package app.service;

import app.controller.dto.PropiedadDetalleResponse;

import java.math.BigDecimal;
import java.util.Comparator;

/**
 * Orden del listado público: GET /propiedades?orden=... Por defecto, las más recientes primero.
 * El precio no convierte monedas: para comparar precios conviene filtrar también por moneda.
 */
public enum OrdenListado {
    RECIENTES,
    PRECIO_ASC,
    PRECIO_DESC;

    private static final Comparator<PropiedadDetalleResponse> POR_ID_DESC =
            Comparator.comparing(PropiedadDetalleResponse::getId, Comparator.nullsLast(Comparator.reverseOrder()));

    /** Las que no tienen precio van al final en los dos sentidos; a igual precio, las más nuevas primero. */
    public Comparator<PropiedadDetalleResponse> comparador() {
        return switch (this) {
            case RECIENTES -> POR_ID_DESC;
            case PRECIO_ASC -> Comparator.comparing(PropiedadDetalleResponse::getPrecio,
                    Comparator.nullsLast(Comparator.<BigDecimal>naturalOrder())).thenComparing(POR_ID_DESC);
            case PRECIO_DESC -> Comparator.comparing(PropiedadDetalleResponse::getPrecio,
                    Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder())).thenComparing(POR_ID_DESC);
        };
    }
}
