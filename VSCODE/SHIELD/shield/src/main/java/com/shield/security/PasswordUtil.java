package com.shield.security;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hash de contraseñas con Argon2id (parámetros recomendados por OWASP: 19 MiB, 2 iteraciones, 1 hilo).
 * Los hashes antiguos de BCrypt se siguen aceptando para que nadie se quede sin entrar;
 * {@link #necesitaActualizar(String)} avisa de cuáles conviene volver a calcular.
 */
public class PasswordUtil {

    static final int MEMORIA_KIB = 19456;   // 19 MiB
    static final int ITERACIONES = 2;
    static final int PARALELISMO = 1;
    private static final int LONGITUD_SAL = 16;
    private static final int LONGITUD_HASH = 32;
    private static final String PREFIJO = "$argon2id$";

    private static final SecureRandom ALEATORIO = new SecureRandom();

    public static String hash(String passwordPlano) {
        byte[] sal = new byte[LONGITUD_SAL];
        ALEATORIO.nextBytes(sal);
        byte[] resultado = argon2(passwordPlano, sal, MEMORIA_KIB, ITERACIONES, PARALELISMO, LONGITUD_HASH);
        Base64.Encoder b64 = Base64.getEncoder().withoutPadding();
        return PREFIJO + "v=19$m=" + MEMORIA_KIB + ",t=" + ITERACIONES + ",p=" + PARALELISMO
                + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(resultado);
    }

    public static boolean verificar(String passwordPlano, String hash) {
        if (passwordPlano == null || hash == null || hash.isEmpty()) {
            return false;
        }
        try {
            if (hash.startsWith(PREFIJO)) {
                return verificarArgon2(passwordPlano, hash);
            }
            return BCrypt.verifyer().verify(passwordPlano.toCharArray(), hash).verified;
        } catch (RuntimeException e) {
            return false; // hash mal formado: se trata como contraseña incorrecta
        }
    }

    /** true si el hash es de BCrypt o usa parámetros más débiles que los actuales. */
    public static boolean necesitaActualizar(String hash) {
        if (hash == null || !hash.startsWith(PREFIJO)) {
            return true;
        }
        try {
            int[] p = parametros(hash.split("\\$"));
            return p[0] < MEMORIA_KIB || p[1] < ITERACIONES;
        } catch (RuntimeException e) {
            return true;
        }
    }

    // ---------- Internos ----------

    private static boolean verificarArgon2(String passwordPlano, String hash) {
        String[] partes = hash.split("\\$");   // "", "argon2id", "v=19", "m=..,t=..,p=..", sal, hash
        int[] p = parametros(partes);
        Base64.Decoder b64 = Base64.getDecoder();
        byte[] sal = b64.decode(partes[4]);
        byte[] esperado = b64.decode(partes[5]);
        byte[] obtenido = argon2(passwordPlano, sal, p[0], p[1], p[2], esperado.length);
        return MessageDigest.isEqual(esperado, obtenido); // comparación en tiempo constante
    }

    private static int[] parametros(String[] partes) {
        if (partes.length != 6) {
            throw new IllegalArgumentException("Formato de hash no válido");
        }
        int m = 0, t = 0, p = 0;
        for (String par : partes[3].split(",")) {
            String[] kv = par.split("=");
            switch (kv[0]) {
                case "m" -> m = Integer.parseInt(kv[1]);
                case "t" -> t = Integer.parseInt(kv[1]);
                case "p" -> p = Integer.parseInt(kv[1]);
                default -> throw new IllegalArgumentException("Parámetro desconocido");
            }
        }
        if (m <= 0 || t <= 0 || p <= 0) {
            throw new IllegalArgumentException("Parámetros no válidos");
        }
        return new int[]{m, t, p};
    }

    private static byte[] argon2(String password, byte[] sal, int memoriaKib, int iteraciones,
                                 int paralelismo, int longitud) {
        Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(sal)
                .withMemoryAsKB(memoriaKib)
                .withIterations(iteraciones)
                .withParallelism(paralelismo)
                .build();
        Argon2BytesGenerator generador = new Argon2BytesGenerator();
        generador.init(params);
        byte[] salida = new byte[longitud];
        generador.generateBytes(password.getBytes(StandardCharsets.UTF_8), salida);
        return salida;
    }
}
