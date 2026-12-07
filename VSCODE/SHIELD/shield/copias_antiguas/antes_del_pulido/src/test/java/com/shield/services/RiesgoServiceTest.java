package com.shield.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RiesgoServiceTest {

    @Test
    @DisplayName("Los umbrales del nivel de riesgo son 4 y 10")
    void umbrales() {
        assertEquals("BAJA", RiesgoService.nivel(0));
        assertEquals("BAJA", RiesgoService.nivel(3));
        assertEquals("MEDIA", RiesgoService.nivel(4));
        assertEquals("MEDIA", RiesgoService.nivel(9));
        assertEquals("ALTA", RiesgoService.nivel(10));
        assertEquals("ALTA", RiesgoService.nivel(100));
    }
}
