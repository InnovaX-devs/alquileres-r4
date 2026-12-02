package app.controller.dto;

import app.model.DenunciaResena;
import app.model.Resena;

import java.time.LocalDateTime;
import java.util.List;

/** Una reseña con sus denuncias pendientes, para la lista de los administradores (issue #155). */
public record ResenaDenunciadaResponse(
        ResenaResponse resena,
        Long propiedadId,
        String tituloPropiedad,
        List<Denuncia> denuncias
) {
    public record Denuncia(Long id, Long denuncianteId, String motivo, LocalDateTime fecha) {
        static Denuncia from(DenunciaResena d) {
            return new Denuncia(d.getId(), d.getUsuario().getId(), d.getMotivo(), d.getFecha());
        }
    }

    public static ResenaDenunciadaResponse from(Resena resena, List<DenunciaResena> denuncias) {
        return new ResenaDenunciadaResponse(
                ResenaResponse.from(resena),
                resena.getPropiedad().getId(),
                resena.getPropiedad().getTitulo(),
                denuncias.stream().map(Denuncia::from).toList());
    }
}
