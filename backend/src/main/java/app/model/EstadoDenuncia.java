package app.model;

/** Estado de una denuncia sobre una reseña (issue #155). */
public enum EstadoDenuncia {
    /** Todavía no la revisó un administrador: la reseña aparece en la lista de denunciadas. */
    PENDIENTE,
    /** Un administrador ocultó la reseña. */
    ACEPTADA,
    /** Un administrador revisó la reseña y la dejó publicada. */
    DESESTIMADA
}
