package app.controller.dto;

import app.model.Mensaje;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class IniciarConversacionRequest {

    @NotNull(message = "Falta la propiedad")
    private Long propiedadId;

    @NotBlank(message = "Escribí un mensaje")
    @Size(max = Mensaje.LARGO_MAXIMO, message = "El mensaje no puede superar los 1000 caracteres")
    private String texto;

    public Long getPropiedadId() { return propiedadId; }
    public void setPropiedadId(Long propiedadId) { this.propiedadId = propiedadId; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
}
