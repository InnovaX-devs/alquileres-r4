package app.controller.dto;

import app.geo.RioCuarto;
import app.model.Garantia;
import app.model.Moneda;
import app.model.Propiedad;
import app.model.TipoAlojamiento;
import app.model.TipoOperacion;
import app.model.TipoHabitacion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public class PropiedadRequest {

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 255, message = "El título no puede superar los 255 caracteres")
    private String titulo;
    private String descripcion;
    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.0", inclusive = false, message = "El precio debe ser mayor a 0")
    private BigDecimal precio;
    @DecimalMin(value = "0.0", message = "Las expensas no pueden ser negativas")
    private BigDecimal expensas;
    @NotNull(message = "La moneda es obligatoria")
    private Moneda moneda;
    @NotBlank(message = "La calle es obligatoria")
    @Size(max = 255, message = "La calle no puede superar los 255 caracteres")
    private String calle;
    @NotBlank(message = "La altura es obligatoria")
    @Size(max = 255, message = "La altura no puede superar los 255 caracteres")
    private String altura;
    private String piso;
    @Min(value = 0, message = "Las habitaciones no pueden ser negativas")
    private Integer habitaciones;
    @Min(value = 1, message = "Los metros cuadrados deben ser mayores a 0")
    private Integer metrosCuadrados;
    private Boolean incluyeImpuestos;
    @Min(value = 1, message = "El plazo de actualización debe ser de al menos 1 mes")
    private Integer plazoActualizacionMeses;
    private String requisitosIngreso;
    // Desde cuándo se puede entrar (issue #154). Opcional: sin fecha, la propiedad está disponible ya.
    private LocalDate disponibleDesde;

    // Ubicación confirmada con el pin del mapa (issue #140). Opcional.
    private Double latitud;
    private Double longitud;

    // Datos de alojamiento para estudiantes (issue #147). Todos opcionales.
    // Alquiler (por defecto) o venta
    private TipoOperacion tipoOperacion;
    private TipoAlojamiento tipoAlojamiento;
    private Boolean amoblado;
    private Boolean serviciosIncluidos;
    private Set<Garantia> garantiasAceptadas;
    @Min(value = 1, message = "El contrato mínimo debe ser de al menos 1 mes")
    private Integer contratoMinimoMeses;

    // Datos de residencias (issue #149). Solo valen con tipoAlojamiento = RESIDENCIA; si no, se descartan.
    @Min(value = 0, message = "Las plazas disponibles no pueden ser negativas")
    private Integer plazasDisponibles;
    private TipoHabitacion tipoHabitacion;
    private String incluye;
    private String reglas;

    /** "Sin garantía" no tiene sentido junto con otras garantías (issue #147). */
    @JsonIgnore
    @AssertTrue(message = "\"Sin garantía\" no se puede combinar con otras garantías")
    public boolean isGarantiasValidas() {
        return garantiasAceptadas == null
                || !garantiasAceptadas.contains(Garantia.SIN_GARANTIA)
                || garantiasAceptadas.size() == 1;
    }

    /** La ubicación es opcional, pero si viene tienen que estar las dos coordenadas y caer en Río Cuarto. */
    @JsonIgnore
    @AssertTrue(message = "La ubicación debe tener latitud y longitud, dentro de Río Cuarto")
    public boolean isUbicacionValida() {
        if (latitud == null && longitud == null) {
            return true;
        }
        return RioCuarto.contiene(latitud, longitud);
    }

    /**
     * La fecha de "disponible desde" no puede ser anterior a hoy (issue #154).
     * Al editar se acepta la misma fecha que la propiedad ya tenía, aunque haya pasado: si no,
     * no se podría cambiar nada más en una publicación cuya fecha ya venció.
     *
     * @param actual la fecha que tiene hoy la propiedad (null al publicar)
     * @param hoy    la fecha de hoy (se pasa para poder probarlo)
     */
    public void validarDisponibleDesde(LocalDate actual, LocalDate hoy) {
        if (disponibleDesde != null && disponibleDesde.isBefore(hoy) && !disponibleDesde.equals(actual)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha de disponibilidad no puede ser anterior a hoy");
        }
    }

    /** Residencias, pensiones y habitaciones compartidas solo se alquilan. */
    @JsonIgnore
    @AssertTrue(message = "Las residencias, pensiones y habitaciones compartidas solo se pueden publicar en alquiler")
    public boolean isTipoAlojamientoValidoParaLaOperacion() {
        return tipoOperacion != TipoOperacion.VENTA
                || tipoAlojamiento == null
                || tipoAlojamiento == TipoAlojamiento.DEPARTAMENTO
                || tipoAlojamiento == TipoAlojamiento.CASA;
    }

    /**
     * Copia los datos del formulario a la propiedad. Lo usan publicar y editar; no toca quién la
     * publicó, la fuente ni el estado.
     */
    public void aplicarA(Propiedad propiedad) {
        propiedad.setTipoOperacion(tipoOperacion != null ? tipoOperacion : TipoOperacion.ALQUILER);
        propiedad.setTitulo(titulo);
        propiedad.setDescripcion(descripcion);
        propiedad.setPrecio(precio);
        propiedad.setExpensas(expensas);
        propiedad.setMoneda(moneda);
        propiedad.setCalle(calle);
        propiedad.setAltura(altura);
        propiedad.setPiso(piso);
        propiedad.setHabitaciones(habitaciones);
        propiedad.setMetrosCuadrados(metrosCuadrados);
        propiedad.setIncluyeImpuestos(incluyeImpuestos);
        propiedad.setPlazoActualizacionMeses(plazoActualizacionMeses);
        propiedad.setRequisitosIngreso(requisitosIngreso);
        propiedad.setDisponibleDesde(disponibleDesde);
        propiedad.setLatitud(latitud);
        propiedad.setLongitud(longitud);
        propiedad.setTipoAlojamiento(tipoAlojamiento);
        propiedad.setAmoblado(amoblado);
        propiedad.setServiciosIncluidos(serviciosIncluidos);
        propiedad.setGarantiasAceptadas(garantiasAceptadas);
        propiedad.setContratoMinimoMeses(contratoMinimoMeses);
        // Si deja de ser residencia, sus datos se borran: así el listado solo mira las plazas
        boolean residencia = propiedad.esResidencia();
        propiedad.setPlazasDisponibles(residencia ? plazasDisponibles : null);
        propiedad.setTipoHabitacion(residencia ? tipoHabitacion : null);
        propiedad.setIncluye(residencia ? incluye : null);
        propiedad.setReglas(residencia ? reglas : null);

        // En una venta no aplican los datos propios del alquiler: se borran
        if (propiedad.esVenta()) {
            propiedad.setIncluyeImpuestos(null);
            propiedad.setPlazoActualizacionMeses(null);
            propiedad.setRequisitosIngreso(null);
            propiedad.setServiciosIncluidos(null);
            propiedad.setGarantiasAceptadas(null);
            propiedad.setContratoMinimoMeses(null);
        }
    }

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

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public TipoAlojamiento getTipoAlojamiento() { return tipoAlojamiento; }
    public void setTipoAlojamiento(TipoAlojamiento tipoAlojamiento) { this.tipoAlojamiento = tipoAlojamiento; }

    public Boolean getAmoblado() { return amoblado; }
    public void setAmoblado(Boolean amoblado) { this.amoblado = amoblado; }

    public Boolean getServiciosIncluidos() { return serviciosIncluidos; }
    public void setServiciosIncluidos(Boolean serviciosIncluidos) { this.serviciosIncluidos = serviciosIncluidos; }

    public Set<Garantia> getGarantiasAceptadas() { return garantiasAceptadas; }
    public void setGarantiasAceptadas(Set<Garantia> garantiasAceptadas) { this.garantiasAceptadas = garantiasAceptadas; }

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

    public TipoOperacion getTipoOperacion() { return tipoOperacion; }
    public void setTipoOperacion(TipoOperacion tipoOperacion) { this.tipoOperacion = tipoOperacion; }
}
