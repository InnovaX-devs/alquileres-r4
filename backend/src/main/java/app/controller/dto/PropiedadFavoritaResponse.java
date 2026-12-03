package app.controller.dto;

import app.model.FavoritoPropiedad;
import app.model.ImagenPropiedad;
import app.model.Moneda;
import app.model.Propiedad;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Objects;

public class PropiedadFavoritaResponse {

    private Long favoritoId;
    private Long propiedadId;
    private String titulo;
    private BigDecimal precio;
    private BigDecimal expensas;
    private Moneda moneda;
    private BajaPrecioResponse bajaPrecio; // null si no bajó en los últimos 7 días
    private String calle;
    private String altura;
    private Integer habitaciones;
    private Integer metrosCuadrados;
    private String imagenPrincipal;
    private LocalDateTime fechaGuardado;
    private String estado; // DISPONIBLE | ALQUILADA (en una venta, ALQUILADA = vendida)
    private String tipoOperacion; // ALQUILER | VENTA
    private LocalDate disponibleDesde; // null = disponible ya
    private String tipoAlojamiento;
    private Integer plazasDisponibles; // solo residencias: 0 = sin plazas (issue #149)

    public static PropiedadFavoritaResponse from(FavoritoPropiedad favorito) {
        Propiedad propiedad = favorito.getPropiedad();
        PropiedadFavoritaResponse dto = new PropiedadFavoritaResponse();
        dto.favoritoId = favorito.getId();
        dto.propiedadId = propiedad.getId();
        dto.titulo = propiedad.getTitulo();
        dto.precio = propiedad.getPrecio();
        dto.expensas = propiedad.getExpensas();
        dto.moneda = propiedad.getMoneda();
        dto.bajaPrecio = BajaPrecioResponse.from(propiedad);
        dto.calle = propiedad.getCalle();
        dto.altura = propiedad.getAltura();
        dto.habitaciones = propiedad.getHabitaciones();
        dto.metrosCuadrados = propiedad.getMetrosCuadrados();
        dto.imagenPrincipal = propiedad.getImagenes() == null ? null : propiedad.getImagenes().stream()
                .min(Comparator.comparing(ImagenPropiedad::getOrden, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(ImagenPropiedad::getUrl)
                .filter(Objects::nonNull)
                .orElse(null);
        dto.fechaGuardado = favorito.getFechaGuardado();
        dto.estado = propiedad.getEstado().name();
        dto.tipoOperacion = propiedad.getTipoOperacion().name();
        dto.disponibleDesde = propiedad.getDisponibleDesde();
        dto.tipoAlojamiento = propiedad.getTipoAlojamiento() != null ? propiedad.getTipoAlojamiento().name() : null;
        dto.plazasDisponibles = propiedad.getPlazasDisponibles();
        return dto;
    }

    public Long getFavoritoId() { return favoritoId; }
    public Long getPropiedadId() { return propiedadId; }
    public String getTitulo() { return titulo; }
    public BigDecimal getPrecio() { return precio; }
    public BigDecimal getExpensas() { return expensas; }
    public Moneda getMoneda() { return moneda; }
    public BajaPrecioResponse getBajaPrecio() { return bajaPrecio; }
    public String getCalle() { return calle; }
    public String getAltura() { return altura; }
    public Integer getHabitaciones() { return habitaciones; }
    public Integer getMetrosCuadrados() { return metrosCuadrados; }
    public String getImagenPrincipal() { return imagenPrincipal; }
    public LocalDateTime getFechaGuardado() { return fechaGuardado; }
    public String getEstado() { return estado; }
    public String getTipoOperacion() { return tipoOperacion; }
    public LocalDate getDisponibleDesde() { return disponibleDesde; }
    public String getTipoAlojamiento() { return tipoAlojamiento; }
    public Integer getPlazasDisponibles() { return plazasDisponibles; }
}
