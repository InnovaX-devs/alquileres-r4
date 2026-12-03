package app.repository;

import app.model.LadoConversacion;
import app.model.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    /** Mensajes de la conversación con id mayor a despuesDe (0 = todos), en orden. */
    @Query("""
            select m from Mensaje m join fetch m.autor
            where m.conversacion.id = :conversacionId and m.id > :despuesDe
            order by m.id asc""")
    List<Mensaje> findDesde(@Param("conversacionId") Long conversacionId, @Param("despuesDe") Long despuesDe);

    Optional<Mensaje> findFirstByConversacionIdOrderByIdDesc(Long conversacionId);

    // No leídos de una conversación: mensajes del otro lado posteriores a lo que leyó. Son dos métodos
    // porque un parámetro null en "(:hasta is null or ...)" falla con PostgreSQL.

    long countByConversacionIdAndLado(Long conversacionId, LadoConversacion lado);

    long countByConversacionIdAndLadoAndEnviadoEnAfter(Long conversacionId, LadoConversacion lado, Instant hasta);
}
