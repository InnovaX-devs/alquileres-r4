package app.repository;

import app.model.Propiedad;
import app.model.SolicitudVisita;
import app.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface SolicitudVisitaRepository extends JpaRepository<SolicitudVisita, Long> {
    boolean existsByUsuarioAndPropiedad(Usuario usuario, Propiedad propiedad);

    /** Solicitud vigente (no cancelada) del usuario para la propiedad: después de cancelar se puede pedir otra. */
    boolean existsByUsuarioAndPropiedadAndCanceladaEnIsNull(Usuario usuario, Propiedad propiedad);

    /** Solicitudes realizadas por el usuario, de la más reciente a la más antigua (issue #56). */
    @Query("""
            select s from SolicitudVisita s
            join fetch s.propiedad
            join fetch s.usuario u
            where u.id = :usuarioId
            order by s.fechaSolicitud desc""")
    List<SolicitudVisita> findRealizadasPorUsuario(@Param("usuarioId") Long usuarioId);

    /** Solicitudes sobre propiedades que el usuario publicó como particular (issue #57). */
    @Query("""
            select s from SolicitudVisita s
            join fetch s.propiedad p
            join fetch s.usuario
            left join p.usuario pu
            where pu.id = :usuarioId and p.inmobiliaria is null
            order by s.fechaSolicitud desc""")
    List<SolicitudVisita> findRecibidasPorUsuario(@Param("usuarioId") Long usuarioId);

    /**
     * Solicitudes sobre propiedades que el usuario publicó como particular o que son de su inmobiliaria
     * (issue #57; mismo criterio que Propiedad#esPublicadaPor).
     */
    @Query("""
            select s from SolicitudVisita s
            join fetch s.propiedad p
            join fetch s.usuario
            left join p.usuario pu
            left join p.inmobiliaria pi
            where (pi.id is null and pu.id = :usuarioId) or pi.id = :inmobiliariaId
            order by s.fechaSolicitud desc""")
    List<SolicitudVisita> findRecibidasPorUsuarioOInmobiliaria(@Param("usuarioId") Long usuarioId,
                                                               @Param("inmobiliariaId") Long inmobiliariaId);

    /** Ausencias de un usuario marcadas desde {@code desde}, la más reciente primero. */
    @Query("""
            select v.asistenciaMarcadaEn from SolicitudVisita v
            where v.usuario.id = :usuarioId and v.asistencia = app.model.Asistencia.AUSENTE
              and v.asistenciaMarcadaEn >= :desde
            order by v.asistenciaMarcadaEn desc""")
    List<java.time.LocalDateTime> findAusenciasDesde(@Param("usuarioId") Long usuarioId,
                                                     @Param("desde") java.time.LocalDateTime desde);

    /** Asistencias marcadas por usuario: filas [usuarioId, asistencia, cantidad]. */
    @Query("""
            select v.usuario.id, v.asistencia, count(v) from SolicitudVisita v
            where v.usuario.id in :usuarioIds and v.asistencia is not null
            group by v.usuario.id, v.asistencia""")
    List<Object[]> contarAsistencias(@Param("usuarioIds") java.util.Collection<Long> usuarioIds);

    /**
     * Visitas aceptadas cuya fecha cayó entre {@code desde} y {@code hasta}, sin reseña y sin
     * recordatorio enviado: a quién mandarle el email para que cuente cómo le fue.
     */
    @Query("""
            select v from SolicitudVisita v
            join fetch v.usuario
            join fetch v.propiedad
            where v.estado = app.model.EstadoSolicitud.ACEPTADA
              and v.canceladaEn is null
              and v.recordatorioResenaEnviado = false
              and v.fechaPropuesta >= :desde and v.fechaPropuesta < :hasta
              and not exists (select r.id from Resena r where r.visita = v)""")
    List<SolicitudVisita> findParaRecordarResena(@Param("desde") java.time.LocalDateTime desde,
                                                 @Param("hasta") java.time.LocalDateTime hasta);

    /**
     * Al eliminar la cuenta: se borran sus pedidos de visita, menos los que tienen reseña (la reseña
     * queda publicada, a nombre de "Usuario").
     */
    @Transactional
    @Modifying
    @Query("""
            delete from SolicitudVisita s
            where s.usuario.id = :usuarioId
              and not exists (select r.id from Resena r where r.visita = s)""")
    int deleteSinResenaDelUsuario(@Param("usuarioId") Long usuarioId);

    /** Al eliminar una propiedad se borran sus pedidos de visita. */
    @Transactional
    @Modifying
    @Query("delete from SolicitudVisita s where s.propiedad.id = :propiedadId")
    int deleteByPropiedadId(@Param("propiedadId") Long propiedadId);
}
