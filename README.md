# DonaTrack

> Copia pública del TP anual de **Diseño de Sistemas de Información** (UTN FRBA, 2026), desarrollado
> por el grupo 14: Tomás Müller, Santiago Martínez Fraga, Santino Lázzari, Kevin Samuel e Ilan Calabrese.
> El repositorio original, con todo el historial, es privado de la cátedra.

Sistema de gestión y trazabilidad de donaciones para UTN Solidaria (TP anual de Diseño de
Sistemas de Información, UTN FRBA, grupo 14). Arquitectura distribuida en servicios Spring
Boot, con una biblioteca compartida y un front con renderizado del lado del servidor, en un
reactor de Maven multi-módulo.

## Mi parte (Santino Lázzari)

- **Notificaciones:** el servicio de SMS y WhatsApp con Twilio.
- **Matchmaking:** los algoritmos de asignación entre donaciones y necesidades.
- **Integraciones:** el servicio de incentivos y el planificador de rutas externo; la difusión de insignias con n8n y el ranking mensual con desempate.
- **Observabilidad:** métricas con Prometheus, trazas con Tempo y logs con Loki, conectados en dashboards de Grafana (ver [Observabilidad](#observabilidad)).

---

## Requisitos previos

- JDK 21
- Maven 3.9+
- Docker (opcional, solo para construir y ejecutar contenedores)

---

## Estructura del repositorio

```
.
├── pom.xml                    # POM padre: versiones y dependencyManagement
├── common-lib/                # Librería compartida (seguridad JWT, contactos, documentos)
├── donaciones-service/        # Donantes, donaciones, entidades, necesidades, matchmaking — 8080 (MySQL)
├── notificaciones-service/    # Email, SMS, WhatsApp y bandeja de la plataforma — 8081 (MySQL)
├── incentivos-service/        # Misiones, insignias, rachas y ranking mensual — 8082 (MySQL)
├── logistica-service/         # Camiones, choferes, rutas y entregas — 8083 (MongoDB)
├── auth-service/              # Usuarios, perfiles y tokens JWT — 8084 (MySQL)
├── front-server/              # Cliente liviano con Thymeleaf — 8085
├── api-gateway/               # Punto único de entrada al backend: el front le pega acá — 8086
├── discovery-service/         # Service registry (Eureka) — 8761, sólo en la red interna
├── docker/                    # Scripts de inicialización y datos de prueba
└── docs/diagrams/             # Modelos de dominio en PlantUML
```

Cada servicio es una aplicación Spring Boot independiente que declara `common-lib` como
dependencia local del reactor. Los servicios se comunican por REST (con un token de servicio)
y por eventos en RabbitMQ (exchange `donatrack.events`).

---

## Tecnologías

| Tecnología          | Versión       |
|---------------------|---------------|
| Java                | 21            |
| Spring Boot         | 4.0.5         |
| Spring Cloud BOM    | 2025.1.1      |
| Lombok              | 1.18.38       |
| Maven               | 3.9+          |
| MySQL               | 8.4           |
| MongoDB             | 7             |
| RabbitMQ            | 3.13          |

El BOM de Spring Cloud está declarado en el POM padre para que los módulos puedan incorporar dependencias de Spring Cloud sin especificar versión explícita.

---

## Desarrollo local (Maven)

Todos los comandos se ejecutan desde la **raíz del proyecto**.

### Compilar todos los módulos

```bash
mvn clean install
```

Esto construye `common-lib` primero y luego los servicios que dependen de ella.

### Ejecutar un servicio

```bash
mvn spring-boot:run -pl donaciones-service   # o cualquier otro módulo
```

Maven resuelve `common-lib` directamente desde el reactor, por lo que no hace falta instalarla por separado si se ejecuta desde la raíz.

Los servicios y el front necesitan la variable `JWT_SECRET`, la misma en todos: es la credencial
con la que cada uno le pide su token de servicio a auth-service, y firma las invitaciones. No
tiene valor por defecto, así que sin ella no arrancan:

```bash
export JWT_SECRET=$(openssl rand -base64 48)
```

Las consultas SQL no se muestran en el log; para verlas, `JPA_SHOW_SQL=true`.

---

## Construcción de imágenes Docker

Este proyecto utiliza una arquitectura multi-módulo de Maven. Los microservicios dependen del `pom.xml` padre y de `common-lib`, por lo que **el contexto de construcción de Docker siempre debe ser la raíz del proyecto**. Si se limita el contexto a la carpeta del microservicio, Maven fallará al no encontrar el POM padre ni las dependencias comunes.

### Construcción manual (CLI)

Posicionarse en la carpeta raíz del proyecto y pasar el Dockerfile con `-f`, dejando `.` como contexto:

```bash
docker build -t donaciones-img -f donaciones-service/Dockerfile .
```

### Todo junto con docker compose

`docker-compose.yml` levanta las tres bases (MySQL, Mongo y RabbitMQ), Eureka, los cinco
servicios, el gateway y el front-server. Antes hay que completar el archivo `.env`, que no se versiona:
`JWT_SECRET`, las credenciales de MySQL, RabbitMQ y Mongo, la contraseña del administrador
inicial (`ADMIN_PASSWORD`) y el secreto del webhook del planificador (`API_RUTAS_CLIENT_SECRET`).
Ninguna tiene valor por defecto: si falta una, docker compose no arranca y dice cuál.

```bash
cp .env.example .env    # y completá los valores
docker compose up --build
```

- Desde la propia máquina se llega al front (`localhost:8085`) y al gateway, la única entrada al
  backend (`localhost:8086`, para probar la API con Postman). Están atados a `127.0.0.1`, así que
  no se llega desde la red. Los servicios y Eureka no publican puertos.
- Las claves de MySQL y Mongo se aplican al crear el volumen. Si ya lo tenías con las anteriores,
  recrealo con `docker compose down -v` (se borran los datos locales).
- Para correr un servicio con `mvn spring-boot:run` contra esas bases, exportá las mismas claves:
  `SPRING_DATASOURCE_PASSWORD`, `SPRING_RABBITMQ_USERNAME`, `SPRING_RABBITMQ_PASSWORD` y, en
  logística, `MONGODB_URI=mongodb://<usuario>:<clave>@localhost:27017/?authSource=admin`.
  Además, auth-service pide `ADMIN_PASSWORD` y logística `API_RUTAS_CLIENT_SECRET`.
  Levantá también `discovery-service` y `api-gateway`: los servicios se buscan por nombre en
  Eureka y el front sólo conoce al gateway.
- En producción se suma `docker-compose.prod.yml`, que no publica ningún puerto interno (sólo el
  del front):

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

Cada servicio exige el token de una persona (donante, entidad, chofer o administrador) o el de
otro servicio, y cada endpoint controla además que el dato sea de quien lo pide. Las páginas
públicas y el registro el front los pide con su propio token de servicio: auth-service crea
cuentas y suma perfiles solamente a pedido del front, y cada persona queda en una sola cuenta.
El alta y la baja de choferes en auth-service las pide el administrador con su token.

### Nota sobre `ARG SERVICE_NAME`

Cada Dockerfile define un `ARG SERVICE_NAME` cuyo valor por defecto ya coincide con el nombre del servicio (p. ej. `donaciones-service`). Solo es necesario sobreescribirlo si se reutiliza un Dockerfile genérico para construir un servicio diferente:

```bash
docker build --build-arg SERVICE_NAME=otro-service -f otro-service/Dockerfile .
```

---

## Listados paginados

Los listados de donaciones y de notificaciones se piden por página y devuelven siempre el
mismo formato (`common-lib`, `Pagina<T>`):

```
GET /donaciones-service/donaciones?estado=EN_DEPOSITO&categoria=Alimentos&page=0&size=20&sort=id,desc
GET /notificaciones-service/notificaciones?tipoPersona=DONANTE&personaId=7&motivo=MISION_COMPLETADA&page=0

{ "contenido": [...], "pagina": 0, "tamanio": 20, "totalElementos": 135,
  "totalPaginas": 7, "primera": true, "ultima": false }
```

- `page` empieza en 0, `size` vale 20 por defecto y no puede pasar de 100.
- Las donaciones sólo se ordenan por `id` o `fechaVencimiento`. Los filtros son `estado`,
  `categoria`, `subcategoria`, `asignada`, `ids` y `texto` (código `DON-12` o nombre del
  donante). Lo mismo vale para `/por-donante/{id}` y `/por-entidad/{id}`.
- Los conteos de los paneles salen de `/donaciones/resumen` (y de `/por-donante/{id}/resumen`
  y `/por-entidad/{id}/resumen`) y de `/notificaciones/conteos`, sin traer los listados.

---

## Consulta de donaciones por GraphQL

donaciones-service expone `POST /donaciones-service/graphql`, con el mismo token JWT que la
API REST. El esquema está en `donaciones-service/src/main/resources/graphql/donaciones.graphqls`.
Es de sólo lectura: las altas y los cambios de estado siguen por REST.

Quien consulta combina los filtros que quiera y elige qué campos recibe. Lo que no pide no se
calcula: la entidad beneficiaria, por ejemplo, se busca sólo si se pide, y en una sola
consulta para toda la página. El inventario del admin en el front lo usa así.

```bash
curl -s localhost:8086/donaciones-service/graphql -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{
    "query": "query($f: FiltroDonaciones) { donaciones(filtro: $f, tamanio: 5, orden: VENCEN_ANTES) { totalElementos contenido { codigo estado fechaVencimiento entidadBeneficiaria { razonSocial } } } }",
    "variables": { "f": { "estado": "ASIGNACION_REALIZADA", "categorias": ["Alimentos"] } } }'
```

- Un donante sólo puede consultar con su `donanteId` y una entidad, con su `entidadId`.
  El administrador y los servicios pueden consultar todo.
- Las páginas van de 1 a 100 elementos, y cada consulta tiene un tope de profundidad (8) y de
  complejidad (200 campos). Una consulta que se pasa de eso se rechaza sin ejecutarse.
- Los errores vuelven con HTTP 200 y su clasificación en `errors[].extensions.classification`
  (`BAD_REQUEST`, `FORBIDDEN`, `NOT_FOUND`).
- La introspección del esquema está apagada. Para explorarlo desde Postman en desarrollo:
  `GRAPHQL_INTROSPECCION=true`.

---

## Observabilidad

Los servicios y el front están instrumentados con Micrometer y no dependen de ningún
proveedor: publican las métricas en formato Prometheus y las trazas en OpenTelemetry.

Como en la PoC de la cátedra (`poc-microservicios`, rama `feature/deploy-2026`), el compose
levanta cuatro contenedores más. Su configuración está en
[`docker/observabilidad`](docker/observabilidad):

| Contenedor | Para qué | Desde esta máquina |
|---|---|---|
| `prometheus` | Le pide las métricas a cada servicio y a RabbitMQ cada 2 s | http://localhost:9090 (Status → Targets) |
| `tempo` | Guarda las trazas que mandan los servicios | http://localhost:3200 (API) |
| `loki` | Guarda los logs que mandan los servicios | http://localhost:3100 (API) |
| `grafana` | Muestra todo junto | http://localhost:3003 |

### Cómo verlo en Grafana

1. Entrar a http://localhost:3003 con el usuario `admin` y la contraseña `GRAFANA_ADMIN_PASSWORD`
   del `.env`.
2. La pantalla de inicio es **DonaTrack - Resumen**: qué servicios están arriba, pedidos por
   segundo, errores 5xx, latencia p95, memoria, mensajes esperando en cada cola de RabbitMQ,
   eventos de negocio y los logs con errores y advertencias de todos los servicios.
3. **Spring Boot Statistics** (el de la PoC) detalla un servicio: se elige arriba en
   `Instance` y `Application`.
4. Todo está conectado:
   - En la latencia, cada punto es un *exemplar*: al pasar el mouse aparece el enlace a la traza
     de ese pedido.
   - En un log, al desplegarlo, el `TraceID` lleva a la traza en Tempo.
   - En una traza (Explore → Tempo), el botón de logs de cada paso muestra los logs de ese
     servicio con el mismo traceId. Un pedido que salió bien en general no escribe logs, así que
     esto se luce con un pedido que falló o dejó una advertencia.
5. Para buscar a mano: **Explore** → Loki (por ejemplo `{application="donaciones-service", level="ERROR"}`,
   o filtrando por cualquier campo del JSON: `{application="donaciones-service"} | json | logger_name=~".*Matchmaking.*"`)
   o Tempo (por traceId, o con *Search* por servicio).

Para la demo de un servicio que se cae: `docker exec donatrack-incentivos-service kill 1`
termina su proceso como si fallara. En el resumen pasa a **Caído** a los pocos segundos y unos
15 s después vuelve a **Arriba**, porque Docker lo reinicia solo (`restart: unless-stopped`).
Con `docker kill` o `docker stop` no vuelve: Docker los toma como un apagado manual.

**Alerta de servicio caído:** si Prometheus no puede leer las métricas de un servicio (o de
RabbitMQ) durante 30 segundos, Grafana dispara la alerta **Servicio caído** (Alerting → Alert
rules, carpeta DonaTrack) y avisa por Discord al canal de `ALERTAS_DISCORD_WEBHOOK_URL`; cuando el
servicio vuelve, avisa que se resolvió. Es un canal del equipo. Sin la variable, la alerta se ve igual en Grafana pero no sale a ningún
lado. La regla y el destino están en
[`docker/observabilidad/grafana/provisioning/alerting`](docker/observabilidad/grafana/provisioning/alerting/servicio-caido.yml).
Para verla en la demo: `docker stop donatrack-incentivos-service`, esperar unos 40 s y
`docker start donatrack-incentivos-service`.

- **Puerto de gestión:** actuator no escucha en el puerto de cada servicio sino en uno propio,
  que docker no publica: 9080 donaciones, 9081 notificaciones, 9082 incentivos, 9083 logística,
  9084 auth, 9085 front, 9086 gateway y 9761 Eureka (`MANAGEMENT_SERVER_PORT`). En el puerto público `/actuator` da 404, así
  que el health con sus detalles y las métricas sólo se ven desde la red interna, y un gateway
  tampoco puede rutearlo.
- **Métricas:** `GET :<puerto de gestión>/actuator/prometheus`, sin token. Todas las métricas llevan el tag `application`. La latencia de `http.server.requests` trae
  histograma, para calcular p95 y p99. Además de las métricas de JVM, HTTP, base y
  RabbitMQ (`spring.rabbit.template`, `spring.rabbit.listener`), hay métricas de negocio:

  | Métrica | Servicio | Tags |
  |---|---|---|
  | `donatrack.donaciones.registradas` | donaciones | `categoria` |
  | `donatrack.rutas.solicitudes` | logística | `resultado` (enviado, simulado, fallido) |
  | `donatrack.incentivos.misiones-completadas` | incentivos | — |
  | `donatrack.incentivos.cambios-de-categoria` | incentivos | `categoria` |
  | `donatrack.auth.ingresos` | auth | `resultado` (exitoso, rechazado) |

- **Trazas:** cada pedido tiene un traceId que viaja por HTTP (`traceparent`) entre el front, el
  gateway y los servicios. Los eventos por RabbitMQ quedan en trazas aparte: salen por la
  bandeja de salida y los `RabbitTemplate` propios no tienen la observación activada. Como en
  la PoC de la cátedra, se mandan en formato Zipkin a Tempo
  (contenedor `tempo`, receptor en el 9411; [`docker/observabilidad/tempo`](docker/observabilidad/tempo/tempo.yml)).
  En docker compose ya están prendidas (`TRAZAS_ZIPKIN_HABILITADAS=true` y `TRAZAS_ZIPKIN_URL`);
  fuera de docker, por defecto no se mandan. `TRAZAS_MUESTREO` regula qué proporción se
  guarda (1.0 = todas).
- **Logs:** como en la PoC de la cátedra, cada servicio los manda a Loki (contenedor `loki`)
  con `loki-logback-appender`, configurado en su `logback-spring.xml`: van en JSON
  (`timestamp_ms`, `level`, `logger_name`, `thread_name`, `message`, `stack_trace` y el MDC con
  el prefijo `mdc_`, entre ellos `mdc_traceId` y `mdc_spanId`) y etiquetados por `application`,
  `host` y `level`. La dirección sale de `MANAGEMENT_LOKI_URL`. Por consola (`docker logs`)
  siguen en texto, para leerlos en la terminal. En los tests se usa `logback-test.xml`, que
  loguea sólo por consola.
- **Correlación:** la página de error del front muestra el traceId como código para
  soporte. Con ese código se encuentran los logs y la traza del pedido en todos los servicios.
- **Autorestart y probes:**
  - En docker compose todos los contenedores tienen `restart: unless-stopped`.
  - Un `OutOfMemoryError` termina la JVM (`-XX:+ExitOnOutOfMemoryError`), para que Docker la
    reinicie.
  - `/actuator/health/liveness` (en el puerto de gestión) dice si el proceso responde, y es lo que mira el healthcheck.
    `/actuator/health/readiness` dice si además puede atender, con su base y su cola.
  - Si se cae MySQL o RabbitMQ, los servicios siguen vivos y no se reinician en cadena.
  - Cada servicio depende sólo de su infraestructura: si donaciones-service no levanta, el
    resto arranca igual.
  - **autoheal** (`willfarrell/autoheal:1.2.0`): Docker reinicia un contenedor si el proceso
    termina, pero no si sigue vivo con el healthcheck fallando (queda "unhealthy"). autoheal
    reinicia los servicios de la aplicación (etiqueta `autoheal=true`) que quedan unhealthy. A las
    bases y a RabbitMQ no los toca. En el entorno de e2e está apagado.
  - Para mostrarlo: `docker exec donatrack-donaciones-service kill 1` termina el proceso y lo
    levanta `restart` (con `docker kill` no, porque Docker lo toma como apagado manual); un
    servicio colgado (unhealthy) lo levanta autoheal. En la demo de resiliencia, apagar el
    servicio con `docker stop`: con `docker pause` queda unhealthy y autoheal lo reinicia.

---

## Fotos

Las fotos de bienes, entregas, portada e insignias las sube y valida `FotosService` del front
(hasta 5 MB, JPG, PNG o WEBP según sus primeros bytes); los demás servicios solo guardan la URL.
El depósito se elige con `FOTOS_DEPOSITO`:

| Valor | Dónde quedan | URL que se guarda |
|---|---|---|
| `local` (por defecto, tests y e2e) | carpeta `DONATRACK_SUBIDAS` del front | `/subidas/<carpeta>/<uuid>.<ext>` |
| `azure` (docker compose) | contenedor `AZURE_STORAGE_CONTENEDOR` de Azure Blob Storage | `<AZURE_STORAGE_URL_PUBLICA>/<carpeta>/<uuid>.<ext>` |

En docker compose el front usa **Azurite** (`donatrack-azurite`, puerto `10000`). Al arrancar,
el front crea el contenedor con lectura pública de blobs si no existe. Para usar la cuenta real,
cargar su `AZURE_STORAGE_CONNECTION_STRING` y `AZURE_STORAGE_URL_PUBLICA=https://<cuenta>.blob.core.windows.net/fotos`,
y habilitar el acceso anónimo de blobs en la cuenta.

---

## Datos de demo

El contenedor `sembrador` (`docker/demo/sembrador/`) carga DonaTrack desde una base vacía usando
el propio sistema, igual que lo haría una persona: entidades, donantes, catálogo, flota, seis meses
de historia (cargas, asignaciones, rutas y entregas con foto), rankings, la portada y el estado de
partida de cada flujo de la entrega final. Deja **dos rutas en curso** (Error 3 y Flujo 8), que
el `gps-simulador` mueve en el mapa, y la del Flujo 6 **planificada**: el camión arranca cuando
`flujo6.chofer` inicia la ruta desde su pantalla, en plena demo.

```bash
# Desarrollo, con el sistema levantado y la base vacía:
docker/demo/sembrar.sh
# En la VM:
docker/demo/sembrar.sh -f docker-compose.yml -f docker-compose.prod.yml
# Volver a cero (borra todo y vuelve a sembrar; pide confirmación):
docker/demo/reiniciar-demo.sh -f docker-compose.yml -f docker-compose.prod.yml
```

- `sembrar.sh` para n8n y pone notificaciones en envío simulado y el planificador en mock mientras
  siembra, y al terminar los deja como dice el `.env`. Tarda unos minutos.
- Si la base ya tiene los datos de demo, el sembrador no hace nada. La base **no** se borra sola al
  arrancar: un reinicio de la VM o de autoheal no pierde lo que se hizo en la demo.
- Cada flujo usa sus propios usuarios y datos, así que todos se pueden recorrer una vez, en
  cualquier orden. Para repetir uno, `reiniciar-demo.sh`.
- **Sembrar el mismo día de la demo:** el matchmaking de las 3 y la planificación de las 4 asignan y
  planifican solos lo que dejan listo los Flujos 4 y 5.
- En la VM, `down -v` no borra las fotos del contenedor de Azure Storage: quedan sueltas, sin uso.

| Flujo | Usuario (clave `demo-2026`) | Estado de partida |
|---|---|---|
| 1 | admin | Sin padrón importado. |
| 2 | `flujo2.entidad` | Comedor Los Pibes de Boedo, sin necesidades. |
| 3 | `flujo3.donante` + admin | Donante sin donaciones; Sillas, Mesas, Fideos secos y Conservas en el catálogo. |
| 4 | admin | Dos donaciones de sillas en el depósito y dos necesidades de sillas (`flujo4.entidad.a` y `.b`). |
| 5 | admin + `flujo5.chofer` | Frazadas en Asignación realizada para `flujo5.entidad`; el camión del chofer, libre. |
| 6 | `flujo6.chofer` + `flujo6.entidad` + `flujo6.donante` | Ruta planificada hacia el Hogar de Niños Santa Clara. Al empezar, `flujo6.chofer` la inicia: las donaciones pasan a En traslado y donante y entidad ven el camión moverse hasta la parada. |
| 7 | `flujo7.entidad` | Sillas 6 de 30, mesas 2 de 2 y fideos recurrentes semanales con el período anterior cubierto. |
| 8 | `flujo8.donante` + admin | A una entrega de pasar a Sostenedor; su donación viaja hacia la entidad `merendero.corazones.almagro`, que confirma la recepción. `flujo8.racha` pierde la racha al evaluarla. |
| Error 3 | `error3.chofer` + `error3.entidad` | Camión en traslado con una donación para esa entidad. |

Cualquier entidad del mapa entra con su usuario (lo imprime el sembrador al terminar) y la misma clave.

## Paneles

Todos se publican solo en `127.0.0.1`: nada de esto queda abierto a internet, ni en la VM.

| Panel | Dirección | Usuario |
|---|---|---|
| Grafana (paneles, logs y trazas) | http://localhost:3003 | `admin` / `GRAFANA_ADMIN_PASSWORD` |
| Eureka (servicios registrados) | http://localhost:8761 | sin usuario |
| Prometheus (Status → Targets) | http://localhost:9090 | sin usuario |
| RabbitMQ (colas y mensajes) | http://localhost:15672 | `RABBITMQ_USER` / `RABBITMQ_PASSWORD` |
| n8n (workflow de Instagram) | http://localhost:5678 | la cuenta creada en n8n |

En la VM se entra con un túnel SSH desde la máquina propia. Con la sesión abierta, las mismas
direcciones de la tabla funcionan en el navegador local:

```bash
ssh -L 3003:localhost:3003 -L 8761:localhost:8761 -L 9090:localhost:9090 \
    -L 15672:localhost:15672 -L 5678:localhost:5678 <usuario>@donatrack14.chilecentral.cloudapp.azure.com
```

## Deploy en Azure

La VM corre el mismo `docker-compose.yml` más `docker-compose.prod.yml`, que suma **Caddy**: publica
el front y el callback del planificador de rutas por HTTPS en `DOMINIO`, con un certificado de
Let's Encrypt que saca y renueva solo. Los demás puertos quedan en `127.0.0.1` de la VM.

```bash
# En la VM (Ubuntu 24.04), una sola vez:
curl -fsSL https://get.docker.com | sh && sudo usermod -aG docker $USER   # y volver a entrar
git clone https://github.com/dds-utn/2026-tpa-ma-ma-grupo-14-1.git donatrack && cd donatrack
git checkout entrega6
nano .env   # el .env de producción: DOMINIO, Azure Storage, Google, Brevo, rutas...

# Levantar o actualizar:
git pull && docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

- **Red de Azure:** la VM solo expone 22, 80 y 443. El 80 hace falta para que Let's Encrypt
  valide el dominio.
- **Google:** agregar `https://<DOMINIO>/login/oauth2/code/google` como URI de redirección del
  cliente OAuth. El front arma esa URL con `https` porque toma los encabezados de Caddy
  (`server.forward-headers-strategy=framework`).
- **Rutas:** `API_RUTAS_CALLBACK_URL=https://<DOMINIO>/logistica-service/rutas/callback` y el
  registro del grupo con esa URL (ver "Planificador de rutas").
- **Procesos programados:** la VM usa los horarios normales de `.env.example` y se levanta sin
  `docker/demo/crons.env`. Como la VM pasa detenida casi todo el tiempo, los procesos nocturnos y
  los del día 1 pueden no haber corrido: en la demo se disparan desde el admin (ver "Procesos
  programados").
- **Costo:** la VM se **detiene desde el portal** (queda desasignada y no cobra cómputo) cuando no
  se usa. Apagarla desde adentro no alcanza: sigue cobrando.
- **Actualizar:** `docker/demo/actualizar-vm.sh` para los servicios Java antes de compilar (con 2 vCPU,
  compilar con todo arriba satura la VM y autoheal los reinicia en bucle) y levanta todo de nuevo.
  Tarda unos 13 minutos y en el Discord llegan alertas de servicio caído mientras tanto.
- **CPU:** la VM es *burstable* (serie B). Después de compilar y sembrar puede quedarse sin créditos
  de CPU y andar lenta un rato: conviene hacerlo con tiempo antes de la demo. El saldo se ve en el
  portal, Supervisión → Métricas → *CPU Credits Remaining*.

### Día de la demo

1. Portal de Azure → `donatrack-vm` → **Iniciar**, y esperar «En ejecución» (la IP no cambia).
2. Desde la máquina propia, subir la rama: `git push vm entrega6` (remoto `vm` =
   `<usuario>@<DOMINIO>:donatrack`, con la clave SSH de la VM).
3. En la VM: `docker/demo/actualizar-vm.sh`.
4. En la VM, datos de cero: `docker/demo/reiniciar-demo.sh -f docker-compose.yml -f docker-compose.prod.yml`
   (pide escribir BORRAR; unos 10 minutos más).
5. Desde la máquina propia, el túnel para los paneles y Postman (ver "Paneles"), sumando
   `-L 8086:localhost:8086` para el gateway.
6. Al terminar, portal → **Detener**.

---

## Sesiones

- El **access token** es un JWT de 15 minutos que cada servicio valida solo, sin consultar a
  auth-service.
- El **refresh token** (7 días) no es un JWT: es un valor al azar que auth-service guarda
  hasheado (SHA-256) en la tabla `sesion_de_refresco`. Por eso se puede revocar.
  - **Rotación:** cada `POST /auth-service/auth/refresh` (y cada cambio de perfil) devuelve un
    refresh token nuevo y el anterior deja de servir.
  - **Detección de reuso:** si vuelve a aparecer un refresh token ya rotado, alguien lo copió y
    se revoca toda la sesión (la familia de tokens que nació en ese login). Hay 30 segundos de
    gracia para dos pedidos simultáneos de la misma sesión (`donatrack.sesiones.gracia-segundos`).
  - **Logout:** `POST /auth-service/auth/logout` con `{"refreshToken": "..."}` revoca la sesión
    y responde 204. El front lo llama al cerrar sesión.
- Después del logout, el access token sigue valiendo hasta que vence (como mucho 15 minutos):
  es el costo de que los servicios no le pregunten a auth en cada pedido.

---

## Rate limiting

Un balde de fichas (token bucket) en memoria por clave (`common-lib`, `LimitadorDePedidos`). Si se
pasa el límite, la respuesta es **429** con `Retry-After` (los segundos que faltan).

| Dónde | Clave | Límite | Variable |
|---|---|---|---|
| Front, `POST /login` | IP | 5 por minuto | `LIMITE_INGRESOS_POR_MINUTO` |
| Front, `POST /registro`, `/activar-cuenta`, `/activar-cuenta/vincular` | IP | 3 por minuto | `LIMITE_ALTAS_POR_MINUTO` |
| Front, el resto de las páginas (sin estáticos) | IP | 120 por minuto | `LIMITE_PAGINAS_POR_MINUTO` |
| API de cada servicio | usuario del token (IP si no hay token) | 300 por minuto | `LIMITE_API_POR_MINUTO` |

- En el front se muestra una pantalla de aviso; en la API, el error en JSON (`too_many_requests`).
- El intento de ingreso de más se frena antes de llegar a auth-service. Un pedido sin token CSRF
  lo rechaza Spring Security antes, así que no gasta intentos.
- Los pedidos entre servicios (token `SERVICIO`) no se limitan, ni `/estado` ni actuator.
- Cada rechazo suma a la métrica `donatrack.limites.rechazos{regla}` (`ingreso`, `alta`, `paginas`, `api`).
- Vive en memoria: con varias réplicas cada una lleva su cuenta (habría que pasarlo a Redis).
- Con docker compose en local, todos los pedidos del navegador llegan desde la misma IP (la del
  puente de docker). Detrás de un proxy hay que tomar la IP de `X-Forwarded-For`, y eso se
  configura junto con el despliegue.

Para la demo, diez intentos de ingreso seguidos: los primeros cinco vuelven con 302 y desde el sexto, 429.

```bash
FRONT=http://localhost:8085
CSRF=$(curl -s -c /tmp/dt.txt $FRONT/login | grep -o 'name="_csrf" value="[^"]*"' | sed 's/.*value="//;s/"$//')
for i in $(seq 1 10); do
  curl -s -o /dev/null -w "%{http_code}\n" -b /tmp/dt.txt -c /tmp/dt.txt \
    --data-urlencode "_csrf=$CSRF" -d "username=demo&password=equivocada" $FRONT/login
done
# los rechazos, en las métricas del front (puerto de gestión)
docker exec donatrack-front-server curl -s localhost:9085/actuator/prometheus | grep donatrack_limites
```

---

## Notificaciones

Todo aviso queda en la bandeja de la plataforma (la campana y la pantalla de notificaciones
de cada perfil). Además sale por el medio de contacto predeterminado de la persona:

| Canal | Servicio | Variables |
|---|---|---|
| WhatsApp | Twilio | `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_WHATSAPP_FROM` |
| SMS | Twilio | las dos primeras, más `TWILIO_SMS_FROM` |
| Correo | Brevo | `BREVO_API_KEY`, `MAIL_FROM` (un remitente verificado en Brevo) |

**Sin ninguna de esas variables el sistema funciona igual**: los avisos quedan en la bandeja
y el envío por el canal externo se registra como fallido, con el motivo (por ejemplo, «El
correo no está configurado (BREVO_API_KEY)»). Administración lo ve en
Notificaciones → Toda la bandeja.

El plan gratuito de Brevo manda hasta 300 emails por día. Con el sandbox de WhatsApp de Twilio,
cada destinatario tiene que mandarle antes `join <código>` al número del sandbox; con la cuenta
de prueba, los SMS sólo llegan a números verificados.

Para no gastar ese cupo en direcciones que no son del equipo:

- `NOTIFICACIONES_ENVIO_SIMULADO=true`: ningún aviso sale por Twilio ni por Brevo, solo queda en el log.
- `NOTIFICACIONES_CORREOS_REALES=ana@…,beto@…`: solo esos correos reciben el mail de verdad; a los
  demás se les simula. Es lo que se usa en la demo del Flujo 1: se importa el padrón de 20.000 con dos
  o tres filas cambiadas por correos del equipo, y solo a ellos les llega la invitación.

Los avisos para administración (hoy, las entregas fallidas, que hay que reprogramar) van a su
propia bandeja y no salen por ningún canal externo. Para que además lleguen por correo:
`ADMIN_CONTACTO_MEDIO=EMAIL` y `ADMIN_CONTACTO_DESTINATARIO` con la dirección.

Las credenciales van en el entorno o en `.env.local`, que no se versiona:

```bash
set -a; source .env.local; set +a
mvn spring-boot:run -pl notificaciones-service

# o, con todo el sistema (JWT_SECRET sigue en .env)
docker compose --env-file .env --env-file .env.local up --build
```

---

## Incentivos: difusión de insignias y ranking mensual

Cuando un donante completa una misión, `incentivos-service` le manda al webhook de n8n
(`N8N_WEBHOOK_URL`, por defecto `http://n8n:5678/webhook/insignia`) su nombre público, su
categoría, la insignia con la URL de su imagen y un texto descriptivo. Nunca viajan su email ni
su teléfono. El workflow [`docker/n8n/difusion-insignias.json`](docker/n8n/difusion-insignias.json)
publica la imagen de la insignia en Instagram con el texto como descripción: crea la publicación
y la publica a los 10 segundos. Usa `INSTAGRAM_ACCESS_TOKEN` e `INSTAGRAM_USER_ID` (definilas en
`.env`); sin ellas no publica. Instagram solo acepta JPEG y tiene que poder bajar la imagen, por
eso las insignias se cargan en JPG y la publicación funciona con el depósito de Azure, no con
Azurite en local. Si Instagram falla, la insignia queda ganada igual. El contenedor `n8n` importa y activa el
workflow al arrancar. El editor queda en http://localhost:5678.

El ranking se ordena por misiones cumplidas en el mes. Si hay empate, se desempata por
cantidad de donaciones, después por bienes aportados y por último por nombre. El cierre
de mes lo genera solo, y el admin puede generarlo o regenerarlo desde **Rankings**: generar
de nuevo un período lo recalcula. Desde la misma pantalla se puede evaluar la pérdida
de rachas sin esperar al primer día del mes.

El catálogo de categorías y misiones se administra desde **Misiones** del admin
(`/incentivos-service/catalogo`, sólo ADMIN). Una categoría nueva se encadena al final del
recorrido y una misión nueva queda al final de su categoría. Se edita el nombre, la descripción,
el objetivo y la insignia; el tipo no, porque cambiaría lo que mide el progreso en curso. Las
misiones no se borran: se retiran, y quien tenía en curso una retirada pasa a la siguiente. Al
arrancar con la base vacía, `CargadorCatalogoInicial` carga las 3 categorías y 15 misiones de base.

El donante ve su panel de impacto en **Mi perfil**: organizaciones asistidas, donaciones,
bienes y entregas confirmadas, y el gráfico de los últimos doce meses.

Para la demo, el sembrador (ver [Datos de demo](#datos-de-demo)) deja dos donantes preparados:
`flujo8.donante` queda a una entrega confirmada de pasar a Sostenedor y `flujo8.racha`, con la
racha vencida para que la pierda al evaluarla. El e2e arma lo mismo con
[`docker/demo/flujo8-incentivos.sql`](docker/demo/flujo8-incentivos.sql).

Para la demo, estos procesos se aceleran con `docker/demo/crons.env` (ver
[Procesos programados](#procesos-programados)).

## Matchmaking y cobertura de necesidades

El matchmaking de todo el depósito corre en segundo plano, en el executor
`matchmakingTaskExecutor`: tanto el cron como el botón **Volver a ejecutar el matchmaking** de
Asignaciones responden enseguida, y no se lanza una corrida nueva mientras otra sigue en curso.
Cada donación se calcula en su propia transacción. El ranking de una sola donación sí se calcula
en el momento (`POST /necesidades/ranking/{donacionId}`), que es lo que usa el admin al abrirla.
Las corridas del cron quedan como `AUTOMATICO` y las que pide el admin, como `MANUAL`.

Los pesos del algoritmo semántico (que suman 100 %) y el factor de suavizado α del de
sub-atendidos se editan en **Asignaciones → Parámetros de los algoritmos** y se guardan en la
tabla `algoritmoAsignacion`. Los de `application.properties` sólo son los valores iniciales.
Al confirmar una asignación se valida que la necesidad sea de la misma subcategoría y unidad,
que le falte algo por asignar y que el ranking la proponga.

La cobertura de una necesidad se mide con lo **recibido** (donaciones `ENTREGADA`); en la
recurrente cuenta lo que llegó dentro del período vigente. Lo asignado que todavía viene en
camino no cubre, pero el matchmaking lo descuenta para no ofrecer de más. Una donación que vence
o vuelve al depósito deja de contar.

Para la demo hay dos seeds; arriba de cada uno están los ids que hay que completar y el comando:

- [`docker/demo/flujo4-matchmaking.sql`](docker/demo/flujo4-matchmaking.sql): dos donaciones de
  sillas en depósito y una necesidad de sillas en cada una de dos entidades.
- [`docker/demo/flujo7-cobertura.sql`](docker/demo/flujo7-cobertura.sql): en una entidad, una
  necesidad de 30 sillas con 6 recibidas, una de mesas satisfecha y una recurrente semanal de
  fideos que cubrió el período anterior y vuelve a pedir en el vigente.

## Procesos programados

| Proceso | Servicio | Variable | Por defecto | Disparo manual |
|---|---|---|---|---|
| Matchmaking (en segundo plano) | donaciones | `MATCHMAKING_CRON` | todos los días a las 3 | Asignaciones del admin (`POST /necesidades/calcular-rankings`) |
| Control de inactividad | donaciones | `INACTIVIDAD_CRON` | todos los días a las 3 | Notificaciones del admin |
| Planificación de rutas | logística | `API_RUTAS_CRON` | todos los días a las 4 | Logística del admin (`POST /rutas/planificar-ahora`) |
| Pérdida de rachas | incentivos | `INCENTIVOS_RACHA_CRON` | el 1 de cada mes | Rankings del admin |
| Ranking mensual | incentivos | `INCENTIVOS_RANKING_CRON` | el 1 de cada mes | Rankings del admin |
| Sincronización de donantes | incentivos | `INCENTIVOS_SINCRONIZACION_CRON` | cada 3 horas | `POST /sincronizar-donantes` |

Son crons de Spring de 6 campos (segundo, minuto, hora, día, mes, día de la semana), en la zona de
Buenos Aires. Para la demo, [`docker/demo/crons.env`](docker/demo/crons.env) los pone cada uno o dos minutos, escalonados
para que la planificación corra después del matchmaking. Se suma al `.env` de siempre:

```bash
docker compose --env-file .env --env-file docker/demo/crons.env up -d
```

Para volver a los horarios normales, se levanta de nuevo sin `--env-file docker/demo/crons.env`.

## Planificador de rutas

```
1. Levantá un túnel:  ngrok http 8086
2. Registrá el grupo una sola vez, con el token del administrador:
   TOKEN=$(curl -s localhost:8086/auth-service/auth/login -H 'Content-Type: application/json' \
     -d '{"nombreDeUsuario":"admin","contrasenia":"LA-CLAVE-DEL-ADMIN"}' | jq -r .accessToken)
   curl -X POST localhost:8086/logistica-service/rutas/registrar-grupo \
     -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"groupName":"grupo-14-ddsi-2026","callbackUrl":"https://TU-TUNEL/logistica-service/rutas/callback"}'
3. Guardá lo que devuelve en .env.local:
   API_RUTAS_API_KEY=...
   API_RUTAS_CLIENT_SECRET=...
   API_RUTAS_MOCK_ENABLED=false
4. Levantá logística con esas variables.
```

**Sin credenciales, con `API_RUTAS_MOCK_ENABLED=true`, todo funciona igual** contra el mock:
logística no llama al proveedor y se responde a sí misma por el mismo webhook firmado.

- **Sin túnel también anda.** El webhook no llega, pero logística consulta el estado de cada
  solicitud abierta cada minuto (`API_RUTAS_POLLING=true`, `API_RUTAS_POLLING_MS=60000`). Si
  llegan los dos, el segundo no hace nada. A la media hora sin respuesta la solicitud se da por
  fallida y sus donaciones vuelven a planificarse en la próxima corrida.
- **Cada túnel nuevo es otra URL.** Para avisarle al proveedor, con el token del paso 2:
  ```bash
  curl -X PUT localhost:8086/logistica-service/rutas/callback-url \
    -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
    -d '{"callbackUrl":"https://NUEVO-TUNEL/logistica-service/rutas/callback"}'
  ```
- **Si el motor está arriba** lo dice `localhost:9083/actuator/health` (puerto de gestión, desde el contenedor: `docker exec donatrack-logistica-service curl -s localhost:9083/actuator/health`), en `planificadorRutas`.
  Que no responda no marca a logística como caída: las solicitudes esperan.
