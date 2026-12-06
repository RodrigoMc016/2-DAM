package com.shield.model;

import java.time.LocalDateTime;

/** Equipo que tiene asignado ahora el usuario conectado (vista "Mi cuenta"). */
public record MiEquipo(String codigo, String tipo, String fabricante, String modelo,
                       String numeroSerie, LocalDateTime desde) {
}
