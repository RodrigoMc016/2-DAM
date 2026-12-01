package com.shield.model;

import java.time.LocalDateTime;

/** Un mensaje del chat. */
public record MensajeChat(int id, int emisorId, String emisorNombre, String contenido, LocalDateTime fecha) {
}
