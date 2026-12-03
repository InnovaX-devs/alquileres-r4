package app.controller.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Perfil público de una inmobiliaria: GET /inmobiliarias/{id}/perfil.
 *
 * @param promedio        promedio de la puntuación del publicador en las reseñas visibles de todas sus
 *                        propiedades, con un decimal; null si no tiene reseñas
 * @param cantidadResenas cuántas reseñas visibles tiene
 * @param contacto        email y teléfono: solo para usuarios verificados (misma regla que en el detalle)
 * @param propiedades     sus propiedades disponibles
 * @param resenas         sus últimas reseñas visibles
 */
public record PerfilInmobiliariaResponse(
        Long id,
        String nombre,
        String logoUrl,
        boolean verificada,
        LocalDate desde,
        Double promedio,
        int cantidadResenas,
        ContactoPublicadorResponse contacto,
        List<PropiedadDetalleResponse> propiedades,
        List<ResenaResponse> resenas
) {}
