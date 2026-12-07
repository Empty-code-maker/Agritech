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

CREATE TABLE IF NOT EXISTS historial (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    huerto_id INTEGER REFERENCES huerto(id),
    planta_id INTEGER REFERENCES planta(id),
    medida_id INTEGER REFERENCES medida(id),
    alerta_id INTEGER REFERENCES alerta(id),
    tipo_evento TEXT NOT NULL,
    descripcion TEXT NOT NULL,
    estado_riego TEXT,
    fecha_hora TEXT NOT NULL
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
CREATE INDEX IF NOT EXISTS indice_historial_huerto_fecha ON historial(huerto_id, fecha_hora);
CREATE UNIQUE INDEX IF NOT EXISTS indice_alerta_activa_por_tipo
    ON alerta(planta_id, tipo) WHERE fecha_hora_cierre IS NULL;

INSERT INTO historial (huerto_id, tipo_evento, descripcion, estado_riego, fecha_hora)
SELECT h.id, 'HUERTO_CREADO', 'Huerto registrado: ' || h.nombre,
       CASE WHEN r.activo = 1 THEN 'ACTIVADO' ELSE 'DESACTIVADO' END, h.fecha_alta
FROM huerto h LEFT JOIN estado_riego r ON r.huerto_id = h.id
WHERE NOT EXISTS (SELECT 1 FROM historial x WHERE x.huerto_id = h.id
                  AND x.tipo_evento = 'HUERTO_CREADO');

INSERT INTO historial (huerto_id, planta_id, tipo_evento, descripcion, fecha_hora)
SELECT p.huerto_id, p.id, 'PLANTA_CREADA', 'Planta registrada: ' || p.nombre,
       COALESCE(p.fecha_alta, strftime('%Y-%m-%dT%H:%M:%f', 'now'))
FROM planta p
WHERE NOT EXISTS (SELECT 1 FROM historial x WHERE x.planta_id = p.id
                  AND x.tipo_evento = 'PLANTA_CREADA');

INSERT INTO historial (huerto_id, planta_id, medida_id, tipo_evento, descripcion, fecha_hora)
SELECT p.huerto_id, m.planta_id, m.id, 'MEDIDA',
       'Humedad del suelo: ' || printf('%.1f', m.humedad_suelo) || ' %', m.fecha_hora
FROM medida m JOIN planta p ON p.id = m.planta_id
WHERE NOT EXISTS (SELECT 1 FROM historial x WHERE x.medida_id = m.id
                  AND x.tipo_evento = 'MEDIDA');

INSERT INTO historial (huerto_id, planta_id, medida_id, alerta_id, tipo_evento, descripcion, fecha_hora)
SELECT p.huerto_id, a.planta_id, a.medida_id, a.id, 'ALERTA_CREADA',
       'Alerta ' || a.tipo || ': valor ' || printf('%.1f', a.valor_observado)
       || ' %, umbral ' || printf('%.1f', a.valor_umbral) || ' %', a.fecha_hora_creacion
FROM alerta a JOIN planta p ON p.id = a.planta_id
WHERE NOT EXISTS (SELECT 1 FROM historial x WHERE x.alerta_id = a.id
                  AND x.tipo_evento = 'ALERTA_CREADA');

INSERT INTO historial (huerto_id, planta_id, medida_id, alerta_id, tipo_evento, descripcion, fecha_hora)
SELECT p.huerto_id, a.planta_id, a.medida_id, a.id, 'ALERTA_CERRADA',
       'Alerta cerrada: ' || COALESCE(a.motivo_cierre, 'sin motivo'), a.fecha_hora_cierre
FROM alerta a JOIN planta p ON p.id = a.planta_id
WHERE a.fecha_hora_cierre IS NOT NULL AND NOT EXISTS
      (SELECT 1 FROM historial x WHERE x.alerta_id = a.id
       AND x.tipo_evento = 'ALERTA_CERRADA');
