-- Datos de demo del Flujo 8 sobre la base incentivos_service.
-- Antes de correrlo, los dos donantes ya tienen que existir (se dan de alta solos en incentivos
-- cuando se registran en donaciones-service). Completá sus ids, que son los de donaciones-service:
SET @cambio_de_categoria = 1;
SET @pierde_la_racha = 2;
--
-- Cómo correrlo con el compose levantado (PowerShell):
--   Get-Content docker/demo/flujo8-incentivos.sql | docker exec -i donatrack-mysql mysql -uroot -proot incentivos_service
-- Se puede correr más de una vez: cada corrida deja a los dos donantes como se describe abajo.

SET @colaborador = (SELECT id FROM categoriaDonante WHERE nombre = 'Colaborador');

-- 1) A UNA ENTREGA DE PASAR A SOSTENEDOR
-- Cumplió las tres primeras misiones de Colaborador y está en la última, "Primera Entrega".
-- Cuando una entidad confirme la recepción de una donación suya, completa la misión, gana la
-- insignia "Destino" (que n8n publica en Discord) y sube a Sostenedor.
SET @donante = (SELECT id FROM donante WHERE idExterno = @cambio_de_categoria);

UPDATE donante SET categoria_id = @colaborador WHERE id = @donante;

DELETE FROM misionCompletada WHERE donante_id = @donante AND categoria_id = @colaborador;
INSERT INTO misionCompletada (donante_id, mision_id, insignia_id, categoria_id, nombre, descripcion, objetivo, fechaCompletada)
SELECT @donante, m.id, m.insignia_id, @colaborador, m.nombre, m.descripcion, m.objetivo, TIMESTAMPADD(DAY, -3, CURRENT_TIMESTAMP)
  FROM mision m
 WHERE m.categoria_id = @colaborador AND m.nombre IN ('Manos a la Obra', 'Primeros Pasos', 'Doble Aporte');

DELETE FROM donanteInsignia
 WHERE donante_id = @donante
   AND insignia_id IN (SELECT i.id FROM insignia i JOIN mision m ON m.insignia_id = i.id WHERE m.categoria_id = @colaborador);
INSERT INTO donanteInsignia (donante_id, insignia_id, obtenidaEn, visible)
SELECT @donante, i.id, TIMESTAMPADD(DAY, -3, CURRENT_TIMESTAMP), TRUE
  FROM insignia i JOIN mision m ON m.insignia_id = i.id
 WHERE m.categoria_id = @colaborador AND m.nombre IN ('Manos a la Obra', 'Primeros Pasos', 'Doble Aporte');

DELETE FROM progresoMision WHERE donante_id = @donante;
INSERT INTO progresoMision (donante_id, mision_id, progreso, fechaInicio, fechaUltimaActualizacion)
SELECT @donante, m.id, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
  FROM mision m
 WHERE m.categoria_id = @colaborador AND m.nombre = 'Primera Entrega';

-- 2) PIERDE LA RACHA
-- Cumplió "Manos a la Obra" y va 1 de 2 en "Primeros Pasos", pero su última donación fue hace dos
-- meses. En Rankings, "Evaluar las rachas ahora" lo deja en 0 (lo mismo que hace el cron el día 1).
SET @donante = (SELECT id FROM donante WHERE idExterno = @pierde_la_racha);

UPDATE donante SET categoria_id = @colaborador WHERE id = @donante;

DELETE FROM misionCompletada WHERE donante_id = @donante AND categoria_id = @colaborador;
INSERT INTO misionCompletada (donante_id, mision_id, insignia_id, categoria_id, nombre, descripcion, objetivo, fechaCompletada)
SELECT @donante, m.id, m.insignia_id, @colaborador, m.nombre, m.descripcion, m.objetivo, TIMESTAMPADD(MONTH, -3, CURRENT_TIMESTAMP)
  FROM mision m
 WHERE m.categoria_id = @colaborador AND m.nombre = 'Manos a la Obra';

DELETE FROM progresoMision WHERE donante_id = @donante;
INSERT INTO progresoMision (donante_id, mision_id, progreso, fechaInicio, fechaUltimaActualizacion)
SELECT @donante, m.id, 1, TIMESTAMPADD(MONTH, -3, CURRENT_TIMESTAMP), TIMESTAMPADD(MONTH, -2, CURRENT_TIMESTAMP)
  FROM mision m
 WHERE m.categoria_id = @colaborador AND m.nombre = 'Primeros Pasos';
