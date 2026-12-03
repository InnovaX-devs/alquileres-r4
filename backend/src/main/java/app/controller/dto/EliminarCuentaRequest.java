package app.controller.dto;

import jakarta.validation.constraints.NotBlank;

/** Para eliminar la cuenta se pide la contraseña actual. */
public class EliminarCuentaRequest {

    @NotBlank(message = "Ingresá tu contraseña para confirmar")
    private String password;

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
