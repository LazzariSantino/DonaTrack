# Datos de demo: plan de trabajo

> Para retomar en una sesión nueva. Escrito el 24/11/2026 (noche), sobre `entrega6` en `10faf61`.
> Antes de construir: confirmar con Tomás el enfoque (sección 3). Las imágenes de las insignias
> ya están generadas, en `~/Downloads/` (sección 6.1): falta verificarlas y copiarlas al repo.

## 1. Qué se quiere

- **Un comando** que, partiendo de una base **vacía**, deje DonaTrack «viva»: muchas entidades en el
  mapa, donantes con historia, donaciones en todos los estados, rutas, entregas con fotos en la
  portada, misiones, insignias, rankings de meses anteriores y avisos en las bandejas.
- El mismo comando en **desarrollo** y en la **VM** (`donatrack14.chilecentral.cloudapp.azure.com`).
- Que cada flujo del documento de la cátedra («[DDSI UTN] TPA 2026 - Entrega final - Flujos mínimos
  esperados») arranque con **sus propios datos**, en el estado exacto que pide su precondición, sin
  depender de que otro flujo haya salido bien (consideración G1).
- **No objetivos:** migrar los datos actuales ni restaurar el dump viejo de `docker/datos-de-prueba`
  (fechas de octubre, no está montado). Se empieza de 0.

## 2. Lo que hay hoy (verificado el 24/11)

- **Seeds SQL sueltos** en `docker/demo/`: `flujo4-matchmaking.sql`, `flujo7-cobertura.sql` y
  `flujo8-incentivos.sql`. Hay que completarles ids a mano (`SET @x = ...`); el e2e los corre con
  `correrSeed` (`e2e/apoyo/entorno.ts`). Sirven de referencia del estado que necesita cada flujo.
- **Catálogos que se crean solos al arrancar:** el admin inicial (`AdminInicialSeeder`, auth), los
  algoritmos del matchmaking (`AlgoritmosSeeder`, donaciones) y las 3 categorías de donante con 15
  misiones e insignias **sin imagen** (`CargadorCatalogoInicial`, incentivos).
- **Lo que no existe en una base vacía:** categorías y subcategorías de bienes (se crean desde el
  admin, `CatalogoController`), entidades, donantes, camiones, choferes y todo lo demás.
- **APIs que sirven para sembrar:**
  - Cargas con fecha en el pasado: `CargaDonacionCreateRequest` tiene `fechaDeCarga`.
  - Entidades con coordenadas: `EntidadCreateRequest` acepta `latitud` y `longitud`, así no se
    geocodifica con Nominatim (1 pedido por segundo).
  - Camiones y choferes: `POST /logistica-service/camiones` y `POST /logistica-service/choferes`.
  - Registro de donantes y entidades: por el front (`/registro`, con CSRF), como hace
    `e2e/tests/usuarios.setup.ts`.
- **Fotos:** van al depósito de Azure (Azurite en local) a través de `FotosService` del front. Las
  insignias **solo aceptan JPG** desde #82.
- **Padrón de 20.000 filas:** `e2e/datos/donantes-20000.csv`.

## 3. Enfoque propuesto (decidir con Tomás antes de construir)

**Recomendado: un «sembrador» que usa las APIs del sistema, corriendo como contenedor de un solo uso.**

```bash
docker compose --profile demo run --rm sembrador            # en desarrollo
docker compose -f docker-compose.yml -f docker-compose.prod.yml --profile demo run --rm sembrador   # en la VM
```

- Un script (Python 3 solo con la biblioteca estándar, o Java si el equipo lo prefiere) en
  `docker/demo/sembrador/`, con su `Dockerfile`, declarado en `docker-compose.yml` con
  `profiles: [demo]` para que no arranque con el resto.
- Entra por la red interna: login del admin en auth, pedidos al gateway con ese token y, para lo
  que lleva fotos (insignias, bienes, recepciones, portada), por los formularios del front con
  sesión y CSRF, igual que el e2e.
- **Por qué así:** cada servicio mantiene sus invariantes y sus eventos (auth ↔ donaciones ↔
  incentivos ↔ logística quedan coherentes solos, con los ids que asigna cada uno), y no hay que
  instalar nada en la VM.
- **Lo que no sale por API** (historia de meses anteriores en incentivos: rankings pasados,
  misiones completadas y rachas) se completa al final con SQL generado por el mismo sembrador,
  como ya hace `flujo8-incentivos.sql`.

**Alternativas descartadas** (dejarlas en el diseño):
- **SQL y Mongo puros por base:** rápido, pero hay que inventar ids cruzados entre 5 bases, se saltean
  los eventos y se rompe con cualquier cambio de esquema.
- **Endpoint `/demo/seed` en cada servicio:** suma código de demo a producción y lo expone en la VM.

## 4. Precauciones (obligatorias)

1. **Sin mails ni WhatsApp reales mientras se siembra:** levantar notificaciones con
   `NOTIFICACIONES_ENVIO_SIMULADO=true` durante la siembra (la variable ya existe en el compose) y
   volver a `false` al terminar. Si no, Brevo se queda sin cupo (300 por día en el plan gratis).
2. **Sin publicaciones en Instagram:** parar n8n mientras se siembra (`docker compose stop n8n`).
   Incentivos tolera que n8n no responda y la misión queda completa igual.
3. **El padrón de 20.000 no se siembra:** es la acción del Flujo 1. Para la demo, importar con el
   envío simulado o usar un CSV chico con los correos reales de los integrantes (decidir con Tomás).
4. **Planificador:** sembrar con el mock (`API_RUTAS_MOCK_ENABLED=true`) para que las rutas salgan
   sin depender de la cátedra; en la VM se vuelve al real después.
5. **Empezar de 0** borra datos: en desarrollo `docker compose down -v`; en la VM igual, **solo con
   el OK de Tomás**. Las fotos viejas del contenedor `fotos` de Azure no se borran solas: el
   sembrador puede limpiar los prefijos `bienes/`, `entregas/`, `portada/` e `insignias/` (también
   con OK).
6. **Idempotencia:** correrlo dos veces no tiene que duplicar nada (buscar por nombre de usuario,
   razón social o patente antes de crear) o tiene que negarse si la base no está vacía.

## 5. Qué tiene que quedar sembrado

### 5.1 Base «viva» (para recorrer la página)

- **Catálogo de bienes:** al menos Muebles (Sillas, Mesas, Camas), Alimentos (Fideos secos,
  Conservas, Leche en polvo, Arroz), Ropa (Abrigos, Calzado), Útiles escolares (Cuadernos,
  Mochilas), Higiene (Pañales, Jabón) y Electrodomésticos (Heladeras, Estufas), con su tipo
  (perecedero o durable).
- **Entidades:** unas 40, de tipos variados (comedores, merenderos, escuelas, hogares), con
  direcciones reales de CABA y el GBA y sus coordenadas, cada una con 1 a 3 representantes.
- **Donantes:** unos 150 (humanas y jurídicas), con medios de contacto ficticios
  (`@example.org`), repartidos en las tres categorías de incentivos.
- **Historia de 6 meses:** cargas con `fechaDeCarga` repartidas mes a mes, necesidades
  extraordinarias y recurrentes, asignaciones, rutas planificadas, entregas exitosas (con fotos
  de recepción) y algunas fallidas.
- **Portada:** 6 a 8 entregas destacadas con foto en el mapa público.
- **Logística:** 5 camiones con capacidades distintas y 4 choferes.
- **Incentivos:** misiones completadas, insignias ganadas (con sus imágenes JPG), rankings de los
  meses anteriores y rachas en curso.
- **Bandejas:** avisos de cada tipo en las bandejas de los usuarios de demo.

### 5.2 Actores y estado inicial por flujo (independientes entre sí)

| Flujo | Actor de demo | Estado en que tiene que arrancar |
|---|---|---|
| 1 | Admin | Sin el padrón importado; el CSV a mano (ver precaución 3). |
| 2 | Entidad «Comedor Flujo 2» | Registrada, sin necesidades. |
| 3 | Admin + donante «Flujo 3» | Donante registrado sin donaciones; categorías Sillas, Mesas, Fideos secos y Conservas creadas. |
| 4 | Admin | Donaciones EN_DEPOSITO y necesidades activas compatibles (lo de `flujo4-matchmaking.sql`). |
| 5 | Admin + chofer «Flujo 5» | Donaciones ASIGNACION_REALIZADA y camiones con capacidad. |
| 6 | Entidad + donante «Flujo 6» | Ruta en curso, donaciones EN_TRASLADO y el `gps-simulador` moviendo ese camión. |
| 7 | Entidad «Flujo 7» | Extraordinaria de 30 sillas con 6 recibidas, otra satisfecha y una recurrente de 100 fideos semanal (lo de `flujo7-cobertura.sql`). |
| 8 | Donante «Flujo 8» + admin | Con historia, a una entrega de completar «Primera Entrega» y pasar a Sostenedor (lo de `flujo8-incentivos.sql`). |
| Error 1 | Sin sesión, donante y admin | Usuarios de cada rol; la colección de Postman de `docs/postman/`. |
| Error 2 | Admin + entidad | Cualquier estado. |
| Error 3 | Chofer + entidad | Camión en traslado con una donación asignada a esa entidad. |
| Resiliencia | Todos | La base viva. |

- Cada flujo usa **sus propios** usuarios y datos, así una falla no bloquea al siguiente.
- Usuarios y contraseñas de demo conocidos y anotados en el README (también es un pendiente del
  checklist). Los correos de los actores que muestran avisos en vivo, a definir con Tomás (los
  reales de los integrantes, con el envío simulado apagado solo en la demo).

## 6. Imágenes de las insignias (Gemini)

**Formato que necesita la app:** JPG (no PNG ni WEBP, desde #82), cuadrado y de hasta 5 MB.
Si Gemini devuelve PNG, se pasa a JPG con `sips -s format jpeg` antes de cargarlo (las del 24/11 ya vinieron en JPEG, ver 6.1).

**Estilo común** (pegarlo antes de cada prompt):

> Insignia para una app argentina de donaciones solidarias llamada DonaTrack. Medallón circular,
> centrado, ilustración vectorial plana con volumen sutil, bordes limpios, sombra suave y corta.
> Fondo blanco liso que llena toda la imagen. Formato cuadrado 1:1. Sin texto, sin letras, sin
> números, sin logos. Colores de la marca: coral #E8503A y azul marino #12325C, más el color del
> nivel que se indica. Estilo moderno, amable, legible a tamaño chico.

**Color del nivel:** Colaborador → borde de bronce cálido; Sostenedor → borde plateado con
detalles verde azulado; Transformador → borde dorado con un leve brillo.

| Archivo | Insignia (categoría) | Qué se gana | Prompt (después del estilo común) |
|---|---|---|---|
| `empuje.png` | Empuje (Colaborador) | Donación de más de 20 bienes | Borde de bronce. En el centro, una pila de cajas de cartón con una flecha curva que las empuja hacia adelante. |
| `arranque.png` | Arranque (Colaborador) | Donar 2 meses seguidos | Borde de bronce. Un brote con dos hojas que sale de una caja abierta, con dos hojas de calendario detrás. |
| `apertura.png` | Apertura (Colaborador) | 2 categorías distintas | Borde de bronce. Una caja abierta de la que salen dos objetos distintos: un abrigo doblado y un paquete de fideos. |
| `destino.png` | Destino (Colaborador) | Primera donación recibida | Borde de bronce. Una caja con un corazón llegando a la puerta de una casa pequeña, con un pin de mapa arriba. |
| `constancia.png` | Constancia (Sostenedor) | Donar 3 meses seguidos | Borde plateado. Tres hojas de calendario encadenadas con una llama pequeña encima. |
| `variedad.png` | Variedad (Sostenedor) | 3 categorías distintas | Borde plateado. Tres objetos en círculo: una lata de conservas, un cuaderno y un abrigo. |
| `volumen.png` | Volumen (Sostenedor) | Donación de más de 100 bienes | Borde plateado. Una torre alta de cajas de cartón bien apiladas. |
| `impacto.png` | Impacto (Sostenedor) | 5 donaciones recibidas | Borde plateado. Un corazón en el centro con cinco ondas concéntricas que se expanden. |
| `sosten.png` | Sostén (Sostenedor) | Donar 6 meses seguidos | Borde plateado. Dos manos abiertas que sostienen una casa pequeña con un corazón. |
| `escala.png` | Escala (Sostenedor) | Donación de más de 500 bienes | Borde plateado. Una montaña de cajas con una bandera en la cima. |
| `ciclo-completo.png` | Ciclo Completo (Transformador) | Donar 12 meses seguidos | Borde dorado. Un anillo dividido en doce segmentos, como un calendario circular, con un corazón al centro. |
| `alcance.png` | Alcance (Transformador) | 5 categorías distintas | Borde dorado. Una estrella de cinco puntas; en cada punta, un ícono distinto: lata, abrigo, cuaderno, silla y jabón. |
| `magnitud.png` | Magnitud (Transformador) | Donación de más de 1000 bienes | Borde dorado. Un camión de reparto cargado hasta arriba de cajas. |
| `trayectoria.png` | Trayectoria (Transformador) | 25 donaciones recibidas | Borde dorado. Un camino sinuoso con varios pines de mapa que termina en una estrella. |
| `pilar.png` | Pilar (Transformador) | Donar 24 meses seguidos | Borde dorado. Una columna clásica que sostiene un corazón grande. |

### 6.1 Imágenes ya generadas (24/11, 21:43–21:47)

Tomás las dejó en `~/Downloads/`: 15 JPEG de 2048×2048, de 1,5 a 2,3 MB cada una, así que **no
hace falta convertirlas**. Ojo: hay una `Gemini_Generated_Image_j54cef…jpeg` del 3 de septiembre
que **no** es de este lote.

El orden de abajo es el de las horas de descarga y **probablemente** coincide con el de la tabla de
prompts. **Verificarlo mirando cada imagen** antes de copiarla a `docker/demo/insignias/<archivo>.jpg`
(por ejemplo, `empuje.jpg`):

| Hora | Archivo en Descargas | Insignia probable |
|---|---|---|
| 21:43:21 | `Gemini_Generated_Image_cd8m17cd8m17cd8m.jpeg` | Empuje |
| 21:43:46 | `Gemini_Generated_Image_xdorhxdorhxdorhx.jpeg` | Arranque |
| 21:44:02 | `Gemini_Generated_Image_8j4i1u8j4i1u8j4i.jpeg` | Apertura |
| 21:44:30 | `Gemini_Generated_Image_exw4hsexw4hsexw4.jpeg` | Destino |
| 21:44:41 | `Gemini_Generated_Image_mi5cphmi5cphmi5c.jpeg` | Constancia |
| 21:44:53 | `Gemini_Generated_Image_9ro1pl9ro1pl9ro1.jpeg` | Variedad |
| 21:45:10 | `Gemini_Generated_Image_yb389myb389myb38.jpeg` | Volumen |
| 21:45:22 | `Gemini_Generated_Image_wwc7dewwc7dewwc7.jpeg` | Impacto |
| 21:45:34 | `Gemini_Generated_Image_69dg4i69dg4i69dg.jpeg` | Sostén |
| 21:45:56 | `Gemini_Generated_Image_rxn09xrxn09xrxn0.jpeg` | Escala |
| 21:46:13 | `Gemini_Generated_Image_hyz0vbhyz0vbhyz0.jpeg` | Ciclo Completo |
| 21:46:27 | `Gemini_Generated_Image_d2f9iod2f9iod2f9.jpeg` | Alcance |
| 21:46:48 | `Gemini_Generated_Image_k4zp2vk4zp2vk4zp.jpeg` | Magnitud |
| 21:47:01 | `Gemini_Generated_Image_wzh0pvwzh0pvwzh0.jpeg` | Trayectoria |
| 21:47:17 | `Gemini_Generated_Image_w91pkfw91pkfw91p.jpeg` | Pilar |

Al revisarlas: que no tengan texto, que el fondo sea blanco y que cada una muestre lo de su prompt.
Si alguna no sirve, pedirle a Tomás que la regenere con el mismo prompt. Las imágenes van al repo
(`docker/demo/insignias/`) porque el sembrador las necesita también en la VM.

## 7. Pasos sugeridos para la sesión nueva

1. Leer este archivo y `CHECKLIST-ENTREGA-FINAL.md` (sección 7). Confirmar con Tomás el enfoque
   de la sección 3, la cantidad de datos y los correos de los actores de demo.
2. Brainstorming corto (`superpowers:brainstorming`), diseño en `docs/superpowers/specs/` y plan
   por tareas (`superpowers:writing-plans`), como los trabajos anteriores.
3. Construir en este orden, probando cada paso contra una base vacía de desarrollo
   (`docker compose -p donatrack-semilla up -d`, que crea volúmenes nuevos sin tocar los de Tomás):
   1. Contenedor `sembrador` con el perfil `demo`, login del admin y catálogo de bienes.
   2. Entidades, donantes, camiones y choferes.
   3. Historia: cargas, necesidades, matchmaking, rutas con el mock, entregas con fotos y portada.
   4. Insignias: imágenes JPG cargadas desde el admin de insignias.
   5. Incentivos: historia de meses anteriores por SQL.
   6. Estados iniciales de cada flujo (tabla 5.2), reemplazando los SQL de `docker/demo/flujo*.sql`.
   7. Usuarios y contraseñas de demo en el README, y cómo correr el sembrador en desarrollo y en la VM.
4. En la VM, con OK de Tomás: `down -v`, levantar, sembrar con las precauciones de la sección 4 y
   recorrer cada flujo.
