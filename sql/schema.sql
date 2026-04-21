-- ============================================================
--  CDA SCOOTERS  –  Script de base de datos
--  Motor: MySQL 8.x
-- ============================================================

CREATE DATABASE IF NOT EXISTS cda_scooters
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE cda_scooters;

-- ─────────────────────────────────────────
--  USUARIOS
-- ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS usuarios (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    nombre        VARCHAR(100) NOT NULL,
    correo        VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    rol           ENUM('ADMINISTRADOR','OPERADOR') NOT NULL DEFAULT 'OPERADOR',
    activo        TINYINT(1) NOT NULL DEFAULT 1,
    creado_en     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ─────────────────────────────────────────
--  CLIENTES
-- ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS clientes (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    cedula    VARCHAR(20) NOT NULL UNIQUE,
    nombre    VARCHAR(100) NOT NULL,
    telefono  VARCHAR(20),
    correo    VARCHAR(100),
    direccion VARCHAR(255),
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ─────────────────────────────────────────
--  VEHÍCULOS
-- ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS vehiculos (
    id                  INT AUTO_INCREMENT PRIMARY KEY,
    cliente_id          INT NOT NULL,
    placa               VARCHAR(10) NOT NULL UNIQUE,
    tipo                ENUM('moto','particular','publico','carga_ligera') NOT NULL,
    modelo              INT NOT NULL,
    fecha_inicio_tecno  DATE NULL,
    fecha_vencimiento   DATE NULL,
    CONSTRAINT fk_veh_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id) ON DELETE RESTRICT
);

-- ─────────────────────────────────────────
--  TARIFAS
-- ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tarifas (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    tipo           ENUM('moto','particular','publico','carga_ligera') NOT NULL,
    modelo_desde   INT NOT NULL,
    modelo_hasta   INT NOT NULL,
    costo          DECIMAL(12,2) NOT NULL,
    vigente_desde  DATE NOT NULL,
    vigente_hasta  DATE NULL,
    activa         TINYINT(1) NOT NULL DEFAULT 1
);

-- ─────────────────────────────────────────
--  CITAS
-- ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS citas (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    cliente_id  INT NOT NULL,
    vehiculo_id INT NOT NULL,
    tarifa_id   INT,
    fecha       DATETIME NOT NULL,
    estado      ENUM('agendada','en_proceso','completada','cancelada') NOT NULL DEFAULT 'agendada',
    costo       DECIMAL(12,2),
    notas       TEXT,
    creado_en   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cita_cliente  FOREIGN KEY (cliente_id)  REFERENCES clientes(id),
    CONSTRAINT fk_cita_vehiculo FOREIGN KEY (vehiculo_id) REFERENCES vehiculos(id),
    CONSTRAINT fk_cita_tarifa   FOREIGN KEY (tarifa_id)   REFERENCES tarifas(id)
);

-- ─────────────────────────────────────────
--  RECORDATORIOS LOG
-- ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS recordatorios_log (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    tipo              ENUM('tecno_por_vencer','tecno_vencida','cita') NOT NULL,
    vehiculo_id       INT NULL,
    cita_id           INT NULL,
    cliente_id        INT NOT NULL,
    mes_anio          VARCHAR(7) NOT NULL,
    email_enviado     TINYINT(1) NOT NULL DEFAULT 0,
    whatsapp_enviado  TINYINT(1) NOT NULL DEFAULT 0,
    enviado_en        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reclog_cliente  FOREIGN KEY (cliente_id)  REFERENCES clientes(id),
    CONSTRAINT fk_reclog_vehiculo FOREIGN KEY (vehiculo_id) REFERENCES vehiculos(id),
    CONSTRAINT fk_reclog_cita     FOREIGN KEY (cita_id)     REFERENCES citas(id)
);

-- ─────────────────────────────────────────
--  USUARIOS INICIALES
--  Admin:    mauricio@scooters.com  /  admin123
--  Operador: santiago@scooters.com  /  scooters123
-- ─────────────────────────────────────────
INSERT INTO usuarios (nombre, correo, password_hash, rol) VALUES
('Mauricio Giraldo', 'mauricio@scooters.com',
 '$2a$12$.HuvOQ1MXIywoZY6P5BMde9WGVb0aXhnqDwnW.ZdXMd5IFVHGlHCi',
 'ADMINISTRADOR'),
('Santiago Mora', 'santiago@scooters.com',
 '$2a$12$JQ2Kf3zJ.n3cHJRhgFLj9uPrUsbBae1z9Nbo2Mp5p.hFBrRVBeqeC',
 'OPERADOR');

-- ─────────────────────────────────────────
--  DATOS DE EJEMPLO  –  Tarifas 2024-2025
-- ─────────────────────────────────────────
INSERT INTO tarifas (tipo, modelo_desde, modelo_hasta, costo, vigente_desde) VALUES
-- Moto
('moto',         1990, 2005, 45000.00,  '2024-01-01'),
('moto',         2006, 2015, 55000.00,  '2024-01-01'),
('moto',         2016, 2025, 65000.00,  '2024-01-01'),
-- Particular
('particular',   1990, 2005, 95000.00,  '2024-01-01'),
('particular',   2006, 2015, 110000.00, '2024-01-01'),
('particular',   2016, 2025, 125000.00, '2024-01-01'),
-- Público
('publico',      1990, 2005, 130000.00, '2024-01-01'),
('publico',      2006, 2015, 150000.00, '2024-01-01'),
('publico',      2016, 2025, 175000.00, '2024-01-01'),
-- Carga Ligera
('carga_ligera', 1990, 2005, 160000.00, '2024-01-01'),
('carga_ligera', 2006, 2015, 185000.00, '2024-01-01'),
('carga_ligera', 2016, 2025, 210000.00, '2024-01-01');
