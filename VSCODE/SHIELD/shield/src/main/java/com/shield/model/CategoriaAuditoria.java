package com.shield.model;

import java.util.Map;

/**
 * Agrupa las acciones de la auditoría por tipo para darles un color
 * (la clase CSS de cada categoría está en style.css).
 */
public enum CategoriaAuditoria {

    ACCESO("Inicios de sesión", "audit-acceso"),
    FALLIDO("Accesos fallidos", "audit-fallido"),
    SESION("Cierres de sesión", "audit-sesion"),
    USUARIOS("Usuarios", "audit-usuarios"),
    ACTIVOS("Activos", "audit-activos"),
    INCIDENCIAS("Incidencias", "audit-incidencias"),
    ALERTAS("Alertas", "audit-alertas"),
    OTROS("Otros", "audit-otros");

    /** Nombre legible de cada acción que se guarda en la tabla auditoria. */
    private static final Map<String, String> TEXTOS = Map.ofEntries(
            Map.entry("LOGIN", "Inicio de sesión"),
            Map.entry("LOGOUT", "Cierre de sesión"),
            Map.entry("LOGIN_FALLIDO", "Acceso fallido"),
            Map.entry("CREATE_USER", "Usuario creado"),
            Map.entry("UPDATE_USER", "Usuario editado"),
            Map.entry("ACTIVATE_USER", "Usuario activado"),
            Map.entry("DEACTIVATE_USER", "Usuario desactivado"),
            Map.entry("RESET_PASSWORD", "Contraseña restablecida"),
            Map.entry("CHANGE_OWN_PASSWORD", "Contraseña cambiada"),
            Map.entry("CREATE_ASSET", "Activo creado"),
            Map.entry("UPDATE_ASSET", "Activo editado"),
            Map.entry("CHANGE_ASSET_STATUS", "Estado de activo"),
            Map.entry("ASSIGN_ASSET", "Activo asignado"),
            Map.entry("UNASSIGN_ASSET", "Activo retirado"),
            Map.entry("REASSIGN_ASSET", "Activo reasignado"),
            Map.entry("CREATE_INCIDENT", "Incidencia creada"),
            Map.entry("ASSIGN_INCIDENT", "Incidencia asignada"),
            Map.entry("INCIDENT_STATUS", "Estado de incidencia"),
            Map.entry("CHANGE_INCIDENT_PRIORITY", "Prioridad cambiada"),
            Map.entry("ALERT_STATUS", "Alerta actualizada"),
            Map.entry("EXPORT_REPORT", "Informe exportado"),
            Map.entry("SCAN_ASSET_SOFTWARE", "Análisis de vulnerabilidades"),
            Map.entry("ADD_ASSET_SOFTWARE", "Software añadido"),
            Map.entry("REMOVE_ASSET_SOFTWARE", "Software quitado"),
            Map.entry("COMMENT_INCIDENT", "Mensaje en incidencia"));

    private final String etiqueta;
    private final String claseCss;

    CategoriaAuditoria(String etiqueta, String claseCss) {
        this.etiqueta = etiqueta;
        this.claseCss = claseCss;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public String claseCss() {
        return claseCss;
    }

    /** Categoría a la que pertenece una acción (LOGIN, CREATE_ASSET...). */
    public static CategoriaAuditoria de(String accion) {
        if (accion == null) {
            return OTROS;
        }
        if (accion.equals("LOGIN")) {
            return ACCESO;
        }
        if (accion.equals("LOGIN_FALLIDO")) {
            return FALLIDO;
        }
        if (accion.equals("LOGOUT")) {
            return SESION;
        }
        if (accion.endsWith("_USER") || accion.equals("RESET_PASSWORD") || accion.equals("CHANGE_OWN_PASSWORD")) {
            return USUARIOS;
        }
        if (accion.contains("ASSET")) {
            return ACTIVOS;
        }
        if (accion.contains("INCIDENT")) {
            return INCIDENCIAS;
        }
        if (accion.startsWith("ALERT")) {
            return ALERTAS;
        }
        return OTROS;
    }

    /** Texto legible de una acción: "LOGIN_FALLIDO" -> "Acceso fallido". */
    public static String texto(String accion) {
        if (accion == null) {
            return "";
        }
        return TEXTOS.getOrDefault(accion, accion.replace('_', ' ').toLowerCase());
    }
}
