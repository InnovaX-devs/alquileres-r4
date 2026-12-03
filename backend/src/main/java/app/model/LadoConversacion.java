package app.model;

/** Los dos lados de una conversación. */
public enum LadoConversacion {
    INTERESADO,
    PUBLICADOR;

    public LadoConversacion otro() {
        return this == INTERESADO ? PUBLICADOR : INTERESADO;
    }
}
