import { expect, test as setup, type Page } from '@playwright/test';
import { csrf, iniciarSesion, USUARIOS, type Usuario } from '../apoyo/entorno';

async function guardarSesion(page: Page, quien: Usuario) {
  expect(await iniciarSesion(page, quien), `no pudo entrar ${quien.usuario}`).toBe(true);
  await page.context().storageState({ path: quien.sesion });
}

async function registrar(page: Page, rol: string, campos: Record<string, string>) {
  const token = await csrf(page, `/registro?rol=${rol}`);
  const respuesta = await page.request.post('/registro', {
    form: { _csrf: token, rol, aceptaTerminos: 'true', ...campos },
    maxRedirects: 0,
  });
  expect(respuesta.status(), await respuesta.text()).toBe(302);
  expect(respuesta.headers()['location']).toContain('/login');
}

setup('admin', async ({ page }) => {
  await guardarSesion(page, USUARIOS.admin);
});

setup('donante', async ({ page }) => {
  const quien = USUARIOS.donante;
  if (!(await iniciarSesion(page, quien))) {
    await registrar(page, 'donante', {
      tipoPersona: 'humana',
      usuario: quien.usuario,
      email: quien.email,
      password: quien.clave,
      password2: quien.clave,
      nombre: 'Dana',
      apellido: 'Donante',
      documento: '30111222',
      fechaDeNacimiento: '1990-05-10',
      genero: 'FEMENINO',
      direccion: 'Av. Medrano 951',
      localidadDonante: 'Almagro',
      provinciaDonante: 'Ciudad Autónoma de Buenos Aires',
      codigoPostalDonante: '1179',
      medioPredeterminado: 'email',
    });
  }
  await guardarSesion(page, quien);
});

setup('entidad', async ({ page }) => {
  const quien = USUARIOS.entidad;
  if (!(await iniciarSesion(page, quien))) {
    await registrar(page, 'entidad', {
      usuario: quien.usuario,
      email: quien.email,
      password: quien.clave,
      password2: quien.clave,
      razonSocialEntidad: 'Merendero E2E',
      tipoEntidad: 'MERENDERO',
      calle: 'Av. Corrientes 3800',
      localidad: 'Almagro',
      provincia: 'Ciudad Autónoma de Buenos Aires',
      codigoPostal: '1194',
      telefonoEntidad: '+54 11 4555-0101',
    });
  }
  await guardarSesion(page, quien);
});

setup('chofer', async ({ browser }) => {
  const quien = USUARIOS.chofer;
  const page = await browser.newPage();
  if (!(await iniciarSesion(page, quien))) {
    const admin = await browser.newPage({ storageState: USUARIOS.admin.sesion });
    const token = await csrf(admin, '/admin/camiones');
    const respuesta = await admin.request.post('/admin/choferes', {
      form: { _csrf: token, nombre: 'Carlos', apellido: 'Chofer', usuario: quien.usuario, email: quien.email, password: quien.clave },
      maxRedirects: 0,
    });
    expect(respuesta.status(), await respuesta.text()).toBe(302);
    await admin.close();
  }
  await guardarSesion(page, quien);
  await page.close();
});
