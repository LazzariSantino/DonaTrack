(function () {
  'use strict';

  const modal = document.getElementById('modal-fallida');
  const formFallida = document.getElementById('form-fallida');
  if (!modal || !formFallida) return;

  document.querySelectorAll('.parada-chofer .fallida').forEach(function (btn) {
    btn.addEventListener('click', function () {
      formFallida.action = btn.dataset.url;
      modal.dataset.open = 'true';
      document.body.style.overflow = 'hidden';
      modal.querySelector('.cerrar').focus();
    });
  });

  let motivoElegido = 'Nadie respondió en el domicilio';
  document.querySelectorAll('.motivo').forEach(function (b) {
    b.addEventListener('click', function () {
      document.querySelectorAll('.motivo').forEach(function (o) {
        o.setAttribute('aria-checked', String(o === b));
      });
      motivoElegido = b.dataset.motivo;
    });
  });

  function cerrarModal() {
    modal.dataset.open = 'false';
    document.body.style.overflow = '';
  }
  modal.querySelectorAll('[data-cerrar-modal]').forEach(function (b) {
    b.addEventListener('click', cerrarModal);
  });
  modal.addEventListener('click', function (e) { if (e.target === modal) cerrarModal(); });
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && modal.dataset.open === 'true') cerrarModal();
  });

  document.getElementById('confirmar-fallida').addEventListener('click', function () {
    document.getElementById('motivo-fallida').value = motivoElegido;
  });
})();
