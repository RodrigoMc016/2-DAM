package com.shield.model;

/** Una alerta de seguridad, ya preparada para mostrarse. */
public record Alerta(int id, String tipo, String descripcion, String severidad,
                     String estado, String usuario, String activo, String fecha) {
}
