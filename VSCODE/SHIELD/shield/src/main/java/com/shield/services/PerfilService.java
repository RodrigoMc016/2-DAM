package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.MiEquipo;
import com.shield.model.Usuario;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.PerfilRepository;
import com.shield.repository.UsuarioRepository;
import com.shield.security.PasswordUtil;
import com.shield.security.SesionActual;
import com.shield.security.Totp;

import java.sql.SQLException;
import java.util.List;

/** Operaciones que cualquier usuario puede hacer sobre su propia cuenta. */
public class PerfilService {

    private final PerfilRepository repo = new PerfilRepository();
    private final UsuarioRepository usuarios = new UsuarioRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    public List<MiEquipo> misEquipos() throws ServiceException {
        Usuario yo = exigirSesion();
        try {
            return repo.equiposDe(yo.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void cambiarMiPassword(String actual, String nueva, String repetida) throws ServiceException {
        Usuario yo = exigirSesion();

        if (actual == null || actual.isEmpty()) {
            throw new ServiceException("Escribe tu contraseña actual");
        }
        if (nueva == null || nueva.length() < 8
                || !nueva.matches(".*[A-Za-z].*") || !nueva.matches(".*\\d.*")) {
            throw new ServiceException("La contraseña nueva debe tener al menos 8 caracteres, con letras y números");
        }
        if (!nueva.equals(repetida)) {
            throw new ServiceException("Las contraseñas nuevas no coinciden");
        }
        if (nueva.equals(actual)) {
            throw new ServiceException("La contraseña nueva debe ser distinta de la actual");
        }

        try {
            // Se vuelve a leer el hash de la base de datos: la sesión no lo guarda actualizado.
            String hash = usuarios.buscarPorUsername(yo.getUsername())
                    .orElseThrow(() -> new ServiceException("Usuario no encontrado")).getPasswordHash();
            if (!PasswordUtil.verificar(actual, hash)) {
                auditoria.registrar(yo.getId(), yo.getUsername(), "CHANGE_OWN_PASSWORD",
                        "rechazado: contraseña actual incorrecta");
                throw new ServiceException("La contraseña actual no es correcta");
            }
            usuarios.cambiarPassword(yo.getId(), PasswordUtil.hash(nueva));
            // Nunca se guarda ninguna contraseña en la auditoría.
            auditoria.registrar(yo.getId(), yo.getUsername(), "CHANGE_OWN_PASSWORD", "id=" + yo.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    // ---------- Verificación en dos pasos ----------

    public boolean tieneDosPasos() throws ServiceException {
        Usuario yo = exigirSesion();
        try {
            return usuarios.secretoTotp(yo.getId()).isPresent();
        } catch (SQLException e) {
            return false; // sin la columna de seguridad.sql no se puede tener 2FA
        }
    }

    /** Clave nueva para enseñar al usuario; no se guarda hasta que escriba un código correcto. */
    public String nuevaClaveDosPasos() throws ServiceException {
        exigirSesion();
        return Totp.generarSecreto();
    }

    public void activarDosPasos(String clave, String codigo) throws ServiceException {
        Usuario yo = exigirSesion();
        if (!Totp.verificar(clave, codigo)) {
            throw new ServiceException("El código no es correcto. Comprueba la hora del móvil e inténtalo de nuevo");
        }
        try {
            usuarios.guardarSecretoTotp(yo.getId(), clave);
            auditoria.registrar(yo.getId(), yo.getUsername(), "ENABLE_2FA", "id=" + yo.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void desactivarDosPasos(String password) throws ServiceException {
        Usuario yo = exigirSesion();
        if (password == null || password.isEmpty()) {
            throw new ServiceException("Escribe tu contraseña");
        }
        try {
            String hash = usuarios.buscarPorUsername(yo.getUsername())
                    .orElseThrow(() -> new ServiceException("Usuario no encontrado")).getPasswordHash();
            if (!PasswordUtil.verificar(password, hash)) {
                auditoria.registrar(yo.getId(), yo.getUsername(), "DISABLE_2FA", "rechazado: contraseña incorrecta");
                throw new ServiceException("La contraseña no es correcta");
            }
            usuarios.guardarSecretoTotp(yo.getId(), null);
            auditoria.registrar(yo.getId(), yo.getUsername(), "DISABLE_2FA", "id=" + yo.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    private Usuario exigirSesion() throws ServiceException {
        if (!SesionActual.haySesion()) {
            throw new ServiceException("Debes iniciar sesión");
        }
        return SesionActual.getUsuario();
    }

    private ServiceException errorBd(SQLException e) {
        Registro.error(e);
        if (e.getMessage() != null && e.getMessage().contains("totp_secreto")) {
            return new ServiceException("Falta ejecutar database/seguridad.sql en MySQL");
        }
        return new ServiceException("Error de base de datos");
    }
}
