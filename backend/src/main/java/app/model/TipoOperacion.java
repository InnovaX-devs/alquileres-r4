package app.model;

/**
 * Si la propiedad se alquila o se vende. Las publicadas antes de que existieran las ventas tienen null
 * en la base y cuentan como ALQUILER (ver Propiedad#getTipoOperacion).
 */
public enum TipoOperacion {
    ALQUILER,
    VENTA
}
