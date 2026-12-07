package com.shield.services;

import com.shield.model.InformeMensual;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InformeTest {

    @Test
    @DisplayName("No se aceptan meses inválidos ni futuros")
    void validar() throws Exception {
        assertThrows(ServiceException.class, () -> InformeService.validar(2026, 0));
        assertThrows(ServiceException.class, () -> InformeService.validar(2026, 13));
        YearMonth futuro = YearMonth.now().plusMonths(1);
        assertThrows(ServiceException.class, () -> InformeService.validar(futuro.getYear(), futuro.getMonthValue()));
        InformeService.validar(YearMonth.now().getYear(), YearMonth.now().getMonthValue());
    }

    @Test
    @DisplayName("Los nombres de mes salen en español")
    void meses() {
        assertEquals("Enero", InformePdf.nombreMes(1));
        assertEquals("Diciembre", InformePdf.nombreMes(12));
    }

    @Test
    @DisplayName("El PDF generado tiene cabecera, tabla de referencias y fin de archivo válidos")
    void pdfValido() {
        Map<String, Integer> p = new LinkedHashMap<>();
        p.put("ALTA", 2);
        Map<String, Integer> t = new LinkedHashMap<>();
        t.put("TECNICA", 0);
        InformeMensual r = new InformeMensual(2026, 11, 2, 1, p, t, 0, 10, 1, 5, 1, List.of());
        byte[] pdf = InformePdf.generar(r, "Rodrigo Ñandú", "06/12/2026 10:00");
        String texto = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(texto.startsWith("%PDF-1.4"));
        assertTrue(texto.contains("xref"));
        assertTrue(texto.trim().endsWith("%%EOF"));
        assertTrue(texto.contains("Informe mensual de actividad"));
    }
}
