package app.controller.dto;

import java.util.List;

/**
 * Respuesta de GET /propiedades/{id}/resenas (issue #155): las reseñas visibles con el promedio de la
 * puntuación del publicador (redondeado a un decimal; null si no hay reseñas) y la cantidad.
 */
public record ResenasPropiedadResponse(Double promedio, int cantidad, List<ResenaResponse> resenas) {

    public static ResenasPropiedadResponse de(List<ResenaResponse> resenas) {
        Double promedio = resenas.isEmpty() ? null : Math.round(resenas.stream()
                .mapToInt(ResenaResponse::puntuacionPublicador)
                .average()
                .orElse(0) * 10) / 10.0;
        return new ResenasPropiedadResponse(promedio, resenas.size(), resenas);
    }
}
