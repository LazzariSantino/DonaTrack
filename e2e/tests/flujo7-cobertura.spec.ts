import { expect, test } from '@playwright/test';
import { correrSeed, sql, USUARIOS } from '../apoyo/entorno';

function uno(consulta: string): string {
  return sql(consulta)[0]?.[0] ?? '';
}

// Las recepciones ya confirmadas las deja el seed de la demo (docker/demo/flujo7-cobertura.sql):
// recorrer planificación, ruta y confirmación ya lo hace el spec del Flujo 5.
test('flujo 7: la entidad ve el balance de lo recibido y la recurrente vuelve a pedir en el período nuevo', async ({ browser }) => {
  const entidad = await browser.newPage({ storageState: USUARIOS.entidad.sesion });
  const donanteId = uno(`select donante_id from donaciones_service.medioDeContacto where valor='${USUARIOS.donante.email}'`);
  const entidadId = uno(`select persona_id from auth_service.perfil p join auth_service.usuario u on u.id=p.usuario_id
    where u.nombreDeUsuario='${USUARIOS.entidad.usuario}' and p.rol='ENTIDAD'`);

  correrSeed('flujo7-cobertura.sql', { entidad: entidadId, donante: donanteId });
  await entidad.goto('/entidad/necesidades');

  const tarjeta = (subcategoria: string) => entidad.locator('article.necesidad', {
    has: entidad.locator('.necesidad-h b', { hasText: new RegExp(`^${subcategoria}$`) }),
  }).first();

  await test.step('la entrega parcial deja la necesidad abierta y muestra lo que falta', async () => {
    const sillas = tarjeta('Sillas');
    await expect(sillas).toContainText('Parcialmente cubierta');
    await expect(sillas).toContainText('6 de 30 unidades · 20%');
    await expect(sillas).toContainText('faltan 24 unidades');
  });

  await test.step('la extraordinaria cubierta queda satisfecha y no vuelve a pedir', async () => {
    const mesas = tarjeta('Mesas');
    await expect(mesas).toContainText('Satisfecha');
    await expect(mesas).toContainText('2 de 2 unidades · 100%');
    await expect(mesas).toContainText('no vuelve a pedir donaciones');
  });

  await test.step('la recurrente arrancó un período nuevo y pide de nuevo la cantidad objetivo', async () => {
    const fideos = tarjeta('Fideos secos');
    await expect(fideos).toContainText('Recurrente · semanal');
    await expect(fideos).toContainText('Abierta');
    await expect(fideos).toContainText('0 de 100 unidades · 0%');
    await expect(fideos).toContainText(/Período anterior \(.+\): recibió 100 de 100 unidades · satisfecha/);
  });

  await entidad.close();
});
