package com.shield.model;

/** Una fila de la tabla auditoria, ya preparada para mostrarse. */
public record RegistroAuditoria(int id, String fecha, String usuario, String accion, String detalle) {
}
