package com.shield.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Códigos de un solo uso de 6 cifras que cambian cada 30 segundos (RFC 6238, "TOTP"),
 * compatibles con Google Authenticator, Microsoft Authenticator, Aegis, etc.
 * Todo se calcula con las clases estándar de Java, sin librerías externas.
 */
public final class Totp {

    public static final int DIGITOS = 6;
    public static final int SEGUNDOS_POR_CODIGO = 30;

    private static final String ALFABETO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Totp() {
    }

    /** Clave nueva de 160 bits en Base32 (la que se muestra al usuario y se guarda). */
    public static String generarSecreto() {
        byte[] bytes = new byte[20];
        ALEATORIO.nextBytes(bytes);
        return codificarBase32(bytes);
    }

    /** Código que corresponde a un instante (segundos desde 1970). */
    public static String codigo(String secreto, long segundosUnix) {
        return codigo(decodificarBase32(secreto), segundosUnix / SEGUNDOS_POR_CODIGO, DIGITOS);
    }

    /** Comprueba un código admitiendo el periodo anterior y el siguiente (por si el reloj va un poco desfasado). */
    public static boolean verificar(String secreto, String codigo) {
        return verificar(secreto, codigo, System.currentTimeMillis() / 1000);
    }

    public static boolean verificar(String secreto, String codigo, long segundosUnix) {
        if (secreto == null || codigo == null) {
            return false;
        }
        String limpio = codigo.replaceAll("\\s", "");
        if (!limpio.matches("\\d{" + DIGITOS + "}")) {
            return false;
        }
        boolean valido = false;
        for (int desfase = -1; desfase <= 1; desfase++) {
            String esperado = codigo(secreto, segundosUnix + (long) desfase * SEGUNDOS_POR_CODIGO);
            // comparación en tiempo constante; se evalúan los tres para no dar pistas por el tiempo
            valido |= MessageDigest.isEqual(esperado.getBytes(StandardCharsets.US_ASCII),
                    limpio.getBytes(StandardCharsets.US_ASCII));
        }
        return valido;
    }

    /** Dirección otpauth:// que las aplicaciones leen del código QR. */
    public static String uri(String cuenta, String secreto) {
        return "otpauth://totp/Shield:" + codificarUrl(cuenta)
                + "?secret=" + secreto + "&issuer=Shield&algorithm=SHA1&digits=" + DIGITOS
                + "&period=" + SEGUNDOS_POR_CODIGO;
    }

    /** "ABCDEFGH..." -> "ABCD EFGH ..." para escribirla a mano con comodidad. */
    public static String agrupar(String secreto) {
        return secreto.replaceAll("(.{4})(?=.)", "$1 ");
    }

    // ---------- Cálculo del código (RFC 4226 / 6238) ----------

    static String codigo(byte[] clave, long contador, int digitos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(clave, "HmacSHA1"));
            byte[] h = mac.doFinal(ByteBuffer.allocate(8).putLong(contador).array());
            int desplazamiento = h[h.length - 1] & 0x0f;
            int binario = ((h[desplazamiento] & 0x7f) << 24)
                    | ((h[desplazamiento + 1] & 0xff) << 16)
                    | ((h[desplazamiento + 2] & 0xff) << 8)
                    | (h[desplazamiento + 3] & 0xff);
            long modulo = 1;
            for (int i = 0; i < digitos; i++) {
                modulo *= 10;
            }
            String texto = Long.toString(binario % modulo);
            StringBuilder sb = new StringBuilder();
            for (int i = texto.length(); i < digitos; i++) {
                sb.append('0');
            }
            return sb.append(texto).toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA1 no disponible", e);
        }
    }

    // ---------- Base32 (RFC 4648), sin relleno ----------

    static String codificarBase32(byte[] datos) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : datos) {
            buffer = (buffer << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                sb.append(ALFABETO.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            sb.append(ALFABETO.charAt((buffer << (5 - bits)) & 31));
        }
        return sb.toString();
    }

    static byte[] decodificarBase32(String texto) {
        String limpio = texto.replaceAll("[\\s=-]", "").toUpperCase();
        byte[] salida = new byte[limpio.length() * 5 / 8];
        int buffer = 0;
        int bits = 0;
        int indice = 0;
        for (char c : limpio.toCharArray()) {
            int valor = ALFABETO.indexOf(c);
            if (valor < 0) {
                throw new IllegalArgumentException("Carácter no válido en la clave: " + c);
            }
            buffer = (buffer << 5) | valor;
            bits += 5;
            if (bits >= 8) {
                salida[indice++] = (byte) ((buffer >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }
        return salida;
    }

    private static String codificarUrl(String texto) {
        return URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
