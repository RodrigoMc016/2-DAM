package com.shield.model;

import java.time.LocalDateTime;

/**
 * Una conversación de la lista del chat.
 * usuarioId == null significa el canal "General".
 * detalle: rol del otro usuario, o "N en línea" en el canal General.
 * ultimaConexion solo se rellena cuando el usuario NO está en línea.
 */
public record Conversacion(Integer usuarioId, String nombre, String detalle, int noLeidos,
                           boolean enLinea, LocalDateTime ultimaConexion) {

    public boolean esGeneral() {
        return usuarioId == null;
    }
}
