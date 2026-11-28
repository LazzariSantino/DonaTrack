# Perfil público del donante en un modal

Fecha: 24/11/2026 · Estado: para aprobar

## Para qué

Que se puedan ver los perfiles de otros donantes y sus insignias, para que las insignias se luzcan
y den ganas de sumarse. Se abre desde los dos rankings: el podio mensual de la portada y la tabla
de rankings del panel del admin. Quien no inició sesión ve una versión recortada, con una
invitación a registrarse o ingresar para ver más.

Es el trabajo 2 de 4: 1) catálogo de insignias con imagen (PR #75), 2) este perfil, 3) banco de
archivos estáticos, 4) publicación en Instagram. Depende del 1: usa las imágenes de las insignias.

## Objetivos

- Al hacer clic en un donante de cualquiera de los dos rankings se abre un modal con su perfil.
- Lo que se ve depende de si hay sesión (decidido con el grupo):

| Sin sesión | Con sesión (donante, entidad o admin), además |
|---|---|
| Nombre e iniciales | "Dona desde <mes año>" |
| Categoría | Donaciones y bienes aportados (totales acumulados) |
| Insignias visibles: imagen y nombre | Por qué ganó cada insignia (descripción) y cuándo |
| Misiones cumplidas | Mejor puesto histórico en el ranking |
| "Registrate o ingresá para ver más" con enlaces | |

- Las insignias que se muestran son **solo las que el donante marcó como visibles**.

## Lo que no puede pasar

- Mostrar mail, teléfono, dirección, ni qué donó a qué entidad.
- **Mostrar el perfil de un donante que nunca apareció en un ranking** (decidido con el grupo):
  - Sin sesión, solo se abre el de los donantes del podio que muestra la portada, es decir, los 3
    primeros del último ranking cerrado.
  - Con sesión, el de cualquier donante que haya aparecido en algún ranking mensual.
  - Para cualquier otro id se muestra "Este perfil no está disponible", sin decir si el donante
    existe.
- Que quien no inició sesión reciba, aunque sea oculto en el HTML, un dato de la columna "con
  sesión".

## Enfoques considerados

- **A. El modal se arma en el servidor y se abre con un parámetro en la URL.** ← **Elegido.** Es
  el mismo patrón que los demás modales del sistema (`?mision=11`, `data-open`,
  `data-cerrar-a`). Funciona sin JavaScript y se prueba con MockMvc. Contra: recarga la página;
  en la portada vuelve al ranking con `#ranking`.
- **B. El fragmento HTML se pide por detrás y se inserta sin recargar.** Más fluido, pero suma
  JavaScript propio y un endpoint más; se puede agregar después encima de A.
- **C. JSON y armado en JavaScript.** Duplica el armado y reparte entre dos lugares la decisión de
  qué ve cada uno. Descartado.

## Diseño (decidido)

### incentivos-service

- Endpoint nuevo `GET /incentivos-service/donantes/{donanteId}/perfil-publico` (el `donanteId` es
  el `idExterno`, como en los demás endpoints de donantes), con el
  `@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")` de la clase. Lo llama siempre el front, con su
  token de servicio (`getConTokenDelFront`), porque el visitante puede no tener sesión.
- Responde `404` si el donante no existe **o nunca apareció en un ranking**
  (`RankingMensualRepository.findMejorPuestoHistorico` vacío). Las dos situaciones son
  indistinguibles.
- `PerfilPublicoResponse(Long donanteId, String nombre, String categoria, int misionesCumplidas,
  List<InsigniaPublica> insignias, LocalDateTime donaDesde, int donaciones, double bienes,
  Integer mejorPuesto)`, con `InsigniaPublica(String nombre, String descripcion, String imagen,
  LocalDateTime obtenidaEn)`, solo de las **visibles**. Los totales son los acumulados que ya
  calcula el servicio (mismos que `MetricaAcumuladaResponse`).

### front-server

- **Decide qué ve cada uno.** Sin sesión, arma la vista recortada **descartando** los campos de
  sesión antes de pasarlos al modelo, de modo que nunca llegan al HTML. Con sesión, cualquier rol,
  arma la vista completa.
- **Portada** (`HomeController`, `/`, pública): acepta `?perfil={donanteId}`.
  - Sin sesión, solo abre el perfil si el id está en `ranking.podio()`, que ya se pide para el
    podio.
  - Con sesión, lo pide para cualquier id.
  - En ambos casos, si incentivos responde 404 o falla, el modal dice "Este perfil no está
    disponible".
  - Los nombres del podio pasan a ser enlaces a `/?perfil={donanteId}#ranking`.
- **Admin** (`AdminRankingsController`, `/admin/rankings`): acepta `?perfil={donanteId}`,
  conservando `periodo` y `pagina`. Los nombres de las tablas (último ranking e histórico) pasan a
  ser enlaces que conservan esos parámetros.
- **Modal:** un fragmento Thymeleaf reutilizable (`layout/perfil-publico.html` o un fragmento de
  `layout/base.html`) que reciben las dos páginas. Mismo marcado que los demás modales
  (`modal-fondo`, `data-open`, `data-cerrar-a` con la URL sin `perfil`), con los iconos y estilos
  de las insignias del perfil del donante. Las insignias sin imagen muestran el tilde, como en
  incentivos.
- **Vista recortada:** al pie, "¿Querés ver más? Registrate o ingresá", con enlaces a `/registro` y
  `/login`.

## Decisiones de Claude (para revisar)

- La rama sale de `feature/catalogo-de-insignias` (PR #75), o de `entrega6` si ya se mergeó.
- "Con sesión" es cualquier rol, también el chofer: no hay motivo para recortarle a él solo.
- "Misiones cumplidas" en el modal es el total histórico del donante, no las del mes. Puede no
  coincidir con el número del podio, que es del mes del ranking.

## Lo que queda a criterio de quien implementa

- El nombre exacto de las clases de vista (`PerfilPublicoVista` o similar) y dónde vive el
  recorte. Tiene que ser un solo lugar, usado por los dos controladores.
- La distribución del modal, siguiendo el estilo de los demás.
- Tests:
  - en incentivos: 404 para quien nunca apareció en un ranking, solo las insignias visibles;
  - en el front, con MockMvc: el anónimo no recibe en el HTML ningún dato de sesión, el anónimo
    no puede abrir a alguien fuera del podio, el admin conserva `periodo` y `pagina`, y "no
    disponible" ante un 404.
