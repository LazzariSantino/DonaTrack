# Difusión de insignias en Instagram

## Intención

Cuando un donante gana una insignia, DonaTrack la publica en su cuenta de Instagram. El post es
**la imagen de la insignia** que cargó el admin (generada con Gemini) y el texto que ya arma
incentivos (`¡<donante> (<categoría>) obtuvo la insignia «<insignia>» en DonaTrack! <descripción>`).
Reemplaza a la publicación en Discord, que se elimina. Las alertas de Grafana por Discord
(`ALERTAS_DISCORD_WEBHOOK_URL`) no cambian.

## Objetivos

- Publicar en Instagram cada insignia ganada, con su propia imagen.
- Sacar la rama de Discord y la tarjeta generada (SVG → PNG) del workflow de n8n.
- Que las imágenes de las insignias sean JPEG, el único formato que acepta Instagram.

## No objetivos

- Componer una tarjeta o escribir el nombre del donante sobre la imagen.
- Convertir formatos en el servidor o en n8n.
- Validar la proporción de la imagen. Instagram acepta de 4:5 a 1,91:1, y las de Gemini salen cuadradas.
- Probar de punta a punta en local: Instagram no puede bajar imágenes de Azurite en `localhost`.

## Anti-objetivos

- Que un fallo de Instagram impida completar la misión: la insignia queda ganada igual, como hoy.
- Avisos o interruptores en la UI sobre la publicación en redes.

## Enfoques considerados

- **A. n8n convierte la imagen a JPEG y la sube a Azure con un SAS.** El admin sube cualquier formato, pero suma una credencial.
- **B. El front guarda una copia JPEG al cargar la insignia.** No necesita SAS, pero toca más código y Java no lee WEBP sin una librería.
- **C. Las insignias solo aceptan JPEG (elegido por Tomás).** Es lo más simple: la URL guardada ya sirve tal cual para Instagram. El costo es que las imágenes de Gemini se exportan o convierten a JPG antes de subirlas.

## Diseño

**front-server**
- `AdminInsigniasController` guarda la imagen de la insignia exigiendo JPEG. `FotosService` suma
  una variante que valida por los primeros bytes y rechaza PNG y WEBP con el mensaje
  «La imagen de la insignia tiene que ser JPG.».
- El `<input type="file">` de la pantalla de insignias pasa a `accept="image/jpeg"`.

**incentivos-service**
- `InsigniaDifusionDTO` suma `imagenInsignia` (la URL guardada en `Insignia.imagen`).
- El resto no cambia. Si no hay webhook configurado, no se difunde.

**n8n (`docker/n8n/difusion-insignias.json`)**
- Webhook → **Crear contenedor**: `POST https://graph.facebook.com/v23.0/{INSTAGRAM_USER_ID}/media`
  con `image_url = imagenInsignia`, `caption = texto` y `access_token`.
- → **Esperar** unos segundos → **Publicar**: `POST .../{INSTAGRAM_USER_ID}/media_publish` con `creation_id`.
- Si falta `INSTAGRAM_ACCESS_TOKEN` o la insignia no tiene imagen, el flujo termina sin publicar.
- Se borran los nodos de la tarjeta y de Discord, la carpeta `docker/n8n/gm` y `MAGICK_CONFIGURE_PATH`.

**Configuración**
- Nuevas variables `INSTAGRAM_ACCESS_TOKEN` e `INSTAGRAM_USER_ID` en el n8n del compose, en
  `.env.example` y en el README, en lugar de `DISCORD_WEBHOOK_URL`.

**Tomás (Meta):** cuenta profesional de Instagram → app en modo desarrollo con «API con inicio de
sesión de Instagram» → agregarse como evaluador → generar el token (dura 60 días) → cargar el token
y el ID en el `.env` local y en el de la VM.

## Pruebas

- Tests unitarios: el front rechaza PNG y WEBP como imagen de insignia y acepta JPEG; el DTO lleva la URL de la imagen.
- Prueba real en la VM: completar una misión con un donante de prueba y ver el post.

## Queda a criterio de quien lo construya

- La versión de la Graph API y cuánto esperar entre crear y publicar.
- Cómo cortar el flujo en n8n cuando falta configuración (nodo If o filtro).
