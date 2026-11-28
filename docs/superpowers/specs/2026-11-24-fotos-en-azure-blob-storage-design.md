# Fotos en Azure Blob Storage

Fecha: 24/11/2026 · Estado: aprobado

## Para qué

Las fotos (bienes, `entregas/<id>`, portada e insignias) viven hoy en el volumen `front-subidas`
del front y se sirven desde `/subidas/**`. La consigna pide un depósito de estáticos, y el volumen
no escala a dos réplicas del front. Pasan a **Azure Blob Storage**: Azurite en desarrollo, la
cuenta de Azure for Students en producción. Las URLs públicas HTTPS del blob son además las que
Instagram va a descargar (trabajo siguiente).

## Decisiones (tomadas, no se revisan)

- **Un solo `FotosService` en el front** sigue validando (cantidad, peso, tipo por los primeros
  bytes) y nombrando las fotos (UUID). Los demás servicios solo guardan la URL.
- `FotosService` elige el depósito por configuración: **carpeta local** (tests y desarrollo sin
  storage) o **Azure Blob**. En modo Azure las URLs son las del blob; `/subidas/` queda solo para
  el modo local.
- **No se migran fotos ni URLs viejas**: la base se borra y se re-siembra al final del proyecto.

## Diseño

### Front

- Interfaz `DepositoDeFotos` con tres operaciones: `guardar(contenido, ruta, tipo)` → URL,
  `borrar(url)` y `copiar(url, ruta)` → URL. Las URLs que no son del depósito se ignoran al borrar
  y se rechazan al copiar, como hoy.
- `DepositoLocal`: lo que hoy hace `FotosService` con archivos (prefijo `/subidas/`, control de
  que la ruta no se escape de la carpeta). `SubidasConfig` sirve `/subidas/**` solo en este modo.
- `DepositoAzure`: sube con `BlobContainerClient` y el `Content-Type` de la imagen, borra con
  `deleteIfExists` y copia descargando y volviendo a subir (las fotos pesan hasta 5 MB y la copia
  solo se usa al destacar en la portada). Al arrancar crea el contenedor con acceso público de
  lectura de blobs si no existe.
- La URL que se guarda es `<url pública>/<carpeta>/<uuid>.<ext>`. La URL pública es configurable
  porque con Azurite el front llega por `azurite:10000` y el navegador por `localhost:10000`; en
  producción se deja vacía y se usa la URL del contenedor.
- `FotosService` conserva la validación y el "todas o ninguna" y le delega al depósito.

Configuración (`application.properties`, con variables de entorno):

| Propiedad | Variable | Por defecto |
|---|---|---|
| `donatrack.fotos.deposito` | `FOTOS_DEPOSITO` | `local` |
| `donatrack.fotos.azure.connection-string` | `AZURE_STORAGE_CONNECTION_STRING` | — |
| `donatrack.fotos.azure.contenedor` | `AZURE_STORAGE_CONTENEDOR` | `fotos` |
| `donatrack.fotos.azure.url-publica` | `AZURE_STORAGE_URL_PUBLICA` | vacía (usa la del contenedor) |

### Docker

- `docker-compose.yml`: servicio `azurite` (solo blob, `--loose`, volumen propio, puerto
  `127.0.0.1:10000`, `mem_limit` chico). El front pasa a `FOTOS_DEPOSITO=azure` con la cadena de
  conexión conocida del emulador (es pública) y `AZURE_STORAGE_URL_PUBLICA=http://localhost:10000/devstoreaccount1/fotos`.
  Se saca el volumen `front-subidas`.
- `docker-compose.e2e.yml`: sigue en modo local, para no sumar memoria al stack de prueba.
- `.env.example` y README: las variables nuevas y qué poner con la cuenta real (habilitar el
  acceso anónimo a blobs en la cuenta).

## Fuera de alcance

- Migrar fotos o URLs ya guardadas.
- Seeds que suban imágenes (van con la re-siembra final).
- Crear la cuenta de Azure (va con el deploy).

## Pruebas

- `FotosServiceTest` sigue pasando con `DepositoLocal` (validación, todas o ninguna, borrar y
  copiar seguros).
- `DepositoAzureTest` con el cliente del contenedor simulado: la URL que devuelve usa la URL
  pública, el `Content-Type` correcto, borrar ignora URLs ajenas, copiar rechaza URLs ajenas.
- Prueba manual: levantar Azurite, subir una foto de bien, una de entrega, destacar en la portada
  y crear una insignia; ver las imágenes servidas desde `localhost:10000`.
