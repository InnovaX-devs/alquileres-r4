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

    /** Reseñas visibles de todas las propiedades de una inmobiliaria (perfil público). */
    @Query("""
            select r from Resena r
            join fetch r.visita v
            join fetch v.usuario
            join fetch v.propiedad p
            where p.inmobiliaria.id = :inmobiliariaId and r.oculta = false
            order by r.fecha desc""")
    List<Resena> findVisiblesDeInmobiliaria(@Param("inmobiliariaId") Long inmobiliariaId);

    /** Reseñas escritas por el usuario, incluidas las ocultas (issue #156). */
    @Query("""
            select r from Resena r
            join fetch r.visita v
            join fetch v.usuario u
            join fetch v.propiedad
            where u.id = :usuarioId
            order by r.fecha desc""")
    List<Resena> findEscritasPor(@Param("usuarioId") Long usuarioId);

    /**
     * Reseñas visibles de las propiedades que el usuario publicó como particular o que son de su
     * inmobiliaria (issue #156; mismo criterio que Propiedad#esPublicadaPor). inmobiliariaId puede ser null.
     */
    @Query("""
            select r from Resena r
            join fetch r.visita v
            join fetch v.usuario
            join fetch v.propiedad p
            left join p.usuario pu
            left join p.inmobiliaria pi
            where r.oculta = false
              and ((pi.id is null and pu.id = :usuarioId) or pi.id = :inmobiliariaId)
            order by r.fecha desc""")
    List<Resena> findRecibidasPor(@Param("usuarioId") Long usuarioId, @Param("inmobiliariaId") Long inmobiliariaId);
}
