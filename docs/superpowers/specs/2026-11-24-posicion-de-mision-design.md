# Elegir dónde va una misión nueva dentro de su categoría

Fecha: 24/11/2026 · Estado: aprobado

## Para qué

Las misiones de una categoría se completan en orden: al terminar una, el donante pasa a la
siguiente activa. Hoy una misión nueva siempre se suma al final. El admin necesita poder
ponerla al principio o entre dos, igual que ya hace con las categorías.

## Diseño

- **Formulario "Nueva misión"** (Panel → Misiones): campo "Dónde va" con *Al principio*,
  *Después de <cada misión de la categoría>* y, por defecto, *al final*. Las misiones retiradas
  aparecen con "(retirada)", porque conservan su lugar. Al editar una misión no aparece: las
  misiones existentes no se mueven.
- **incentivos-service:** `MisionRequest` suma `posicion` (1 = al principio, sobre todas las
  misiones de la categoría, retiradas incluidas). Si no viene, va al final, como antes. Fuera de
  rango se rechaza con "Elegí una posición entre 1 y N.". El orden ya vive en
  `CategoriaDonante.misiones` (`@OrderColumn`), así que insertar es agregar en ese índice.

## Donantes

Nadie pierde la misión que tiene en curso ni lo que completó.

- Quien tiene en curso una misión **anterior** a la nueva la va a hacer cuando le toque.
- Quien ya está en una misión **posterior** sigue con lo suyo: la nueva le queda atrás.
- Si la nueva va al principio de la primera categoría, los donantes nuevos arrancan con ella.

## Fuera de alcance

- Reordenar misiones ya existentes.

## Pruebas

- incentivos: inserción al principio (un donante nuevo arranca con ella), en el medio (un
  donante en la misión anterior la tiene como próxima pendiente y uno más adelante sigue con
  la suya) y posición fuera de rango.
- front: el desplegable con *al final* por defecto, la posición que se envía y que al editar no
  aparece.
