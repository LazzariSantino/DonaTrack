(function () {
  'use strict';

  const grafico = document.getElementById('grafico');
  if (grafico) {
    const tip = document.getElementById('gr-tip');
    const caja = grafico.getBoundingClientRect.bind(grafico);

    function mostrarTip(g) {
      const val = g.dataset.valor, bienes = g.dataset.bienes, mes = g.dataset.mes;
      tip.innerHTML = val === '0'
        ? '<b>Sin donaciones</b><span>' + mes + '</span>'
        : '<b>' + val + (val === '1' ? ' donación' : ' donaciones') + '</b><span>' + mes + ' · ' + bienes + ' bienes</span>';
      const r = g.getBoundingClientRect(), c = caja();
      tip.style.left = (r.left - c.left + r.width / 2) + 'px';
      tip.style.top = (r.top - c.top - 8) + 'px';
      tip.dataset.visible = 'true';
      g.classList.add('foco');
    }
    function ocultarTip(g) { tip.dataset.visible = 'false'; if (g) g.classList.remove('foco'); }

    grafico.querySelectorAll('.gr-barra').forEach(function (g) {
      g.addEventListener('mouseenter', function () { mostrarTip(g); });
      g.addEventListener('mouseleave', function () { ocultarTip(g); });
      g.addEventListener('focus', function () { mostrarTip(g); });
      g.addEventListener('blur', function () { ocultarTip(g); });
    });
  }

  document.querySelectorAll('.filtro-estado, .filtro-categoria, .filtro-sub').forEach(function (b) {
    b.addEventListener('click', function () {
      if (b.dataset.url) window.location.href = b.dataset.url;
    });
  });

  const limpiar = document.getElementById('limpiar-filtros');
  if (limpiar) {
    limpiar.addEventListener('click', function () { window.location.href = limpiar.dataset.url; });
  }
})();
