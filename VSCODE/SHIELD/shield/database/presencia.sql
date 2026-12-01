-- Shield - estado "En línea" del chat
-- Ejecutar UNA vez en MySQL Workbench (sobre el schema shield).

USE shield;

ALTER TABLE usuarios
  ADD COLUMN conectado BOOLEAN NOT NULL DEFAULT FALSE,   -- tiene la app abierta con sesión iniciada
  ADD COLUMN ultima_conexion TIMESTAMP NULL;             -- último "latido" recibido (cada 5 s)
