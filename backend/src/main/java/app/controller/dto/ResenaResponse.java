package app.controller.dto;

import app.model.Resena;

import java.time.LocalDateTime;

/**
 * Reseña tal como se publica (issue #155). Del autor solo va el nombre de pila: nunca su email,
 * teléfono ni id.
 */
public record ResenaResponse(
        Long id,
        String nombreAutor,
        String coincideConFotos,
        Integer puntuacionPublicador,
        String comentario,
        LocalDateTime fecha,
        String respuesta,
        LocalDateTime fechaRespuesta
) {
    public static ResenaResponse from(Resena resena) {
        return new ResenaResponse(
                resena.getId(),
                resena.getNombreAutor(),
                resena.getCoincideConFotos().name(),
                resena.getPuntuacionPublicador(),
                resena.getComentario(),
                resena.getFecha(),
                resena.getRespuesta(),
                resena.getFechaRespuesta());
    }
}
