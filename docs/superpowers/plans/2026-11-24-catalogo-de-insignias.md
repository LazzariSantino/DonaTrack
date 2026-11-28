# Catálogo de insignias con imagen — plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que el admin cargue insignias con imagen en un catálogo propio y elija cuál otorga cada misión (toda misión tiene una, con imagen, y cada insignia está en una sola misión a la vez), y que el donante vea esas imágenes.

**Architecture:** En incentivos-service la relación se da vuelta (`mision.insignia_id`, única; anulable solo en la base) y `MisionCompletada` guarda la insignia que otorgó. Una migración de arranque que corre una sola vez pasa los datos viejos. El front sube la imagen con `FotosService` y le manda la URL a incentivos.

**Tech Stack:** Java 21, Spring Boot, JPA/Hibernate (`ddl-auto=update`), MySQL (H2 `MODE=MySQL` en tests), Thymeleaf, JUnit 5, MockMvc, Mockito.

**Spec:** `docs/superpowers/specs/2026-11-24-catalogo-de-insignias-design.md`

## Global Constraints

- Maven con el JDK 21: `export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home` antes de cada `mvn`; con el JDK por defecto Lombok no compila.
- Tests de un módulo: `mvn -q -pl <modulo> -am test -Dtest=<Clase> -Dsurefire.failIfNoSpecifiedTests=false`; el resultado está en `<modulo>/target/surefire-reports/*.txt`.
- El código nuevo va sin comentarios. Los diffs son chicos y van donde ya vive la lógica.
- Los textos de la UI y los mensajes de error van en castellano rioplatense con voseo, como el resto ("Poné un nombre…", "Elegí…").
- Thymeleaf con los patrones del repo: `th:object`/`th:field`/`th:errors`, formularios POST con CSRF, avisos con `Avisos.ok`/`Avisos.error` y redirect.
- Commits como `tomasmuller1`, sin `Co-Authored-By` ni menciones a Claude.
- Trabajo en la rama `feature/catalogo-de-insignias` creada desde `entrega6`, con el árbol limpio (los cambios de Brevo y Twilio se commitean antes en su propia rama).
- Imágenes: tipos y tamaño de `ReglasDeFotos` (JPG, PNG, WEBP; 5 MB), en la carpeta `insignias` de `FotosService`.
- Nombres de insignia: obligatorios, hasta 255, únicos sin distinguir mayúsculas. Descripción opcional, hasta 255.
- Toda misión tiene insignia. Solo se asigna una insignia con imagen; editar una misión dejándole la misma insignia se acepta aunque no tenga imagen.

## Review Focus

1. **Base cargada desde `docker/datos-de-prueba/mysql.sql`**: tiene `insignia.mision_id` y misiones ya completadas. Después de arrancar, cada misión conserva su insignia, cada misión completada muestra la que ganó y el servicio arranca. → test de migración en la Task 2.
2. **Editar una insignia sin elegir archivo nuevo**: tiene que conservar la imagen que tenía; un input de archivo vacío no la borra. → test en la Task 4.
3. **El servicio rechaza el alta o la edición (nombre repetido)**: la imagen recién subida se borra y la vieja queda intacta. → test en la Task 4.
4. **Editar una misión dejándole la misma insignia que ya tenía**, aunque sea una vieja sin imagen: se acepta, no se toma como "ocupada por otra" ni como "sin imagen". → test en la Task 3.
5. **Insignia ganada que después se mueve de misión**: el historial del donante sigue mostrando la original, y "por obtener" no le muestra una que ya tiene. → tests en las Tasks 1 y 7.

---

### Task 1: Modelo — la misión apunta a la insignia, y la misión completada guarda la que otorgó

**Files:**
- Modify: `incentivos-service/src/main/java/ar/edu/utn/frba/ddsi/incentivos/models/entities/recompensas/Insignia.java`
- Modify: `incentivos-service/.../models/entities/recompensas/Mision.java:43-44`
- Modify: `incentivos-service/.../models/entities/recompensas/MisionCompletada.java`
- Modify: `incentivos-service/.../models/entities/analiticas/Donante.java:167-174,260-271`
- Modify: `incentivos-service/.../config/CargadorCatalogoInicial.java:132-138`
- Modify: `incentivos-service/.../mappers/IncentivosMapper.java:26-39`
- Modify: `incentivos-service/.../events/IncentivosEventPublisher.java:42-60`
- Modify: `incentivos-service/.../services/impl/IncentivosServiceImpl.java:352-358`
- Modify: `incentivos-service/.../services/impl/CatalogoServiceImpl.java:83-110` (solo para que compile: crear con `new Insignia(nombre, descripcion, null)` y `mision.setInsignia(...)`; la API nueva es la Task 3)
- Test: `incentivos-service/src/test/java/ar/edu/utn/frba/ddsi/incentivos/MisionesDelDonanteTest.java`

**Interfaces:**
- Produces:
  - `Insignia(String nombre, String descripcion, String imagen)` (sin misión) y `void editar(String nombre, String descripcion, String imagen)`.
  - `Mision.getInsignia(): Insignia` y `Mision.setInsignia(Insignia)`, mapeada como `@ManyToOne(fetch = EAGER)` + `@JoinColumn(name = "insignia_id", unique = true)` (anulable en la base, para la migración).
  - `MisionCompletada.getInsignia(): Insignia`, `@ManyToOne` con `@JoinColumn(name = "insignia_id")` (anulable en la base), copiada de `mision.getInsignia()` en el constructor.
  - `Donante.completarMisionActual` sigue sin duplicar: conserva la fecha y la visibilidad de la que ya tenía.
  - El historial (`IncentivosMapper.toResponse(MisionCompletada)`) y el evento (`publicarMisionCompletada`) usan `mc.getInsignia()`, no `mc.getMision().getInsignia()`.
  - `IncentivosServiceImpl.completarMisionSiCorresponde` toma la insignia de `completada.getInsignia()` y la publica siempre, la tuviera o no el donante.

- [ ] **Step 1: Escribir los tests que fallan**

En `MisionesDelDonanteTest`, siguiendo el estilo de los tests que ya tiene (SpringBootTest, perfil `test`):

```java
@Test
void ganarUnaInsigniaQueYaTieneConservaLaOriginalPeroSeDifundeIgual()
// el donante ya tiene la insignia X con visible=false y obtenidaEn = t0;
// completa otra misión que otorga X → sigue habiendo una sola X, obtenidaEn == t0, visible == false;
// verify(difusorInsigniasService).publicarInsignia(any(), any(), eq(X))

@Test
void elHistorialMuestraLaInsigniaGanadaAunqueDespuesSeMuevaDeMision()
// completa la misión M que otorga X; luego M pasa a otorgar Y y otra misión toma X;
// la MisionResponse del historial de esa misión cumplida sigue con insignia().nombre() == "X"
```

(`DifusorInsigniasService` va como `@MockitoBean` en esa clase si todavía no lo está.)

- [ ] **Step 2: Correrlos y ver que fallan**

Run: `mvn -q -pl incentivos-service -am test -Dtest=MisionesDelDonanteTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: no compila (`getInsignia()` en `MisionCompletada` no existe) o los dos FAIL.

- [ ] **Step 3: Implementar las interfaces de arriba**

`CargadorCatalogoInicial.mision(...)` crea `new Insignia(nombreInsignia, descripcionInsignia, null)` y hace `mision.setInsignia(...)`, sin la ruta inventada. Se saca `mappedBy`/`cascade` de `Mision`; la insignia nueva se persiste antes de asignarla (o con `cascade = PERSIST` en el `@ManyToOne`).

- [ ] **Step 4: Correr todo incentivos-service**

Run: `mvn -q -pl incentivos-service -am test`
Expected: 0 fallas en `incentivos-service/target/surefire-reports`. Los tests de `CatalogoDeIncentivosTest` que usan `ultima.insignia()` todavía pasan (la Task 3 los cambia).

- [ ] **Step 5: Commit**

```bash
git add incentivos-service
git commit -m "Insignias: la misión apunta a su insignia y la misión completada guarda la que otorgó"
```

---

### Task 2: Migración de arranque desde `insignia.mision_id`

**Files:**
- Create: `incentivos-service/src/main/java/ar/edu/utn/frba/ddsi/incentivos/config/MigracionInsigniasAlCatalogo.java`
- Modify: `incentivos-service/.../config/CargadorCatalogoInicial.java` (agregar `@Order(1)`)
- Test: `incentivos-service/src/test/java/ar/edu/utn/frba/ddsi/incentivos/MigracionInsigniasAlCatalogoTest.java`

**Interfaces:**
- Consumes: columnas `mision.insignia_id` y `misionCompletada.insignia_id` de la Task 1.
- Produces: `@Component @Order(0) class MigracionInsigniasAlCatalogo implements ApplicationRunner` con `void migrar()` público (lo llama `run` y el test), con `JdbcTemplate` y `DataSource`.

Algoritmo de `migrar()`, todo en una transacción. Si la columna `mision_id` no existe en la tabla `insignia`, no hace nada. La detección usa los metadatos JDBC sin distinguir mayúsculas, porque H2 devuelve los nombres en mayúsculas.

```sql
UPDATE misionCompletada mc SET insignia_id = (SELECT i.id FROM insignia i WHERE i.mision_id = mc.mision_id) WHERE mc.insignia_id IS NULL;
UPDATE mision m SET insignia_id = (SELECT i.id FROM insignia i WHERE i.mision_id = m.id) WHERE m.insignia_id IS NULL;
UPDATE insignia SET imagen = NULL WHERE imagen IS NOT NULL AND imagen NOT LIKE '/subidas/%';
-- borrar las FK e índices únicos que referencian insignia.mision_id (sus nombres se leen de los metadatos) y después:
ALTER TABLE insignia DROP COLUMN mision_id;
```

- [ ] **Step 1: Escribir los tests que fallan**

```java
@SpringBootTest @ActiveProfiles("test") @DirtiesContext(classMode = AFTER_EACH_TEST_METHOD)
class MigracionInsigniasAlCatalogoTest {
    @Test
    void pasaLasAsignacionesViejasALaMisionYALasMisionesCompletadas()
    // con JdbcTemplate: ALTER TABLE insignia ADD COLUMN mision_id BIGINT; poner mision.insignia_id = NULL y
    // misionCompletada.insignia_id = NULL en una misión con una completada; poner insignia.mision_id = esa misión
    // y imagen = 'insignias/serie.png'; migrar() →
    // mision.insignia_id == insignia.id; misionCompletada.insignia_id == insignia.id; imagen IS NULL;
    // la columna insignia.mision_id ya no existe

    @Test
    void sinLaColumnaViejaNoTocaNada()
    // poner imagen = 'https://minio.local/insignias/a.png' en una insignia; migrar() → la imagen sigue igual
}
```

- [ ] **Step 2: Correrlos y ver que fallan**

Run: `mvn -q -pl incentivos-service -am test -Dtest=MigracionInsigniasAlCatalogoTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: no compila (`MigracionInsigniasAlCatalogo` no existe).

- [ ] **Step 3: Implementar `MigracionInsigniasAlCatalogo.migrar()`** con el algoritmo de arriba. Log `info` con cuántas misiones migró, solo cuando corre.

- [ ] **Step 4: Correr los tests y ver que pasan**

Run: el mismo comando del Step 2, y después `mvn -q -pl incentivos-service -am test`.
Expected: PASS y 0 fallas en todo el módulo.

- [ ] **Step 5: Commit**

```bash
git add incentivos-service
git commit -m "Insignias: migración que pasa la asignación vieja a la misión y a las misiones completadas"
```

---

### Task 3: API del catálogo de insignias y misión con `insigniaId`

**Files:**
- Create: `incentivos-service/.../repositories/InsigniaRepository.java`, `repositories/jpa/JpaInsigniaRepository.java`, `repositories/jpa/SpringDataInsigniaRepository.java` (mismo patrón que `MisionRepository`)
- Create: `incentivos-service/.../dto/catalogo/InsigniaRequest.java`, `dto/catalogo/InsigniaDelCatalogoResponse.java`
- Modify: `incentivos-service/.../dto/catalogo/MisionRequest.java`, `dto/catalogo/MisionDelCatalogoResponse.java`
- Modify: `incentivos-service/.../services/CatalogoService.java`, `services/impl/CatalogoServiceImpl.java`
- Modify: `incentivos-service/.../controllers/CatalogoController.java`
- Test: `incentivos-service/src/test/java/ar/edu/utn/frba/ddsi/incentivos/CatalogoDeIncentivosTest.java`

**Interfaces:**
- Consumes: el modelo de la Task 1.
- Produces:
  - `record InsigniaRequest(String nombre, String descripcion, String imagen)`
  - `record InsigniaDelCatalogoResponse(Long id, String nombre, String descripcion, String imagen, Long misionId, String mision, boolean misionActiva, boolean ganada)`. `ganada` es true si hay alguna fila en `donanteInsignia` para esa insignia; `misionId`, `mision` y `misionActiva` vienen vacíos/false si no está asignada.
  - `record MisionRequest(String nombre, String descripcion, Integer objetivo, String estrategia, Long insigniaId)`, con `insigniaId` obligatorio
  - `record MisionDelCatalogoResponse(Long id, String nombre, String descripcion, int objetivo, String estrategia, boolean activa, Long insigniaId, String insignia, String imagenInsignia)`
  - `CatalogoService`: `List<InsigniaDelCatalogoResponse> insignias()`, `InsigniaDelCatalogoResponse crearInsignia(InsigniaRequest)`, `InsigniaDelCatalogoResponse editarInsignia(Long id, InsigniaRequest)`, `void borrarInsignia(Long id)`
  - Endpoints (bajo el `@PreAuthorize("hasRole('ADMIN')")` que ya tiene la clase): `GET /incentivos-service/catalogo/insignias`, `POST .../insignias` (201), `PUT .../insignias/{id}`, `DELETE .../insignias/{id}` (204).
  - Reglas, con estos mensajes exactos:
    - Nombre repetido → `ConflictException("Ya existe una insignia llamada X.")`
    - `insigniaId` nulo → `BusinessException("Elegí la insignia que otorga la misión.")`
    - Insignia sin imagen al crear la misión o al cambiarle la insignia → `BusinessException("La insignia «X» no tiene imagen: subísela antes de asignarla.")`
    - Insignia de otra misión → `ConflictException("La insignia «X» ya la otorga la misión «M». Asignale otra a esa misión primero.")`
    - Borrar asignada → `ConflictException("La insignia «X» está asignada a la misión «M»: asignale otra a esa misión antes de borrarla.")`
    - Borrar ganada → `ConflictException("La insignia «X» ya la ganaron donantes: no se puede borrar.")`
    - `insigniaId` inexistente → `ResourceNotFoundException("No existe la insignia N")`
  - `editarInsignia` con `imagen == null` conserva la imagen actual.

- [ ] **Step 1: Escribir los tests que fallan** (y adaptar a `MisionRequest(..., Long insigniaId)` los existentes que usan el nombre de insignia)

```java
@Test void unaInsigniaNuevaQuedaSinAsignarYConSuImagen()
// crearInsignia(new InsigniaRequest("Serie", "Por diez entregas.", "/subidas/insignias/a.png")) →
// insignias() la incluye con misionId == null, imagen == "/subidas/insignias/a.png", ganada == false

@Test void elNombreDeUnaInsigniaNoSePuedeRepetir()
// crear "Serie" y después "serie" → ConflictException

@Test void unaMisionTomaUnaInsigniaLibreYNoUnaOcupada()
// crearMision con el insigniaId de una libre → la respuesta trae insignia == "Serie";
// crearMision en otra categoría con el mismo insigniaId → ConflictException con "Asignale otra a esa misión primero."

@Test void unaMisionNoPuedeQuedarSinInsigniaNiTomarUnaSinImagen()
// crearMision con insigniaId == null → BusinessException "Elegí la insignia que otorga la misión.";
// con una insignia libre sin imagen → BusinessException "no tiene imagen"

@Test void editarUnaMisionDejandoleSuMismaInsigniaSeAceptaAunqueNoTengaImagen()      // Review Focus 4
// una misión del catálogo inicial (su insignia no tiene imagen): editarMision(id, request con el mismo insigniaId)
// → no lanza y conserva la insignia

@Test void soloSeBorraUnaInsigniaSinAsignarQueNadieGano()
// asignada → ConflictException; ganada por un donante (completar su misión) y después su misión pasa a otorgar
// otra → ConflictException; libre y nunca ganada → borrarInsignia no lanza y desaparece de insignias()

@Test void editarUnaInsigniaSinImagenConservaLaQueTenia()
// crear con imagen "/subidas/insignias/a.png"; editarInsignia(id, new InsigniaRequest("Serie 2", null, null))
// → imagen sigue "/subidas/insignias/a.png", nombre "Serie 2"
```

- [ ] **Step 2: Correrlos y ver que fallan**

Run: `mvn -q -pl incentivos-service -am test -Dtest=CatalogoDeIncentivosTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: no compila (`InsigniaRequest` no existe).

- [ ] **Step 3: Implementar repositorio, DTOs, servicio y endpoints** con las firmas y los mensajes de arriba. `crearMision` y `editarMision` resuelven `insigniaId` con el repositorio y validan que esté libre y tenga imagen, o que ya sea de esa misión.

- [ ] **Step 4: Correr todo incentivos-service**

Run: `mvn -q -pl incentivos-service -am test`
Expected: 0 fallas.

- [ ] **Step 5: Commit**

```bash
git add incentivos-service
git commit -m "Insignias: catálogo propio en la API y misiones que eligen una insignia libre"
```

---

### Task 4: Pantalla de Insignias en el panel del admin

**Files:**
- Create: `front-server/src/main/java/ar/edu/utn/frba/ddsi/front/dto/catalogo/InsigniaDelCatalogoResponse.java` (mismos campos que la de la Task 3)
- Create: `front-server/.../dto/catalogo/InsigniaForm.java`
- Create: `front-server/.../controllers/AdminInsigniasController.java`
- Create: `front-server/src/main/resources/templates/admin-insignias.html`
- Modify: `front-server/.../services/IncentivosApiService.java` (cerca de las líneas 75-97)
- Modify: el menú lateral del admin donde está el enlace a `/admin/incentivos` (en `templates/layout/`), para sumar "Insignias"
- Test: `front-server/src/test/java/ar/edu/utn/frba/ddsi/front/controllers/AdminInsigniasVistaTest.java`

**Interfaces:**
- Consumes: endpoints de la Task 3; `FotosService.guardarUna(MultipartFile, String): Optional<String>` y `FotosService.borrar(List<String>)`.
- Produces:
  - `IncentivosApiService`: `List<InsigniaDelCatalogoResponse> insigniasDelCatalogo()`, `void crearInsignia(InsigniaForm form, String imagen)`, `void editarInsignia(Long id, InsigniaForm form, String imagen)`, `void borrarInsignia(Long id)`. Mandan `{nombre, descripcion, imagen}`; con `imagen == null`, la edición conserva la actual.
  - `InsigniaForm`: `nombre` (`@NotBlank(message = "Poné un nombre para la insignia")`, `@Size(max = 255)`), `descripcion` (`@Size(max = 255)`), `static InsigniaForm de(InsigniaDelCatalogoResponse)`.
  - `AdminInsigniasController` en `@RequestMapping("/admin/incentivos/insignias")`:
    - `GET` (con `?editar={id}` o `?nueva` abre el modal)
    - `POST` (crear)
    - `POST /{id}` (editar)
    - `POST /{id}/borrar`
    - Los tres POST reciben `@RequestParam(name = "imagen", required = false) MultipartFile imagen`.
  - Flujo de guardado:
    1. `FotosService.guardarUna(imagen, "insignias")`.
    2. Llamar a la API.
    3. Si la API rechaza, `borrar` la nueva.
    4. Si sale bien y hubo imagen nueva en una edición, `borrar` la vieja.
    5. Al borrar la insignia, también se borra su imagen.
  - Vista: tabla con miniatura (`<img src=imagen alt=nombre>`, o el ícono de tilde y la leyenda "Sin imagen: no se puede asignar" si no hay imagen), nombre, descripción y misión ("Sin asignar" si no tiene, y "(retirada)" si la misión no está activa). El botón Borrar aparece solo si `misionId == null && !ganada`. El formulario lleva `enctype="multipart/form-data"`.

- [ ] **Step 1: Escribir los tests que fallan** (estilo de `AdminIncentivosVistaTest`: `@MockitoBean` de las APIs, `SesionService` y `FotosService`)

```java
@Test void listaLasInsigniasConSuImagenYSuMision()
// insigniasDelCatalogo() → [Serie con imagen "/subidas/insignias/a.png" asignada a "Diez entregas", Pilar sin imagen ni misión]
// GET → contiene "/subidas/insignias/a.png", "Diez entregas" y "Sin asignar"; el botón Borrar solo para Pilar

@Test void crearUnaInsigniaSubeLaImagenYLaMandaAIncentivos()
// multipart POST con nombre "Serie" e imagen; fotosService.guardarUna devuelve "/subidas/insignias/n.png" →
// verify(incentivosApi).crearInsignia(argThat(f -> "Serie".equals(f.getNombre())), eq("/subidas/insignias/n.png")); redirect con aviso ok

@Test void editarSinElegirArchivoConservaLaImagen()            // Review Focus 2
// POST /{id} sin archivo → verify(incentivosApi).editarInsignia(eq(id), any(), isNull()); verify(fotosService, never()).borrar(any())

@Test void siIncentivosRechazaSeBorraLaImagenRecienSubida()     // Review Focus 3
// crearInsignia lanza RechazoDelServicioException("Ya existe una insignia llamada Serie.") →
// verify(fotosService).borrar(List.of("/subidas/insignias/n.png")); el mensaje se muestra en el modal

@Test void reemplazarLaImagenBorraLaAnterior()
// editar con archivo nuevo, insignia con imagen vieja "/subidas/insignias/a.png" → tras el ok, verify(fotosService).borrar(List.of("/subidas/insignias/a.png"))
```

- [ ] **Step 2: Correrlos y ver que fallan**

Run: `mvn -q -pl front-server -am test -Dtest=AdminInsigniasVistaTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: no compila.

- [ ] **Step 3: Implementar el DTO, el formulario, los métodos de `IncentivosApiService`, el controlador, la vista y el enlace en el menú**, con los patrones de `AdminIncentivosController` y `admin-incentivos.html`.

- [ ] **Step 4: Correr todo front-server**

Run: `mvn -q -pl front-server -am test`
Expected: 0 fallas.

- [ ] **Step 5: Commit**

```bash
git add front-server
git commit -m "Insignias: pantalla del admin para cargarlas con su imagen"
```

---

### Task 5: El formulario de misión elige la insignia de un desplegable

**Files:**
- Modify: `front-server/.../dto/catalogo/MisionForm.java` (sacar `insignia` y `descripcionInsignia`, sumar `Long insigniaId`)
- Modify: `front-server/.../dto/catalogo/MisionDelCatalogoResponse.java` (los mismos campos que en la Task 3)
- Modify: `front-server/.../controllers/AdminIncentivosController.java` (`abrirMision` agrega `insigniasElegibles` al modelo)
- Modify: `front-server/src/main/resources/templates/admin-incentivos.html:49,127-132`
- Test: `front-server/src/test/java/ar/edu/utn/frba/ddsi/front/controllers/AdminIncentivosVistaTest.java`

**Interfaces:**
- Consumes: `IncentivosApiService.insigniasDelCatalogo()` de la Task 4.
- Produces: `insigniasElegibles: List<InsigniaDelCatalogoResponse>` = las que tienen `misionId == null` e `imagen != null`, más la de la misión que se edita.
- `MisionForm.insigniaId` con `@NotNull(message = "Elegí la insignia que otorga la misión")`. El desplegable `th:field="*{insigniaId}"` es obligatorio, con una opción vacía inicial "Elegí una insignia" y las elegibles. Si no hay ninguna elegible, muestra "No hay insignias con imagen disponibles." con un enlace a `/admin/incentivos/insignias`. La columna Insignia de la tabla muestra `m.insignia()`.

- [ ] **Step 1: Adaptar los tests existentes que usan el nombre de insignia y sumar:**

```java
@Test void elFormularioDeMisionOfreceSoloInsigniasLibresConImagenYLaPropia()
// insigniasDelCatalogo() → Serie libre con imagen, Racha libre sin imagen, Pilar de otra misión, Empuje de la misión que se edita
// GET ?mision={id} → ofrece "Serie" y "Empuje"; no ofrece "Racha" ni "Pilar"

@Test void crearUnaMisionMandaLaInsigniaElegida()
// POST con insigniaId=5 → ArgumentCaptor<MisionForm> captura getInsigniaId() == 5L
```

- [ ] **Step 2: Correrlos y ver que fallan**

Run: `mvn -q -pl front-server -am test -Dtest=AdminIncentivosVistaTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL o no compila.

- [ ] **Step 3: Implementar** el formulario, el DTO, el controlador y la vista con las interfaces de arriba.

- [ ] **Step 4: Correr todo front-server**

Run: `mvn -q -pl front-server -am test`
Expected: 0 fallas.

- [ ] **Step 5: Commit**

```bash
git add front-server
git commit -m "Insignias: la misión elige su insignia del catálogo"
```

---

### Task 6: El donante ve las imágenes y "por obtener" sin las que ya tiene

**Files:**
- Modify: `front-server/src/main/resources/templates/perfil.html:132-134`, `templates/incentivos.html:91-93,104`
- Modify: `front-server/.../controllers/DonanteController.java:223-234`
- Test: `front-server/src/test/java/ar/edu/utn/frba/ddsi/front/controllers/IncentivosDelDonanteVistaTest.java`

**Interfaces:**
- Consumes: `InsigniaResponse.imagen()` (ya existe en el front, `dto/incentivo/InsigniaResponse.java`).
- Produces: en `.medalla`, `<img th:src="${i.imagen()}" th:alt="${i.nombre()}">` si `imagen` empieza con `/subidas/`; si no, el SVG de tilde actual. `porObtener` excluye las insignias cuyo `id` está entre las obtenidas y no repite ids.

- [ ] **Step 1: Escribir los tests que fallan**

```java
@Test void lasInsigniasConImagenLaMuestranYLasDemasElTilde()
// insignias obtenidas: Serie con "/subidas/insignias/a.png", Pilar sin imagen → el HTML contiene
// src="/subidas/insignias/a.png" y alt="Serie", y el path del tilde para Pilar

@Test void porObtenerNoMuestraUnaInsigniaQueYaTiene()             // Review Focus 5
// obtenidas: Serie (id 3); en curso recompensa Serie (id 3), pendiente Pilar (id 4) → la sección bloqueada
// contiene "Pilar" y no contiene una segunda "Serie"
```

- [ ] **Step 2: Correrlos y ver que fallan**

Run: `mvn -q -pl front-server -am test -Dtest=IncentivosDelDonanteVistaTest -Dsurefire.failIfNoSpecifiedTests=false`
Expected: FAIL.

- [ ] **Step 3: Implementar** el filtro en `DonanteController` y la imagen en las dos vistas.

- [ ] **Step 4: Correr todo front-server**

Run: `mvn -q -pl front-server -am test`
Expected: 0 fallas.

- [ ] **Step 5: Commit**

```bash
git add front-server
git commit -m "Insignias: el donante ve la imagen de cada insignia"
```

---

### Task 7: Datos de prueba, diagrama y verificación de punta a punta

**Files:**
- Modify: `docker/datos-de-prueba/mysql.sql` (tabla `insignia` sin `mision_id`, `mision.insignia_id` y `misionCompletada.insignia_id` cargadas, imágenes en `NULL`; o dejarlo como está si la migración lo resuelve, verificándolo en el Step 2)
- Modify: `docs/diagrams/modelo-dominio-incentivos.puml` (`Mision --> "1" Insignia`, `MisionCompletada --> "1" Insignia`, sin `Insignia.mision` ni `Insignia --> "1" Mision`)

- [ ] **Step 1: Correr las tres suites completas**

Run: `mvn -q -pl incentivos-service,front-server -am test`
Expected: 0 fallas en los dos `target/surefire-reports`.

- [ ] **Step 2: Probar la migración contra la base del docker local** (Review Focus 1). Tomás reconstruye `incentivos-service` (`docker compose up -d --build incentivos-service`); después se verifica con consultas `SELECT`, sin mostrar credenciales:
  - en el log aparece la línea de la migración una sola vez;
  - `SELECT COUNT(*) FROM incentivos_service.mision WHERE insignia_id IS NOT NULL` es igual a la cantidad de insignias que había;
  - la columna `insignia.mision_id` ya no existe;
  - un segundo reinicio no vuelve a loguear la migración.

- [ ] **Step 3: Actualizar el dump y el diagrama**

- [ ] **Step 4: Commit**

```bash
git add docker/datos-de-prueba/mysql.sql docs/diagrams/modelo-dominio-incentivos.puml
git commit -m "Insignias: datos de prueba y modelo de dominio con el catálogo"
```
