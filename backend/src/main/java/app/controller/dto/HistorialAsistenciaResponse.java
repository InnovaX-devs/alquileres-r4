package app.controller.dto;

import java.time.LocalDateTime;

/**
 * Historial de asistencia a visitas de un usuario.
 *
 * @param presentes      visitas a las que fue (marcadas por los publicadores)
 * @param ausencias      visitas a las que no fue
 * @param bloqueadoHasta hasta cuándo no puede pedir visitas nuevas; null si puede (solo se le muestra a él)
 */
public record HistorialAsistenciaResponse(long presentes, long ausencias, LocalDateTime bloqueadoHasta) {

    public static HistorialAsistenciaResponse vacio() {
        return new HistorialAsistenciaResponse(0, 0, null);
    }
}
