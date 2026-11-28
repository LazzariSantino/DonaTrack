# Catálogo de insignias con imagen

Fecha: 24/11/2026 · Estado: aprobado

## Para qué

Hoy cada misión crea su propia insignia, que es solo un nombre y una descripción. La imagen es
una ruta inventada (`insignias/<nombre>.png`) que no apunta a ningún archivo, y el donante ve un
tilde genérico. El grupo quiere que las insignias sean **piezas propias, con su imagen** (generada
con Gemini). El admin las carga en un catálogo y después decide qué misión otorga cada una. La
imagen que carga es la que el donante ve en su perfil. Después, en otro trabajo, es la que se
publica en Instagram cuando alguien la gana.

Es el primero de cuatro trabajos: 1) este catálogo, 2) perfil público en modal desde los
rankings, 3) banco de archivos estáticos, 4) publicación en Instagram con n8n. Este diseño cubre
solo el 1.

## Objetivos

- El admin crea, edita y borra insignias (nombre, descripción, imagen) en una pantalla propia.
- El admin elige en cada misión una insignia del catálogo, en lugar de escribirla. Toda misión
  tiene insignia, y solo se le puede asignar una insignia que tenga imagen.
- Cada insignia está en **una sola misión a la vez** (decisión del grupo: opción B).
- El donante ve la imagen de cada insignia en su perfil y en incentivos.
- Los datos que ya existen (misiones, insignias, insignias ganadas) se conservan sin
  intervención manual.

## Fuera de alcance

- El modal con el perfil público (trabajo 2), MinIO (trabajo 3), Instagram y n8n (trabajo 4).
- Cambiar cómo se calcula el ranking. Lo que cambia en cómo se otorgan es solo lo necesario para
  las insignias que se mueven (ver Modelo).
- `notificaciones-service`: no cambia, porque toda misión tiene insignia.
- Que el donante elija o suba imágenes.

## Lo que no puede pasar

- Que un donante pierda una insignia ganada, o que se le duplique.
- Que una misión en curso deje de funcionar por la migración.
- Que el servicio no arranque sobre una base existente, sea la del docker local o la cargada
  desde `docker/datos-de-prueba/mysql.sql`.

## Enfoques considerados

- **A. La misión apunta a una insignia, y una insignia puede estar en varias misiones.** Es lo
  más flexible, pero permite misiones que dan una insignia que el donante ya tiene. No elegido.
- **B. La misión apunta a una insignia, y cada insignia está en una sola misión a la vez.**
  ← **Elegido por el grupo.** Para pasar la insignia X de la misión M1 a la M2, primero se le
  asigna a M1 otra insignia (con imagen), y después X a M2.
- **C. Dejar `insignia.mision_id` y solo cambiar a qué misión apunta.** No sirve: una insignia
  no puede existir sin misión, y entonces no hay catálogo.

## Diseño (decidido)

### Modelo (incentivos-service)

- La relación se da vuelta. `Mision` tiene `@OneToOne` (o `@ManyToOne` con restricción única)
  hacia `Insignia` en una columna nueva `mision.insignia_id`, **única**. En la base queda anulable,
  para que la migración pueda agregarla sobre tablas con datos, pero toda misión tiene insignia.
- `Insignia` deja de conocer a su misión: se quitan el campo `mision` y la columna
  `insignia.mision_id`.
- Insignia: `nombre` (obligatorio, hasta 255), `descripcion` (opcional, hasta 255), `imagen`
  (opcional: URL que devuelve el front, por ejemplo `/subidas/insignias/<uuid>.png`).
- `Insignia.editar(...)` también cambia la imagen. Se reemplaza la imagen anterior; no se guarda
  historial.
- **Nombres únicos** entre insignias, sin distinguir mayúsculas (mismo criterio que las
  categorías), para que el desplegable no sea ambiguo.
- **Toda misión tiene insignia** (decisión del grupo). Una insignia se puede cargar en el catálogo
  sin imagen, pero **solo se puede asignar a una misión si tiene imagen**. Al crear una misión, o
  al cambiarle la insignia, se rechaza una sin imagen. Editar una misión dejándole la misma
  insignia se acepta siempre, aunque sea una de antes de este cambio sin imagen, para no trabar
  la edición de las misiones existentes hasta que suban las imágenes. Así nunca sale un mail ni
  una publicación sin insignia.
- **Una misión retirada sigue ocupando su insignia.** Para usarla en otra misión, primero se le
  asigna otra a la retirada.
- **Borrar** una insignia: solo si no está asignada a ninguna misión y ningún donante la ganó
  (no hay filas en `donanteInsignia`). Si no, se rechaza con un mensaje claro. Las ganadas no se
  borran nunca.
- Asignar a una misión una insignia que ya está en otra: se **rechaza** con un mensaje que nombra
  la misión que la tiene. No se mueve sola.
- **Una insignia ya ganada se puede pasar a otra misión** (decisión del grupo). Para que
  la historia no cambie, se desnormaliza: `MisionCompletada` guarda la insignia que otorgó la
  misión en el momento de completarla (`misionCompletada.insignia_id`). El historial de
  misiones cumplidas (`IncentivosMapper.toResponse(MisionCompletada)` → "+Insignia X" en
  `incentivos.html`) muestra esa, no la que la misión tiene hoy.
- **Las insignias del donante son un conjunto** (decisión del grupo). `DonanteInsignia` sigue
  siendo la fuente de las ganadas y de su visibilidad, sin repetidos. Si una misión otorga una
  insignia que el donante ya tiene, queda la que tenía, con su fecha de obtención original y su
  visibilidad: no se crea otra fila y no hay dos para ocultar. La misión completada registra la
  insignia igual.
- **El aviso y la difusión salen igual que siempre**, la tuviera o no el donante: el mail nombra
  la insignia y n8n la publica.
- **"Por obtener"** (incentivos del donante, armado en `DonanteController` con las insignias de
  las misiones en curso y pendientes) excluye las que el donante ya ganó.

### Migración (al arrancar incentivos-service)

`ddl-auto=update` agrega `mision.insignia_id` pero no borra `insignia.mision_id`, que es
`NOT NULL`. Así, crear una insignia suelta fallaría. Un paso de arranque idempotente, del estilo
de `CargadorCatalogoInicial`:

Todo esto corre **una sola vez, solo si existe la columna `insignia.mision_id`**, en este orden:

1. Completa `misionCompletada.insignia_id` con la insignia que tenía cada misión según la
   asignación vieja (la de `insignia.mision_id`).
2. Copia cada asignación a `mision.insignia_id = insignia.id`.
3. A las imágenes que no empiezan con `/subidas/` (las rutas inventadas de hoy) les pone `NULL`.
   Con la condición de arriba, no vuelve a correr cuando, en el trabajo 3, las URL pasen a ser
   de MinIO.
4. Borra `insignia.mision_id`, con su FK y su índice único.

Tiene que correr antes de que algo use el catálogo, y en una transacción, o de forma que un
corte a mitad de camino se pueda reanudar sin perder asignaciones.
`CargadorCatalogoInicial` pasa a crear las insignias del catálogo inicial sin imagen y a
asignarlas con la relación nueva.

### API (incentivos-service, solo admin, como el resto de `/catalogo`)

- `GET /incentivos-service/catalogo/insignias`: todas, con la misión asignada (id, nombre,
  activa) o vacío, y si alguien la ganó (para saber si se puede borrar).
- `POST /incentivos-service/catalogo/insignias` y `PUT .../insignias/{id}`: nombre, descripción,
  imagen.
- `DELETE .../insignias/{id}`: con las reglas de arriba.
- `MisionRequest`: en lugar de `insignia` y `descripcionInsignia` (texto), lleva `insigniaId`,
  obligatorio. Crear y editar una misión valida que la insignia exista y que esté libre y tenga
  imagen, o que ya sea de esa misión.
- `MisionDelCatalogoResponse` y el catálogo exponen la insignia asignada (id, nombre, imagen).

### Front (front-server)

- **Pantalla nueva "Insignias"** en el panel del admin, al lado de "Misiones y categorías":
  tabla con miniatura, nombre, descripción y misión asignada ("Sin asignar" si no tiene); un
  formulario para crear o editar con subida de imagen; y un botón para borrar, solo cuando se
  puede. Mismos patrones Thymeleaf que `admin-incentivos.html` (`th:object`, `th:field`,
  `th:errors`).
- La imagen se sube con `FotosService.guardarUna(foto, "insignias")`, con las mismas reglas de
  tipo y tamaño que las demás fotos. Al reemplazar o borrar, la imagen vieja se borra con
  `FotosService.borrar`. Si el servicio rechaza el pedido, se borra la imagen recién guardada
  (como ya se hace con las demás fotos).
- **Formulario de misión:** "Insignia que otorga" y "Por qué se otorga" (texto) se reemplazan por
  un desplegable obligatorio con las insignias libres que tienen imagen, más la actual de esa
  misión. Si no hay ninguna disponible, lo dice y enlaza a la pantalla de Insignias. En la
  pantalla de Insignias, las que no tienen imagen se marcan "Sin imagen: no se puede asignar".
- **Perfil y incentivos del donante:** cada insignia ganada muestra su imagen (con `alt` = nombre)
  en lugar del ícono de tilde. Si no tiene imagen, queda el tilde. También las "por obtener" de
  incentivos, en gris como hoy.

### Datos de prueba y documentación

- `docker/datos-de-prueba/mysql.sql`: la tabla `insignia` y la columna nueva tienen que quedar
  coherentes con el modelo nuevo, o la migración de arranque tiene que resolverlo al cargarla.
  Hay que verificar las dos cosas.
- `docs/diagrams/modelo-dominio-incentivos.puml`: `Mision --> "1" Insignia` en lugar de
  `Insignia --> "1" Mision`, y quitar `Insignia.mision`.

## Decisiones de Claude (para revisar)

- La migración corre una sola vez, condicionada a que exista la columna vieja.
- Nombres de insignia únicos, sin distinguir mayúsculas.
- Asignar una insignia ocupada se rechaza; no se mueve sola.
- Solo se puede borrar una insignia sin asignar que nadie ganó.
- Las imágenes inventadas de hoy quedan en `NULL`; se ve el tilde hasta que suban las de Gemini.
- Editar una misión dejándole su insignia actual se acepta aunque esa insignia no tenga imagen.

## Lo que queda a criterio de quien implementa

- `@OneToOne` contra `@ManyToOne` + `unique` en el mapeo JPA, siempre que el resultado sea una
  columna `mision.insignia_id` única.
- Cómo detectar la columna vieja en la migración (metadatos JDBC o `information_schema`).
- La distribución exacta de la pantalla de Insignias, siguiendo el estilo de las demás pantallas
  del admin.
- Tests: dominio (asignación única, borrado permitido o rechazado), migración sobre una base con
  la columna vieja, servicio de catálogo, y controladores del front con subida de imagen.
