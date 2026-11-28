import { expect, test, type Browser, type Page } from '@playwright/test';
import { csrf, sql, USUARIOS, type Usuario } from '../apoyo/entorno';

const CATEGORIA = 'Mobiliario E2E';
const SUBCATEGORIA = 'Sillas E2E';

async function como(browser: Browser, quien: Usuario): Promise<Page> {
  return browser.newPage({ storageState: quien.sesion });
}

async function enviar(page: Page, pantalla: string, accion: string, campos: Record<string, string>, multipart = false) {
  const token = await csrf(page, pantalla);
  const datos = { _csrf: token, ...campos };
  const respuesta = await page.request.post(accion, {
    ...(multipart ? { multipart: datos } : { form: datos }),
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

function avisosDeAsignacion(tipoPersona: string, personaId: string, desde: string): number {
  return Number(uno(`select count(*) from notificaciones_service.notificacion where motivo='DONACION_ASIGNADA'
    and tipoPersona='${tipoPersona}' and persona_id=${personaId} and id > ${desde}`));
}

test('flujo 4: el matchmaking corre en segundo plano, el admin compara los rankings y confirma el destino', async ({ browser }) => {
  test.setTimeout(3 * 60_000);
  const admin = await como(browser, USUARIOS.admin);
  const entidad = await como(browser, USUARIOS.entidad);

  const donanteId = uno(`select donante_id from donaciones_service.medioDeContacto where valor='${USUARIOS.donante.email}'`);
  const entidadId = uno(`select persona_id from auth_service.perfil p join auth_service.usuario u on u.id=p.usuario_id
    where u.nombreDeUsuario='${USUARIOS.entidad.usuario}' and p.rol='ENTIDAD'`);
  const razonSocial = uno(`select razonSocial from donaciones_service.entidadBeneficiaria where id=${entidadId}`);
  const ultimoAviso = uno('select coalesce(max(id), 0) from notificaciones_service.notificacion');

  const subcategoriaId = await test.step('el catálogo tiene una subcategoría de sillas', async () => {
    if (!uno(`select id from donaciones_service.categoria where nombre='${CATEGORIA}'`)) {
      await enviar(admin, '/admin/registro', '/admin/catalogo/categorias', { nombre: CATEGORIA, condicion: 'DURABLE' });
    }
    const categoriaId = uno(`select id from donaciones_service.categoria where nombre='${CATEGORIA}'`);
    if (!uno(`select id from donaciones_service.subcategoria where nombre='${SUBCATEGORIA}'`)) {
      await enviar(admin, '/admin/registro', '/admin/catalogo/subcategorias', { nombre: SUBCATEGORIA, categoriaId });
    }
    return uno(`select id from donaciones_service.subcategoria where nombre='${SUBCATEGORIA}'`);
  });

  // Pide lo mismo que se dona: al asignarla queda cubierta por lo que viene en camino y no
  // vuelve a aparecer en los rankings de las próximas corridas del test.
  const necesidadId = await test.step('la entidad publica una necesidad extraordinaria de sillas', async () => {
    const descripcion = `Sillas de madera para el comedor ${Date.now()}`;
    await enviar(entidad, '/entidad/necesidades', '/entidad/necesidades', {
      descripcion, motivo: 'Inundación en el comedor', subcategoriaId, cantidadRequerida: '5', unidad: 'UNIDADES',
      tipoNecesidad: 'EXTRAORDINARIA',
    });
    return uno(`select id from donaciones_service.necesidad where descripcion='${descripcion}'`);
  });

  const donacionId = await test.step('el admin recibe sillas en el depósito', async () => {
    const anterior = uno(`select coalesce(max(id), 0) from donaciones_service.donacion where donante_id=${donanteId}`);
    await enviar(admin, `/admin/registro?donante=${donanteId}`, '/admin/registro', {
      donanteId,
      'bienes[0].subcategoriaId': subcategoriaId,
      'bienes[0].descripcion': 'Silla de madera',
      'bienes[0].cantidad': '5',
      'bienes[0].unidad': 'UNIDADES',
      'bienes[0].estadoFisico': 'USADO',
    }, true);
    const id = uno(`select max(id) from donaciones_service.donacion where donante_id=${donanteId} and id > ${anterior}`);
    expect(estadoDeLaDonacion(id)).toBe('EN_DEPOSITO');
    return id;
  });

  await test.step('el admin dispara el matchmaking y la página responde sin esperar el cálculo', async () => {
    expect(await enviar(admin, '/admin/asignaciones', '/admin/asignaciones/matchmaking', {})).toContain('/admin/asignaciones');
    await expect.poll(() => uno(`select origen from donaciones_service.ejecucionMatchmaking
      where donacion_id=${donacionId} order by id desc limit 1`), { timeout: 60_000, intervals: [1_000] }).toBe('MANUAL');
  });

  await test.step('el admin ve los dos rankings y la necesidad propuesta por ambos', async () => {
    await admin.goto(`/admin/asignaciones/${donacionId}`);
    const modal = admin.locator('#modal-asignacion');
    await expect(modal).toContainText('Compatibilidad semántica');
    await expect(modal).toContainText('Prioridad a sub-atendidos');
    await expect(modal).toContainText(razonSocial);
    await expect(modal).toContainText('Coincidencia');
    await expect(admin.locator('#necesidad-elegida')).toHaveValue(necesidadId);
  });

  await test.step('confirma la asignación y la donación queda asignada', async () => {
    await enviar(admin, `/admin/asignaciones/${donacionId}`, `/admin/asignaciones/${donacionId}`, { necesidadId });
    expect(estadoDeLaDonacion(donacionId)).toBe('ASIGNACION_REALIZADA');
  });

  await test.step('la entidad y el donante reciben el aviso de la asignación', async () => {
    await expect.poll(() => avisosDeAsignacion('ENTIDAD', entidadId, ultimoAviso), { timeout: 60_000 }).toBeGreaterThan(0);
    await expect.poll(() => avisosDeAsignacion('DONANTE', donanteId, ultimoAviso), { timeout: 60_000 }).toBeGreaterThan(0);
  });

  await Promise.all([admin.close(), entidad.close()]);
});
