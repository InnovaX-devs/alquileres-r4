package app.repository;

import app.model.Conversacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversacionRepository extends JpaRepository<Conversacion, Long> {

    Optional<Conversacion> findByPropiedadIdAndInteresadoId(Long propiedadId, Long interesadoId);

    /**
     * Conversaciones del usuario: como interesado, o como publicador de la propiedad (dueño particular
     * o miembro de su inmobiliaria). inmobiliariaId puede ser null. La más reciente primero.
     */
    @Query("""
            select c from Conversacion c
            join fetch c.propiedad p
            join fetch c.interesado
            left join p.usuario pu
            left join p.inmobiliaria pi
            where c.interesado.id = :usuarioId
               or (pi.id is null and pu.id = :usuarioId)
               or (pi.id is not null and pi.id = :inmobiliariaId)
            order by c.ultimoMensajeEn desc""")
    List<Conversacion> findDelUsuario(@Param("usuarioId") Long usuarioId, @Param("inmobiliariaId") Long inmobiliariaId);
}
