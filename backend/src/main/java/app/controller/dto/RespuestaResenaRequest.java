package app.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body de POST /resenas/{id}/respuesta (issue #155). */
public class RespuestaResenaRequest {

    @NotBlank(message = "La respuesta no puede estar vacía")
    @Size(max = 500, message = "La respuesta no puede superar los 500 caracteres")
    private String respuesta;

    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
}
