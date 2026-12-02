package app.controller.dto;

import app.model.CoincidenciaFotos;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body de POST /visitas/{id}/resena (issue #155). */
public class ResenaRequest {

    @NotNull(message = "Indicá si la propiedad coincidía con las fotos (SI, EN_PARTE o NO)")
    private CoincidenciaFotos coincideConFotos;

    @NotNull(message = "La puntuación del publicador es obligatoria")
    @Min(value = 1, message = "La puntuación del publicador va de 1 a 5")
    @Max(value = 5, message = "La puntuación del publicador va de 1 a 5")
    private Integer puntuacionPublicador;

    @Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    private String comentario;

    public CoincidenciaFotos getCoincideConFotos() { return coincideConFotos; }
    public void setCoincideConFotos(CoincidenciaFotos coincideConFotos) { this.coincideConFotos = coincideConFotos; }

    public Integer getPuntuacionPublicador() { return puntuacionPublicador; }
    public void setPuntuacionPublicador(Integer puntuacionPublicador) { this.puntuacionPublicador = puntuacionPublicador; }

    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }
}
