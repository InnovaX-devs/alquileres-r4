package app.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Rol rol;

    /**
     * Copia en la base de isVerificado(), para consultas. Se recalcula antes de cada guardado; en el
     * código usar siempre isVerificado() (issue #108).
     */
    @Column(nullable = false)
    private boolean verificado = false;

    /**
     * Confirmó su email con el enlace que se le mandó al registrarse (issue #108).
     * Los usuarios registrados antes de esto quedan en false: tienen que pedir el reenvío desde su perfil.
     */
    @Column(columnDefinition = "boolean default false")
    private boolean emailVerificado = false;

    private String telefono;

    private String documento;

    @Column(columnDefinition = "TEXT")
    private String descripcionPerfil;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.verificado = isVerificado();
    }

    @PreUpdate
    protected void onUpdate() {
        this.verificado = isVerificado();
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inmobiliaria_id")
    private Inmobiliaria inmobiliaria;

    /** Rol dentro de la inmobiliaria; null si no pertenece a ninguna (issue #61). */
    @Enumerated(EnumType.STRING)
    private RolInmobiliaria rolInmobiliaria;

    /**
     * Si la cuenta se creó (o se activó después) para publicar propiedades. null en las cuentas anteriores a esta
     * opción: siguen pudiendo publicar, para no quitarle nada a quien ya usaba la app. Las nuevas lo traen definido.
     * En el código usar puedePublicar().
     */
    private Boolean publicador;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    /**
     * Verificado = email confirmado y perfil completo (issue #108). Es lo que habilita ver los datos de
     * contacto de los publicadores. Completar el perfil solo ya no alcanza.
     */
    public boolean isVerificado() { return emailVerificado && isPerfilCompleto(); }

    /**
     * Puede publicar propiedades: quien pertenece a una inmobiliaria, quien eligió publicar y las cuentas
     * anteriores a esa opción. Publicar además exige la cuenta verificada (isVerificado()).
     */
    public boolean puedePublicar() {
        return inmobiliaria != null || !Boolean.FALSE.equals(publicador);
    }

    public Boolean getPublicador() { return publicador; }
    public void setPublicador(Boolean publicador) { this.publicador = publicador; }

    /** Tiene nombre, teléfono y documento (issue #71). */
    public boolean isPerfilCompleto() {
        return tieneTexto(nombre) && tieneTexto(telefono) && tieneTexto(documento);
    }

    private static boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    public boolean isEmailVerificado() { return emailVerificado; }
    public void setEmailVerificado(boolean emailVerificado) { this.emailVerificado = emailVerificado; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }

    public String getDescripcionPerfil() { return descripcionPerfil; }
    public void setDescripcionPerfil(String descripcionPerfil) { this.descripcionPerfil = descripcionPerfil; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public Inmobiliaria getInmobiliaria() { return inmobiliaria; }
    public void setInmobiliaria(Inmobiliaria inmobiliaria) { this.inmobiliaria = inmobiliaria; }

    public RolInmobiliaria getRolInmobiliaria() { return rolInmobiliaria; }
    public void setRolInmobiliaria(RolInmobiliaria rolInmobiliaria) { this.rolInmobiliaria = rolInmobiliaria; }

    /** Pertenece a la inmobiliaria con ese id (como administrador o agente). */
    public boolean esMiembroDe(Long inmobiliariaId) {
        return inmobiliaria != null && inmobiliariaId != null && inmobiliariaId.equals(inmobiliaria.getId());
    }

    /** Puede editar los datos de la inmobiliaria y gestionar sus miembros. */
    public boolean esAdministradorDe(Long inmobiliariaId) {
        return esMiembroDe(inmobiliariaId) && rolInmobiliaria == RolInmobiliaria.ADMINISTRADOR;
    }
}
