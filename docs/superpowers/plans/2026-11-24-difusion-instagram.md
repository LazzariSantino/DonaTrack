# Difusión de insignias en Instagram: plan de implementación

> **Para agentes:** SUB-SKILL REQUERIDO: superpowers:executing-plans (se ejecuta inline). Los pasos usan casillas (`- [ ]`).

**Objetivo:** cuando se gana una insignia, n8n publica en Instagram la imagen JPEG de la insignia con el texto de difusión. Discord deja de usarse para esto.

**Arquitectura:** el front solo acepta imágenes JPEG para las insignias. Incentivos le pasa a n8n la URL pública de la imagen. n8n crea el contenedor de medios en la Graph API de Instagram y lo publica.

**Tecnologías:** Spring Boot (front-server, incentivos-service), Thymeleaf + JS, n8n 1.123 y la Instagram Graph API (inicio de sesión de Instagram).

**Especificación:** `docs/superpowers/specs/2026-11-24-difusion-instagram-design.md`

## Restricciones globales

- Mensaje de rechazo, exacto: `La imagen de la insignia tiene que ser JPG.`
- Variables: `INSTAGRAM_ACCESS_TOKEN`, `INSTAGRAM_USER_ID`. Se elimina `DISCORD_WEBHOOK_URL`. `ALERTAS_DISCORD_WEBHOOK_URL` no se toca.
- Sin comentarios nuevos en el código. Diff chico.
- Commits como tomasmuller1, sin mención a la IA.
- Maven con `JAVA_HOME` apuntando al openjdk@21.

## Puntos a revisar

1. Un PNG renombrado a `.jpg` se rechaza: se valida por los primeros bytes, no por la extensión.
2. Bienes y recepciones siguen aceptando PNG y WEBP. La restricción es solo para insignias.
3. Sin token configurado, n8n no llama a la Graph API ni deja errores en rojo en cada ejecución.
4. La URL de la imagen llega a n8n tal cual está en `Insignia.imagen`. Si es `null`, no se publica.
5. Si Instagram rechaza la publicación, incentivos no se entera y la misión queda completa.

---

### Tarea 1: el front exige JPG para la imagen de las insignias

**Archivos:**
- Modificar: `front-server/src/main/java/ar/edu/utn/frba/ddsi/front/services/FotosService.java`
- Modificar: `front-server/src/main/java/ar/edu/utn/frba/ddsi/front/controllers/AdminInsigniasController.java:95`
- Modificar: `front-server/src/main/resources/templates/layout/base.html:195-210` (fragmento `zonaDeFotos`)
- Modificar: los tres usos del fragmento (`admin-insignias.html:82`, `entidad-donaciones.html:155`, `layout/recepcion.html:59`)
- Modificar: `front-server/src/main/resources/static/js/zona-fotos.js:8,68-69`
- Tests: `FotosServiceTest`, `AdminInsigniasVistaTest`

**Interfaces:**
- Produce: `Optional<String> FotosService.guardarUnaJpg(MultipartFile foto, String carpeta)`. Es igual que `guardarUna`, pero lanza `RechazoDelServicioException("La imagen de la insignia tiene que ser JPG.")` si el tipo detectado no es `jpg`.
- El fragmento pasa a `zonaDeFotos(id, nombre, formulario, etiqueta, maximo, megas, soloJpg)`. Con `soloJpg` en true: `accept="image/jpeg"`, el texto de ayuda dice «JPG de hasta N MB» y `data-tipos="image/jpeg"`. El JS lee `zona.dataset.tipos` (por defecto los tres tipos) y arma el mensaje con los tipos que correspondan.

- [ ] Agregar a `FotosServiceTest` los tests `laImagenDeInsigniaSoloAceptaJpg` y `unPngRenombradoAJpgNoPasaComoInsignia`. El primero verifica que `guardarUnaJpg` con JPEG devuelve una URL que termina en `.jpg`, y que con PNG o WEBP lanza el rechazo con el mensaje exacto sin guardar archivos. El segundo usa los bytes de PNG con el nombre `a.jpg`.
- [ ] Correr `mvn -q -pl front-server test -Dtest=FotosServiceTest` y confirmar que falla porque `guardarUnaJpg` no existe.
- [ ] Implementar `guardarUnaJpg` reutilizando `extensionValidada`.
- [ ] En `AdminInsigniasController`, usar `guardarUnaJpg`. Actualizar los stubs de `AdminInsigniasVistaTest` (línea 78) a `guardarUnaJpg`. Sumar el test `rechazaUnaImagenQueNoEsJpg`: cuando el mock lanza el rechazo, la vista muestra el mensaje y no se llama a `crearInsignia`.
- [ ] Agregar el parámetro al fragmento, actualizar los tres usos (true solo en insignias) y el JS.
- [ ] Correr `mvn -q -pl front-server test` y confirmar que pasan todos.
- [ ] Hacer commit: «Insignias: la imagen tiene que ser JPG para poder publicarla en Instagram».

### Tarea 2: incentivos le manda a n8n la URL de la imagen

**Archivos:**
- Modificar: `incentivos-service/src/main/java/ar/edu/utn/frba/ddsi/incentivos/dto/insignia/InsigniaDifusionDTO.java`
- Crear: `incentivos-service/src/test/java/ar/edu/utn/frba/ddsi/incentivos/dto/insignia/InsigniaDifusionDTOTest.java`

**Interfaces:**
- Produce: el record con un sexto componente `String imagenInsignia` (= `insignia.getImagen()`). En JSON viaja como `body.imagenInsignia`.

- [ ] Escribir el test `llevaLaUrlDeLaImagenDeLaInsignia`: una insignia con imagen `https://x/fotos/insignias/a.jpg` produce `imagenInsignia()` igual a esa URL, y `texto()` empieza con `¡Ana (Oro) obtuvo la insignia «Serie»`.
- [ ] Correr el test y confirmar que falla.
- [ ] Agregar el componente y actualizar el comentario de contrato existente para que mencione que la imagen se publica.
- [ ] Correr `mvn -q -pl incentivos-service test` y confirmar que pasa.
- [ ] Hacer commit: «Difusión: la insignia viaja a n8n con la URL de su imagen».

### Tarea 3: workflow de n8n contra Instagram y configuración

**Archivos:**
- Reescribir: `docker/n8n/difusion-insignias.json` (mantener `id: difusionInsignia` y el webhook `POST /insignia`)
- Borrar: `docker/n8n/gm/`
- Modificar: `docker-compose.yml` (bloque n8n, ~209-232), `.env.example:49-52`, `README.md:241-246,443-452`

**Nodos:** «Insignia obtenida» (webhook) → «¿Se puede publicar?» (If: `$env.INSTAGRAM_ACCESS_TOKEN`, `$env.INSTAGRAM_USER_ID` y `body.imagenInsignia` no vacíos) → «Crear publicación» (httpRequest `POST https://graph.facebook.com/v23.0/{{$env.INSTAGRAM_USER_ID}}/media`, cuerpo form `image_url`, `caption` = `body.texto`, `access_token`) → «Esperar» (Wait, 10 s) → «Publicar» (`POST .../media_publish` con `creation_id = $json.id` y `access_token`).

- [ ] Escribir el JSON. Validar que parsea con `python3 -m json.tool` y que las conexiones nombran nodos existentes.
- [ ] En el compose: cambiar `DISCORD_WEBHOOK_URL` por las dos variables de Instagram, borrar `MAGICK_CONFIGURE_PATH` y actualizar el comentario del bloque.
- [ ] En `.env.example`: crear la sección «Instagram» con las dos variables y una línea de cómo se obtienen. Dejar en Discord solo la variable de alertas.
- [ ] En el README: reescribir el párrafo de difusión y sacar la mención a `DISCORD_WEBHOOK_URL` en el de alertas.
- [ ] Levantar n8n con `docker compose up -d --force-recreate n8n` y revisar los logs: el workflow se importa y se activa. Mandarle un POST de prueba a `localhost:5678/webhook/insignia` sin token y confirmar que la ejecución termina en la rama falsa.
- [ ] Hacer commit: «Difusión: n8n publica la insignia en Instagram en lugar de Discord».
