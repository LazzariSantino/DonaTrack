(function () {
  'use strict';

  const detalle = document.getElementById('detalle-contenido');
  const mapaReal = document.getElementById('mapa-real');
  if (detalle && mapaReal) {
    const vacio = document.getElementById('detalle-vacio');
    const cargando = document.getElementById('detalle-cargando');
    const error = document.getElementById('detalle-error');
    const fichas = new Map();
    let pedido = 0;

    function mostrar(ficha) {
      detalle.replaceChildren(ficha);
      detalle.hidden = false;
      cargando.hidden = true;
      error.hidden = true;
    }

    mapaReal.addEventListener('punto-elegido', function (e) {
      const id = String(e.detail.id || '').replace(/^entidad-/, '');
      if (!/^[0-9]+$/.test(id)) return;
      if (vacio) vacio.hidden = true;
      if (fichas.has(id)) {
        mostrar(fichas.get(id));
        return;
      }
      const este = ++pedido;
      detalle.hidden = true;
      error.hidden = true;
      cargando.hidden = false;
      const filtros = detalle.dataset.filtros;
      fetch(detalle.dataset.detalle + id + (filtros ? '?' + filtros : ''), { headers: { Accept: 'text/html' } })
        .then(function (r) { if (!r.ok) throw new Error(r.status); return r.text(); })
        .then(function (html) {
          const ficha = new DOMParser().parseFromString(html, 'text/html').querySelector('.detalle-de-entidad');
          if (!ficha) throw new Error('sin ficha');
          fichas.set(id, ficha);
          if (este === pedido) mostrar(ficha);
        })
        .catch(function () {
          if (este !== pedido) return;
          cargando.hidden = true;
          error.hidden = false;
        });
    });
  }
})();
