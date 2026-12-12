CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    token_version INT NOT NULL DEFAULT 0,
    creado_en DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_usuario_email (email)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS persona (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tipo VARCHAR(20) NOT NULL,
    tipo_documento VARCHAR(20) NOT NULL,
    numero_documento VARCHAR(20) NOT NULL,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    foto_path VARCHAR(255) NOT NULL,
    creado_en DATETIME(6) NOT NULL,
    actualizado_en DATETIME(6) NOT NULL,
    archivado_en DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_persona_documento (tipo_documento, numero_documento),
    KEY idx_persona_archivado (archivado_en),
    KEY idx_persona_apellidos (apellidos, nombres)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS cliente (
    persona_id BIGINT NOT NULL,
    preferencias VARCHAR(500) NULL,
    PRIMARY KEY (persona_id),
    CONSTRAINT fk_cliente_persona FOREIGN KEY (persona_id)
        REFERENCES persona (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS proveedor (
    persona_id BIGINT NOT NULL,
    empresa VARCHAR(120) NULL,
    productos_servicios VARCHAR(500) NULL,
    PRIMARY KEY (persona_id),
    CONSTRAINT fk_proveedor_persona FOREIGN KEY (persona_id)
        REFERENCES persona (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS telefono (
    id BIGINT NOT NULL AUTO_INCREMENT,
    persona_id BIGINT NOT NULL,
    numero VARCHAR(9) NOT NULL,
    tipo VARCHAR(10) NOT NULL,
    creado_en DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_telefono_persona_numero (persona_id, numero),
    CONSTRAINT fk_telefono_persona FOREIGN KEY (persona_id)
        REFERENCES persona (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS correo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    persona_id BIGINT NOT NULL,
    direccion VARCHAR(254) NOT NULL,
    creado_en DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_correo_persona_direccion (persona_id, direccion),
    CONSTRAINT fk_correo_persona FOREIGN KEY (persona_id)
        REFERENCES persona (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
