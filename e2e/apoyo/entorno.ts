import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { expect, type Page } from '@playwright/test';

export const FRONT = 'http://localhost:18085';
const RABBIT = 'http://localhost:15673';
const MYSQL = 'donatrack-e2e-mysql';
const MONGO = 'donatrack-e2e-mongo';
// Las mismas credenciales de prueba que le pasa entorno.mjs a docker compose.
const CLAVE_ROOT_DE_MYSQL = 'e2e-root';
const USUARIO_DE_RABBIT = 'e2e';
const CLAVE_DE_RABBIT = 'e2e-clave';
const USUARIO_DE_MONGO = 'e2e';
const CLAVE_DE_MONGO = 'e2e-clave';

const aqui = path.dirname(fileURLToPath(import.meta.url));
export const DATOS = path.resolve(aqui, '../datos');
export const SESIONES = path.resolve(aqui, '../.sesiones');

export type Usuario = { usuario: string; clave: string; email: string; sesion: string };

const usuario = (nombre: string, clave: string): Usuario => ({
  usuario: nombre,
  clave,
  email: `${nombre}@e2e.donatrack.local`,
  sesion: path.join(SESIONES, `${nombre}.json`),
});

export const USUARIOS = {
  admin: { ...usuario('admin', 'e2e-admin-1234'), email: 'admin@e2e.donatrack.local' },
  donante: usuario('donante.e2e', 'donante-e2e-1234'),
  entidad: usuario('entidad.e2e', 'entidad-e2e-1234'),
  chofer: usuario('chofer.e2e', 'chofer-e2e-1234'),
};

export async function iniciarSesion(page: Page, quien: Usuario): Promise<boolean> {
  await page.goto('/login');
  await page.locator('#login-usuario').fill(quien.usuario);
  await page.locator('#login-pw').fill(quien.clave);
  await page.locator('#form-login button[type="submit"]').click();
  await page.waitForURL((url) => url.pathname !== '/login' || url.search.includes('error'));
  return !page.url().includes('/login');
}

export async function csrf(page: Page, ruta: string): Promise<string> {
  await page.goto(ruta);
  return (await page.locator('input[name="_csrf"]').first().getAttribute('value')) ?? '';
}

export function sql(consulta: string): string[][] {
  const salida = execFileSync('docker', ['exec', MYSQL, 'mysql', '-uroot', `-p${CLAVE_ROOT_DE_MYSQL}`, '-N', '-B',
    '--default-character-set=utf8mb4', '-e', consulta], { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  return salida.split('\n').filter((linea) => linea.length > 0).map((linea) => linea.split('\t'));
}

// Corre un seed de docker/demo como dice su encabezado, con los ids que se le indiquen en
// lugar de los de ejemplo (las líneas "SET @nombre = n;").
export function correrSeed(archivo: string, ids: Record<string, string>, base = 'donaciones_service'): void {
  let script = readFileSync(path.resolve(aqui, '../../docker/demo', archivo), 'utf8');
  for (const [nombre, valor] of Object.entries(ids)) {
    script = script.replace(new RegExp(`SET @${nombre} = \\d+;`), `SET @${nombre} = ${valor};`);
  }
  execFileSync('docker', ['exec', '-i', MYSQL, 'mysql', '-uroot', `-p${CLAVE_ROOT_DE_MYSQL}`,
    '--default-character-set=utf8mb4', base], { input: script, stdio: ['pipe', 'ignore', 'pipe'] });
}

export function mongo<T>(consulta: string): T {
  const salida = execFileSync('docker', ['exec', MONGO, 'mongosh', '-u', USUARIO_DE_MONGO, '-p', CLAVE_DE_MONGO,
    '--authenticationDatabase', 'admin', '--quiet', 'logistica', '--eval', `EJSON.stringify(${consulta}, { relaxed: true })`],
  { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  return JSON.parse(salida.trim()) as T;
}

const credencialesDeRabbit = 'Basic ' + Buffer.from(`${USUARIO_DE_RABBIT}:${CLAVE_DE_RABBIT}`).toString('base64');

export async function mensajesPendientes(cola: string): Promise<number> {
  const respuesta = await fetch(`${RABBIT}/api/queues/%2F/${cola}`, { headers: { authorization: credencialesDeRabbit } });
  expect(respuesta.ok, `no existe la cola ${cola}`).toBe(true);
  const estado = await respuesta.json();
  return (estado.messages_ready ?? 0) + (estado.messages_unacknowledged ?? 0);
}

export function estadoDeLosCanales(): Record<string, string> {
  const salud = execFileSync('docker', ['exec', 'donatrack-e2e-notificaciones-service', 'curl', '-fs',
    'http://localhost:9081/actuator/health/canales'], { encoding: 'utf8' });
  return JSON.parse(salud).details;
}

export async function publicarEvento(routingKey: string, cuerpo: unknown): Promise<void> {
  const respuesta = await fetch(`${RABBIT}/api/exchanges/%2F/donatrack.events/publish`, {
    method: 'POST',
    headers: {
      'content-type': 'application/json',
      authorization: credencialesDeRabbit,
    },
    body: JSON.stringify({
      properties: { content_type: 'application/json' },
      routing_key: routingKey,
      payload: JSON.stringify(cuerpo),
      payload_encoding: 'string',
    }),
  });
  expect(await respuesta.json()).toEqual({ routed: true });
}
