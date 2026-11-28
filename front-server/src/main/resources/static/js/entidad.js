(function () {
  'use strict';

  document.querySelectorAll('[role="radiogroup"]').forEach(function (grupo) {
    grupo.querySelectorAll('[role="radio"]').forEach(function (b) {
      b.addEventListener('click', function () {
        grupo.querySelectorAll('[role="radio"]').forEach(function (o) {
          o.setAttribute('aria-checked', String(o === b));
        });
        grupo.dispatchEvent(new CustomEvent('cambio', { detail: b.dataset }));
      });
    });
  });

  const selCategoria = document.getElementById('n-categoria');
  if (selCategoria) {
    const selSub = document.getElementById('n-subcategoria');
    const gruposSub = selSub.querySelectorAll('optgroup');
    function mostrarSubcategorias() {
      const cat = selCategoria.value;
      gruposSub.forEach(function (g) {
        g.hidden = g.label !== cat;
        g.disabled = g.label !== cat;
      });
      selSub.disabled = !cat;
      const elegida = selSub.selectedOptions[0];
      if (elegida && elegida.parentNode.label !== cat) selSub.value = '';
    }
    mostrarSubcategorias();
    selCategoria.addEventListener('change', mostrarSubcategorias);
  }

  const grupoClase = document.querySelector('[aria-labelledby="lbl-clase"]');
  if (grupoClase) {
    const ayuda = document.getElementById('ayuda-clase');
    const TEXTOS = {
      recurrente: ' Recurrente: consumo habitual de la entidad, con una cantidad objetivo por período.',
      extraordinaria: ' Extraordinaria: situación puntual (una mudanza, una inundación, un incendio).'
    };
    grupoClase.addEventListener('cambio', function (e) {
      const clase = e.detail.clase;
      document.querySelectorAll('[data-clase-campo]').forEach(function (campo) {
        campo.hidden = campo.dataset.claseCampo !== clase;
        campo.querySelectorAll('[form]').forEach(function (c) { c.disabled = campo.hidden; });
      });
      ayuda.lastChild.textContent = TEXTOS[clase];
      const tipo = document.getElementById('n-tipo');
      if (tipo) tipo.value = clase.toUpperCase();
    });
  }

  function conectarModal(modal, botones, formulario, accion, llenar) {
    if (!modal) return;
    let ultimoFoco = null;
    function cerrar() {
      modal.dataset.open = 'false';
      document.body.style.overflow = '';
      if (ultimoFoco) ultimoFoco.focus();
    }
    document.querySelectorAll(botones).forEach(function (b) {
      b.addEventListener('click', function () {
        ultimoFoco = b;
        llenar(b.dataset, b);
        formulario.action = '/entidad/entregas/' + encodeURIComponent(b.dataset.entrega) + '/' + accion;
        modal.dataset.open = 'true';
        document.body.style.overflow = 'hidden';
        modal.querySelector('.cerrar').focus();
      });
    });
    modal.querySelectorAll('[data-cerrar-modal], [data-cerrar-nr]').forEach(function (b) {
      b.addEventListener('click', cerrar);
    });
    modal.addEventListener('click', function (e) { if (e.target === modal) cerrar(); });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && modal.dataset.open === 'true') cerrar();
    });
  }

  function bienesDe(boton) {
    const bienes = boton.closest('.entrega').querySelector('[data-bienes]');
    return bienes ? bienes.textContent.trim() : '';
  }

  conectarModal(document.getElementById('modal-recepcion'), '.abrir-recepcion',
    document.getElementById('form-rec'), 'confirmar', function (datos, boton) {
      document.getElementById('rec-patente').textContent = datos.patente;
      document.getElementById('rec-bienes').textContent = bienesDe(boton);
      document.getElementById('rec-alcance').textContent = datos.alcance;
      document.getElementById('rec-titulo').textContent = 'Confirmar recepción de la entrega de ' + datos.patente;
      const zona = document.getElementById('fotos-entrega');
      if (zona) zona.dispatchEvent(new Event('zona-fotos:vaciar'));
    });

  conectarModal(document.getElementById('modal-no-recibida'), '.no-recibida',
    document.getElementById('form-nr'), 'no-recibida', function (datos, boton) {
      document.getElementById('nr-patente').textContent = datos.patente;
      document.getElementById('nr-bienes').textContent = bienesDe(boton);
      document.getElementById('nr-alcance').textContent = datos.alcance;
    });
})();
