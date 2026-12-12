INSERT IGNORE INTO usuario (nombre, email, password_hash, token_version, creado_en)
VALUES ('Administrador', 'admin@demo.local',
        '$2a$12$xOAJ1.3eFJpi4PUVQsljw.AQGqyxQcwxLwx43/eO3QejMrr9DPz.a',
        0, NOW(6));
