package app.controller.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body de PATCH /propiedades/{id}/plazas: cuántas plazas libres tiene la residencia (issue #149). */
public class ActualizarPlazasRequest {

    @NotNull(message = "Las plazas disponibles son obligatorias")
    @Min(value = 0, message = "Las plazas disponibles no pueden ser negativas")
    private Integer plazasDisponibles;

    public Integer getPlazasDisponibles() { return plazasDisponibles; }
    public void setPlazasDisponibles(Integer plazasDisponibles) { this.plazasDisponibles = plazasDisponibles; }
}
