package app.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "mensaje", indexes = @Index(name = "idx_mensaje_conversacion", columnList = "conversacion_id, id"))
public class Mensaje {

    public static final int LARGO_MAXIMO = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Al borrar la conversación (por ejemplo, al eliminar la propiedad) se borran sus mensajes
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "conversacion_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Conversacion conversacion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    /** De qué lado escribió (un miembro de la inmobiliaria escribe del lado de quien publica). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LadoConversacion lado;

    @Column(nullable = false, length = LARGO_MAXIMO)
    private String texto;

    @Column(nullable = false)
    private Instant enviadoEn;

    public Mensaje() {}

    public Mensaje(Conversacion conversacion, Usuario autor, LadoConversacion lado, String texto, Instant enviadoEn) {
        this.conversacion = conversacion;
        this.autor = autor;
        this.lado = lado;
        this.texto = texto;
        this.enviadoEn = enviadoEn;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Conversacion getConversacion() { return conversacion; }
    public Usuario getAutor() { return autor; }
    public LadoConversacion getLado() { return lado; }
    public String getTexto() { return texto; }
    public Instant getEnviadoEn() { return enviadoEn; }
}
