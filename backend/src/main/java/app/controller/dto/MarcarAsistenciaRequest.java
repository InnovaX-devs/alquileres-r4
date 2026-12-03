package app.controller.dto;

import app.model.Asistencia;
import jakarta.validation.constraints.NotNull;

public class MarcarAsistenciaRequest {

    @NotNull(message = "Indicá si se presentó o no")
    private Asistencia asistencia;

    public Asistencia getAsistencia() { return asistencia; }
    public void setAsistencia(Asistencia asistencia) { this.asistencia = asistencia; }
}
