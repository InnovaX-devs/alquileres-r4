package app.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/** Denuncia de un usuario sobre una reseña (issue #155). Cada usuario puede denunciar una reseña una vez. */
@Entity
@Table(
    name = "denuncias_resena",
    uniqueConstraints = @UniqueConstraint(columnNames = {"resena_id", "usuario_id"})
)
public class DenunciaResena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "resena_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Resena resena;

    /** Quien denunció. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = Resena.LARGO_MAXIMO_TEXTO)
    private String motivo;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoDenuncia estado = EstadoDenuncia.PENDIENTE;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Resena getResena() { return resena; }
    public void setResena(Resena resena) { this.resena = resena; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public EstadoDenuncia getEstado() { return estado; }
    public void setEstado(EstadoDenuncia estado) { this.estado = estado; }
}
