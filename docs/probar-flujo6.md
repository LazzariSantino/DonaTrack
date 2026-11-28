# Cómo probar el Flujo 6 (monitoreo en tiempo real y confirmación de entrega)

Rama: `feature/flujo6-tiempo-real`. Todo corre en local con `docker compose`.

## 0. Levantar el sistema

```powershell
git switch feature/flujo6-tiempo-real
Copy-Item .env.example .env      # y completá JWT_SECRET (32 caracteres o más)
docker compose up --build
```

Esperá a que todos los contenedores estén `healthy` (`docker compose ps`). El front queda en
<http://localhost:8085>. Administrador: usuario `admin`, contraseña `admin1234`.

El planificador de rutas corre en modo mock (`API_RUTAS_MOCK_ENABLED=true` en el compose) y el GPS
simulado es el contenedor `gps-simulador`, que se levanta con el resto: no hace falta nada externo.

**Si todo anda muy lento** (login de 20 segundos, timeouts al registrar): Docker Desktop viene con 4 GB y
los seis servicios Java con la memoria por defecto no entran (la VM empieza a usar swap). Subile la
memoria a Docker Desktop (Settings → Resources) o limitá el heap de cada JVM con un
`docker-compose.override.yml` local con `JAVA_TOOL_OPTIONS: "-XX:+ExitOnOutOfMemoryError -Xmx200m -XX:+UseSerialGC"`
en cada servicio Java.

## 1. Preparar una ruta en curso (flujos 2 a 5)

El Flujo 6 arranca con un camión en ruta. Todavía no hay datos de prueba precargados, así que se arma a
mano. Conviene usar tres ventanas: una normal (admin), una de incógnito (entidad) y otro navegador
(donante y después chofer).

1. **Entidad**: en `/registro`, registrá una entidad beneficiaria con una **dirección real de CABA**
   (por ejemplo, Av. Amancio Alcorta 2340). Sin coordenadas el camión no tiene a dónde ir: si no
   aparece en el mapa, entrá como admin a `/admin/inventario` y tocá **"Ubicar en el mapa las entidades sin coordenadas"**.
2. **Necesidad**: como entidad, en `/entidad/necesidades` cargá una necesidad (por ejemplo, Sillas, 30
   unidades, motivo "Inundación").
3. **Donante y donación**: como admin, en `/admin/registro` registrá un donante (con un mail tuyo, para
   ver llegar las notificaciones) y una donación de **la misma subcategoría** (Sillas). Si querés seguir
   la entrega como donante, registrate en `/registro` con ese mismo mail.
4. **Asignación**: como admin, en `/admin/asignaciones` abrí la donación, mirá el ranking y confirmá la
   necesidad de la entidad. Pasa a "Asignación realizada".
5. **Camión y chofer**: en `/admin/camiones` dá de alta un camión y un chofer (con usuario y contraseña),
   y asignale el camión al chofer.
6. **Planificar**: en `/admin/rutas` tocá **"Volver a planificar"**. En unos segundos aparece la ruta y la
   donación pasa a "Lista para entregar".
7. **Iniciar el recorrido**: entrá como chofer en `/chofer` y tocá **"Iniciar mi ruta"**. La donación pasa a
   "En traslado" y llega el aviso con el link de seguimiento.

## 2. El Flujo 6

1. **Mapa en vivo**: abrí a la vez
   - como donante: `/seguimiento`
   - como entidad: `/entidad/seguimiento`
   - como admin: `/admin/monitoreo`
   - sin sesión: el link `/seguir/<token>` del mail de inicio de ruta

   El camión sale del depósito (sede Medrano) y se mueve solo hacia la entidad. Cada 5 segundos cambian
   "Se actualiza solo · HH:mm:ss" y "Reportó el…", sin recargar la página. Con los valores por defecto
   tarda entre 1 y 3 minutos en llegar, según la distancia.
2. **Llegada**: el camión se queda quieto sobre la entidad y la marcha pasa a **"Detenido"**.
3. **Confirmación**: como entidad, en `/entidad/donaciones` tocá **"Confirmar recepción"** y **adjuntá una foto**.
   Las cuatro pantallas de seguimiento se recargan solas: la entrega ya no está en camino.
4. **Comprobante**: al donante y a la entidad les llega el comprobante (fecha, hora y camión). Si el mail
   no está configurado, se ve en la campana de notificaciones.
5. **Caso de éxito público**: cerrá sesión (o usá incógnito) y abrí `/`: la entrega aparece entre los
   destacados del mes **con su foto**. En `/mapa`, tocá el punto de la entidad y vas a ver la misma foto.

## Si algo no se mueve

- `docker compose logs -f gps-simulador`: muestra si no puede leer las rutas o publicar en RabbitMQ.
- `docker compose logs -f logistica-service`: si dice "Ubicación recibida para un camión sin ruta
  EN_CURSO", la ruta no se inició.
- Si el camión no sale del depósito, la entidad no tiene coordenadas (ver el paso 1.1).
- Para que llegue más rápido: `GPS_FACTOR_TIEMPO=20` en el `.env` y
  `docker compose up -d gps-simulador`.
- Para mandar una posición a mano (como si fuera el GPS): consola de RabbitMQ en
  <http://localhost:15672> (guest/guest), exchange `donatrack.events`, routing key `camion.ubicacion`,
  property `content_type=application/json`, con el JSON de `docs/contrato-gps.md`.
