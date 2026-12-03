package app.controller.dto;

import java.time.Instant;

/**
 * Un mensaje del chat.
 *
 * @param mio        lo escribió mi lado de la conversación (yo o, si publico con una inmobiliaria, un compañero)
 * @param autor      nombre de pila de quien lo escribió
 */
public record MensajeResponse(Long id, String texto, Instant enviadoEn, boolean mio, String autor) {}
