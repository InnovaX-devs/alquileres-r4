package app.controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Registro de usuario. Se valida también en el back: el front no es la única forma de llamar a la API. */
public class RegisterRequest {

    public static final int PASSWORD_MIN = 8;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no es válido")
    @Size(max = 255, message = "El email no puede superar los 255 caracteres")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = PASSWORD_MIN, max = 100, message = "La contraseña debe tener entre 8 y 100 caracteres")
    private String password;

    /** Si se registra para publicar propiedades; sin dato o false, la cuenta es para buscar. */
    private Boolean quierePublicar;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Boolean getQuierePublicar() { return quierePublicar; }
    public void setQuierePublicar(Boolean quierePublicar) { this.quierePublicar = quierePublicar; }
}
