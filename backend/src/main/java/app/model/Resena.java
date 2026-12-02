package app.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Reseña de quien visitó una propiedad (issue #155). Hay como mucho una por visita, y solo para
 * visitas aceptadas cuya fecha ya pasó (lo controla ResenaService).
 *
 * El autor y la propiedad salen de la visita. Si se borra la visita (por ejemplo, al eliminar la
 * propiedad) la base borra la reseña en cascada.
 */
@Entity
@Table(name = "resenas")
public class Resena {

    public static final int LARGO_MAXIMO_TEXTO = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "visita_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SolicitudVisita visita;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CoincidenciaFotos coincideConFotos;

    /** Atención del publicador, de 1 a 5. */
    @Column(nullable = false)
    private Integer puntuacionPublicador;

    @Column(length = LARGO_MAXIMO_TEXTO)
    private String comentario;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;

    /** Respuesta del publicador: una sola vez por reseña. */
    @Column(length = LARGO_MAXIMO_TEXTO)
    private String respuesta;

    private LocalDateTime fechaRespuesta;

    /** La ocultó un administrador después de una denuncia: no se muestra ni cuenta para el promedio. */
    @Column(nullable = false)
    private boolean oculta = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public SolicitudVisita getVisita() { return visita; }
    public void setVisita(SolicitudVisita visita) { this.visita = visita; }

    public CoincidenciaFotos getCoincideConFotos() { return coincideConFotos; }
    public void setCoincideConFotos(CoincidenciaFotos coincideConFotos) { this.coincideConFotos = coincideConFotos; }

    public Integer getPuntuacionPublicador() { return puntuacionPublicador; }
    public void setPuntuacionPublicador(Integer puntuacionPublicador) { this.puntuacionPublicador = puntuacionPublicador; }

    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }

    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(LocalDateTime fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }

    public boolean isOculta() { return oculta; }
    public void setOculta(boolean oculta) { this.oculta = oculta; }

    public boolean tieneRespuesta() { return respuesta != null; }

    public Usuario getAutor() { return visita.getUsuario(); }

    public Propiedad getPropiedad() { return visita.getPropiedad(); }

    /**
     * Nombre con el que se publica la reseña: solo el nombre de pila del autor, nunca su email ni su
     * teléfono.
     */
    public String getNombreAutor() {
        Usuario autor = getAutor();
        String nombre = autor == null || autor.getNombre() == null ? "" : autor.getNombre().trim();
        return nombre.isEmpty() ? "Usuario" : nombre.split("\\s+")[0];
    }
}
