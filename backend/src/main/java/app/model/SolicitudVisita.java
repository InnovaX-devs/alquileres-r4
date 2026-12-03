package app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "solicitudes_visita",
    uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "propiedad_id"})
)
public class SolicitudVisita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "propiedad_id", nullable = false)
    private Propiedad propiedad;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaSolicitud;

    @Column(nullable = false)
    private LocalDateTime fechaPropuesta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    private String observaciones;

    /**
     * Cuándo la canceló quien la pidió; null = no se canceló. Es un campo aparte y no un estado más
     * porque la columna estado tiene en la base una restricción con los valores del enum, que
     * ddl-auto=update no actualiza: un estado nuevo fallaría en producción.
     */
    private LocalDateTime canceladaEn;

    /** Lo marca el publicador después de la fecha de una visita aceptada; null = sin marcar. */
    @Enumerated(EnumType.STRING)
    private Asistencia asistencia;

    private LocalDateTime asistenciaMarcadaEn;

    /** Ya se le mandó el email para que deje la reseña después de la visita (se manda una sola vez). */
    @Column(columnDefinition = "boolean default false")
    private boolean recordatorioResenaEnviado = false;

    @PrePersist
    protected void onCreate() {
        this.fechaSolicitud = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public Propiedad getPropiedad() { return propiedad; }
    public void setPropiedad(Propiedad propiedad) { this.propiedad = propiedad; }

    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }

    public LocalDateTime getFechaPropuesta() { return fechaPropuesta; }
    public void setFechaPropuesta(LocalDateTime fechaPropuesta) { this.fechaPropuesta = fechaPropuesta; }

    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }

    public LocalDateTime getCanceladaEn() { return canceladaEn; }
    public void setCanceladaEn(LocalDateTime canceladaEn) { this.canceladaEn = canceladaEn; }
    public boolean estaCancelada() { return canceladaEn != null; }

    public Asistencia getAsistencia() { return asistencia; }
    public void setAsistencia(Asistencia asistencia) { this.asistencia = asistencia; }

    public LocalDateTime getAsistenciaMarcadaEn() { return asistenciaMarcadaEn; }
    public void setAsistenciaMarcadaEn(LocalDateTime asistenciaMarcadaEn) { this.asistenciaMarcadaEn = asistenciaMarcadaEn; }

    /** Estado para mostrar: CANCELADA si la canceló quien la pidió; si no, el estado guardado. */
    public String getEstadoVisible() { return estaCancelada() ? "CANCELADA" : estado.name(); }

    public boolean isRecordatorioResenaEnviado() { return recordatorioResenaEnviado; }
    public void setRecordatorioResenaEnviado(boolean enviado) { this.recordatorioResenaEnviado = enviado; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}