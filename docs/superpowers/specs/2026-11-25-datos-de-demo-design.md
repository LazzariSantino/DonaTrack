# Datos de demo: diseño

> 24/11/2026. Parte del plan `docs/superpowers/plans/2026-11-25-datos-de-demo.md` (secciones 1 a 6),
> con las decisiones que tomó Tomás en la sesión: enfoque del sembrador, Python, ~40 entidades,
> ~150 donantes, 6 meses de historia, su correo en un actor y la historia con fechas corregidas
> (opción A).

## Para qué

Que DonaTrack arranque desde una base vacía y quede «viva» con un solo comando, igual en
desarrollo y en la VM, y que cada flujo del documento de la cátedra tenga sus propios datos
(consideración G1). También tiene que haber camiones moviéndose en vivo: el `gps-simulador`
mueve cualquier camión con una ruta `EN_CURSO`, así que el sembrador deja rutas en curso.

**No objetivos:** migrar los datos actuales; sembrar el padrón de 20.000 (es la acción del Flujo 1).
**Anti-objetivos:** mandar mails o WhatsApp reales, o publicar en Instagram, durante la siembra;
agregar endpoints de demo a los servicios; tocar las bases de Tomás al probar.

## Enfoques

- **Elegido: sembrador que usa el sistema** (contenedor de un solo uso, `profiles: [demo]`). Cada
  servicio asigna sus ids y emite sus eventos, así que auth, donaciones, incentivos, logística y
  notificaciones quedan coherentes solos.
- Descartado: SQL y Mongo puros (ids cruzados entre 5 bases inventados a mano, sin eventos).
- Descartado: endpoint `/demo/seed` en cada servicio (código de demo expuesto en producción).

**Historia con fechas (opción A, elegida):** toda donación pasa por el circuito real (carga con
`fechaDeCarga` en el pasado, asignación, planificación con el mock, inicio de ruta, confirmación
con foto). Al terminar, el sembrador corrige las fechas de esas donaciones en `estadoDonacion` y
`asignacion` (MySQL) y en `rutas` y `entregas` (Mongo) para que caigan unos días después de cada
carga. La opción B (todo con fecha de hoy salvo la carga) se descartó porque el historial mostraría
«cargada en junio, entregada hoy».

## Cómo

- `docker/demo/sembrador/`: `sembrador.py` (Python 3, `urllib` de la biblioteca estándar más
  `pymysql` y `pymongo`) y su `Dockerfile`. En `docker-compose.yml`, servicio `sembrador` con
  `profiles: [demo]`, en la red `donatrack`, con `JWT_SECRET`, `ADMIN_USERNAME` y `ADMIN_PASSWORD`
  del `.env` (el sembrador nunca los imprime).
- **Quién hace cada cosa:**
  - Token de servicio (`/auth-service/auth/token-de-servicio`, como el `gps-simulador`) para lo que
    acepta `SERVICIO`: catálogo, entidades, donantes, cuentas (`/auth-service/usuarios`, como el
    `RegistroService` del front), cargas, necesidades, asignaciones, planificación, choferes, inicio
    de rutas y ranking de meses anteriores.
  - Token del admin (`/auth-service/auth/login`) para los camiones (`hasRole('ADMIN')`).
  - Front con sesión y CSRF (como el e2e) para lo que lleva fotos: la confirmación de cada entrega
    (entra como la entidad), las imágenes de las 15 insignias y los destacados de la portada.
  - MySQL y Mongo directo solo para corregir fechas.
- **Idempotencia:** antes de empezar, el sembrador mira si ya existe la entidad «Comedor Flujo 2»;
  si existe, se niega y explica cómo empezar de 0.
- **Esperas:** los eventos son asíncronos. Después de cada paso que dispara eventos, el sembrador
  espera con sondeo (por ejemplo, que la donación pase a `LISTA_PARA_ENTREGAR`) en lugar de
  dormir un tiempo fijo.
- **Datos:** 6 categorías y 16 subcategorías (sección 5.1 del plan); 40 entidades con direcciones
  reales de CABA y el GBA y sus coordenadas, cada una con cuenta y contraseña conocida; 150
  donantes (120 humanas, 30 jurídicas) sin cuenta y con correos `@example.org`, salvo los actores;
  5 camiones y 4 choferes; unas 300 cargas repartidas en 6 meses, con donantes constantes,
  esporádicos y uno solo; necesidades extraordinarias y recurrentes. Los datos salen de una
  semilla fija de `random`, así que dos siembras dan lo mismo.
- **Ciclo de la historia:** por cada mes, de más viejo a más nuevo: cargas del mes, necesidades
  compatibles, asignación, `planificar-ahora`, inicio de todas las rutas, confirmación de cada entrega
  con foto (algunas como no recibidas). Al final, corrección de fechas y rankings de los 5 meses
  anteriores (`/incentivos-service/ranking-mensual/generar?periodo=`).
- **Estado vivo al terminar:** donaciones `EN_DEPOSITO` sin asignar, otras `ASIGNACION_REALIZADA`,
  **2 rutas en curso** (Error 3 y la donación del Flujo 8) con destinos geolocalizados, que el
  `gps-simulador` mueve, y la del **Flujo 6 planificada** con su chofer (`flujo6.chofer`): se
  inicia en la demo para que el camión se vea salir y llegar (A1, A2 y R1 del Flujo 6). El simulador
  deja cada camión quieto en su parada a los pocos minutos, así que una ruta iniciada en la siembra
  ya estaría detenida a la hora de la demo. Portada con 8 destacados.
- **Actores por flujo** (tabla 5.2 del plan): un usuario por flujo con contraseña conocida, todos con
  correos `@example.org` salvo el **donante del Flujo 8**, que usa `tmuller@frba.utn.edu.ar` (gana
  la insignia y sube de categoría en vivo). Los SQL de `docker/demo/flujo*.sql` quedan porque los usa
  el e2e, pero para la demo ya no hacen falta.
- **Fotos de las entregas:** un juego chico de JPG en `docker/demo/fotos/` que se reusa; cada
  confirmación sube una copia, como haría la entidad.
- **Precauciones** (sección 4 del plan): `NOTIFICACIONES_ENVIO_SIMULADO=true`, n8n parado y el
  planificador en mock mientras se siembra. El sembrador comprueba las dos primeras al arrancar
  y no sigue si no se cumplen.

## Lo que queda a criterio de quien construye

Nombres y direcciones concretos, cantidades exactas por mes, qué entregas fallan, textos de los
destacados y el formato del resumen que imprime al terminar.
