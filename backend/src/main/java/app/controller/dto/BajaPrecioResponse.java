package app.controller.dto;

import app.model.BajaPrecio;
import app.model.Propiedad;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Baja de precio reciente (issue #153). El monto está en la moneda de la propiedad. */
public record BajaPrecioResponse(BigDecimal monto, BigDecimal precioAnterior, LocalDate fecha) {

    /** null si no bajó o si ya pasaron los días en que se muestra. */
    public static BajaPrecioResponse from(Propiedad propiedad) {
        BajaPrecio baja = propiedad.getBajaPrecio();
        if (baja == null || !baja.esVisible(Propiedad.hoy())) return null;
        return new BajaPrecioResponse(baja.getMonto(), baja.getPrecioAnterior(), baja.getFecha());
    }
}
