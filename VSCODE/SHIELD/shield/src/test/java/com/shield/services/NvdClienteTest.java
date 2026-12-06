package com.shield.services;

import com.shield.model.Vulnerabilidad;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NvdClienteTest {

    private static String cve(String id, String texto, String metricas) {
        return "{\"cve\":{\"id\":\"" + id + "\",\"descriptions\":[{\"lang\":\"en\",\"value\":\"" + texto + "\"}],\"metrics\":" + metricas + "}}";
    }

    private static final String V31_9 = "{\"cvssMetricV31\":[{\"cvssData\":{\"baseScore\":9.8,\"baseSeverity\":\"CRITICAL\"}}]}";
    private static final String V31_5 = "{\"cvssMetricV31\":[{\"cvssData\":{\"baseScore\":5.3,\"baseSeverity\":\"MEDIUM\"}}]}";
    private static final String V2_7 = "{\"cvssMetricV2\":[{\"baseSeverity\":\"HIGH\",\"cvssData\":{\"baseScore\":7.5}}]}";

    @Test
    @DisplayName("Ordena de más a menos grave y lee la puntuación CVSS")
    void ordena() throws Exception {
        String json = "{\"vulnerabilities\":[" + cve("CVE-1", "Flaw in Google Chrome", V31_5) + ","
                + cve("CVE-2", "RCE in Google Chrome", V31_9) + "]}";
        List<Vulnerabilidad> r = NvdCliente.parsear(json, "Google Chrome");
        assertEquals(2, r.size());
        assertEquals("CVE-2", r.get(0).cve());
        assertEquals(9.8, r.get(0).puntuacion());
        assertEquals("CRITICAL", r.get(0).severidad());
    }

    @Test
    @DisplayName("Descarta resultados cuya descripción no menciona el programa")
    void filtraPorNombre() throws Exception {
        String json = "{\"vulnerabilities\":[" + cve("CVE-1", "Bug in Firefox", V31_9) + "]}";
        assertTrue(NvdCliente.parsear(json, "Google Chrome").isEmpty());
    }

    @Test
    @DisplayName("Usa CVSS 2.0 si no hay 3.x y el programa sin métricas queda con puntuación 0")
    void metricasAntiguas() throws Exception {
        String json = "{\"vulnerabilities\":[" + cve("CVE-1", "Old bug in Putty", V2_7) + ","
                + cve("CVE-2", "New bug in Putty", "{}") + "]}";
        List<Vulnerabilidad> r = NvdCliente.parsear(json, "Putty");
        assertEquals(7.5, r.get(0).puntuacion());
        assertEquals(0.0, r.get(1).puntuacion());
        assertEquals("DESCONOCIDA", r.get(1).severidad());
    }

    @Test
    @DisplayName("Devuelve como máximo cinco resultados")
    void limite() throws Exception {
        StringBuilder sb = new StringBuilder("{\"vulnerabilities\":[");
        for (int i = 0; i < 8; i++) {
            sb.append(i > 0 ? "," : "").append(cve("CVE-" + i, "Bug in Zoom", V31_5));
        }
        assertEquals(5, NvdCliente.parsear(sb.append("]}").toString(), "Zoom").size());
    }

    @Test
    @DisplayName("Sin vulnerabilidades devuelve lista vacía y un JSON roto lanza ServiceException")
    void casosLimite() throws Exception {
        assertTrue(NvdCliente.parsear("{\"totalResults\":0}", "Zoom").isEmpty());
        assertThrows(ServiceException.class, () -> NvdCliente.parsear("esto no es json", "Zoom"));
    }
}
