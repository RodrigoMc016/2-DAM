package com.shield.model;

/**
 * Una conversación de la lista del chat.
 * usuarioId == null significa el canal "General".
 * detalle es el rol del otro usuario (o la descripción del canal).
 */
public record Conversacion(Integer usuarioId, String nombre, String detalle, int noLeidos) {

    public boolean esGeneral() {
        return usuarioId == null;
    }
}
