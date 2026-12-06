-- Shield - hashes Argon2id
-- Ejecutar UNA vez en MySQL Workbench (schema shield).
-- Un hash Argon2id ocupa unos 97 caracteres y la columna original admitía 100,
-- así que cabe justo; se amplía para no tener sorpresas si se suben los parámetros.
USE shield;
ALTER TABLE usuarios MODIFY password_hash VARCHAR(255) NOT NULL;
