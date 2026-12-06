package com.shield.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CategoriaAuditoriaTest {

    @Test
    @DisplayName("Cada acción cae en su categoría")
    void categorias() {
        assertEquals(CategoriaAuditoria.ACCESO, CategoriaAuditoria.de("LOGIN"));
        assertEquals(CategoriaAuditoria.FALLIDO, CategoriaAuditoria.de("LOGIN_FALLIDO"));
        assertEquals(CategoriaAuditoria.USUARIOS, CategoriaAuditoria.de("CREATE_USER"));
        assertEquals(CategoriaAuditoria.USUARIOS, CategoriaAuditoria.de("CHANGE_OWN_PASSWORD"));
        assertEquals(CategoriaAuditoria.ACTIVOS, CategoriaAuditoria.de("SCAN_ASSET_SOFTWARE"));
        assertEquals(CategoriaAuditoria.INCIDENCIAS, CategoriaAuditoria.de("COMMENT_INCIDENT"));
        assertEquals(CategoriaAuditoria.ALERTAS, CategoriaAuditoria.de("ALERT_STATUS"));
        assertEquals(CategoriaAuditoria.OTROS, CategoriaAuditoria.de(null));
    }

    @Test
    @DisplayName("Las acciones conocidas tienen texto legible y las desconocidas se limpian")
    void textos() {
        assertEquals("Acceso fallido", CategoriaAuditoria.texto("LOGIN_FALLIDO"));
        assertEquals("Análisis de vulnerabilidades", CategoriaAuditoria.texto("SCAN_ASSET_SOFTWARE"));
        assertEquals("accion rara", CategoriaAuditoria.texto("ACCION_RARA"));
    }
}
