package com.shield.utils;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExportarCsvTest {

    @Test
    void textoNormalNoCambia() {
        assertEquals("Portatil 01", ExportarCsv.escapar("Portatil 01"));
    }

    @Test
    void separadorYComillasSeProtegen() {
        assertEquals("\"a;b\"", ExportarCsv.escapar("a;b"));
        assertEquals("\"dijo \"\"hola\"\"\"", ExportarCsv.escapar("dijo \"hola\""));
    }

    @Test
    void saltoDeLineaSeProtege() {
        assertEquals("\"uno\ndos\"", ExportarCsv.escapar("uno\ndos"));
    }

    @Test
    void formulasSeNeutralizan() {
        assertEquals("'=CMD()", ExportarCsv.escapar("=CMD()"));
        assertEquals("'@usuario", ExportarCsv.escapar("@usuario"));
        assertEquals("'+34 600", ExportarCsv.escapar("+34 600"));
    }

    @Test
    void losNumerosNegativosNoSeTocan() {
        assertEquals("-5", ExportarCsv.escapar("-5"));
        assertEquals("3,5", ExportarCsv.escapar("3,5"));
    }

    @Test
    void nuloEsVacio() {
        assertEquals("", ExportarCsv.escapar(null));
    }

    @Test
    void lineaUneConPuntoYComa() {
        assertEquals("A;B;\"C;D\"\r\n", ExportarCsv.linea(Arrays.asList("A", "B", "C;D")));
    }
}
