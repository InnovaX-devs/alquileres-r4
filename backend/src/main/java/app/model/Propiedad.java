package app.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "propiedad")
public class Propiedad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    private BigDecimal precio;

    private BigDecimal expensas;

    @Enumerated(EnumType.STRING)
    private Moneda moneda;

    // Última baja de precio (issue #153). Null si no bajó, o si después subió o cambió de moneda.
    @Embedded
    private BajaPrecio bajaPrecio;

    private String calle;

    private String altura;

    private String piso;

    private Integer habitaciones;

    private Integer metrosCuadrados;

    private Boolean incluyeImpuestos;

    private Integer plazoActualizacionMeses;

    @Column(columnDefinition = "TEXT")
    private String requisitosIngreso;

    // Desde cuándo se puede entrar (issue #154). Null = disponible ya.
    private LocalDate disponibleDesde;

    // ── Datos de alojamiento para estudiantes (issue #147). Todos opcionales: las propiedades
    // publicadas antes quedan con null / sin garantías y siguen funcionando igual.
    /** Alquiler o venta. null en las publicadas antes de las ventas: cuentan como alquiler. */
    @Enumerated(EnumType.STRING)
    private TipoOperacion tipoOperacion;

    @Enumerated(EnumType.STRING)
    private TipoAlojamiento tipoAlojamiento;

    private Boolean amoblado;

    private Boolean serviciosIncluidos;

    // Se cargan siempre con la propiedad (son pocas y se muestran en listado y detalle). SUBSELECT trae
    // las de todo el listado en una sola consulta en vez de una por propiedad.
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "propiedad_garantia", joinColumns = @JoinColumn(name = "propiedad_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "garantia", nullable = false)
    private Set<Garantia> garantiasAceptadas = new HashSet<>();

    // Mínimo de meses de contrato (>= 1). Null = sin mínimo informado.
    private Integer contratoMinimoMeses;

    // ── Datos de residencias (issue #149). Solo se cargan con tipoAlojamiento = RESIDENCIA; en el resto
    // quedan null. Plazas null = no informadas (se lista igual); 0 = sin plazas (no se lista por defecto).
    private Integer plazasDisponibles;

    @Enumerated(EnumType.STRING)
    private TipoHabitacion tipoHabitacion;

    @Column(columnDefinition = "TEXT")
    private String incluye;

    @Column(columnDefinition = "TEXT")
    private String reglas;

    @Enumerated(EnumType.STRING)
    private Fuente fuente;

    private String urlOriginal;

    // Ubicación exacta que confirmó quien publica (issue #140). Opcionales, pero van las dos juntas.
    // En público se muestra aproximada (ver RioCuarto.aproximarLatitud).
    private Double latitud;

    private Double longitud;

    // Las propiedades publicadas antes de que existiera este campo quedan con null: cuentan como
    // DISPONIBLE (ver getEstado).
    @Enumerated(EnumType.STRING)
    private EstadoPropiedad estado = EstadoPropiedad.DISPONIBLE;

    @ManyToOne
    @JoinColumn(name = "inmobiliaria_id")
    private Inmobiliaria inmobiliaria;

    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToMany(mappedBy = "propiedad", cascade = CascadeType.ALL)
    @OrderBy("orden ASC, id ASC")
    private List<ImagenPropiedad> imagenes;

    /**
     * Quién puede gestionar la propiedad (subir imágenes, responder solicitudes de visita, etc.):
     * - Si se publicó a nombre de una inmobiliaria, es de la inmobiliaria: la gestionan sus miembros
     *   actuales. Quien la cargó deja de poder gestionarla si lo desvinculan de la inmobiliaria.
     * - Si se publicó como particular (sin inmobiliaria), la gestiona solo quien la creó.
     */
    public boolean esPublicadaPor(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) return false;

        if (this.inmobiliaria != null) {
            return usuario.esMiembroDe(this.inmobiliaria.getId());
        }

        return this.usuario != null && usuario.getId().equals(this.usuario.getId());
    }

    /** Zona horaria de los usuarios (Río Cuarto): el servidor corre en UTC y de noche ya estaría en el día siguiente. */
    public static final ZoneId ZONA_HORARIA = ZoneId.of("America/Argentina/Cordoba");

    /** La fecha de hoy para quienes usan la app. */
    public static LocalDate hoy() {
        return LocalDate.now(ZONA_HORARIA);
    }

    /**
     * Ya no está disponible: se alquiló o, si es una venta, se vendió. El estado guardado es ALQUILADA en
     * los dos casos (un valor nuevo del enum chocaría con la restricción de la columna en la base);
     * para mostrarlo se usa textoNoDisponible().
     */
    public boolean estaAlquilada() {
        return getEstado() == EstadoPropiedad.ALQUILADA;
    }

    public boolean esVenta() {
        return getTipoOperacion() == TipoOperacion.VENTA;
    }

    /** "Ya fue alquilada" o "Ya fue vendida". */
    public String textoNoDisponible() {
        return esVenta() ? "Esta propiedad ya fue vendida" : "Esta propiedad ya fue alquilada";
    }

    public boolean esResidencia() {
        return tipoAlojamiento == TipoAlojamiento.RESIDENCIA;
    }

    /** Residencia que informó 0 plazas (issue #149). Si no las informó, no cuenta como completa. */
    public boolean estaSinPlazas() {
        return esResidencia() && plazasDisponibles != null && plazasDisponibles == 0;
    }

    /**
     * Actualiza la baja de precio después de editar (issue #153). Si el precio subió o cambió la moneda,
     * la baja anterior deja de valer; si quedó igual, se conserva.
     *
     * @return true si el precio bajó en la misma moneda
     */
    public boolean registrarCambioDePrecio(BigDecimal precioAnterior, Moneda monedaAnterior, LocalDate hoy) {
        if (precioAnterior == null || precio == null || moneda != monedaAnterior) {
            bajaPrecio = null;
            return false;
        }
        int comparacion = precio.compareTo(precioAnterior);
        if (comparacion == 0) return false;
        bajaPrecio = comparacion < 0 ? new BajaPrecio(precioAnterior, precio, hoy) : null;
        return bajaPrecio != null;
    }

    // Getters y setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }

    public BigDecimal getExpensas() { return expensas; }
    public void setExpensas(BigDecimal expensas) { this.expensas = expensas; }

    public Moneda getMoneda() { return moneda; }
    public void setMoneda(Moneda moneda) { this.moneda = moneda; }

    public BajaPrecio getBajaPrecio() { return bajaPrecio; }

    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }

    public String getAltura() { return altura; }
    public void setAltura(String altura) { this.altura = altura; }

    public String getPiso() { return piso; }
    public void setPiso(String piso) { this.piso = piso; }

    public Integer getHabitaciones() { return habitaciones; }
    public void setHabitaciones(Integer habitaciones) { this.habitaciones = habitaciones; }

    public Integer getMetrosCuadrados() { return metrosCuadrados; }
    public void setMetrosCuadrados(Integer metrosCuadrados) { this.metrosCuadrados = metrosCuadrados; }

    public Boolean getIncluyeImpuestos() { return incluyeImpuestos; }
    public void setIncluyeImpuestos(Boolean incluyeImpuestos) { this.incluyeImpuestos = incluyeImpuestos; }

    public Integer getPlazoActualizacionMeses() { return plazoActualizacionMeses; }
    public void setPlazoActualizacionMeses(Integer plazoActualizacionMeses) { this.plazoActualizacionMeses = plazoActualizacionMeses; }

    public String getRequisitosIngreso() { return requisitosIngreso; }
    public void setRequisitosIngreso(String requisitosIngreso) { this.requisitosIngreso = requisitosIngreso; }

    public LocalDate getDisponibleDesde() { return disponibleDesde; }
    public void setDisponibleDesde(LocalDate disponibleDesde) { this.disponibleDesde = disponibleDesde; }

    public TipoOperacion getTipoOperacion() { return tipoOperacion != null ? tipoOperacion : TipoOperacion.ALQUILER; }
    public void setTipoOperacion(TipoOperacion tipoOperacion) { this.tipoOperacion = tipoOperacion; }

    public TipoAlojamiento getTipoAlojamiento() { return tipoAlojamiento; }
    public void setTipoAlojamiento(TipoAlojamiento tipoAlojamiento) { this.tipoAlojamiento = tipoAlojamiento; }

    public Boolean getAmoblado() { return amoblado; }
    public void setAmoblado(Boolean amoblado) { this.amoblado = amoblado; }

    public Boolean getServiciosIncluidos() { return serviciosIncluidos; }
    public void setServiciosIncluidos(Boolean serviciosIncluidos) { this.serviciosIncluidos = serviciosIncluidos; }

    public Set<Garantia> getGarantiasAceptadas() { return garantiasAceptadas; }

    /**
     * Reemplaza las garantías. Se modifica el mismo Set (no se reasigna) porque Hibernate lleva el
     * control de la colección que cargó; null o vacío la deja sin garantías.
     */
    public void setGarantiasAceptadas(Set<Garantia> garantias) {
        if (this.garantiasAceptadas == null) {
            this.garantiasAceptadas = new HashSet<>();
        }
        this.garantiasAceptadas.clear();
        if (garantias != null) {
            garantias.stream().filter(Objects::nonNull).forEach(this.garantiasAceptadas::add);
        }
    }

    public Integer getContratoMinimoMeses() { return contratoMinimoMeses; }
    public void setContratoMinimoMeses(Integer contratoMinimoMeses) { this.contratoMinimoMeses = contratoMinimoMeses; }

    public Integer getPlazasDisponibles() { return plazasDisponibles; }
    public void setPlazasDisponibles(Integer plazasDisponibles) { this.plazasDisponibles = plazasDisponibles; }

    public TipoHabitacion getTipoHabitacion() { return tipoHabitacion; }
    public void setTipoHabitacion(TipoHabitacion tipoHabitacion) { this.tipoHabitacion = tipoHabitacion; }

    public String getIncluye() { return incluye; }
    public void setIncluye(String incluye) { this.incluye = incluye; }

    public String getReglas() { return reglas; }
    public void setReglas(String reglas) { this.reglas = reglas; }

    public Fuente getFuente() { return fuente; }
    public void setFuente(Fuente fuente) { this.fuente = fuente; }

    public String getUrlOriginal() { return urlOriginal; }
    public void setUrlOriginal(String urlOriginal) { this.urlOriginal = urlOriginal; }

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public EstadoPropiedad getEstado() { return estado != null ? estado : EstadoPropiedad.DISPONIBLE; }
    public void setEstado(EstadoPropiedad estado) { this.estado = estado; }

    public Inmobiliaria getInmobiliaria() { return inmobiliaria; }
    public void setInmobiliaria(Inmobiliaria inmobiliaria) { this.inmobiliaria = inmobiliaria; }

    public Usuario getUsuario(){ return usuario;}
    public void setUsuario(Usuario usuario){ this.usuario = usuario;}

    public List<ImagenPropiedad> getImagenes() { return imagenes; }
    public void setImagenes(List<ImagenPropiedad> imagenes) { this.imagenes = imagenes; }
}