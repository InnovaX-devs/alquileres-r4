package app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Última baja de precio de una propiedad (issue #153): precio anterior, precio nuevo y fecha. */
@Embeddable
public class BajaPrecio {

    /** Días que se muestra "Bajó $ X", contando el de la baja. */
    public static final int DIAS_VISIBLE = 7;

    @Column(name = "baja_precio_anterior")
    private BigDecimal precioAnterior;

    @Column(name = "baja_precio_nuevo")
    private BigDecimal precioNuevo;

    @Column(name = "baja_precio_fecha")
    private LocalDate fecha;

    protected BajaPrecio() {}

    public BajaPrecio(BigDecimal precioAnterior, BigDecimal precioNuevo, LocalDate fecha) {
        this.precioAnterior = precioAnterior;
        this.precioNuevo = precioNuevo;
        this.fecha = fecha;
    }

    public boolean esVisible(LocalDate hoy) {
        return fecha != null && hoy.isBefore(fecha.plusDays(DIAS_VISIBLE));
    }

    public BigDecimal getMonto() { return precioAnterior.subtract(precioNuevo); }
    public BigDecimal getPrecioAnterior() { return precioAnterior; }
    public BigDecimal getPrecioNuevo() { return precioNuevo; }
    public LocalDate getFecha() { return fecha; }
}
