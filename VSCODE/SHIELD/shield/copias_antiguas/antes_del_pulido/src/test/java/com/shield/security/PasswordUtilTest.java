package com.shield.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    @DisplayName("Un hash recién creado se verifica con la misma contraseña")
    void hashYVerificar() {
        String h = PasswordUtil.hash("Shield2026");
        assertTrue(PasswordUtil.verificar("Shield2026", h));
    }

    @Test
    @DisplayName("Una contraseña distinta no se acepta")
    void contrasenaIncorrecta() {
        String h = PasswordUtil.hash("Shield2026");
        assertFalse(PasswordUtil.verificar("shield2026", h));
        assertFalse(PasswordUtil.verificar("", h));
    }

    @Test
    @DisplayName("Dos hashes de la misma contraseña son distintos (sal aleatoria)")
    void salAleatoria() {
        assertNotEquals(PasswordUtil.hash("igual"), PasswordUtil.hash("igual"));
    }

    @Test
    @DisplayName("El hash usa el formato PHC de Argon2id con los parámetros de OWASP")
    void formato() {
        String h = PasswordUtil.hash("x");
        assertTrue(h.startsWith("$argon2id$v=19$m=19456,t=2,p=1$"));
        assertEquals(6, h.split("\\$").length);
    }

    @Test
    @DisplayName("Entradas nulas o hashes mal formados no lanzan excepción")
    void entradasRaras() {
        assertFalse(PasswordUtil.verificar(null, "$argon2id$v=19$m=19456,t=2,p=1$aa$bb"));
        assertFalse(PasswordUtil.verificar("a", null));
        assertFalse(PasswordUtil.verificar("a", ""));
        assertFalse(PasswordUtil.verificar("a", "$argon2id$basura"));
    }

    @Test
    @DisplayName("Un hash de BCrypt o con parámetros débiles pide actualización; uno actual, no")
    void migracion() {
        assertTrue(PasswordUtil.necesitaActualizar("$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ0123"));
        assertTrue(PasswordUtil.necesitaActualizar("$argon2id$v=19$m=4096,t=1,p=1$c2FsdHNhbHRzYWx0$aGFzaA"));
        assertTrue(PasswordUtil.necesitaActualizar(null));
        assertFalse(PasswordUtil.necesitaActualizar(PasswordUtil.hash("nueva")));
    }
}
