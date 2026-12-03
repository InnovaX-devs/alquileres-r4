package app.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import app.geo.RioCuarto;
import app.model.ImagenPropiedad;
import app.model.Propiedad;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class PropiedadDetalleResponse {
    /** Las imágenes ya vienen ordenadas por @OrderBy; se reordena por si la lista se armó en memoria. */
    private static final Comparator<ImagenPropiedad> ORDEN_IMAGENES = Comparator
            .comparing(ImagenPropiedad::getOrden, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(ImagenPropiedad::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private Long id;
    private String titulo;
    private String descripcion;
    private BigDecimal precio;
    private BigDecimal expensas;
    private String moneda;
    private BajaPrecioResponse bajaPrecio; // null si no bajó en los últimos 7 días
    private String calle;
    private String altura;
    private String piso;
    private Integer habitaciones;
    private Integer metrosCuadrados;
    private Boolean incluyeImpuestos;
    private Integer plazoActualizacionMeses;
    private String requisitosIngreso;
    private LocalDate disponibleDesde; // null = disponible ya
    private ContactoPublicadorResponse contacto; // null si no está verificado
    // Inmobiliaria que la publica, para enlazar a su perfil público. Su nombre no es un dato de contacto:
    // se muestra a todos. null si la publicó un particular.
    private Long inmobiliariaId;
    private String inmobiliariaNombre;
    // La publicó quien la está viendo (solo en el detalle): no se le ofrece escribirse a sí mismo
    private boolean propia;
    private List<String> imagenes;
    // Ubicación (issue #140). En público es aproximada: el centro de una celda de ~170 m, con
    // radioMetros para dibujar el círculo. Para el publicador es la exacta y radioMetros es null.
    private Double latitud;
    private Double longitud;
    private Integer radioMetros;
    private String estado; // DISPONIBLE | ALQUILADA (en una venta, ALQUILADA = vendida)
    private String tipoOperacion; // ALQUILER | VENTA
    // Datos de alojamiento para estudiantes (issue #147). null = no informado.
    private String tipoAlojamiento;
    private Boolean amoblado;
    private Boolean serviciosIncluidos;
    private List<String> garantiasAceptadas; // vacía = no informadas; orden fijo (el del enum)
    private Integer contratoMinimoMeses;
    // Datos de residencias (issue #149). null = no informado, o no es una residencia.
    private Integer plazasDisponibles;
    private String tipoHabitacion;
    private String incluye;
    private String reglas;
    // Solo para quien publicó: las fotos con su id, para poder quitarlas al editar. En público es null.
    private List<ImagenPropiedadResponse> fotos;

    /** Versión pública (listado y detalle): la ubicación va aproximada para no revelar la casa. */
    public static PropiedadDetalleResponse from(Propiedad propiedad, ContactoPublicadorResponse contacto) {
        PropiedadDetalleResponse dto = base(propiedad, contacto);
        if (propiedad.getLatitud() != null && propiedad.getLongitud() != null) {
            dto.latitud = RioCuarto.aproximarLatitud(propiedad.getLatitud());
            dto.longitud = RioCuarto.aproximarLongitud(propiedad.getLongitud());
            dto.radioMetros = RioCuarto.RADIO_APROXIMADO_METROS;
        }
        return dto;
    }

    /** Versión para quien publicó (al publicar y en /propiedades/mias): ubicación exacta. */
    public static PropiedadDetalleResponse paraPublicador(Propiedad propiedad) {
        PropiedadDetalleResponse dto = base(propiedad, null);
        dto.latitud = propiedad.getLatitud();
        dto.longitud = propiedad.getLongitud();
        dto.fotos = propiedad.getImagenes() != null
            ? propiedad.getImagenes().stream()
                .sorted(ORDEN_IMAGENES)
                .map(ImagenPropiedadResponse::from)
                .toList()
            : List.of();
        return dto;
    }

    private static PropiedadDetalleResponse base(Propiedad propiedad, ContactoPublicadorResponse contacto) {
        PropiedadDetalleResponse dto = new PropiedadDetalleResponse();
        dto.id = propiedad.getId();
        dto.titulo = propiedad.getTitulo();
        dto.descripcion = propiedad.getDescripcion();
        dto.precio = propiedad.getPrecio();
        dto.expensas = propiedad.getExpensas();
        dto.moneda = propiedad.getMoneda() != null ? propiedad.getMoneda().name() : null;
        dto.bajaPrecio = BajaPrecioResponse.from(propiedad);
        dto.calle = propiedad.getCalle();
        dto.altura = propiedad.getAltura();
        dto.piso = propiedad.getPiso();
        dto.habitaciones = propiedad.getHabitaciones();
        dto.metrosCuadrados = propiedad.getMetrosCuadrados();
        dto.incluyeImpuestos = propiedad.getIncluyeImpuestos();
        dto.plazoActualizacionMeses = propiedad.getPlazoActualizacionMeses();
        dto.requisitosIngreso = propiedad.getRequisitosIngreso();
        dto.disponibleDesde = propiedad.getDisponibleDesde();
        dto.contacto = contacto;
        if (propiedad.getInmobiliaria() != null) {
            dto.inmobiliariaId = propiedad.getInmobiliaria().getId();
            dto.inmobiliariaNombre = propiedad.getInmobiliaria().getNombre();
        }
        dto.estado = propiedad.getEstado().name();
        dto.tipoOperacion = propiedad.getTipoOperacion().name();
        dto.tipoAlojamiento = propiedad.getTipoAlojamiento() != null ? propiedad.getTipoAlojamiento().name() : null;
        dto.amoblado = propiedad.getAmoblado();
        dto.serviciosIncluidos = propiedad.getServiciosIncluidos();
        dto.garantiasAceptadas = propiedad.getGarantiasAceptadas() != null
            ? propiedad.getGarantiasAceptadas().stream()
                .filter(Objects::nonNull)
                .sorted()
                .map(Enum::name)
                .toList()
            : List.of();
        dto.contratoMinimoMeses = propiedad.getContratoMinimoMeses();
        dto.plazasDisponibles = propiedad.getPlazasDisponibles();
        dto.tipoHabitacion = propiedad.getTipoHabitacion() != null ? propiedad.getTipoHabitacion().name() : null;
        dto.incluye = propiedad.getIncluye();
        dto.reglas = propiedad.getReglas();
        dto.imagenes = propiedad.getImagenes() != null
            ? propiedad.getImagenes().stream()
                .sorted(ORDEN_IMAGENES)
                .map(ImagenPropiedad::getUrl)
                .toList()
            : List.of();
        return dto;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public BigDecimal getPrecio() { return precio; }
    public BigDecimal getExpensas() { return expensas; }
    public String getMoneda() { return moneda; }
    public BajaPrecioResponse getBajaPrecio() { return bajaPrecio; }
    public String getCalle() { return calle; }
    public String getAltura() { return altura; }
    public String getPiso() { return piso; }
    public Integer getHabitaciones() { return habitaciones; }
    public Integer getMetrosCuadrados() { return metrosCuadrados; }
    public Boolean getIncluyeImpuestos() { return incluyeImpuestos; }
    public Integer getPlazoActualizacionMeses() { return plazoActualizacionMeses; }
    public String getRequisitosIngreso() { return requisitosIngreso; }
    public LocalDate getDisponibleDesde() { return disponibleDesde; }
    public ContactoPublicadorResponse getContacto() { return contacto; }
    public boolean isPropia() { return propia; }
    public void setPropia(boolean propia) { this.propia = propia; }
    public Long getInmobiliariaId() { return inmobiliariaId; }
    public String getInmobiliariaNombre() { return inmobiliariaNombre; }
    public List<String> getImagenes() { return imagenes; }
    public Double getLatitud() { return latitud; }
    public Double getLongitud() { return longitud; }
    public Integer getRadioMetros() { return radioMetros; }
    public String getEstado() { return estado; }
    public String getTipoOperacion() { return tipoOperacion; }
    public String getTipoAlojamiento() { return tipoAlojamiento; }
    public Boolean getAmoblado() { return amoblado; }
    public Boolean getServiciosIncluidos() { return serviciosIncluidos; }
    public List<String> getGarantiasAceptadas() { return garantiasAceptadas; }
    public Integer getContratoMinimoMeses() { return contratoMinimoMeses; }
    public Integer getPlazasDisponibles() { return plazasDisponibles; }
    public String getTipoHabitacion() { return tipoHabitacion; }
    public String getIncluye() { return incluye; }
    public String getReglas() { return reglas; }
    public List<ImagenPropiedadResponse> getFotos() { return fotos; }
}