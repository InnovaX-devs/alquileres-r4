package app.controller.dto;

import app.model.Usuario;

public class UsuarioResponse {
    private Long id;
    private String nombre;
    private String email;
    private String telefono;
    private String documento;
    private String descripcionPerfil;
    private boolean verificado;      // email confirmado y perfil completo
    private boolean emailVerificado;  // issue #108
    private boolean perfilCompleto;   // nombre, teléfono y documento
    private String rol;
    private Long inmobiliariaId;       // null si no pertenece a ninguna
    private String rolInmobiliaria;    // ADMINISTRADOR | AGENTE; null si no pertenece a ninguna
    private boolean puedePublicar;     // false en las cuentas creadas solo para buscar

    public UsuarioResponse(Usuario usuario) {
        this.id = usuario.getId();
        this.nombre = usuario.getNombre();
        this.email = usuario.getEmail();
        this.telefono = usuario.getTelefono();
        this.documento = usuario.getDocumento();
        this.descripcionPerfil = usuario.getDescripcionPerfil();
        this.verificado = usuario.isVerificado();
        this.emailVerificado = usuario.isEmailVerificado();
        this.perfilCompleto = usuario.isPerfilCompleto();
        this.rol = usuario.getRol() != null ? usuario.getRol().name() : null;
        // Solo se lee el id: no hace falta cargar la inmobiliaria
        this.inmobiliariaId = usuario.getInmobiliaria() != null ? usuario.getInmobiliaria().getId() : null;
        this.rolInmobiliaria = usuario.getRolInmobiliaria() != null ? usuario.getRolInmobiliaria().name() : null;
        this.puedePublicar = usuario.puedePublicar();
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getTelefono() { return telefono; }
    public String getDocumento() { return documento; }
    public String getDescripcionPerfil() { return descripcionPerfil; }
    public boolean isVerificado() { return verificado; }
    public boolean isEmailVerificado() { return emailVerificado; }
    public boolean isPerfilCompleto() { return perfilCompleto; }
    public String getRol() { return rol; }
    public Long getInmobiliariaId() { return inmobiliariaId; }
    public String getRolInmobiliaria() { return rolInmobiliaria; }
    public boolean isPuedePublicar() { return puedePublicar; }
}