package app.controller.dto;

import java.time.Instant;

/**
 * Una conversación en la lista de "Mensajes".
 *
 * @param contraparte    con quién hablo: el interesado (si publico) o quien publica (la inmobiliaria o el dueño)
 * @param soyPublicador  si estoy del lado de quien publica
 * @param ultimoMensaje  el texto del último mensaje (para la vista previa); null si no hay
 * @param noLeidos       mensajes del otro lado que todavía no leí
 * @param bloqueada      nadie puede escribir
 * @param bloqueadaPorMi la bloqueó mi lado (solo mi lado puede desbloquearla)
 */
public record ConversacionResponse(
        Long id,
        Long propiedadId,
        String propiedadTitulo,
        String propiedadImagen,
        String contraparte,
        boolean soyPublicador,
        String ultimoMensaje,
        Instant ultimoMensajeEn,
        long noLeidos,
        boolean bloqueada,
        boolean bloqueadaPorMi
) {}
