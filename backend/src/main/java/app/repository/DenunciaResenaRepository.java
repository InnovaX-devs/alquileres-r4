package app.repository;

import app.model.DenunciaResena;
import app.model.EstadoDenuncia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface DenunciaResenaRepository extends JpaRepository<DenunciaResena, Long> {

    boolean existsByResenaIdAndUsuarioId(Long resenaId, Long usuarioId);

    /** Denuncias pendientes de esas reseñas, de la más antigua a la más reciente. */
    @Query("""
            select d from DenunciaResena d
            where d.resena.id in :resenaIds and d.estado = app.model.EstadoDenuncia.PENDIENTE
            order by d.fecha asc""")
    List<DenunciaResena> findPendientesDe(@Param("resenaIds") Collection<Long> resenaIds);

    /** Cierra las denuncias pendientes de una reseña con el estado indicado. Devuelve cuántas cerró. */
    @Modifying
    @Query("""
            update DenunciaResena d set d.estado = :nuevoEstado
            where d.resena.id = :resenaId and d.estado = app.model.EstadoDenuncia.PENDIENTE""")
    int cerrarPendientes(@Param("resenaId") Long resenaId, @Param("nuevoEstado") EstadoDenuncia nuevoEstado);
}
