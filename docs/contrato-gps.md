# Contrato de integración: GPS del camión → Servicio de Logística

## Decisión: GPS instalado en el camión (no app del chofer)

La consigna (Entrega 3) pide elegir entre un **dispositivo GPS configurable** y una **app móvil del
chofer**. Elegimos el **GPS**:

- **Reporta solo.** No depende de que el chofer tenga el celular cargado, con datos y la app abierta
  en primer plano (los sistemas operativos suspenden la geolocalización de las apps en segundo plano).
- **Reporta velocidad** además de la posición, que es lo que la consigna dice que manda el dispositivo
  y lo que usamos para mostrar si el camión está "En movimiento" o "Detenido".
- **Encaja con lo que ya teníamos:** la posición entra por RabbitMQ, igual que el resto de los eventos.
  Un pico de reportes o una caída de logística no se pierde: los mensajes esperan en la cola.
- **Costo:** el GPS dedicado es más caro que una app, pero la flota de una ONG es chica y el dato es más
  confiable. (Es la pregunta de discusión de la E3.)

Mientras no haya dispositivos reales, el contenedor `gps-simulador` (carpeta `gps-simulador/`) hace de
GPS de cada camión con una ruta `EN_CURSO`. Corre **fuera de logística**, como un dispositivo más: publica
en el broker por la **misma cola y con el mismo formato** que usaría el GPS real, y logística sólo recibe.
El resto del sistema no distingue un GPS simulado de uno real.

## Canal

| | |
|---|---|
| Broker | RabbitMQ |
| Exchange | `donatrack.events` (direct, durable) |
| Routing key | `camion.ubicacion` |
| Cola | `logistica.camion-ubicacion.queue` (durable) |
| Formato | JSON, `content-type: application/json` |
| Frecuencia sugerida | cada 3 a 10 segundos mientras la ruta está activa |

## Mensaje

```json
{
  "camionId": "6650f1c2a9b3e41d2c7f0a11",
  "latitud": -34.6118,
  "longitud": -58.4173,
  "velocidad": 38.5,
  "timestamp": "2026-11-22T15:04:05"
}
```

| Campo | Tipo | Obligatorio | Regla |
|---|---|---|---|
| `camionId` | string (ObjectId) | sí | Id del camión en logística. Se configura en el dispositivo al instalarlo. |
| `latitud` | número | sí | Entre -90 y 90. |
| `longitud` | número | sí | Entre -180 y 180. |
| `velocidad` | número (km/h) | no | No negativa. |
| `timestamp` | fecha y hora de Argentina (ISO-8601, sin zona) | sí | Momento en que se tomó la posición, en hora argentina (los servicios corren con `TZ=America/Argentina/Buenos_Aires`). Hasta 5 minutos en el futuro (reloj adelantado). |

## Qué hace la plataforma con cada mensaje

`UbicacionCamionListener` → `CamionServiceImpl.procesarUbicacion` → `ReceptorUbicacionCamion`:

1. **Se descarta** (con un log, sin reintentar) si el `camionId` no es válido, si el camión no existe o
   si no tiene una ruta `EN_CURSO`: fuera de una ruta no se sigue al camión.
2. **Se rechaza** si falta la posición o el momento, si las coordenadas están fuera de rango, si la
   velocidad es negativa o si el momento está en el futuro.
3. **Se ignora** si es más vieja que la última posición guardada (los mensajes pueden llegar
   desordenados): nunca se pisa una posición nueva con una vieja. La excepción es una posición guardada
   con hora futura (por ejemplo, de antes de un cambio de huso horario): no traba el seguimiento y
   cualquier posición válida la reemplaza.
4. Si pasa todo, queda como `ubicacionActual` del camión (Mongo, colección `camiones`).

## Cómo llega al navegador

Las páginas de seguimiento (donante: `/seguimiento`; entidad: `/entidad/seguimiento`; link público de
la notificación: `/seguir/{token}`; administración: `/admin/monitoreo`) piden cada 5 segundos
`<página>/en-vivo` al front, que consulta logística con el token de la sesión y responde JSON con la
posición de los camiones. `js/mapa.js` mueve los marcadores sin recargar y actualiza "Reportó el…",
"Última posición" y la marcha. Si cambia algo más que la posición (llegó o salió una entrega, avanzó una
ruta) la página se recarga entera.

Elegimos **polling** y no WebSocket/SSE porque el navegador sólo habla con el front (cliente liviano,
única pieza pública): el polling atraviesa el proxy y la sesión sin infraestructura extra, y 5 segundos
alcanzan para seguir un camión. Si un camión deja de reportar más de 15 minutos aparece como
**"Sin señal"**.

## El simulador (`gps-simulador/`)

Un script de Python (`gps_simulador.py`, con sus pruebas en `test_gps_simulador.py`, que corren al
construir la imagen). Cada vuelta:

1. Pide por el gateway las rutas `EN_CURSO` (`GET /logistica-service/rutas`), con un token de servicio
   que le da auth-service por client credentials (`gps-simulador` está entre los servicios habilitados).
2. Por cada camión en ruta calcula la posición siguiente y la **publica en RabbitMQ** con el mensaje de
   arriba. No escribe en ninguna base ni llama a logística para moverlo.

Como un GPS real, el simulador sabe dónde está cada camión: lo guarda en memoria. El camión sale del
depósito, va en línea recta a la primera parada pendiente y se queda ahí (velocidad 0) hasta que la
entidad confirma o rechaza la entrega; entonces sigue hacia la siguiente. Si el contenedor se reinicia,
retoma desde la última posición que tiene logística (si es de los últimos 15 minutos).

| Variable | Por defecto | Qué hace |
|---|---|---|
| `GPS_INTERVALO_MS` | `3000` | Cada cuánto reporta cada camión. |
| `GPS_VELOCIDAD_KMH` | `40` | Velocidad informada. |
| `GPS_FACTOR_TIEMPO` | `5` | Cuántas veces más rápido que la realidad avanza (para la demo). |
| `GPS_DEPOSITO_LATITUD` / `GPS_DEPOSITO_LONGITUD` | sede Medrano | De dónde sale el camión al iniciar la ruta. |

Con GPS reales alcanza con no levantar el contenedor (`docker compose stop gps-simulador`).

## Probarlo a mano

Desde la consola de RabbitMQ (`http://localhost:15672`, exchange `donatrack.events`, *Publish message*,
routing key `camion.ubicacion`, propiedad `content_type=application/json`) se puede publicar el JSON
de arriba con el id de un camión que tenga una ruta en curso.
