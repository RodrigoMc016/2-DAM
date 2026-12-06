package com.shield.model;

import java.time.LocalDateTime;

/** Mensaje dentro de una incidencia (tabla mensajes). */
public record Comentario(int id, int autorId, String autor, String contenido, LocalDateTime fecha) {
}
