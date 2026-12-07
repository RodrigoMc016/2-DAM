package com.shield.services;

import com.shield.model.Usuario;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.UsuarioRepository;
import com.shield.security.PasswordUtil;
import com.shield.security.Totp;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.Optional;

public class AuthService {

    private static final String MSG_CREDENCIALES = "Usuario o contraseña incorrectos";

    /** Fallos seguidos que bloquean la cuenta, y durante cuánto tiempo. */
    public static final int MAX_INTENTOS = 5;
    public static final int MINUTOS_BLOQUEO = 15;

    private final UsuarioRepository repo = new UsuarioRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();
    private final AlertaService alertas = new AlertaService();

    public Usuario login(String username, String password) throws AuthException {
        return login(username, password, null);
    }

    /**
     * Inicia sesión. Si la cuenta tiene verificación en dos pasos y no se pasa el código,
     * lanza {@link CodigoDosPasosRequerido}: quien llama pide el código y repite la llamada.
     */
    public Usuario login(String username, String password, String codigoDosPasos) throws AuthException {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AuthException("Introduce usuario y contraseña");
        }

        String nombreUsuario = username.trim();

        try {
            Optional<Usuario> opt = repo.buscarPorUsername(nombreUsuario);

            // Mismo mensaje si el usuario no existe o la contraseña falla,
            // para no revelar qué usuarios hay en el sistema.
            if (opt.isEmpty()) {
                auditoria.registrar(null, nombreUsuario, "LOGIN_FALLIDO", "Usuario inexistente");
                throw new AuthException(MSG_CREDENCIALES);
            }

            Usuario u = opt.get();

            if (!u.isActivo()) {
                auditoria.registrar(u.getId(), u.getUsername(), "LOGIN_FALLIDO", "Cuenta desactivada");
                throw new AuthException("La cuenta está desactivada");
            }

            // Cuenta bloqueada por demasiados fallos (se comprueba antes de mirar la contraseña)
            int segundos = segundosDeBloqueo(u.getId());
            if (segundos > 0) {
                long minutos = (segundos + 59) / 60;
                auditoria.registrar(u.getId(), u.getUsername(), "LOGIN_FALLIDO", "Cuenta bloqueada temporalmente");
                throw new AuthException("Cuenta bloqueada por demasiados intentos. Prueba de nuevo en "
                        + minutos + (minutos == 1 ? " minuto" : " minutos"));
            }

            if (!PasswordUtil.verificar(password, u.getPasswordHash())) {
                registrarFallo(u, "Contraseña incorrecta");
                throw new AuthException(MSG_CREDENCIALES);
            }

            // Verificación en dos pasos (si la cuenta la tiene activada)
            String secreto = secretoTotp(u.getId());
            if (secreto != null) {
                if (codigoDosPasos == null || codigoDosPasos.isBlank()) {
                    throw new CodigoDosPasosRequerido();
                }
                if (!Totp.verificar(secreto, codigoDosPasos)) {
                    registrarFallo(u, "Código de dos pasos incorrecto");
                    throw new AuthException("Código de verificación incorrecto");
                }
            }

            repo.resetearIntentos(u.getId());

            // Migración transparente: si la contraseña seguía guardada con BCrypt (o con parámetros
            // antiguos), se vuelve a calcular con Argon2id ahora que conocemos el texto en claro.
            if (PasswordUtil.necesitaActualizar(u.getPasswordHash())) {
                try {
                    repo.cambiarPassword(u.getId(), PasswordUtil.hash(password));
                } catch (SQLException e) {
                    System.err.println("No se pudo actualizar el hash de " + u.getUsername() + ": " + e.getMessage());
                }
            }

            SesionActual.iniciar(u);
            auditoria.registrar(u.getId(), u.getUsername(), "LOGIN", null);
            return u;

        } catch (SQLException e) {
            e.printStackTrace();
            throw new AuthException("Error de conexión con la base de datos");
        }
    }

    /** Cuenta el fallo, avisa a las alertas y bloquea la cuenta al llegar al límite. */
    private void registrarFallo(Usuario u, String motivo) throws SQLException {
        repo.incrementarIntentos(u.getId());
        auditoria.registrar(u.getId(), u.getUsername(), "LOGIN_FALLIDO", motivo);
        alertas.comprobarLoginsFallidos(u.getId(), u.getUsername());
        if (u.getIntentosFallidos() + 1 >= MAX_INTENTOS) {
            try {
                repo.bloquear(u.getId(), MINUTOS_BLOQUEO);
                auditoria.registrar(u.getId(), u.getUsername(), "CUENTA_BLOQUEADA",
                        MINUTOS_BLOQUEO + " min tras " + MAX_INTENTOS + " fallos seguidos");
            } catch (SQLException e) {
                System.err.println("No se pudo bloquear la cuenta (¿falta ejecutar database/seguridad.sql?): " + e.getMessage());
            }
        }
    }

    /** Sin la columna de seguridad.sql no hay bloqueo: la función simplemente no actúa. */
    private int segundosDeBloqueo(int id) {
        try {
            return repo.segundosDeBloqueo(id);
        } catch (SQLException e) {
            return 0;
        }
    }

    private String secretoTotp(int id) {
        try {
            return repo.secretoTotp(id).orElse(null);
        } catch (SQLException e) {
            return null;
        }
    }

    /** Cierra la sesión actual y lo deja registrado en la auditoría. */
    public void cerrarSesion() {
        Usuario u = SesionActual.getUsuario();
        if (u != null) {
            auditoria.registrar(u.getId(), u.getUsername(), "LOGOUT", null);
        }
        SesionActual.cerrar();
    }
}
