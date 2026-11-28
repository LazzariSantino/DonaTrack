import fs from 'node:fs';
import path from 'node:path';
import { expect, test, type Page } from '@playwright/test';
import { DATOS, estadoDeLosCanales, iniciarSesion, mensajesPendientes, publicarEvento, sql, USUARIOS } from '../apoyo/entorno';

test.use({ storageState: USUARIOS.admin.sesion });

const ENCABEZADO = 'TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n';

const NUEVOS = [
  ENCABEZADO.trim(),
  'HUMANA,DNI,39111201,Ana Pérez,ana.perez@e2e.donatrack.local,+54 11 5181-9601',
  'HUMANA,DNI,39111202,María José Gómez,mariajose.gomez@e2e.donatrack.local,',
  'HUMANA,DNI,39111203,Juan de la Fuente,juan.fuente@e2e.donatrack.local,',
].join('\n') + '\n';

async function previsualizar(page: Page, archivo: string | { name: string; mimeType: string; buffer: Buffer }) {
  await page.goto('/admin/importar');
  await page.locator('#archivo-csv').setInputFiles(archivo);
  await page.waitForLoadState('load');
}

async function importarYEsperar(page: Page, maximoMs: number) {
  await page.locator('#confirmar-import').click();
  await expect.poll(async () => (await (await page.request.get('/admin/importar/avance')).json()).enCurso,
    { timeout: maximoMs, intervals: [2_000] }).toBe(false);
  await page.goto('/admin/importar');
}

function numero(texto: string | null): number {
  return Number((texto ?? '').replace(/\D/g, ''));
}

function idDelDonante(documento: string): string {
  return sql(`select donante_id from donaciones_service.personaHumana where numeroDoc='${documento}'`)[0][0];
}

function tokenDeLaInvitacion(idDonante: string): string {
  const mensaje = sql(`select mensaje from notificaciones_service.notificacion
    where motivo='INVITACION' and persona_id=${idDonante} and tipoPersona='DONANTE' order by id desc limit 1`)[0][0];
  return /token=([A-Za-z0-9._-]+)/.exec(mensaje)![1];
}

function invitaciones(idDonante: string): number {
  return Number(sql(`select count(*) from notificaciones_service.notificacion
    where motivo='INVITACION' and persona_id=${idDonante} and tipoPersona='DONANTE'`)[0][0]);
}

test('el padrón de 20.000 donantes se importa y las 14 filas con el correo de otro documento quedan informadas', async ({ page }) => {
  test.setTimeout(6 * 60_000);
  await previsualizar(page, path.join(DATOS, 'donantes-20000.csv'));
  await expect(page.locator('#archivo-detalle')).toContainText('20000 filas');
  await expect(page.locator('#confirmar-import')).toHaveText(/Importar 20\.000 donantes/);

  const inicio = Date.now();
  await importarYEsperar(page, 5 * 60_000);
  const segundos = Math.round((Date.now() - inicio) / 1000);
  test.info().annotations.push({ type: 'duración', description: `${segundos} s para 20.000 filas` });

  const creadas = numero(await page.locator('.ri-ok b').last().textContent());
  const actualizadas = numero(await page.locator('.ri-warn b').last().textContent());
  const conError = numero(await page.locator('.ri-err b').last().textContent());
  expect(creadas + actualizadas).toBe(19_986);
  expect(conError).toBe(14);
  await expect(page.locator('tr.con-error').first()).toContainText('ese correo ya es de un donante con CUIT');
  expect(sql(`select nombre, apellido from donaciones_service.personaHumana where numeroDoc='28456905'`))
    .toEqual([['Ana', 'Navarro']]);
});

test('con el correo caído se corta el canal, las invitaciones esperan y administración recibe un solo aviso', async () => {
  test.setTimeout(3 * 60_000);
  await expect.poll(() => mensajesPendientes('notificaciones.donante-importado.queue'), { timeout: 150_000 }).toBe(0);

  const avisos = sql(`select mensaje from notificaciones_service.notificacion
    where motivo='CANAL_DE_ENVIO' and tipoPersona='ADMIN' and mensaje like '%por EMAIL%'`);
  expect(avisos).toHaveLength(1);
  expect(avisos[0][0]).toContain('El envío por EMAIL no está funcionando');
  expect(Number(sql(`select count(*) from notificaciones_service.notificacion
    where motivo='INVITACION' and proximoIntento is null`)[0][0])).toBe(0);
  expect(estadoDeLosCanales().EMAIL).not.toBe('CLOSED');
});

test('el nombre de cada persona se separa del apellido', async ({ page }) => {
  await previsualizar(page, { name: 'nuevos.csv', mimeType: 'text/csv', buffer: Buffer.from(NUEVOS) });
  await importarYEsperar(page, 60_000);

  expect(sql(`select numeroDoc, nombre, apellido from donaciones_service.personaHumana
    where numeroDoc in ('39111201','39111202','39111203') order by numeroDoc`)).toEqual([
    ['39111201', 'Ana', 'Pérez'],
    ['39111202', 'María José', 'Gómez'],
    ['39111203', 'Juan', 'de la Fuente'],
  ]);
});

test('si el aviso de un donante importado llega de nuevo, no recibe otra invitación', async () => {
  test.setTimeout(3 * 60_000);
  const id = idDelDonante('39111201');
  await expect.poll(() => invitaciones(id), { timeout: 120_000 }).toBe(1);

  const aviso = {
    idDonante: Number(id),
    nombre: 'Ana Pérez',
    medioContacto: 'EMAIL',
    valorContacto: 'ana.perez@e2e.donatrack.local',
    invitacion: tokenDeLaInvitacion(id),
  };
  await publicarEvento('donante.importado', aviso);
  await publicarEvento('donante.importado', aviso);

  await expect.poll(() => mensajesPendientes('notificaciones.donante-importado.queue'), { timeout: 120_000 }).toBe(0);
  expect(invitaciones(id)).toBe(1);
});

test('una fila con un correo que ya es de otro documento no toca a nadie y queda informada', async ({ page }) => {
  const otroDocumento = ENCABEZADO + 'HUMANA,DNI,39999999,Ana Cambiada,ana.perez@e2e.donatrack.local,\n';
  await previsualizar(page, { name: 'otro-documento.csv', mimeType: 'text/csv', buffer: Buffer.from(otroDocumento) });
  await importarYEsperar(page, 60_000);

  expect(numero(await page.locator('.ri-err b').last().textContent())).toBe(1);
  await expect(page.locator('tr.con-error')).toContainText('ese correo ya es de un donante con DNI 39111201');
  const errores = await page.request.get('/admin/importar/errores-de-la-importacion.csv');
  expect(await errores.text()).toContain('ana.perez@e2e.donatrack.local,"ese correo ya es de un donante con DNI 39111201');
  expect(sql(`select nombre, apellido from donaciones_service.personaHumana where donante_id=${idDelDonante('39111201')}`))
    .toEqual([['Ana', 'Pérez']]);
});

test('un DNI repetido con otro correo es otra persona', async ({ page }) => {
  const mismoDni = ENCABEZADO + 'HUMANA,DNI,39111201,Ana Pérez Segunda,ana.segunda@e2e.donatrack.local,\n';
  await previsualizar(page, { name: 'mismo-dni.csv', mimeType: 'text/csv', buffer: Buffer.from(mismoDni) });
  await importarYEsperar(page, 60_000);

  expect(numero(await page.locator('.ri-ok b').last().textContent()) + numero(await page.locator('.ri-warn b').last().textContent())).toBe(1);
  expect(Number(sql(`select count(*) from donaciones_service.personaHumana where numeroDoc='39111201'`)[0][0])).toBe(2);
});

test('el donante que da de alta el admin recibe su invitación y, si el correo no funciona, queda en espera', async ({ page }) => {
  test.setTimeout(3 * 60_000);
  await page.goto('/admin/registro');
  const token = await page.locator('input[name="_csrf"]').first().getAttribute('value');
  const respuesta = await page.request.post('/admin/donantes', {
    form: {
      _csrf: token ?? '', tipoPersona: 'humana', email: 'alta.admin@e2e.donatrack.local',
      nombre: 'Alta', apellido: 'Administrativa', documento: '38222333', fechaDeNacimiento: '1985-03-02',
      genero: 'OTRO', direccion: 'Av. Medrano 951', localidadDonante: 'Almagro',
      provinciaDonante: 'Ciudad Autónoma de Buenos Aires', codigoPostalDonante: '1179', medioPredeterminado: 'email',
    },
    maxRedirects: 0,
  });
  expect(respuesta.status()).toBe(302);

  const id = sql(`select d.id from donaciones_service.donante d join donaciones_service.medioDeContacto m on m.donante_id=d.id
    where m.valor='alta.admin@e2e.donatrack.local'`)[0][0];
  await expect.poll(() => invitaciones(id), { timeout: 120_000 }).toBe(1);
  expect(sql(`select proximoIntento is not null from notificaciones_service.notificacion
    where motivo='INVITACION' and persona_id=${id}`)).toEqual([['1']]);
});

test('con el link de la invitación elige su usuario y contraseña y entra como donante', async ({ browser }) => {
  const id = idDelDonante('39111202');
  const page = await browser.newPage({ storageState: { cookies: [], origins: [] } });
  await page.goto(`/activar-cuenta?token=${tokenDeLaInvitacion(id)}`);
  await page.locator('#usuario').fill('mariajose.e2e');
  await page.locator('#password').fill('mariajose-e2e-1234');
  await page.locator('#password2').fill('mariajose-e2e-1234');
  await page.locator('#acepto').click();
  await page.locator('form[action="/activar-cuenta"] button[type="submit"]').click();
  await expect(page).toHaveURL(/\/login/);

  expect(await iniciarSesion(page, { usuario: 'mariajose.e2e', clave: 'mariajose-e2e-1234', email: '', sesion: '' })).toBe(true);
  expect(sql(`select p.rol, p.persona_id from auth_service.perfil p join auth_service.usuario u on u.id=p.usuario_id
    where u.nombreDeUsuario='mariajose.e2e'`)).toEqual([['DONANTE', id]]);
  await page.close();
});

test('si el correo de la invitación ya tiene cuenta, entra con ella y se le suma el perfil de donante', async ({ page, browser }) => {
  test.setTimeout(3 * 60_000);
  const conCuenta = ENCABEZADO + `HUMANA,DNI,37444555,Erika Entidad,${USUARIOS.entidad.email},\n`;
  await previsualizar(page, { name: 'con-cuenta.csv', mimeType: 'text/csv', buffer: Buffer.from(conCuenta) });
  await importarYEsperar(page, 60_000);
  const id = idDelDonante('37444555');
  await expect.poll(() => invitaciones(id), { timeout: 120_000 }).toBe(1);

  const anonima = await browser.newPage({ storageState: { cookies: [], origins: [] } });
  await anonima.goto(`/activar-cuenta?token=${tokenDeLaInvitacion(id)}`);
  await expect(anonima.locator('#form-vincular')).toContainText('Ya tenés una cuenta con el correo');
  await anonima.locator('#vincular-usuario').fill(USUARIOS.entidad.usuario);
  await anonima.locator('#vincular-password').fill(USUARIOS.entidad.clave);
  await anonima.locator('#form-vincular button[type="submit"]').click();
  await expect(anonima).toHaveURL(/\/login/);
  await expect(anonima.locator('.flash-ok')).toContainText('Sumamos tu perfil de donante');

  expect(sql(`select p.rol from auth_service.perfil p join auth_service.usuario u on u.id=p.usuario_id
    where u.nombreDeUsuario='${USUARIOS.entidad.usuario}' order by p.rol`)).toEqual([['DONANTE'], ['ENTIDAD']]);
  await anonima.close();
});

test.describe('un CSV de más de 10 MB', () => {
  let grande: string;

  test.beforeAll(async ({}, testInfo) => {
    grande = testInfo.outputPath('grande-12mb.csv');
    fs.mkdirSync(path.dirname(grande), { recursive: true });
    const filas = ['TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono'];
    for (let i = 0; filas.join('\n').length < 12 * 1024 * 1024; i += 1) {
      for (let j = 0; j < 1000; j += 1, i += 1) {
        filas.push(`HUMANA,DNI,${30000000 + i},Persona De Relleno ${i},relleno${i}@e2e.donatrack.local,`);
      }
    }
    fs.writeFileSync(grande, filas.join('\n') + '\n');
  });

  test('el navegador lo frena antes de subirlo', async ({ page }) => {
    await page.goto('/admin/importar');
    await page.locator('#archivo-csv').setInputFiles(grande);
    await expect(page.locator('#aviso-archivo')).toHaveText('El archivo es demasiado grande (máximo 10 MB).');
  });

  test('si llega igual al servidor, vuelve a la importación con el aviso', async ({ page }) => {
    await page.goto('/admin/importar');
    const token = await page.locator('input[name="_csrf"]').first().getAttribute('value');
    const respuesta = await page.request.post('/admin/importar/previsualizar', {
      multipart: {
        _csrf: token ?? '',
        formato: 'CSV',
        archivo: { name: 'grande-12mb.csv', mimeType: 'text/csv', buffer: fs.readFileSync(grande) },
      },
      maxRedirects: 0,
    });
    expect(respuesta.status()).toBe(302);
    expect(respuesta.headers()['location']).toContain('/admin/importar');
    await page.goto('/admin/importar');
    await expect(page.locator('.flash-error')).toContainText('El archivo es demasiado grande (máximo 10 MB).');
  });
});
