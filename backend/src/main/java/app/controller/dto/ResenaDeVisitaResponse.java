package app.controller.dto;

import app.model.Resena;

/**
 * Reseña junto con la visita y la propiedad a la que corresponde (issue #156): para que el front la
 * ubique en "Mis solicitudes" y en "Visitas recibidas".
 */
public record ResenaDeVisitaResponse(Long visitaId, Long propiedadId, String tituloPropiedad, ResenaResponse resena) {

    public static ResenaDeVisitaResponse from(Resena resena) {
        return new ResenaDeVisitaResponse(
                resena.getVisita().getId(),
                resena.getPropiedad().getId(),
                resena.getPropiedad().getTitulo(),
                ResenaResponse.from(resena));
    }
}
