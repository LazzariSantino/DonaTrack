-- Datos de demo del Flujo 7 sobre la base donaciones_service.
-- Antes de correrlo, la entidad (la que entra a mostrar su panel) y el donante ya tienen que existir.
-- Completá sus ids, que son los de donaciones-service:
SET @entidad = 1;
SET @donante = 1;
--
-- Cómo correrlo con el compose levantado (PowerShell):
--   cmd /c "docker exec -i donatrack-mysql mysql -uroot -proot --default-character-set=utf8mb4 donaciones_service < docker\demo\flujo7-cobertura.sql"
--   (con cmd /c y no con Get-Content: PowerShell 5.1 mandaría el archivo en ASCII y los acentos llegarían como ?)
-- Se puede correr más de una vez: cada corrida borra lo que dejó la anterior y lo vuelve a crear.
--
-- Qué deja armado en Necesidades de la entidad (todas con la recepción ya confirmada):
--   * Sillas, extraordinaria de 30: recibió 6. Parcialmente cubierta, faltan 24 y sigue pidiendo.
--   * Mesas, extraordinaria de 2: recibió 2. Satisfecha: no vuelve a pedir ni entra al matchmaking.
--   * Fideos secos, recurrente semanal de 100: arrancó hace 8 días y recibió 100 hace 3, en el período
--     anterior. El período vigente empezó ayer, así que vuelve a pedir 100 sin que la entidad haga nada,
--     y la tarjeta muestra el período anterior como satisfecho.

-- En los WHERE va el texto literal y no @responsable: en MySQL, comparar una columna con una
-- variable de texto da "Illegal mix of collations".
SET @responsable = 'Datos de demo - Flujo 7';

-- CATÁLOGO (se reutiliza si ya existe)
INSERT INTO categoria (nombre, condicion)
SELECT 'Mobiliario', 'DURABLE' FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Mobiliario');
SET @mobiliario = (SELECT id FROM categoria WHERE nombre = 'Mobiliario');
INSERT INTO categoria (nombre, condicion)
SELECT 'Alimentos', 'PERECEDERO' FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Alimentos');
SET @alimentos = (SELECT id FROM categoria WHERE nombre = 'Alimentos');

INSERT INTO subcategoria (nombre, categoria_id)
SELECT 'Sillas', @mobiliario FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre = 'Sillas' AND categoria_id = @mobiliario);
SET @sillas = (SELECT MIN(id) FROM subcategoria WHERE nombre = 'Sillas' AND categoria_id = @mobiliario);
INSERT INTO subcategoria (nombre, categoria_id)
SELECT 'Mesas', @mobiliario FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre = 'Mesas' AND categoria_id = @mobiliario);
SET @mesas = (SELECT MIN(id) FROM subcategoria WHERE nombre = 'Mesas' AND categoria_id = @mobiliario);
INSERT INTO subcategoria (nombre, categoria_id)
SELECT 'Fideos secos', @alimentos FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM subcategoria WHERE nombre = 'Fideos secos' AND categoria_id = @alimentos);
SET @fideos = (SELECT MIN(id) FROM subcategoria WHERE nombre = 'Fideos secos' AND categoria_id = @alimentos);

INSERT INTO frecuencia (nombre, cantidadDeDias)
SELECT 'Semanal', 7 FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM frecuencia WHERE nombre = 'Semanal');
SET @semanal = (SELECT id FROM frecuencia WHERE nombre = 'Semanal');

INSERT INTO bien (descripcion, subcategoria_id)
SELECT 'Silla de madera', @sillas FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM bien WHERE descripcion = 'Silla de madera' AND subcategoria_id = @sillas);
SET @bien_silla = (SELECT MIN(id) FROM bien WHERE descripcion = 'Silla de madera' AND subcategoria_id = @sillas);
INSERT INTO bien (descripcion, subcategoria_id)
SELECT 'Mesa rectangular', @mesas FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM bien WHERE descripcion = 'Mesa rectangular' AND subcategoria_id = @mesas);
SET @bien_mesa = (SELECT MIN(id) FROM bien WHERE descripcion = 'Mesa rectangular' AND subcategoria_id = @mesas);
INSERT INTO bien (descripcion, subcategoria_id)
SELECT 'Paquete de fideos secos', @fideos FROM (SELECT 1 AS x) uno
 WHERE NOT EXISTS (SELECT 1 FROM bien WHERE descripcion = 'Paquete de fideos secos' AND subcategoria_id = @fideos);
SET @bien_fideos = (SELECT MIN(id) FROM bien WHERE descripcion = 'Paquete de fideos secos' AND subcategoria_id = @fideos);

-- LIMPIEZA DE LA CORRIDA ANTERIOR
-- Las donaciones del seed se reconocen por el responsable de sus estados; las necesidades, por su
-- descripción dentro de la entidad. Con el sistema andando, el cron del matchmaking puede estar
-- guardando puntajes de esas necesidades: por eso se dan de baja (como cuando la entidad las
-- cierra) en lugar de borrarlas. Las donaciones del seed ya están entregadas, el matchmaking no las toca.
UPDATE necesidad SET fecha_baja = CURRENT_TIMESTAMP
 WHERE entidad_id = @entidad AND fecha_baja IS NULL
   AND descripcion IN ('Sillas para el comedor', 'Mesas para el comedor', 'Fideos secos para el comedor');

CREATE TABLE IF NOT EXISTS seedDonacionesABorrar (id BIGINT);
DELETE FROM seedDonacionesABorrar;
INSERT INTO seedDonacionesABorrar (id)
SELECT DISTINCT donacion_id FROM estadoDonacion WHERE responsable = 'Datos de demo - Flujo 7';
DELETE FROM asignacion WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM destacado WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM bienDonado WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM scoreNecesidad
 WHERE ejecucion_id IN (SELECT e.id FROM ejecucionMatchmaking e WHERE e.donacion_id IN (SELECT id FROM seedDonacionesABorrar));
DELETE FROM ejecucionMatchmaking WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM estadoDonacion WHERE donacion_id IN (SELECT id FROM seedDonacionesABorrar);
DELETE FROM donacion WHERE id IN (SELECT id FROM seedDonacionesABorrar);
DROP TABLE seedDonacionesABorrar;

-- 1) SILLAS: extraordinaria de 30, recibió 6 ayer
INSERT INTO necesidad (descripcion, motivo, subcategoria_id, cantidadRequerida, unidad, tipo, entidad_id)
VALUES ('Sillas para el comedor', 'Inundación en el comedor', @sillas, 30, 'UNIDADES', 'EXTRAORDINARIA', @entidad);
SET @necesidad = (SELECT MAX(id) FROM necesidad WHERE entidad_id = @entidad AND descripcion = 'Sillas para el comedor');
SET @dia = TIMESTAMPADD(DAY, -1, CURRENT_TIMESTAMP);

INSERT INTO donacion (donante_id, descripcion, subcategoria_id, estadoFisico)
VALUES (@donante, 'Silla de madera', @sillas, 'USADO');
SET @donacion = (SELECT MAX(id) FROM donacion WHERE donante_id = @donante AND subcategoria_id = @sillas);
INSERT INTO bienDonado (bien_id, cantidad, unidad, estadoFisico, donacion_id)
VALUES (@bien_silla, 6, 'UNIDADES', 'USADO', @donacion);
INSERT INTO asignacion (donacion_id, fechaDeAsignacion, cantidadAsignada, necesidad_id)
VALUES (@donacion, TIMESTAMPADD(DAY, -4, @dia), 6, @necesidad);
INSERT INTO estadoDonacion (estado, fecha, responsable, rolDelResponsable, donacion_id) VALUES
  ('EN_DEPOSITO',          TIMESTAMPADD(DAY, -5, @dia),  @responsable, 'ADMIN',   @donacion),
  ('ASIGNACION_REALIZADA', TIMESTAMPADD(DAY, -4, @dia),  @responsable, 'ADMIN',   @donacion),
  ('LISTA_PARA_ENTREGAR',  TIMESTAMPADD(DAY, -3, @dia),  @responsable, 'SERVICIO', @donacion),
  ('EN_TRASLADO',          TIMESTAMPADD(HOUR, -2, @dia), @responsable, 'CHOFER',  @donacion),
  ('ENTREGADA',            @dia,                         @responsable, 'ENTIDAD', @donacion);

-- 2) MESAS: extraordinaria de 2, recibió las 2 hace dos días
INSERT INTO necesidad (descripcion, motivo, subcategoria_id, cantidadRequerida, unidad, tipo, entidad_id)
VALUES ('Mesas para el comedor', 'Inundación en el comedor', @mesas, 2, 'UNIDADES', 'EXTRAORDINARIA', @entidad);
SET @necesidad = (SELECT MAX(id) FROM necesidad WHERE entidad_id = @entidad AND descripcion = 'Mesas para el comedor');
SET @dia = TIMESTAMPADD(DAY, -2, CURRENT_TIMESTAMP);

INSERT INTO donacion (donante_id, descripcion, subcategoria_id, estadoFisico)
VALUES (@donante, 'Mesa rectangular', @mesas, 'NUEVO');
SET @donacion = (SELECT MAX(id) FROM donacion WHERE donante_id = @donante AND subcategoria_id = @mesas);
INSERT INTO bienDonado (bien_id, cantidad, unidad, estadoFisico, donacion_id)
VALUES (@bien_mesa, 2, 'UNIDADES', 'NUEVO', @donacion);
INSERT INTO asignacion (donacion_id, fechaDeAsignacion, cantidadAsignada, necesidad_id)
VALUES (@donacion, TIMESTAMPADD(DAY, -4, @dia), 2, @necesidad);
INSERT INTO estadoDonacion (estado, fecha, responsable, rolDelResponsable, donacion_id) VALUES
  ('EN_DEPOSITO',          TIMESTAMPADD(DAY, -5, @dia),  @responsable, 'ADMIN',   @donacion),
  ('ASIGNACION_REALIZADA', TIMESTAMPADD(DAY, -4, @dia),  @responsable, 'ADMIN',   @donacion),
  ('LISTA_PARA_ENTREGAR',  TIMESTAMPADD(DAY, -3, @dia),  @responsable, 'SERVICIO', @donacion),
  ('EN_TRASLADO',          TIMESTAMPADD(HOUR, -2, @dia), @responsable, 'CHOFER',  @donacion),
  ('ENTREGADA',            @dia,                         @responsable, 'ENTIDAD', @donacion);

-- 3) FIDEOS SECOS: recurrente semanal de 100. Arrancó hace 8 días (el período vigente empezó ayer)
-- y recibió 100 paquetes hace 3 días, dentro del período anterior.
INSERT INTO necesidad (descripcion, motivo, subcategoria_id, cantidadRequerida, unidad, tipo, frecuencia_id,
                       fechaInicio, entidad_id)
VALUES ('Fideos secos para el comedor', NULL, @fideos, 100, 'UNIDADES', 'RECURRENTE', @semanal,
        TIMESTAMPADD(DAY, -8, CURRENT_TIMESTAMP), @entidad);
SET @necesidad = (SELECT MAX(id) FROM necesidad WHERE entidad_id = @entidad AND descripcion = 'Fideos secos para el comedor');
SET @dia = TIMESTAMPADD(DAY, -3, CURRENT_TIMESTAMP);
SET @vence = CAST(TIMESTAMPADD(DAY, 120, CURRENT_DATE) AS DATE);

INSERT INTO donacion (donante_id, descripcion, subcategoria_id, fechaVencimiento)
VALUES (@donante, 'Paquete de fideos secos', @fideos, @vence);
SET @donacion = (SELECT MAX(id) FROM donacion WHERE donante_id = @donante AND subcategoria_id = @fideos);
INSERT INTO bienDonado (bien_id, cantidad, unidad, fechaVencimiento, donacion_id)
VALUES (@bien_fideos, 100, 'UNIDADES', @vence, @donacion);
INSERT INTO asignacion (donacion_id, fechaDeAsignacion, cantidadAsignada, necesidad_id)
VALUES (@donacion, TIMESTAMPADD(DAY, -2, @dia), 100, @necesidad);
INSERT INTO estadoDonacion (estado, fecha, responsable, rolDelResponsable, donacion_id) VALUES
  ('EN_DEPOSITO',          TIMESTAMPADD(DAY, -3, @dia),  @responsable, 'ADMIN',   @donacion),
  ('ASIGNACION_REALIZADA', TIMESTAMPADD(DAY, -2, @dia),  @responsable, 'ADMIN',   @donacion),
  ('LISTA_PARA_ENTREGAR',  TIMESTAMPADD(DAY, -1, @dia),  @responsable, 'SERVICIO', @donacion),
  ('EN_TRASLADO',          TIMESTAMPADD(HOUR, -2, @dia), @responsable, 'CHOFER',  @donacion),
  ('ENTREGADA',            @dia,                         @responsable, 'ENTIDAD', @donacion);
