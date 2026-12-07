package com.shield.services;

import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Prioridad;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Plazos de resolución (SLA) según la prioridad: crítica 4 h, alta 24 h, media 72 h, baja 7 días.
 * Se cuentan desde que se crea la incidencia y solo corren mientras no esté resuelta ni cerrada.
 */
public final class Sla {

    private Sla() {
    }

    public static Duration plazo(Prioridad prioridad) {
        switch (prioridad) {
            case CRITICA:
                return Duration.ofHours(4);
            case ALTA:
                return Duration.ofHours(24);
            case MEDIA:
                return Duration.ofHours(72);
            default:
                return Duration.ofDays(7);
        }
    }

    public static boolean abierta(Incidencia i) {
        return i.getEstado() != EstadoIncidencia.RESUELTA && i.getEstado() != EstadoIncidencia.CERRADA;
    }

    public static LocalDateTime vencimiento(Incidencia i) {
        return i.getFechaCreacion().plus(plazo(i.getPrioridad()));
    }

    /** Abierta y con el plazo ya superado. */
    public static boolean vencida(Incidencia i, LocalDateTime ahora) {
        return abierta(i) && i.getFechaCreacion() != null && ahora.isAfter(vencimiento(i));
    }

    /** Abierta, dentro de plazo, pero con menos de la cuarta parte del tiempo por delante. */
    public static boolean pronto(Incidencia i, LocalDateTime ahora) {
        if (!abierta(i) || i.getFechaCreacion() == null || vencida(i, ahora)) {
            return false;
        }
        Duration queda = Duration.between(ahora, vencimiento(i));
        return queda.compareTo(plazo(i.getPrioridad()).dividedBy(4)) <= 0;
    }

    /** Texto para la tabla: "Vence en 3 h", "Vencida hace 2 d"... (vacío si ya está resuelta o cerrada). */
    public static String texto(Incidencia i, LocalDateTime ahora) {
        if (!abierta(i) || i.getFechaCreacion() == null) {
            return "";
        }
        Duration diferencia = Duration.between(ahora, vencimiento(i));
        String cantidad = humano(diferencia.abs());
        return diferencia.isNegative() ? "Vencida hace " + cantidad : "Vence en " + cantidad;
    }

    static String humano(Duration d) {
        long dias = d.toDays();
        long horas = d.toHours();
        if (dias >= 2) {
            return dias + " d";
        }
        if (horas >= 1) {
            return horas + " h";
        }
        return Math.max(1, d.toMinutes()) + " min";
    }
}
