package app.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/**
 * Chat entre quien busca (el interesado) y quien publica una propiedad. Hay una por propiedad e
 * interesado. Del lado de quien publica responde el dueño particular o cualquier miembro de la
 * inmobiliaria (mismo criterio que Propiedad#esPublicadaPor).
 */
@Entity
@Table(name = "conversacion",
        uniqueConstraints = @UniqueConstraint(columnNames = {"propiedad_id", "interesado_id"}))
public class Conversacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Al eliminar la propiedad, la base borra sus conversaciones (y estas, sus mensajes)
    @ManyToOne(optional = false)
    @JoinColumn(name = "propiedad_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Propiedad propiedad;

    @ManyToOne(optional = false)
    @JoinColumn(name = "interesado_id", nullable = false)
    private Usuario interesado;

    @Column(nullable = false)
    private Instant creadaEn;

    @Column(nullable = false)
    private Instant ultimoMensajeEn;

    /** Hasta cuándo leyó cada lado: los mensajes posteriores del otro lado son "no leídos". */
    private Instant leidoInteresadoHasta;
    private Instant leidoPublicadorHasta;

    /** Quién la bloqueó; null = no está bloqueada. Bloqueada, nadie puede escribir. */
    @Enumerated(EnumType.STRING)
    private LadoConversacion bloqueadaPor;

    public Conversacion() {}

    public Conversacion(Propiedad propiedad, Usuario interesado, Instant ahora) {
        this.propiedad = propiedad;
        this.interesado = interesado;
        this.creadaEn = ahora;
        this.ultimoMensajeEn = ahora;
    }

    public boolean esInteresado(Usuario usuario) {
        return usuario != null && interesado != null && interesado.getId().equals(usuario.getId());
    }

    public boolean esPublicador(Usuario usuario) {
        return propiedad != null && propiedad.esPublicadaPor(usuario);
    }

    /** De qué lado está el usuario; null si no participa. */
    public LadoConversacion ladoDe(Usuario usuario) {
        if (esInteresado(usuario)) return LadoConversacion.INTERESADO;
        if (esPublicador(usuario)) return LadoConversacion.PUBLICADOR;
        return null;
    }

    public Instant leidoHasta(LadoConversacion lado) {
        return lado == LadoConversacion.INTERESADO ? leidoInteresadoHasta : leidoPublicadorHasta;
    }

    public void marcarLeido(LadoConversacion lado, Instant hasta) {
        if (lado == LadoConversacion.INTERESADO) leidoInteresadoHasta = hasta;
        else leidoPublicadorHasta = hasta;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Propiedad getPropiedad() { return propiedad; }
    public Usuario getInteresado() { return interesado; }
    public Instant getCreadaEn() { return creadaEn; }
    public Instant getUltimoMensajeEn() { return ultimoMensajeEn; }
    public void setUltimoMensajeEn(Instant ultimoMensajeEn) { this.ultimoMensajeEn = ultimoMensajeEn; }
    public Instant getLeidoInteresadoHasta() { return leidoInteresadoHasta; }
    public Instant getLeidoPublicadorHasta() { return leidoPublicadorHasta; }
    public LadoConversacion getBloqueadaPor() { return bloqueadaPor; }
    public void setBloqueadaPor(LadoConversacion bloqueadaPor) { this.bloqueadaPor = bloqueadaPor; }
}
