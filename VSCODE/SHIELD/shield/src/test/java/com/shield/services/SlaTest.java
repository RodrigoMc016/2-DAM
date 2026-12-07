package com.shield.services;

import com.shield.model.EstadoIncidencia;
import com.shield.model.Incidencia;
import com.shield.model.Prioridad;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlaTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 12, 1, 9, 0);

    private Incidencia incidencia(Prioridad p, EstadoIncidencia e) {
        Incidencia i = new Incidencia();
        i.setPrioridad(p);
        i.setEstado(e);
        i.setFechaCreacion(BASE);
        return i;
    }

    @Test
    void plazosPorPrioridad() {
        assertEquals(Duration.ofHours(4), Sla.plazo(Prioridad.CRITICA));
        assertEquals(Duration.ofHours(24), Sla.plazo(Prioridad.ALTA));
        assertEquals(Duration.ofHours(72), Sla.plazo(Prioridad.MEDIA));
        assertEquals(Duration.ofDays(7), Sla.plazo(Prioridad.BAJA));
    }

    @Test
    void criticaVenceALas4Horas() {
        Incidencia i = incidencia(Prioridad.CRITICA, EstadoIncidencia.NUEVA);
        assertFalse(Sla.vencida(i, BASE.plusHours(3)));
        assertTrue(Sla.vencida(i, BASE.plusHours(5)));
    }

    @Test
    void resueltasYCerradasNuncaVencen() {
        assertFalse(Sla.vencida(incidencia(Prioridad.CRITICA, EstadoIncidencia.RESUELTA), BASE.plusDays(30)));
        assertFalse(Sla.vencida(incidencia(Prioridad.CRITICA, EstadoIncidencia.CERRADA), BASE.plusDays(30)));
        assertEquals("", Sla.texto(incidencia(Prioridad.ALTA, EstadoIncidencia.CERRADA), BASE.plusDays(30)));
    }

    @Test
    void avisoDeProntoEnElUltimoCuarto() {
        Incidencia i = incidencia(Prioridad.ALTA, EstadoIncidencia.ASIGNADA); // 24 h
        assertFalse(Sla.pronto(i, BASE.plusHours(10)));
        assertTrue(Sla.pronto(i, BASE.plusHours(20)));
        assertFalse(Sla.pronto(i, BASE.plusHours(30))); // ya vencida
    }

    @Test
    void textosLegibles() {
        Incidencia i = incidencia(Prioridad.ALTA, EstadoIncidencia.NUEVA);
        assertEquals("Vence en 4 h", Sla.texto(i, BASE.plusHours(20)));
        assertEquals("Vencida hace 6 h", Sla.texto(i, BASE.plusHours(30)));
        assertEquals("Vence en 30 min", Sla.texto(i, BASE.plusHours(23).plusMinutes(30)));
        Incidencia baja = incidencia(Prioridad.BAJA, EstadoIncidencia.NUEVA);
        assertEquals("Vencida hace 3 d", Sla.texto(baja, BASE.plusDays(10)));
    }
}
