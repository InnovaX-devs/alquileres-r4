package app.controller.dto;

/** Cuerpo de POST /auth/confirmar-email (issue #108). */
public class ConfirmarEmailRequest {
    private String token;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
