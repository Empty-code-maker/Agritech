-- Datos de muestra para probar las gráficas.

-- Usa el huerto creado anteriormente, para que este de demo aparezca
-- junto a los huertos ya existentes.
UPDATE huerto
SET usuario_id = (SELECT id FROM usuario WHERE nombre_usuario = '__agritech_demo_local__')
WHERE usuario_id = (SELECT id FROM usuario WHERE nombre_usuario = '__agritech_demo_graficas__')
  AND EXISTS (SELECT 1 FROM usuario WHERE nombre_usuario = '__agritech_demo_local__');
DELETE FROM usuario
WHERE nombre_usuario = '__agritech_demo_graficas__'
  AND NOT EXISTS (SELECT 1 FROM huerto WHERE usuario_id = usuario.id);

INSERT INTO huerto (usuario_id, nombre, ubicacion, tipo_ubicacion, area_total_m2, descripcion, fecha_alta)
SELECT u.id, 'Huerto de demostración', 'Madrid', 'Ciudad', 60.0,
       'Huerto de ejemplo con lecturas y alertas para las gráficas.', strftime('%Y-%m-%dT%H:%M:%S', 'now')
FROM usuario u
WHERE u.nombre_usuario = '__agritech_demo_local__'
  AND NOT EXISTS (SELECT 1 FROM huerto h WHERE h.usuario_id = u.id AND h.nombre = 'Huerto de demostración');

INSERT OR IGNORE INTO estado_riego (huerto_id, activo, modo, fecha_hora_ultimo_cambio)
SELECT h.id, 0, 'MANUAL', NULL
FROM huerto h JOIN usuario u ON u.id = h.usuario_id
WHERE u.nombre_usuario = '__agritech_demo_local__' AND h.nombre = 'Huerto de demostración';

INSERT INTO planta (nombre, huerto_id, area_m2, especie, ubicacion_zona, fecha_alta)
SELECT datos.nombre, h.id, datos.area_m2, datos.especie, datos.zona, strftime('%Y-%m-%dT%H:%M:%S', 'now')
FROM (SELECT 'Tomate' AS nombre, 8.0 AS area_m2, 'Solanum lycopersicum' AS especie, 'Invernadero' AS zona
      UNION ALL SELECT 'Albahaca', 4.0, 'Ocimum basilicum', 'Bancal norte'
      UNION ALL SELECT 'Lechuga', 6.0, 'Lactuca sativa', 'Bancal sur') datos
JOIN huerto h ON h.nombre = 'Huerto de demostración'
JOIN usuario u ON u.id = h.usuario_id AND u.nombre_usuario = '__agritech_demo_local__'
WHERE NOT EXISTS (SELECT 1 FROM planta p WHERE p.huerto_id = h.id AND p.nombre = datos.nombre);

INSERT INTO umbral_planta (planta_id, humedad_suelo_minima, fecha_hora_actualizacion)
SELECT p.id, CASE p.nombre WHEN 'Tomate' THEN 30.0 WHEN 'Albahaca' THEN 35.0 ELSE 40.0 END,
       strftime('%Y-%m-%dT%H:%M:%S', 'now')
FROM planta p JOIN huerto h ON h.id = p.huerto_id JOIN usuario u ON u.id = h.usuario_id
WHERE u.nombre_usuario = '__agritech_demo_local__' AND h.nombre = 'Huerto de demostración'
  AND p.nombre IN ('Tomate', 'Albahaca', 'Lechuga')
ON CONFLICT(planta_id) DO UPDATE SET
    humedad_suelo_minima = excluded.humedad_suelo_minima,
    fecha_hora_actualizacion = excluded.fecha_hora_actualizacion;

WITH lecturas(nombre, dias, humedad) AS (
    VALUES ('Tomate', 6, 58.0), ('Tomate', 5, 54.0), ('Tomate', 4, 49.0),
           ('Tomate', 3, 45.0), ('Tomate', 2, 39.0), ('Tomate', 1, 34.0), ('Tomate', 0, 52.0),
           ('Albahaca', 6, 46.0), ('Albahaca', 5, 41.0), ('Albahaca', 4, 37.0),
           ('Albahaca', 3, 32.0), ('Albahaca', 2, 28.0), ('Albahaca', 1, 43.0), ('Albahaca', 0, 48.0),
           ('Lechuga', 6, 52.0), ('Lechuga', 5, 47.0), ('Lechuga', 4, 42.0),
           ('Lechuga', 3, 38.0), ('Lechuga', 2, 33.0), ('Lechuga', 1, 45.0), ('Lechuga', 0, 50.0)
)
INSERT INTO medida (planta_id, humedad_suelo, fecha_hora)
SELECT p.id, l.humedad, strftime('%Y-%m-%dT12:00:00', 'now', printf('-%d day', l.dias))
FROM lecturas l
JOIN planta p ON p.nombre = l.nombre
JOIN huerto h ON h.id = p.huerto_id AND h.nombre = 'Huerto de demostración'
JOIN usuario u ON u.id = h.usuario_id AND u.nombre_usuario = '__agritech_demo_local__'
WHERE NOT EXISTS (
    SELECT 1 FROM medida m
    WHERE m.planta_id = p.id
      AND m.fecha_hora = strftime('%Y-%m-%dT12:00:00', 'now', printf('-%d day', l.dias))
);

INSERT INTO alerta (planta_id, medida_id, tipo, valor_observado, valor_umbral,
                    fecha_hora_creacion, fecha_hora_cierre, motivo_cierre)
SELECT p.id, m.id, 'HUMEDAD_BAJA', m.humedad_suelo,
       CASE p.nombre WHEN 'Tomate' THEN 30.0 WHEN 'Albahaca' THEN 35.0 ELSE 40.0 END,
       m.fecha_hora, replace(datetime(m.fecha_hora, '+1 hour'), ' ', 'T'), 'RECUPERADA'
FROM medida m JOIN planta p ON p.id = m.planta_id
JOIN huerto h ON h.id = p.huerto_id JOIN usuario u ON u.id = h.usuario_id
WHERE u.nombre_usuario = '__agritech_demo_local__' AND h.nombre = 'Huerto de demostración'
  AND m.humedad_suelo < CASE p.nombre WHEN 'Tomate' THEN 30.0 WHEN 'Albahaca' THEN 35.0 ELSE 40.0 END
  AND NOT EXISTS (SELECT 1 FROM alerta a WHERE a.medida_id = m.id AND a.tipo = 'HUMEDAD_BAJA');
