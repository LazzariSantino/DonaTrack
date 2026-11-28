import { expect, test } from '@playwright/test';
import { correrSeed, publicarEvento, sql, USUARIOS } from '../apoyo/entorno';

const DONANTE_SIN_RACHA = '990801';

function uno(consulta: string): string {
  return sql(consulta)[0]?.[0] ?? '';
}

function fichaEnIncentivos(idExterno: string): string {
  return uno(`select id from incentivos_service.donante where idExterno=${idExterno}`);
}

function avisos(motivo: string, donanteId: string, desde: string): number {
  return Number(uno(`select count(*) from notificaciones_service.notificacion where motivo='${motivo}'
    and tipoPersona='DONANTE' and persona_id=${donanteId} and id > ${desde}`));
}

function ahoraLocal(): string {
  const ahora = new Date();
  return new Date(ahora.getTime() - ahora.getTimezoneOffset() * 60_000).toISOString().slice(0, 19);
}

// El punto de partida lo deja el seed de la demo (docker/demo/flujo8-incentivos.sql). La entrega
// llega como el evento que publica donaciones al confirmar la recepción: recorrer la ruta y la
// confirmación ya lo hace el spec del Flujo 5.
test('flujo 8: la entrega completa la misión, el donante sube de categoría y el admin evalúa rachas y genera el ranking', async ({ browser }) => {
  test.setTimeout(3 * 60_000);
  const donante = await browser.newPage({ storageState: USUARIOS.donante.sesion });
  const admin = await browser.newPage({ storageState: USUARIOS.admin.sesion });
  const donanteId = uno(`select donante_id from donaciones_service.medioDeContacto where valor='${USUARIOS.donante.email}'`);

  await test.step('los dos donantes tienen su ficha en incentivos y se corre el seed', async () => {
    if (!fichaEnIncentivos(DONANTE_SIN_RACHA)) {
      await publicarEvento('donante.registrado', { idDonante: Number(DONANTE_SIN_RACHA), nombre: 'Racha Vencida' });
    }
    await expect.poll(() => fichaEnIncentivos(donanteId), { timeout: 60_000 }).not.toBe('');
    await expect.poll(() => fichaEnIncentivos(DONANTE_SIN_RACHA), { timeout: 60_000 }).not.toBe('');
    correrSeed('flujo8-incentivos.sql', { cambio_de_categoria: donanteId, pierde_la_racha: DONANTE_SIN_RACHA },
      'incentivos_service');
  });

  await test.step('el donante ve su categoría y la misión en curso', async () => {
    await donante.goto('/incentivos');
    await expect(donante.locator('.nivel-info b').first()).toHaveText('Colaborador');
    await expect(donante.locator('article.mision.cumplida')).toHaveCount(3);
    const enCurso = donante.locator('article.mision:not(.cumplida):not(.bloqueada)');
    await expect(enCurso).toContainText('Primera Entrega');
    await expect(enCurso).toContainText('0 de 1');
    await expect(enCurso).toContainText('+Insignia Destino');
  });

  const ultimoAviso = uno('select coalesce(max(id), 0) from notificaciones_service.notificacion');

  await test.step('una entidad confirma la recepción de una donación suya', async () => {
    await publicarEvento('donacion.recibida', {
      donacionId: Date.now(),
      donanteId: Number(donanteId),
      nombreDonante: 'Dana Donante',
      contactoDonante: USUARIOS.donante.email,
      medio: 'EMAIL',
      entidadBeneficiariaId: 1,
      momentoDeEntrega: ahoraLocal(),
    });
  });

  await test.step('al recargar ve la insignia nueva y la categoría Sostenedor', async () => {
    await expect.poll(async () => {
      await donante.goto('/incentivos');
      return donante.locator('.nivel-info b').first().textContent();
    }, { timeout: 60_000 }).toBe('Sostenedor');
    await expect(donante.locator('article.insignia:not(.bloqueada)', { hasText: 'Destino' })).toHaveCount(1);
    await expect(donante.locator('article.mision:not(.cumplida):not(.bloqueada)')).toContainText('Racha');
  });

  await test.step('le llegan los avisos de misión completada y de cambio de categoría', async () => {
    await expect.poll(() => avisos('MISION_COMPLETADA', donanteId, ultimoAviso), { timeout: 60_000 }).toBe(1);
    await expect.poll(() => avisos('CAMBIO_CATEGORIA', donanteId, ultimoAviso), { timeout: 60_000 }).toBe(1);
  });

  await test.step('el admin evalúa las rachas y el donante que no donó hace dos meses la pierde', async () => {
    await admin.goto('/admin/rankings');
    await admin.getByRole('button', { name: 'Evaluar las rachas ahora' }).click();
    await expect(admin.locator('.flash')).toContainText(/perdi(ó|eron) el progreso/);
    expect(uno(`select progreso from incentivos_service.progresoMision
      where donante_id=${fichaEnIncentivos(DONANTE_SIN_RACHA)}`)).toBe('0');
  });

  await test.step('el admin genera el ranking del mes y el donante aparece con su categoría nueva', async () => {
    await admin.goto('/admin/rankings');
    await admin.getByRole('button', { name: /generar el ranking de este mes/i }).click();
    await expect(admin.locator('.flash')).toContainText('Generamos el ranking de');

    const periodo = ahoraLocal().slice(0, 7);
    const nombre = uno(`select nombre from incentivos_service.donante where idExterno=${donanteId}`);
    await admin.goto(`/admin/rankings?periodo=${periodo}`);
    const fila = admin.locator('#tbody-hist tr', { hasText: nombre });
    await expect(fila).toHaveCount(1);
    await expect(fila).toContainText('Sostenedor');
  });

  await donante.close();
  await admin.close();
});
