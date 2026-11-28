# Sembrador de datos de demo: plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** un contenedor `sembrador` que, sobre una base vacía, deja DonaTrack con 6 meses de historia, actores por flujo y camiones moviéndose en vivo.

**Architecture:** script Python que usa el sistema como un cliente más: gateway con token de servicio o del admin, front con sesión y CSRF para lo que lleva fotos, y MySQL y Mongo solo para corregir fechas al final. Módulos chicos: cliente HTTP, datos fijos, pasos de siembra y corrección de fechas.

**Tech Stack:** Python 3.12, `urllib` (biblioteca estándar), `pymysql`, `pymongo`, `unittest`; Docker Compose con `profiles: [demo]`.

**Spec:** `docs/superpowers/specs/2026-11-25-datos-de-demo-design.md` (y el contexto en `docs/superpowers/plans/2026-11-25-datos-de-demo.md`).

## Global Constraints

- Sin mails, WhatsApp ni Instagram reales: el sembrador no arranca si notificaciones no está en envío simulado o si n8n responde.
- Los secretos (`JWT_SECRET`, `ADMIN_PASSWORD`) llegan por el entorno del compose y nunca se imprimen.
- Correos ficticios `@example.org`; el único real es `tmuller@frba.utn.edu.ar` (donante del Flujo 8).
- Insignias solo en JPG (`docker/demo/insignias/<archivo>.jpg`).
- Sin comentarios en el código que agrego (preferencia del equipo); nombres en castellano, como el resto del repo.
- `docker/demo/flujo*.sql` quedan: el e2e los usa con `correrSeed`.
- Semilla fija de `random` (`random.Random(2026)`): dos siembras dan los mismos datos.

## Review Focus

1. Base no vacía: correrlo dos veces no tiene que duplicar nada → se niega si existe «Comedor Flujo 2» (test en Task 1).
2. Un evento que tarda: no hay que seguir con una donación que todavía no cambió de estado → `esperar()` con sondeo y tiempo máximo, que falla con un mensaje que dice qué esperaba (test en Task 1).
3. El mock deja entregas sin asignar o una ruta queda sin destinos geolocalizados → toda entidad se crea con latitud y longitud (test en Task 2).
4. Correcciones de fechas que quedan en el futuro o desordenadas → `fechas_del_ciclo()` siempre en orden y antes de ahora (test en Task 4).
5. Una entrega que la entidad no puede confirmar (por ejemplo, la foto es rechazada) → el paso falla con el código y el cuerpo de la respuesta, no sigue en silencio (test en Task 1).

---

### Task 1: Cliente y contenedor

**Files:**
- Create: `docker/demo/sembrador/Dockerfile`, `docker/demo/sembrador/requirements.txt`, `docker/demo/sembrador/cliente.py`, `docker/demo/sembrador/sembrador.py`, `docker/demo/sembrador/test_cliente.py`
- Modify: `docker-compose.yml` (servicio `sembrador`)

**Interfaces:**
- Produces: `Gateway(url, secreto)` con `.servicio(metodo, ruta, cuerpo=None)` y `.admin(metodo, ruta, cuerpo=None)` que devuelven el JSON; `Front(url)` con `.entrar(usuario, clave)`, `.enviar(pantalla, accion, campos, archivos=None) -> str` (devuelve el `Location` del 302); `esperar(condicion, descripcion, maximo=90, cada=2)`; `ErrorDelSistema` con `metodo`, `ruta`, `estado`, `cuerpo`; `csrf_de(html) -> str`; `multipart(campos, archivos) -> (bytes, str)`.

- [ ] **Step 1: tests** `test_csrf_de` (toma `value` del primer `input name="_csrf"`), `test_multipart_incluye_campos_y_archivo` (el cuerpo contiene `name="fotos"; filename="a.jpg"` y `Content-Type: image/jpeg`), `test_esperar_falla_con_descripcion` (condición siempre falsa, `maximo=0.1` → `TimeoutError` cuyo mensaje contiene la descripción), `test_error_del_sistema_muestra_estado_y_cuerpo`.
- [ ] **Step 2:** `python3 -m unittest docker/demo/sembrador/test_cliente.py` → FAIL.
- [ ] **Step 3:** implementar `cliente.py` (urllib + `http.cookiejar`; el token de servicio, igual que `gps-simulador`, como servicio `front-server`; el del admin con `/auth-service/auth/login`). `sembrador.py` con `main()` que verifica las precauciones (salud de canales simulados en `notificaciones-service:9081/actuator/health/canales`, n8n sin respuesta) y si la base está vacía, y termina con un mensaje claro.
- [ ] **Step 4:** tests → PASS. `docker compose --profile demo build sembrador` construye.
- [ ] **Step 5:** commit.

### Task 2: Datos fijos

**Files:** Create `docker/demo/sembrador/datos.py`, `docker/demo/sembrador/test_datos.py`

**Interfaces:**
- Produces: `CATALOGO: list[(categoria, condicion, [subcategorias])]`, `ENTIDADES: list[dict]` (razonSocial, tipo, calle, altura, localidad, provincia, codPostal, latitud, longitud, usuario), `donantes(rng) -> list[dict]` (150; `perfil` ∈ `constante|esporadico|unico`), `CAMIONES`, `CHOFERES`, `ACTORES: dict[str, dict]` (usuario, clave, email por flujo), `BIENES: dict[subcategoria, list[str]]`.

- [ ] **Step 1: tests** 6 categorías y ≥16 subcategorías; 40 entidades con latitud entre -35 y -34.3 y longitud entre -59 y -58.2, razones sociales únicas; 150 donantes (120 humanas, 30 jurídicas), mismos datos con la misma semilla; el email de `ACTORES["flujo8_donante"]` es `tmuller@frba.utn.edu.ar` y los demás terminan en `@example.org`.
- [ ] **Step 2–4:** fallan, implementar, pasan.
- [ ] **Step 5:** commit.

### Task 3: Base (catálogo, personas, flota, insignias)

**Files:** Create `docker/demo/sembrador/base.py`; Modify `sembrador.py`

**Interfaces:**
- Consumes: Task 1 y 2.
- Produces: `sembrar_base(gw, front) -> Ids` con `Ids.subcategorias[nombre]`, `Ids.entidades[razonSocial]`, `Ids.donantes[i]`, `Ids.camiones[patente]`, `Ids.choferes[usuario]`, `Ids.actores[clave]`.

- [ ] **Step 1:** catálogo (`/donaciones-service/categorias`, `/subcategorias`); entidades con coordenadas y su cuenta (`/auth-service/usuarios`, rol `ENTIDAD`); donantes sin cuenta; actores con cuenta; camiones (token del admin); choferes con cuenta (rol `CHOFER`, `personaId` = legajo) y camión asignado; las 15 imágenes de insignias por `/admin/insignias/{id}` con sesión del admin.
- [ ] **Step 2:** correr contra la base de prueba (Task 6, paso 1) y verificar: 40 entidades en `/donaciones-service/entidades`, 5 camiones, 15 insignias con imagen.
- [ ] **Step 3:** commit.

### Task 4: Historia de 6 meses y corrección de fechas

**Files:** Create `docker/demo/sembrador/historia.py`, `docker/demo/sembrador/fechas.py`, `docker/demo/sembrador/test_fechas.py`

**Interfaces:**
- Produces: `fechas_del_ciclo(carga: datetime, rng) -> dict[str, datetime]` con claves `EN_DEPOSITO`, `ASIGNACION_REALIZADA`, `LISTA_PARA_ENTREGAR`, `EN_TRASLADO`, `ENTREGADA`; `sembrar_historia(gw, front, ids, rng) -> list[Ciclo]`; `corregir_fechas(ciclos, mysql, mongo)`.

- [ ] **Step 1: tests** `fechas_del_ciclo`: en orden estricto; `EN_DEPOSITO` = carga; `ENTREGADA` entre 3 y 15 días después; nunca después de `ahora - 1 h` (si la carga es reciente, se comprime).
- [ ] **Step 2–4:** fallan, implementar, pasan.
- [ ] **Step 5:** `historia.py`: por mes (de 6 a 1 atrás) cargas con `fechaDeCarga`, necesidades compatibles, asignación (`/donaciones-service/necesidades/asignar-donacion`), `planificar-ahora`, esperar `LISTA_PARA_ENTREGAR`, iniciar rutas, confirmar cada entrega por el front como la entidad con una foto de `docker/demo/fotos/` (1 de cada 12, «no recibida»). `corregir_fechas` actualiza `estadoDonacion.fecha` y `asignacion.fechaDeAsignacion` por donación, y en Mongo `rutas.fecha` y `fechaInicio`, `entregas.historialEstados.timestamp` y `fotos.fecha`. Después, `ranking-mensual/generar` para los 5 meses anteriores.
- [ ] **Step 6:** commit.

### Task 5: Estado vivo y actores de cada flujo

**Files:** Create `docker/demo/sembrador/flujos.py`; Modify `sembrador.py`

- [ ] **Step 1:** estados de la tabla 5.2 del plan: Flujo 2 sin necesidades; Flujo 3 donante sin donaciones; Flujo 4 dos donaciones `EN_DEPOSITO` y dos necesidades de sillas; Flujo 5 donaciones `ASIGNACION_REALIZADA` y chofer con camión; Flujo 6 y Error 3 rutas `EN_CURSO`; Flujo 7 cobertura parcial, satisfecha y recurrente; Flujo 8 historia en incentivos a una entrega de «Primera Entrega»; una tercera ruta en curso; 8 destacados en la portada (`/admin/portada/destacar`); donaciones `EN_DEPOSITO` sueltas.
- [ ] **Step 2:** al final imprime una tabla de usuarios y claves por flujo.
- [ ] **Step 3:** commit.

### Task 6: Prueba de punta a punta, documentación

**Files:** Modify `README.md`, `docs/superpowers/plans/2026-11-25-datos-de-demo.md`

- [ ] **Step 1:** stack aparte `docker compose -p donatrack-semilla ... up -d` (con `NOTIFICACIONES_ENVIO_SIMULADO=true`, sin n8n), correr el sembrador y verificar: segunda corrida se niega; 3 rutas `EN_CURSO` y sus camiones cambian de `ubicacionActual` en 10 s; portada con 8 destacados; ranking de los 5 meses anteriores.
- [ ] **Step 2:** README: cómo sembrar en desarrollo y en la VM, y usuarios de demo.
- [ ] **Step 3:** commit y PR a `entrega6`.
