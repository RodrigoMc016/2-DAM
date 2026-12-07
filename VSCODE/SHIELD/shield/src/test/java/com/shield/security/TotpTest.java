package com.shield.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Vectores de prueba oficiales del RFC 6238 (clave "12345678901234567890", SHA-1). */
class TotpTest {

    private static final byte[] CLAVE = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
    private static final String SECRETO = Totp.codificarBase32(CLAVE);

    @Test
    void base32DeLaClaveDelRfc() {
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", SECRETO);
    }

    @Test
    void base32VuelveAlOriginal() {
        assertEquals("12345678901234567890", new String(Totp.decodificarBase32(SECRETO), StandardCharsets.US_ASCII));
    }

    @Test
    void codigosDeOchoCifrasDelRfc() {
        assertEquals("94287082", Totp.codigo(CLAVE, 59 / 30, 8));
        assertEquals("07081804", Totp.codigo(CLAVE, 1111111109L / 30, 8));
        assertEquals("89005924", Totp.codigo(CLAVE, 1234567890L / 30, 8));
    }

    @Test
    void codigosDeSeisCifras() {
        assertEquals("287082", Totp.codigo(SECRETO, 59));
        assertEquals("081804", Totp.codigo(SECRETO, 1111111109L));
        assertEquals("005924", Totp.codigo(SECRETO, 1234567890L));
    }

    @Test
    void verificaConUnPeriodoDeMargen() {
        assertTrue(Totp.verificar(SECRETO, "287082", 59));
        assertTrue(Totp.verificar(SECRETO, "287 082", 59 + 30));
        assertTrue(Totp.verificar(SECRETO, "287082", 59 - 30));
        assertFalse(Totp.verificar(SECRETO, "287082", 59 + 120));
    }

    @Test
    void rechazaCodigosMalFormados() {
        assertFalse(Totp.verificar(SECRETO, "12345", 59));
        assertFalse(Totp.verificar(SECRETO, "abcdef", 59));
        assertFalse(Totp.verificar(SECRETO, null, 59));
        assertFalse(Totp.verificar(null, "287082", 59));
    }

    @Test
    void secretoGeneradoTieneLongitudYAlfabetoCorrectos() {
        String s = Totp.generarSecreto();
        assertEquals(32, s.length());
        assertTrue(s.matches("[A-Z2-7]+"));
    }

    @Test
    void uriContieneLoNecesario() {
        String u = Totp.uri("ana lopez", "ABC");
        assertTrue(u.startsWith("otpauth://totp/Shield:ana%20lopez?secret=ABC"));
        assertTrue(u.contains("issuer=Shield"));
    }
}
