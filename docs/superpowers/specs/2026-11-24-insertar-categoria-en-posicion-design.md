# Elegir dónde va una categoría nueva

Fecha: 24/11/2026 · Estado: aprobado

## Para qué

Hoy una categoría nueva siempre se engancha al final del recorrido. El admin quiere poder ubicarla al
principio, entre dos o al final al crearla. Las categorías existentes **no se mueven** (decisión del grupo).

## Diseño

- **Formulario "Nueva categoría":** campo "Dónde va" con *Al principio*, *Después de <cada categoría>*; por
  defecto, la última (*al final*). Al renombrar no aparece.
- **incentivos-service:** `CategoriaRequest(String nombre, Integer posicion)`. `posicion` es el lugar que ocupa
  en el recorrido (1 = al principio). Si viene nula, va al final, como hoy. Fuera de 1..N+1 se rechaza con
  `BusinessException("Elegí una posición entre 1 y N+1.")`.
- **Insertar** es reenganchar la cadena: la anterior apunta a la nueva y la nueva a la que seguía. Como
  `proximaCategoria_id` es única, los cambios se guardan en un orden que nunca deja dos categorías apuntando a la
  misma: se inserta la nueva sin siguiente, se reengancha la anterior y se fuerza el guardado antes de enganchar la
  nueva a la que seguía.
- **Donantes:** nadie se mueve. Quien está en la anterior pasa a la nueva al terminarla; quien ya está más
  adelante sigue con lo suyo; si va al principio, los donantes nuevos arrancan en ella.
- **Aviso:** si se ubica al principio o en el medio, el formulario avisa que mientras no tenga misiones, quien
  llegue a ella queda sin misión en curso.

## Enfoques

Único razonable: la cadena ya existe y solo se reengancha. Mover categorías existentes quedó descartado.
