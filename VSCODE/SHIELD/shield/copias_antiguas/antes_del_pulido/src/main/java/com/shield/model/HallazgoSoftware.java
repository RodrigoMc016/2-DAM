package com.shield.model;

import java.util.List;

/** Resultado de analizar un programa del inventario. {@code error} es null si la consulta fue bien. */
public record HallazgoSoftware(String programa, String version, List<Vulnerabilidad> vulnerabilidades, String error) {

    public boolean hayGraves() {
        return vulnerabilidades.stream().anyMatch(v -> v.puntuacion() >= 7.0);
    }
}
