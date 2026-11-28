import { expect, test, type Browser, type Page } from '@playwright/test';
import { csrf, mongo, sql, USUARIOS, type Usuario } from '../apoyo/entorno';

const CATEGORIA = 'Abrigo E2E';
const SUBCATEGORIA = 'Frazadas E2E';
const PATENTE = 'AE 501 FC';

type ConId = { _id: { $oid: string } };
type Archivo = { name: string; mimeType: string; buffer: Buffer };

const FOTO_DE_LA_ENTREGA: Archivo = {
  name: 'entrega.png',
  mimeType: 'image/png',
  buffer: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=', 'base64'),
};

async function como(browser: Browser, quien: Usuario): Promise<Page> {
  return browser.newPage({ storageState: quien.sesion });
}

async function enviar(page: Page, pantalla: string, accion: string, campos: Record<string, string | Archivo>, multipart = false) {
  const token = await csrf(page, pantalla);
  const datos = { _csrf: token, ...campos };
  const respuesta = await page.request.post(accion, {
    ...(multipart ? { multipart: datos } : { form: datos as Record<string, string> }),
    headers: { 'X-XSRF-TOKEN': token },
    maxRedirects: 0,
  });
  expect(respuesta.status(), `${accion}: ${await respuesta.text()}`).toBe(302);
  return respuesta.headers()['location'] ?? '';
}

function uno(consulta: string): string {
  return sql(consulta)[0]?.[0] ?? '';
}

function estadoDeLaDonacion(id: string): string {
  return uno(`select estado from donaciones_service.estadoDonacion where donacion_id=${id} order by id desc limit 1`);
}

function avisosDeRutaIniciada(tipoPersona: string, personaId: string, desde: string): string[] {
  return sql(`select mensaje from notificaciones_service.notificacion where motivo='RUTA_INICIADA'
    and tipoPersona='${tipoPersona}' and persona_id=${personaId} and id > ${desde}`).map((fila) => fila[0]);
}

test('flujo 5: la donación asignada se planifica, el chofer inicia su ruta y el donante y la entidad reciben el link al mapa', async ({ browser }) => {
  test.setTimeout(4 * 60_000);
  const admin = await como(browser, USUARIOS.admin);
  const entidad = await como(browser, USUARIOS.entidad);
  const chofer = await como(browser, USUARIOS.chofer);

  const donanteId = uno(`select donante_id from donaciones_service.medioDeContacto where valor='${USUARIOS.donante.email}'`);
  const entidadId = uno(`select persona_id from auth_service.perfil p join auth_service.usuario u on u.id=p.usuario_id
    where u.nombreDeUsuario='${USUARIOS.entidad.usuario}' and p.rol='ENTIDAD'`);
  const legajo = uno(`select persona_id from auth_service.perfil p join auth_service.usuario u on u.id=p.usuario_id
    where u.nombreDeUsuario='${USUARIOS.chofer.usuario}' and p.rol='CHOFER'`);
  const ultimoAviso = uno('select coalesce(max(id), 0) from notificaciones_service.notificacion');

  const subcategoriaId = await test.step('el catálogo tiene una subcategoría durable', async () => {
    if (!uno(`select id from donaciones_service.categoria where nombre='${CATEGORIA}'`)) {
      await enviar(admin, '/admin/registro', '/admin/catalogo/categorias', { nombre: CATEGORIA, condicion: 'DURABLE' });
    }
    const categoriaId = uno(`select id from donaciones_service.categoria where nombre='${CATEGORIA}'`);
    if (!uno(`select id from donaciones_service.subcategoria where nombre='${SUBCATEGORIA}'`)) {
      await enviar(admin, '/admin/registro', '/admin/catalogo/subcategorias', { nombre: SUBCATEGORIA, categoriaId });
    }
    return uno(`select id from donaciones_service.subcategoria where nombre='${SUBCATEGORIA}'`);
  });

  const necesidadId = await test.step('la entidad publica la necesidad', async () => {
    const descripcion = `Frazadas para el invierno ${Date.now()}`;
    expect(await enviar(entidad, '/entidad/necesidades', '/entidad/necesidades', {
      descripcion, motivo: 'Ola de frío', subcategoriaId, cantidadRequerida: '10', unidad: 'UNIDADES',
      tipoNecesidad: 'EXTRAORDINARIA',
    })).toContain('/entidad/necesidades');
    return uno(`select id from donaciones_service.necesidad where descripcion='${descripcion}'`);
  });

  const donacionId = await test.step('el admin recibe la donación en el depósito', async () => {
    const anterior = uno(`select coalesce(max(id), 0) from donaciones_service.donacion where donante_id=${donanteId}`);
    expect(await enviar(admin, `/admin/registro?donante=${donanteId}`, '/admin/registro', {
      donanteId,
      'bienes[0].subcategoriaId': subcategoriaId,
      'bienes[0].descripcion': 'Frazada de dos plazas',
      'bienes[0].cantidad': '4',
      'bienes[0].unidad': 'UNIDADES',
      'bienes[0].estadoFisico': 'NUEVO',
    }, true)).toContain('/admin/inventario');
    const id = uno(`select max(id) from donaciones_service.donacion where donante_id=${donanteId} and id > ${anterior}`);
    expect(estadoDeLaDonacion(id)).toBe('EN_DEPOSITO');
    return id;
  });

  await test.step('el admin la asigna a la necesidad de la entidad', async () => {
    await enviar(admin, `/admin/asignaciones/${donacionId}`, `/admin/asignaciones/${donacionId}`, { necesidadId });
    expect(estadoDeLaDonacion(donacionId)).toBe('ASIGNACION_REALIZADA');
  });

  await test.step('el chofer tiene un camión asignado', async () => {
    if (!mongo<ConId | null>(`db.camiones.findOne({ patente: '${PATENTE}' })`)) {
      await enviar(admin, '/admin/camiones', '/admin/camiones', {
        patente: PATENTE, marcaYModelo: 'Iveco Daily', capacidadVolumen: '12', capacidadDeCarga: '3500', altura: '2,60',
      });
    }
    const camion = mongo<ConId>(`db.camiones.findOne({ patente: '${PATENTE}' })`);
    await enviar(admin, '/admin/camiones', `/admin/choferes/${legajo}/camion`, { camionId: camion._id.$oid });
  });

  await test.step('el admin pide la planificación y la donación queda lista para entregar', async () => {
    await enviar(admin, '/admin/rutas', '/admin/rutas/planificar', {});
    await expect.poll(() => estadoDeLaDonacion(donacionId), { timeout: 90_000, intervals: [2_000] })
      .toBe('LISTA_PARA_ENTREGAR');
  });

  await test.step('el chofer ve la parada en su ruta y la inicia', async () => {
    await chofer.goto('/chofer');
    await expect(chofer.locator('body')).toContainText('Merendero E2E');
    await chofer.locator('#btn-ruta').click();
    await expect(chofer.locator('body')).toContainText('La ruta quedó iniciada.');
    await expect.poll(() => estadoDeLaDonacion(donacionId), { timeout: 30_000 }).toBe('EN_TRASLADO');
  });

  await test.step('el donante y la entidad reciben el aviso con el link para seguir el camión', async () => {
    await expect.poll(() => avisosDeRutaIniciada('DONANTE', donanteId, ultimoAviso).length, { timeout: 60_000 })
      .toBeGreaterThan(0);
    await expect.poll(() => avisosDeRutaIniciada('ENTIDAD', entidadId, ultimoAviso).length, { timeout: 60_000 })
      .toBeGreaterThan(0);
    const enlace = /\/seguir\/[A-Za-z0-9_-]+/.exec(avisosDeRutaIniciada('DONANTE', donanteId, ultimoAviso)[0]);
    expect(enlace, 'el aviso al donante no trae el link al mapa').not.toBeNull();

    const publico = await browser.newPage({ storageState: { cookies: [], origins: [] } });
    const respuesta = await publico.goto(enlace![0]);
    expect(respuesta?.status()).toBe(200);
    await expect(publico.locator('body')).toContainText(PATENTE);
    await publico.close();
  });

  await test.step('la entidad confirma la recepción con la foto de lo que llegó y la ruta del camión termina', async () => {
    const entrega = mongo<ConId>(`db.entregas.findOne({ donacionIds: ${donacionId} })`);
    await enviar(entidad, '/entidad/donaciones', `/entidad/entregas/${entrega._id.$oid}/confirmar`, { fotos: FOTO_DE_LA_ENTREGA }, true);
    await expect.poll(() => estadoDeLaDonacion(donacionId), { timeout: 30_000 }).toBe('ENTREGADA');
    const confirmada = mongo<{ fotos: { url: string }[] }>(`db.entregas.findOne({ _id: ObjectId('${entrega._id.$oid}') })`);
    expect(confirmada.fotos.map((foto) => foto.url)).toEqual([expect.stringMatching(/^\/subidas\/entregas\/.+\.png$/)]);
  });

  await Promise.all([admin.close(), entidad.close(), chofer.close()]);
});
