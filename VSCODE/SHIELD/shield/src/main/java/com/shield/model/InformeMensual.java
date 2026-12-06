package com.shield.model;

import java.util.List;
import java.util.Map;

/** Cifras de un mes para el informe de actividad. */
public record InformeMensual(
        int anio, int mes,
        int incidenciasNuevas, int incidenciasResueltas,
        Map<String, Integer> porPrioridad, Map<String, Integer> porTipo,
        int alertasGeneradas, int accesosCorrectos, int accesosFallidos,
        int equiposTotales, int equiposEnReparacion,
        List<String[]> equiposConflictivos) {
}
