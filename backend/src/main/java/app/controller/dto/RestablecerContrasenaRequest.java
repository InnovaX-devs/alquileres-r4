package app.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RestablecerContrasenaRequest {

    @NotBlank(message = "El enlace no es válido")
    private String token;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = RegisterRequest.PASSWORD_MIN, max = 100, message = "La contraseña debe tener entre 8 y 100 caracteres")
    private String password;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
