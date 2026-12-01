-- Shield - chat entre usuarios
-- Ejecutar UNA vez en MySQL Workbench (sobre el schema shield).

USE shield;

-- Mensajes del chat. receptor_id NULL = canal "General" (lo ve todo el equipo)
CREATE TABLE IF NOT EXISTS chat_mensajes (
  id INT AUTO_INCREMENT PRIMARY KEY,
  emisor_id INT NOT NULL,
  receptor_id INT NULL,
  contenido VARCHAR(1000) NOT NULL,
  leido BOOLEAN NOT NULL DEFAULT FALSE,
  fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (emisor_id) REFERENCES usuarios(id),
  FOREIGN KEY (receptor_id) REFERENCES usuarios(id),
  INDEX idx_chat_receptor (receptor_id, leido),
  INDEX idx_chat_emisor (emisor_id, receptor_id)
);

-- Último mensaje del canal General que ha leído cada usuario (para el contador de no leídos)
CREATE TABLE IF NOT EXISTS chat_lectura_general (
  usuario_id INT PRIMARY KEY,
  ultimo_id INT NOT NULL DEFAULT 0,
  FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);
