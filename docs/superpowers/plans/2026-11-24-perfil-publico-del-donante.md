# Perfil público del donante — plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Abrir, desde el podio de la portada y desde los rankings del admin, un modal con el perfil público de un donante: recortado sin sesión y completo con sesión.

**Architecture:** incentivos-service expone `GET /incentivos-service/donantes/{donanteId}/perfil-publico`, que responde 404 si el donante nunca apareció en un ranking. El front lo pide con su token de servicio, decide en un único lugar (`PerfilPublicoVista`) qué datos pasan según haya sesión, y lo muestra con un fragmento Thymeleaf que se abre con `?perfil=` en las dos páginas.

**Tech Stack:** Java 21, Spring Boot, Spring Security (`@PreAuthorize`), JPA, Thymeleaf, JUnit 5, MockMvc, Mockito.

**Spec:** `docs/superpowers/specs/2026-11-24-perfil-publico-del-donante-design.md`

## Global Constraints

- Maven con el JDK 21: `export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`. Para correr una clase: `mvn -q -pl <modulo> -am test -Dtest=<Clase> -Dsurefire.failIfNoSpecifiedTests=false`. Los resultados quedan en `<modulo>/target/surefire-reports/*.txt`.
- El código nuevo va sin comentarios. Los textos de la UI van en castellano rioplatense con voseo.
- Commits como `tomasmuller1`, sin `Co-Authored-By` ni menciones a Claude.
- La rama `feature/perfil-publico-del-donante` sale de `entrega6`, después de mergear el PR #75.
- Nunca se exponen mail, teléfono, dirección ni a qué entidad donó. Solo las insignias **visibles**.
- "Con sesión" significa `SesionService.rolActivo(sesion) != null`, sea cual sea el rol.
- Para cualquier id que no se puede mostrar, el texto es exactamente "Este perfil no está disponible.".

## Review Focus

1. **El HTML anónimo filtra datos de sesión**: ni "Dona desde", ni los totales, ni el mejor puesto, ni la descripción o fecha de las insignias pueden aparecer en el HTML de un anónimo, ni siquiera en atributos u ocultos. → test en la Task 3.
2. **Un anónimo prueba `/?perfil=<id fuera del podio>`**: ve "no disponible" y el front no llama a incentivos. → test en la Task 3.
3. **Incentivos no responde o devuelve 404**: la página igual se muestra, con el modal "no disponible"; no hay error 500. → tests en las Tasks 3 y 4.
4. **Admin con `?periodo=2026-07&pagina=2&perfil=…`**: al cerrar el modal vuelve al mismo período y página. → test en la Task 4.
5. **Un donante que nunca figuró en un ranking**, pedido con sesión: 404 en incentivos y "no disponible" en el front. → tests en las Tasks 1 y 4.

---

### Task 1: Endpoint de perfil público en incentivos-service

**Files:**
- Create: `incentivos-service/src/main/java/ar/edu/utn/frba/ddsi/incentivos/dto/perfil/PerfilPublicoResponse.java`, `dto/perfil/InsigniaPublicaResponse.java`
- Modify: `incentivos-service/.../services/IncentivosService.java`, `services/impl/IncentivosServiceImpl.java`, `controllers/IncentivosController.java`
- Test: `incentivos-service/src/test/java/ar/edu/utn/frba/ddsi/incentivos/PerfilPublicoTest.java`

**Interfaces:**
- Produces:
  - `record InsigniaPublicaResponse(String nombre, String descripcion, String imagen, LocalDateTime obtenidaEn)`
  - `record PerfilPublicoResponse(Long donanteId, String nombre, String categoria, int misionesCumplidas, List<InsigniaPublicaResponse> insignias, LocalDateTime donaDesde, int donaciones, double bienes, Integer mejorPuesto)`. `misionesCumplidas` = `cantidadMisionesCompletadas()`; `donaciones` = `cantidadTotalDonaciones()`; `bienes` = `cantidadBienesDonadosHistoricos()`; `donaDesde` = `fechaDeAlta`; `mejorPuesto` = `findMejorPuestoHistorico`. `insignias` son solo las visibles, en el orden en que se obtuvieron.
  - `IncentivosService.getPerfilPublico(Long donanteId): PerfilPublicoResponse`. Lanza `ResourceNotFoundException("No existe el perfil público del donante " + id)` tanto si el donante no existe como si `findMejorPuestoHistorico` está vacío.
  - `GET /incentivos-service/donantes/{donanteId}/perfil-publico`, con el `@PreAuthorize` de la clase (`ADMIN`, `SERVICIO`), sin agregar `@permisos.esDonante`.

- [ ] **Step 1: Escribir los tests que fallan** (setup como en `RankingMensualTest`: donantes con misiones cumplidas y un ranking generado)

```java
@Test void elPerfilDeQuienFiguroEnUnRankingTraeSusDatosYSoloLasInsigniasVisibles()
// donante en el ranking con dos insignias, una oculta → nombre, categoría, misionesCumplidas, donaciones, bienes,
// donaDesde y mejorPuesto == 1; insignias tiene solo la visible, con descripción, imagen y obtenidaEn
@Test void quienNuncaFiguroEnUnRankingNoTienePerfilPublico()
// donante registrado sin ranking → ResourceNotFoundException; id inexistente → ResourceNotFoundException
```

- [ ] **Step 2: Correrlos y ver que fallan** — `mvn -q -pl incentivos-service -am test -Dtest=PerfilPublicoTest -Dsurefire.failIfNoSpecifiedTests=false` → no compila.
- [ ] **Step 3: Implementar** los DTOs, el servicio y el endpoint con las firmas de arriba.
- [ ] **Step 4: Correr todo incentivos-service** — `mvn -q -pl incentivos-service -am test` → 0 fallas.
- [ ] **Step 5: Commit** — `git commit -m "Perfil público: endpoint en incentivos con solo los datos que se pueden mostrar"`

---

### Task 2: Vista del perfil en el front y el fragmento del modal

**Files:**
- Create: `front-server/src/main/java/ar/edu/utn/frba/ddsi/front/dto/incentivo/PerfilPublicoResponse.java`, `dto/incentivo/InsigniaPublicaResponse.java` (mismos campos que en la Task 1)
- Create: `front-server/.../views/PerfilPublicoVista.java`
- Create: `front-server/src/main/resources/templates/layout/perfil-publico.html` (fragmento `modalPerfil(perfil, cerrarA)`)
- Modify: `front-server/.../services/IncentivosApiService.java`
- Test: `front-server/src/test/java/ar/edu/utn/frba/ddsi/front/views/PerfilPublicoVistaTest.java`

**Interfaces:**
- Consumes: el endpoint de la Task 1.
- Produces:
  - `IncentivosApiService.perfilPublico(Long donanteId): PerfilPublicoResponse` → `api.getConTokenDelFront(baseUrl + "/donantes/" + id + "/perfil-publico", ...)`. Un 404 llega como `RecursoNoEncontradoException`.
  - `record PerfilPublicoVista(boolean disponible, boolean completo, String nombre, String iniciales, String categoria, int misionesCumplidas, List<InsigniaPublicaResponse> insignias, String donaDesde, Integer donaciones, String bienes, Integer mejorPuesto)`, con:
    - `static PerfilPublicoVista de(PerfilPublicoResponse perfil, boolean conSesion)`. Sin sesión deja en `null` `donaDesde`, `donaciones`, `bienes` y `mejorPuesto`, y arma cada insignia con `descripcion` y `obtenidaEn` en `null`.
    - `static PerfilPublicoVista noDisponible()`.
    - `donaDesde` con formato "Dona desde marzo 2026" (`es-AR`, mes en minúscula) y `bienes` con formato "1.500 bienes", como `PosicionRankingResponse.bienesEnPalabras()`.
  - El fragmento: `modal-fondo` con `id="modal-perfil"`, `data-open="true"` y `data-cerrar-a=${cerrarA}`. Muestra:
    - Si `!disponible`: solo "Este perfil no está disponible.".
    - Si no: iniciales, nombre, categoría, misiones cumplidas y las insignias (imagen si `imagen` no está vacía; si no, el tilde de `incentivos.html`).
    - Si `completo`: además `donaDesde`, donaciones, bienes, "Mejor puesto: N°" y, por insignia, descripción y "Desde <mes año>".
    - Si `!completo`: "¿Querés ver más? <a href=/registro>Registrate</a> o <a href=/login>ingresá</a>."

- [ ] **Step 1: Escribir los tests que fallan**

```java
@Test void sinSesionNoQuedaNingunDatoDeSesion()
// de(perfil completo, false) → donaDesde, donaciones, bienes, mejorPuesto null; cada insignia con descripcion y obtenidaEn null; completo == false
@Test void conSesionQuedaTodoFormateado()
// de(perfil con fechaDeAlta 2026-03-10, bienes 1500.0, mejorPuesto 2, true) → donaDesde "Dona desde marzo 2026", bienes "1.500 bienes", mejorPuesto 2, completo
@Test void noDisponibleNoTraeDatos()
// noDisponible() → disponible == false, nombre null
```

- [ ] **Step 2: Correrlos y ver que fallan** — `mvn -q -pl front-server -am test -Dtest=PerfilPublicoVistaTest -Dsurefire.failIfNoSpecifiedTests=false` → no compila.
- [ ] **Step 3: Implementar** los DTOs, `perfilPublico`, `PerfilPublicoVista` y el fragmento.
- [ ] **Step 4: Correr todo front-server** — `mvn -q -pl front-server -am test` → 0 fallas.
- [ ] **Step 5: Commit** — `git commit -m "Perfil público: vista del front que recorta los datos sin sesión y modal reutilizable"`

---

### Task 3: El podio de la portada abre el perfil

**Files:**
- Modify: `front-server/.../controllers/HomeController.java`, `front-server/src/main/resources/templates/index.html:161-183`
- Test: `front-server/src/test/java/ar/edu/utn/frba/ddsi/front/controllers/PerfilPublicoEnLaPortadaVistaTest.java`

**Interfaces:**
- Consumes: `IncentivosApiService.perfilPublico`, `PerfilPublicoVista` y el fragmento de la Task 2.
- Produces:
  - `inicio(@RequestParam(required = false) Long perfil, HttpSession sesion, Model model)` agrega `perfilPublico: PerfilPublicoVista` solo si `perfil != null`, con estas reglas:
    - Sin sesión y el id no está en `ranking.podio()`: `noDisponible()`, **sin llamar** a `perfilPublico`.
    - Si `perfilPublico` lanza `RuntimeException` (404 incluido): `noDisponible()`.
  - El fragmento se incluye con `cerrarA = "/#ranking"`.
  - En el podio, `<b th:text=nombre>` pasa a `<a th:href="@{/(perfil=${p.donanteId()})} + '#ranking'"><b>…</b></a>` en los tres lugares.

- [ ] **Step 1: Escribir los tests que fallan** (estilo de los `*VistaTest`, con `IncentivosApiService` y `SesionService` como `@MockitoBean`; `ultimoRanking()` devuelve un podio con los donantes 7, 8 y 9)

```java
@Test void losNombresDelPodioAbrenSuPerfil()                         // contiene href="/?perfil=7#ranking"
@Test void sinSesionSeVeLaVersionRecortadaConLaInvitacion()          // Review Focus 1
// perfilPublico(7) con todos los datos → contiene nombre, categoría, imagen de la insignia y "Registrate";
// NO contiene "Dona desde", "1.500 bienes", "Mejor puesto" ni la descripción de la insignia
@Test void sinSesionNoSeAbreElPerfilDeAlguienFueraDelPodio()          // Review Focus 2
// /?perfil=99 → "Este perfil no está disponible."; verify(incentivosApi, never()).perfilPublico(99L)
@Test void conSesionSeVeElPerfilCompleto()
// rolActivo → "ENTIDAD"; /?perfil=7 → contiene "Dona desde marzo 2026", "1.500 bienes", "Mejor puesto" y la descripción
@Test void siIncentivosNoRespondeLaPortadaSigueYElPerfilNoEstaDisponible()   // Review Focus 3
// perfilPublico lanza RuntimeException → 200 y "Este perfil no está disponible."
```

- [ ] **Step 2: Correrlos y ver que fallan** — `-Dtest=PerfilPublicoEnLaPortadaVistaTest` → FAIL.
- [ ] **Step 3: Implementar** el controlador y la vista.
- [ ] **Step 4: Correr todo front-server** → 0 fallas.
- [ ] **Step 5: Commit** — `git commit -m "Perfil público: el podio de la portada abre el perfil de cada donante"`

---

### Task 4: Los rankings del admin abren el perfil

**Files:**
- Modify: `front-server/.../controllers/AdminRankingsController.java:37-60`, `front-server/src/main/resources/templates/admin-rankings.html` (las filas del último ranking y del histórico, línea ~95)
- Test: `front-server/src/test/java/ar/edu/utn/frba/ddsi/front/controllers/RankingsDelAdminVistaTest.java`

**Interfaces:**
- Consumes: lo mismo que la Task 3.
- Produces:
  - `rankings(..., @RequestParam(required = false) Long perfil, ...)`: con `perfil != null`, agrega `perfilPublico = PerfilPublicoVista.de(perfilPublico(id), true)`, o `noDisponible()` ante cualquier `RuntimeException`.
  - `cerrarA` es `/admin/rankings` con los `periodo` y `pagina` actuales (si vienen) y sin `perfil`.
  - Los nombres de las dos tablas pasan a ser enlaces que conservan `periodo` y `pagina`.

- [ ] **Step 1: Escribir los tests que fallan**

```java
@Test void elNombreDeCadaDonanteAbreSuPerfilSinPerderElPeriodo()   // Review Focus 4
// GET ?periodo=2026-07&pagina=2 → el enlace del donante incluye periodo=2026-07, pagina=2 y perfil=<id>;
// GET con perfil=<id> → id="modal-perfil" y data-cerrar-a="/admin/rankings?periodo=2026-07&pagina=2"
@Test void unDonanteSinPerfilPublicoMuestraNoDisponible()          // Review Focus 5
// perfilPublico lanza RecursoNoEncontradoException → "Este perfil no está disponible."
```

- [ ] **Step 2: Correrlos y ver que fallan** — `-Dtest=RankingsDelAdminVistaTest` → FAIL.
- [ ] **Step 3: Implementar** el controlador y la vista.
- [ ] **Step 4: Correr incentivos-service y front-server completos** — `mvn -q -pl incentivos-service,front-server -am test` → 0 fallas.
- [ ] **Step 5: Commit** — `git commit -m "Perfil público: los rankings del admin abren el perfil de cada donante"`
