package com.shield.services;

import com.shield.model.HallazgoSoftware;
import com.shield.model.Vulnerabilidad;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VulnerabilidadServiceTest {

    private static Vulnerabilidad v(String id, double p) {
        return new Vulnerabilidad(id, p, "X", "d");
    }

    @Test
    @DisplayName("No hay alerta si todo está por debajo de 7,0")
    void sinAlerta() {
        HallazgoSoftware h = new HallazgoSoftware("Zoom", "5.1", List.of(v("CVE-1", 6.9)), null);
        assertNull(VulnerabilidadService.describirAlerta("PC-001", h));
    }

    @Test
    @DisplayName("Entre 7,0 y 8,9 la alerta es ALTA y menciona la peor vulnerabilidad")
    void alertaAlta() {
        HallazgoSoftware h = new HallazgoSoftware("Zoom", "5.1", List.of(v("CVE-2", 7.5), v("CVE-3", 7.1)), null);
        String[] a = VulnerabilidadService.describirAlerta("PC-001", h);
        assertEquals("ALTA", a[1]);
        assertTrue(a[0].contains("PC-001") && a[0].contains("Zoom 5.1") && a[0].contains("CVE-2") && a[0].contains("y 1 más"));
    }

    @Test
    @DisplayName("Con 9,0 o más la alerta es CRITICA")
    void alertaCritica() {
        HallazgoSoftware h = new HallazgoSoftware("Putty", null, List.of(v("CVE-9", 9.8)), null);
        String[] a = VulnerabilidadService.describirAlerta("SRV-1", h);
        assertEquals("CRITICA", a[1]);
        assertTrue(!a[0].contains("null"));
    }

    @Test
    @DisplayName("hayGraves distingue hallazgos graves de los que no lo son")
    void hayGraves() {
        assertTrue(new HallazgoSoftware("a", "1", List.of(v("c", 7.0)), null).hayGraves());
        assertTrue(!new HallazgoSoftware("a", "1", List.of(v("c", 3.0)), null).hayGraves());
    }
}
