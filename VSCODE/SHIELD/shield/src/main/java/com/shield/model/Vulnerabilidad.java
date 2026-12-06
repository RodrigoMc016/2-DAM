package com.shield.model;

/** Vulnerabilidad conocida (CVE) que puede afectar a un programa. */
public record Vulnerabilidad(String cve, double puntuacion, String severidad, String descripcion) {
}
