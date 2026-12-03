CREATE TABLE IF NOT EXISTS usuario (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre_usuario TEXT NOT NULL COLLATE NOCASE UNIQUE,
    password_hash TEXT NOT NULL,
    fecha_alta TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS huerto (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL REFERENCES usuario(id),
    nombre TEXT NOT NULL,
    ubicacion TEXT NOT NULL,
    tipo_ubicacion TEXT NOT NULL,
    area_total_m2 REAL NOT NULL CHECK (area_total_m2 > 0),
    descripcion TEXT,
    fecha_alta TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS estado_riego (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    huerto_id INTEGER UNIQUE REFERENCES huerto(id),
    activo INTEGER NOT NULL CHECK (activo IN (0, 1)),
    modo TEXT CHECK (modo IN ('MANUAL', 'AUTOMATICO')),
    fecha_hora_ultimo_cambio TEXT
);

CREATE TABLE IF NOT EXISTS planta (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre TEXT NOT NULL COLLATE NOCASE,
    huerto_id INTEGER REFERENCES huerto(id),
    area_m2 REAL CHECK (area_m2 > 0),
    especie TEXT,
    ubicacion_zona TEXT,
    fecha_alta TEXT
);

CREATE TABLE IF NOT EXISTS umbral_planta (
    planta_id INTEGER PRIMARY KEY REFERENCES planta(id) ON DELETE CASCADE,
    humedad_suelo_minima REAL NOT NULL CHECK (humedad_suelo_minima > 0 AND humedad_suelo_minima <= 100),
    fecha_hora_actualizacion TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS medida (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    planta_id INTEGER NOT NULL REFERENCES planta(id),
    humedad_suelo REAL NOT NULL CHECK (humedad_suelo >= 0 AND humedad_suelo <= 100),
    fecha_hora TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS alerta (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    planta_id INTEGER NOT NULL REFERENCES planta(id),
    medida_id INTEGER NOT NULL REFERENCES medida(id),
    tipo TEXT NOT NULL,
    valor_observado REAL NOT NULL,
    valor_umbral REAL NOT NULL,
    fecha_hora_creacion TEXT NOT NULL,
    fecha_hora_cierre TEXT,
    motivo_cierre TEXT CHECK (motivo_cierre IN ('RECUPERADA', 'DESCARTADA') OR motivo_cierre IS NULL)
);

CREATE TABLE IF NOT EXISTS favorito_huerto (
    usuario_id INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    huerto_id INTEGER NOT NULL REFERENCES huerto(id) ON DELETE CASCADE,
    PRIMARY KEY (usuario_id, huerto_id)
);

CREATE TABLE IF NOT EXISTS favorito_grafica (
    usuario_id INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    huerto_id INTEGER NOT NULL REFERENCES huerto(id) ON DELETE CASCADE,
    grafica TEXT NOT NULL,
    PRIMARY KEY (usuario_id, huerto_id, grafica)
);

CREATE INDEX IF NOT EXISTS indice_huerto_usuario ON huerto(usuario_id);
CREATE INDEX IF NOT EXISTS indice_planta_huerto ON planta(huerto_id);
CREATE INDEX IF NOT EXISTS indice_medida_planta_fecha ON medida(planta_id, fecha_hora);
CREATE INDEX IF NOT EXISTS indice_alerta_planta_cierre ON alerta(planta_id, fecha_hora_cierre);
CREATE UNIQUE INDEX IF NOT EXISTS indice_alerta_activa_por_tipo
    ON alerta(planta_id, tipo) WHERE fecha_hora_cierre IS NULL;
