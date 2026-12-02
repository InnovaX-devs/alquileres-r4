package app.repository;

import app.model.Resena;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResenaRepository extends JpaRepository<Resena, Long> {

    boolean existsByVisitaId(Long visitaId);

    /** Reseñas visibles (no ocultas) de una propiedad, de la más reciente a la más antigua (issue #155). */
    @Query("""
            select r from Resena r
            join fetch r.visita v
            join fetch v.usuario
            where v.propiedad.id = :propiedadId and r.oculta = false
            order by r.fecha desc""")
    List<Resena> findVisiblesDePropiedad(@Param("propiedadId") Long propiedadId);

    /** Reseñas visibles con al menos una denuncia sin revisar: la lista de los administradores (issue #155). */
    @Query("""
            select r from Resena r
            join fetch r.visita v
            join fetch v.usuario
            join fetch v.propiedad
            where r.oculta = false
              and exists (select d.id from DenunciaResena d
                          where d.resena = r and d.estado = app.model.EstadoDenuncia.PENDIENTE)
            order by r.fecha desc""")
    List<Resena> findConDenunciasPendientes();
}
