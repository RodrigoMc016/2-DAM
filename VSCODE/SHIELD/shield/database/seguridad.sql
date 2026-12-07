-- Shield - bloqueo temporal de cuentas y verificacion en dos pasos (2FA)
-- Ejecutar UNA vez en MySQL Workbench (sobre el schema shield).
-- Si no se ejecuta, la aplicacion sigue funcionando pero sin esas dos funciones.

USE shield;

ALTER TABLE usuarios
  ADD COLUMN bloqueado_hasta TIMESTAMP NULL,        -- cuenta bloqueada hasta esta hora (tras 5 fallos seguidos)
  ADD COLUMN totp_secreto VARCHAR(64) NULL;         -- clave del 2FA (NULL = sin 2FA)
