-- ============================================================================
-- GymPro - Script de creación de tablas y datos iniciales (HU-14)
-- Compatible con SQLite 3 (y MySQL 8+ ajustando AUTOINCREMENT -> AUTO_INCREMENT)
-- ============================================================================

CREATE TABLE IF NOT EXISTS persona (
    dni         VARCHAR(8)  PRIMARY KEY,
    nombres     VARCHAR(80) NOT NULL,
    apellidos   VARCHAR(80) NOT NULL,
    fecha_nac   DATE,
    telefono    VARCHAR(9),
    email       VARCHAR(120)
    );

CREATE TABLE IF NOT EXISTS entrenador (
    codigo      VARCHAR(10) PRIMARY KEY,
    dni         VARCHAR(8)  NOT NULL UNIQUE REFERENCES persona(dni),
    sueldo_base DECIMAL(8,2) NOT NULL,
    turno       VARCHAR(15) NOT NULL
    );

CREATE TABLE IF NOT EXISTS entrenador_especialidad (
    cod_entrenador VARCHAR(10) NOT NULL REFERENCES entrenador(codigo),
    especialidad   VARCHAR(30) NOT NULL,
    PRIMARY KEY (cod_entrenador, especialidad)
    );

CREATE TABLE IF NOT EXISTS entrenador_disponibilidad (
    cod_entrenador VARCHAR(10) NOT NULL REFERENCES entrenador(codigo),
    dia_ordinal    INTEGER NOT NULL,
    turno_ordinal  INTEGER NOT NULL,
    disponible     BOOLEAN NOT NULL DEFAULT 0,
    PRIMARY KEY (cod_entrenador, dia_ordinal, turno_ordinal)
    );

CREATE TABLE IF NOT EXISTS miembro (
    codigo            VARCHAR(10)  PRIMARY KEY,
    dni               VARCHAR(8)   NOT NULL UNIQUE REFERENCES persona(dni),
    tipo              VARCHAR(15)  NOT NULL,
    activo            BOOLEAN      NOT NULL DEFAULT 1,
    peso              DECIMAL(5,2) NOT NULL DEFAULT 0,
    altura            DECIMAL(4,2) NOT NULL DEFAULT 0,
    universidad       VARCHAR(100),
    cod_universitario VARCHAR(30),
    empresa           VARCHAR(100),
    ruc               VARCHAR(11),
    cod_entrenador    VARCHAR(10) REFERENCES entrenador(codigo)
    );

CREATE TABLE IF NOT EXISTS plan (
    codigo         VARCHAR(10)  PRIMARY KEY,
    nombre         VARCHAR(50)  NOT NULL,
    tipo           VARCHAR(12)  NOT NULL, -- MENSUAL / TRIMESTRAL / ANUAL
    precio_mensual DECIMAL(8,2) NOT NULL,
    descripcion    VARCHAR(200),
    activo         BOOLEAN      NOT NULL DEFAULT 1
    );

CREATE TABLE IF NOT EXISTS membresia (
    codigo       VARCHAR(10) PRIMARY KEY,
    cod_miembro  VARCHAR(10) NOT NULL REFERENCES miembro(codigo),
    cod_plan     VARCHAR(10) NOT NULL REFERENCES plan(codigo),
    fecha_inicio DATE        NOT NULL,
    fecha_fin    DATE        NOT NULL,
    estado       VARCHAR(12) NOT NULL
    );

CREATE TABLE IF NOT EXISTS pago (
    codigo        VARCHAR(10)  PRIMARY KEY,
    cod_membresia VARCHAR(10)  NOT NULL UNIQUE REFERENCES membresia(codigo),
    fecha         DATE         NOT NULL,
    monto_plan    DECIMAL(8,2) NOT NULL,
    descuento     DECIMAL(8,2) NOT NULL,
    matricula     DECIMAL(8,2) NOT NULL,
    recargo       DECIMAL(8,2) NOT NULL,
    total         DECIMAL(8,2) NOT NULL,
    metodo        VARCHAR(15)  NOT NULL
    );

CREATE TABLE IF NOT EXISTS ejercicio (
    nombre         VARCHAR(80) PRIMARY KEY,
    grupo_muscular VARCHAR(20) NOT NULL
    );

CREATE TABLE IF NOT EXISTS rutina (
    codigo         VARCHAR(10) PRIMARY KEY,
    nombre         VARCHAR(80) NOT NULL,
    objetivo       VARCHAR(30) NOT NULL,
    cod_miembro    VARCHAR(10) NOT NULL REFERENCES miembro(codigo),
    cod_entrenador VARCHAR(10) REFERENCES entrenador(codigo),
    fecha_creacion DATE        NOT NULL,
    activa         BOOLEAN     NOT NULL DEFAULT 1
    );

CREATE TABLE IF NOT EXISTS detalle_rutina (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    cod_rutina     VARCHAR(10)  NOT NULL REFERENCES rutina(codigo),
    nom_ejercicio  VARCHAR(80)  NOT NULL REFERENCES ejercicio(nombre),
    dia            VARCHAR(15)  NOT NULL,
    series         INTEGER      NOT NULL,
    repeticiones   INTEGER      NOT NULL,
    peso           DECIMAL(6,2) NOT NULL DEFAULT 0,
    descanso_seg   INTEGER      NOT NULL DEFAULT 0
    );

-- Datos base de ejemplo
INSERT OR IGNORE INTO plan (codigo, nombre, tipo, precio_mensual, descripcion, activo) VALUES
('PL-M', 'Plan Mensual', 'MENSUAL', 120.00, 'Acceso por 1 mes', 1),
('PL-T', 'Plan Trimestral', 'TRIMESTRAL', 120.00, 'Acceso por 3 meses (10% dcto)', 1),
('PL-A', 'Plan Anual', 'ANUAL', 120.00, 'Acceso por 12 meses (20% dcto)', 1);