package app.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Enlace para elegir una contraseña nueva. Se guarda solo el hash SHA-256 del token: si se filtra
 * la base, los enlaces no se pueden reconstruir. Vence en 1 hora y se puede usar una sola vez.
 */
@Entity
@Table(name = "token_restablecer_contrasena")
public class TokenRestablecerContrasena {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** SHA-256 del token en hexadecimal. */
    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant creadoEn;

    @Column(nullable = false)
    private Instant venceEn;

    /** Cuándo se usó; null = todavía no. */
    private Instant usadoEn;

    public TokenRestablecerContrasena() {}

    public TokenRestablecerContrasena(Usuario usuario, String tokenHash, Instant creadoEn, Instant venceEn) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.creadoEn = creadoEn;
        this.venceEn = venceEn;
    }

    public boolean estaUsado() { return usadoEn != null; }

    public boolean estaVencido(Instant ahora) { return !ahora.isBefore(venceEn); }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getTokenHash() { return tokenHash; }
    public Instant getCreadoEn() { return creadoEn; }
    public Instant getVenceEn() { return venceEn; }
    public Instant getUsadoEn() { return usadoEn; }
    public void setUsadoEn(Instant usadoEn) { this.usadoEn = usadoEn; }
}
