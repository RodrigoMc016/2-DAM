package com.shield.model;

/** Programa instalado en un equipo (tabla software). */
public record Software(int id, int activoId, String nombre, String version) {
}
