-- Datos de demo del Flujo 4 sobre la base donaciones_service.
-- Antes de correrlo, las dos entidades y el donante ya tienen que existir (los de cualquier alta
-- desde la aplicación). Completá sus ids, que son los de donaciones-service:
SET @entidad_a = 1;
SET @entidad_b = 2;
SET @donante = 1;
--
-- Cómo correrlo con el compose levantado (PowerShell):
--   cmd /c "docker exec -i donatrack-mysql mysql -uroot -proot --default-character-set=utf8mb4 donaciones_service < docker\demo\flujo4-matchmaking.sql"
--   (con cmd /c y no con Get-Content: PowerShell 5.1 mandaría el archivo en ASCII y los acentos llegarían como ?)
-- Se puede correr más de una vez: cada corrida borra lo que dejó la anterior y lo vuelve a crear.
--
-- Qué deja armado:
--   * Dos donaciones de sillas EN_DEPOSITO, sin ranking calculado.
--   * Una necesidad extraordinaria de sillas en cada entidad, con descripciones distintas para que
--     el algoritmo semántico las ordene: "Silla de madera" se parece más a la de la entidad A y 10
--     sillas cubren mejor sus 20 que las 40 de la entidad B. El de sub-atendidos sólo mira cuántas
--     donaciones recibió cada entidad en el trimestre.
-- En Asignaciones, "Volver a ejecutar el matchmaking" calcula los rankings en segundo plano; al abrir una
-- donación se ven los dos algoritmos y las coincidencias, y al confirmar la donación pasa a
-- "Asignación realizada" y se avisa a la entidad y al donante.

-- En los WHERE va el texto literal y no @responsable: en MySQL, comparar una columna con una
-- variable de texto da "Illegal mix of collations".
SET @responsable = 'Datos de demo - Flujo 4';

-- CATÁLOGO: Mobiliario > Sillas (se reutiliza si ya existe)
INSERT INTO categoria (nombre, condicion)
SELECT 'Mobiliario', 'DURABLE' FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Mobiliario');
SET @mobiliario = (SELECT id FROM categoria WHERE nombre = 'Mobiliario');

INSERT INTO subcategoria (nombre, categoria_id)
SELECT 'Sillas', @mobiliario FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre = 'Sillas' AND categoria_id = @mobiliario);
SET @sillas = (SELECT MIN(id) FROM subcategoria WHERE nombre = 'Sillas' AND categoria_id = @mobiliario);

INSERT INTO bien (descripcion, subcategoria_id)
SELECT 'Silla de madera', @sillas FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM bien WHERE descripcion = 'Silla de madera' AND subcategoria_id = @sillas);
SET @silla_de_madera = (SELECT MIN(id) FROM bien WHERE descripcion = 'Silla de madera' AND subcategoria_id = @sillas);

INSERT INTO bien (descripcion, subcategoria_id)
SELECT 'Silla plástica', @sillas FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM bien WHERE descripcion = 'Silla plástica' AND subcategoria_id = @sillas);
SET @silla_plastica = (SELECT MIN(id) FROM bien WHERE descripcion = 'Silla plástica' AND subcategoria_id = @sillas);

-- LIMPIEZA DE LA CORRIDA ANTERIOR
-- Las donaciones del seed se reconocen por el responsable de sus estados; las necesidades, por su
-- descripción dentro de las dos entidades. Con el sistema andando, el cron del matchmaking puede
-- estar guardando puntajes en este momento: por eso las necesidades se dan de baja (como cuando la
-- entidad las cierra) en lugar de borrarlas, y las donaciones se retiran del depósito antes de borrarlas.
UPDATE necesidad SET fecha_baja = CURRENT_TIMESTAMP
 WHERE entidad_id IN (@entidad_a, @entidad_b) AND fecha_baja IS NULL
   AND descripcion IN ('Sillas de madera para el comedor', 'Sillas para el aula nueva');

-- El responsable vive en estadoDonacion, que se borra antes que la donación: los ids se anotan antes.
CREATE TABLE IF NOT EXISTS seedDonacionesABorrar (id BIGINT);
DELETE FROM seedDonacionesABorrar;
INSERT INTO seedDonacionesABorrar (id)
SELECT DISTINCT donacion_id FROM estadoDonacion WHERE responsable = 'Datos de demo - Flujo 4';
INSERT INTO estadoDonacion (estado, fecha, responsable, rolDelResponsable, donacion_id)
SELECT 'VENCIDA', CURRENT_TIMESTAMP, 'Datos de demo - Flujo 4', 'ADMIN', id FROM seedDonacionesABorrar;
DELETE FROM asignacion WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM destacado WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM bienDonado WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM scoreNecesidad
 WHERE ejecucion_id IN (SELECT e.id FROM ejecucionMatchmaking e WHERE e.donacion_id IN (SELECT id FROM seedDonacionesABorrar));
DELETE FROM ejecucionMatchmaking WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM estadoDonacion WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM donacion WHERE id IN (SELECT id FROM seedDonacionesABorrar);
DROP TABLE seedDonacionesABorrar;

-- NECESIDADES: una extraordinaria de sillas en cada entidad
INSERT INTO necesidad (descripcion, motivo, subcategoria_id, cantidadRequerida, unidad, tipo, entidad_id)
VALUES ('Sillas de madera para el comedor', 'Inundación en el comedor', @sillas, 20, 'UNIDADES', 'EXTRAORDINARIA', @entidad_a);
INSERT INTO necesidad (descripcion, motivo, subcategoria_id, cantidadRequerida, unidad, tipo, entidad_id)
VALUES ('Sillas para el aula nueva', 'Se abre un aula más', @sillas, 40, 'UNIDADES', 'EXTRAORDINARIA', @entidad_b);

-- DONACIONES EN DEPÓSITO: 10 sillas de madera usadas y 6 sillas plásticas nuevas
INSERT INTO donacion (donante_id, descripcion, subcategoria_id, estadoFisico)
VALUES (@donante, 'Silla de madera', @sillas, 'USADO');
SET @madera = (SELECT MAX(id) FROM donacion WHERE donante_id = @donante AND descripcion = 'Silla de madera');
INSERT INTO bienDonado (bien_id, cantidad, unidad, estadoFisico, donacion_id)
VALUES (@silla_de_madera, 10, 'UNIDADES', 'USADO', @madera);
INSERT INTO estadoDonacion (estado, fecha, responsable, rolDelResponsable, donacion_id)
VALUES ('EN_DEPOSITO', TIMESTAMPADD(DAY, -1, CURRENT_TIMESTAMP), @responsable, 'ADMIN', @madera);

INSERT INTO donacion (donante_id, descripcion, subcategoria_id, estadoFisico)
VALUES (@donante, 'Silla plástica', @sillas, 'NUEVO');
SET @plastica = (SELECT MAX(id) FROM donacion WHERE donante_id = @donante AND descripcion = 'Silla plástica');
INSERT INTO bienDonado (bien_id, cantidad, unidad, estadoFisico, donacion_id)
VALUES (@silla_plastica, 6, 'UNIDADES', 'NUEVO', @plastica);
INSERT INTO estadoDonacion (estado, fecha, responsable, rolDelResponsable, donacion_id)
VALUES ('EN_DEPOSITO', TIMESTAMPADD(DAY, -1, CURRENT_TIMESTAMP), @responsable, 'ADMIN', @plastica);
