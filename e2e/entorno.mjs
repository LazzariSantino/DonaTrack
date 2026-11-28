import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const comandos = {
  levantar: ['up', '-d', '--build', '--wait'],
  bajar: ['down', '-v', '--remove-orphans'],
};

const accion = process.argv[2];
if (!comandos[accion]) {
  console.error('Uso: node entorno.mjs levantar|bajar');
  process.exit(1);
}

const resultado = spawnSync('docker', ['compose', '-f', 'docker-compose.yml', '-f', 'docker-compose.e2e.yml', ...comandos[accion]], {
  cwd: raiz,
  stdio: 'inherit',
  // Valores sólo de prueba: el entorno e2e no lee el .env.
  env: {
    ...process.env,
    JWT_SECRET: 'secreto-solo-para-las-pruebas-e2e-de-donatrack-con-mas-de-32-bytes',
    MYSQL_ROOT_PASSWORD: 'e2e-root',
    MYSQL_PASSWORD: 'e2e-clave',
    RABBITMQ_USER: 'e2e',
    RABBITMQ_PASSWORD: 'e2e-clave',
    MONGO_USER: 'e2e',
    MONGO_PASSWORD: 'e2e-clave',
    ADMIN_PASSWORD: 'e2e-admin-1234',
    API_RUTAS_CLIENT_SECRET: 'secreto-del-webhook-e2e',
    GRAFANA_ADMIN_PASSWORD: 'e2e-grafana',
  },
});
if (resultado.status !== 0 || accion !== 'levantar') {
  process.exit(resultado.status ?? 1);
}

const GATEWAY = 'http://localhost:8086';
const SERVICIOS = ['donaciones-service', 'notificaciones-service', 'incentivos-service', 'logistica-service'];

function pedirAlGateway(...argumentos) {
  const consulta = spawnSync('docker', ['exec', 'donatrack-e2e-api-gateway', 'curl', '-s', ...argumentos],
    { encoding: 'utf8' });
  return consulta.status === 0 ? consulta.stdout : '';
}

function servicioPendiente(token) {
  return SERVICIOS.find((servicio) => {
    const codigo = pedirAlGateway('-o', '/dev/null', '-w', '%{http_code}',
      '-H', `Authorization: Bearer ${token}`, `${GATEWAY}/${servicio}/estado`);
    return codigo === '' || codigo === '000' || codigo === '502' || codigo === '503';
  });
}

const limite = Date.now() + 180_000;
let pendiente = 'auth-service';
while (Date.now() < limite) {
  const login = pedirAlGateway('-X', 'POST', `${GATEWAY}/auth-service/auth/login`, '-H', 'Content-Type: application/json',
    '-d', JSON.stringify({ nombreDeUsuario: 'admin', contrasenia: 'e2e-admin-1234' }));
  const token = /"accessToken"\s*:\s*"([^"]+)"/.exec(login)?.[1];
  pendiente = token ? servicioPendiente(token) : 'auth-service';
  if (!pendiente) {
    console.log('El gateway ya llega a todos los servicios.');
    process.exit(0);
  }
  await new Promise((listo) => setTimeout(listo, 2000));
}
console.error(`El gateway no llegó a ${pendiente} en 3 minutos: revisá Eureka (donatrack-e2e-discovery-service).`);
process.exit(1);
