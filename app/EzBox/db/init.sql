-- EzBox - Inventario Simple
-- Script de inicialización de PostgreSQL: crea las tablas y carga los usuarios de prueba
-- (contraseña almacenada como hash BCrypt) y el catálogo de artículos.
-- Docker Compose lo ejecuta automáticamente la primera vez que se crea el volumen de datos.

CREATE TABLE usuario (
    id            BIGSERIAL    PRIMARY KEY,
    nombre        VARCHAR(120) NOT NULL,
    email         VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL DEFAULT 'OPERARIO',
    activo        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE articulo (
    id             BIGSERIAL    PRIMARY KEY,
    codigo         VARCHAR(64)  NOT NULL UNIQUE,        -- código de barras, QR o SKU
    nombre         VARCHAR(160) NOT NULL,
    descripcion    VARCHAR(500) NOT NULL DEFAULT '',
    stock_actual   INTEGER      NOT NULL DEFAULT 0,     -- puede ser negativo solo por egresos que superan el stock
    actualizado_en TIMESTAMPTZ  NOT NULL DEFAULT clock_timestamp()
);

CREATE TABLE movimiento (
    id                UUID        PRIMARY KEY,          -- generado en el dispositivo: vuelve idempotente el envío
    articulo_id       BIGINT      NOT NULL REFERENCES articulo (id),
    usuario_id        BIGINT      NOT NULL REFERENCES usuario (id),
    tipo              VARCHAR(10) NOT NULL CHECK (tipo IN ('INGRESO', 'EGRESO')),
    cantidad          INTEGER     NOT NULL CHECK (cantidad > 0),
    dispositivo_id    VARCHAR(64) NOT NULL,
    fecha_dispositivo TIMESTAMPTZ NOT NULL,
    fecha_servidor    TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    requiere_revision BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_movimiento_fecha_servidor ON movimiento (fecha_servidor);
CREATE INDEX idx_movimiento_articulo ON movimiento (articulo_id);
CREATE INDEX idx_movimiento_revision ON movimiento (requiere_revision) WHERE requiere_revision;
CREATE INDEX idx_articulo_actualizado ON articulo (actualizado_en);

-- Movimientos inmutables y auditables: no se editan ni se eliminan.
-- Las correcciones se registran con un movimiento nuevo.
CREATE FUNCTION movimiento_inmutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Los movimientos no se modifican ni se eliminan';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_movimiento_inmutable
    BEFORE UPDATE OR DELETE ON movimiento
    FOR EACH ROW EXECUTE FUNCTION movimiento_inmutable();

-- ---------------------------------------------------------------------------
-- Usuarios de prueba. Contraseña de todos: ezbox123 (hash BCrypt, costo 10).
-- "Carga inicial" es una cuenta técnica inactiva: registra el stock de apertura.
-- ---------------------------------------------------------------------------
INSERT INTO usuario (nombre, email, password_hash, activo) VALUES
    ('Juan Pérez',     'juan.perez@ezbox.com',   '$2b$10$f4R4G4S8XdMRAfwU/wXQze6RKFg.8eBCrP44zJS.xxnBCL34q6p/u', TRUE),
    ('Pedro Gómez',    'pedro.gomez@ezbox.com',  '$2b$10$f4R4G4S8XdMRAfwU/wXQze6RKFg.8eBCrP44zJS.xxnBCL34q6p/u', TRUE),
    ('Laura Díaz',     'laura.diaz@ezbox.com',   '$2b$10$f4R4G4S8XdMRAfwU/wXQze6RKFg.8eBCrP44zJS.xxnBCL34q6p/u', TRUE),
    ('Usuario Inactivo','inactivo@ezbox.com',    '$2b$10$f4R4G4S8XdMRAfwU/wXQze6RKFg.8eBCrP44zJS.xxnBCL34q6p/u', FALSE),
    ('Carga inicial',  'carga.inicial@ezbox.com','$2b$10$f4R4G4S8XdMRAfwU/wXQze6RKFg.8eBCrP44zJS.xxnBCL34q6p/u', FALSE);

-- ---------------------------------------------------------------------------
-- Catálogo. El stock de apertura entra como movimiento de INGRESO, así el stock
-- del servidor siempre coincide con la suma de los movimientos aceptados (RNF06).
-- ---------------------------------------------------------------------------
INSERT INTO articulo (codigo, nombre, descripcion) VALUES
    ('7790001000016', 'Caja de cartón 40x30x30', 'Corrugado simple'),
    ('7798123456789', 'Monitor Samsung 24”',    'SM-24X · Monitor LED Full HD'),
    ('5099206020870', 'Teclado Logitech K120',   'LG-K120 · Teclado USB'),
    ('5099206027299', 'Mouse inalámbrico M280',  'LG-M280 · Mouse inalámbrico'),
    ('0196800411204', 'Notebook Lenovo V15',     'LN-V15G · Notebook 15,6"'),
    ('7798000210201', 'Cable HDMI 2 m',          'CB-HD20 · Cable HDMI 2.0'),
    ('EZBOX-SP-ERG1', 'Soporte monitor Ergo',    'SP-ERG1 · Soporte articulado (código QR)');

WITH apertura (codigo, cantidad) AS (
    VALUES ('7790001000016', 10), ('7798123456789', 36), ('5099206020870', 118),
           ('5099206027299', 74), ('0196800411204', 2), ('7798000210201', 243),
           ('EZBOX-SP-ERG1', 21)
)
INSERT INTO movimiento (id, articulo_id, usuario_id, tipo, cantidad, dispositivo_id, fecha_dispositivo)
SELECT gen_random_uuid(), a.id, (SELECT id FROM usuario WHERE email = 'carga.inicial@ezbox.com'),
       'INGRESO', ap.cantidad, 'carga-inicial', clock_timestamp()
FROM apertura ap JOIN articulo a ON a.codigo = ap.codigo;

UPDATE articulo a
SET stock_actual = s.total, actualizado_en = clock_timestamp()
FROM (SELECT articulo_id, SUM(CASE WHEN tipo = 'INGRESO' THEN cantidad ELSE -cantidad END) AS total
      FROM movimiento GROUP BY articulo_id) s
WHERE s.articulo_id = a.id;
