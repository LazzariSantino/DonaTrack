# Pruebas de punta a punta (Playwright)

Recorren los flujos de la defensa contra el sistema entero: front, los cinco servicios, MySQL, Mongo y RabbitMQ.

## Entorno aislado

Corren contra un DonaTrack aparte, el proyecto de docker `donatrack-e2e` (`docker-compose.yml` + `docker-compose.e2e.yml`):

- Tiene sus propios contenedores y volúmenes, así que no toca la base con la que trabajás y puede estar levantado al mismo tiempo que el entorno de siempre.
- Publica solo el front en `localhost:18085`, MySQL en `13307` y la consola de RabbitMQ en `15673`.
- Correo y Twilio están apagados: las invitaciones y avisos quedan registrados como fallidos y no sale nada a personas reales.
- No hace falta el `.env`: el entorno usa un `JWT_SECRET` y credenciales de prueba (`entorno.mjs`).

## Cómo correrlas

Hace falta Node 20 o más nuevo y Docker.

```sh
cd e2e
npm install
npx playwright install chromium
npm run entorno:levantar   # compila las imágenes con el código de tu rama y espera a que todo esté sano y el gateway llegue a cada servicio
npm test
npm run reporte            # reporte HTML, con trazas y capturas de lo que falló
npm run entorno:bajar      # borra los contenedores y los datos
```

Las pruebas se pueden repetir sin bajar el entorno. Para empezar con la base vacía, bajalo y volvelo a levantar.

## Usuarios de prueba

El proyecto `usuarios` corre antes que los flujos y deja una sesión guardada por rol en `.sesiones/`:

| Rol | Usuario | Contraseña |
|---|---|---|
| Administración | `admin` | `e2e-admin-1234` |
| Donante | `donante.e2e` | `donante-e2e-1234` |
| Entidad | `entidad.e2e` | `entidad-e2e-1234` |
| Chofer | `chofer.e2e` | `chofer-e2e-1234` |

- El admin lo crea auth-service al arrancar.
- El donante y la entidad se registran por `/registro`.
- El chofer lo da de alta el admin.

Si ya existen, se reutilizan. Son claves de prueba y valen solo en este entorno.

## Flujos

- `flujo1-importacion.spec.ts`:
  - el padrón de 20.000 donantes (`datos/donantes-20000.csv`), con la duración en el reporte;
  - nombre y apellido separados;
  - la búsqueda por correo: una fila con el correo de otro documento queda informada y un DNI repetido con otro correo es otra persona;
  - una sola invitación aunque el aviso se reentregue, y la del alta que hace el admin;
  - la activación desde el link, eligiendo usuario y contraseña o sumando el perfil a una cuenta que ya existe;
  - el aviso de un CSV de más de 10 MB;
  - la resiliencia del envío: con el correo caído, el circuito del canal se abre, las invitaciones quedan en espera y administración recibe un solo aviso.
- `flujo5-planificacion.spec.ts`, de punta a punta:
  - la entidad publica una necesidad y el admin recibe una donación y se la asigna;
  - el admin le asigna un camión al chofer y pide la planificación: con el planificador simulado, la donación queda lista para entregar;
  - el chofer ve la parada en su ruta y la inicia: la donación pasa a en traslado;
  - el donante y la entidad reciben el aviso con el link para seguir el camión, y la página pública muestra el camión;
  - la entidad confirma la recepción, así la ruta termina y la prueba se puede repetir sin bajar el entorno.

Como el correo está apagado, el circuit breaker del canal EMAIL se abre y las invitaciones quedan en espera. En este entorno la espera entre reintentos es de 10 minutos, para que no cambien mientras corren las pruebas.
