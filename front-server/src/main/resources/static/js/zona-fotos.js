// Zona para elegir o arrastrar fotos (fragmento zonaDeFotos de layout/base.html).
// Acumula las fotos en varias tandas, las previsualiza, deja quitar cualquiera antes de
// enviar y revisa tipo, peso y cantidad. El servidor vuelve a validar todo: esto sólo
// evita mandar algo que se va a rechazar.
(function () {
  'use strict';

  // Las filas que se agregan después (recepción de un lote) se inician con window.iniciarZonaDeFotos.
  function iniciar(zona) {
    if (zona.dataset.iniciada) return;
    zona.dataset.iniciada = 'true';
    const input = zona.querySelector('.zona-fotos-input');
    const drop = zona.querySelector('.zona-fotos-drop');
    const lista = zona.querySelector('.zona-fotos-lista');
    const cuenta = zona.querySelector('.zona-fotos-cuenta');
    const error = zona.querySelector('.zona-fotos-error');
    const maximo = parseInt(zona.dataset.maximo, 10) || 1;
    const tipos = (zona.dataset.tipos || 'image/jpeg,image/png,image/webp').split(',');
    const nombresDeTipos = tipos.length === 1 ? 'JPG' : 'JPG, PNG o WEBP';
    const bytesMaximos = (parseInt(zona.dataset.megas, 10) || 5) * 1024 * 1024;
    let elegidas = [];

    function mostrarError(mensaje) {
      error.textContent = mensaje || '';
      error.hidden = !mensaje;
    }

    // El input es el que viaja con el formulario: se le pone siempre la lista actual.
    function sincronizarInput() {
      const transferencia = new DataTransfer();
      elegidas.forEach(function (e) { transferencia.items.add(e.archivo); });
      input.files = transferencia.files;
    }

    function dibujar() {
      lista.querySelectorAll('img').forEach(function (img) { URL.revokeObjectURL(img.src); });
      lista.textContent = '';
      elegidas.forEach(function (elegida, i) {
        const item = document.createElement('li');
        item.className = 'zona-fotos-item';

        const img = document.createElement('img');
        img.src = URL.createObjectURL(elegida.archivo);
        img.alt = 'Vista previa de ' + elegida.archivo.name;

        const nombre = document.createElement('span');
        nombre.className = 'zona-fotos-nombre';
        nombre.textContent = elegida.archivo.name;

        const quitar = document.createElement('button');
        quitar.type = 'button';
        quitar.className = 'zona-fotos-quitar';
        quitar.textContent = 'Quitar';
        quitar.setAttribute('aria-label', 'Quitar la foto ' + (i + 1) + ', ' + elegida.archivo.name);
        quitar.addEventListener('click', function () { quitarFoto(i); });

        item.append(img, nombre, quitar);
        lista.appendChild(item);
      });
      cuenta.textContent = elegidas.length + ' de ' + maximo;
      zona.classList.toggle('llena', elegidas.length >= maximo);
      drop.setAttribute('aria-disabled', String(elegidas.length >= maximo));
    }

    function agregar(archivos) {
      const problemas = [];
      Array.from(archivos).forEach(function (archivo) {
        if (tipos.indexOf(archivo.type) === -1) {
          problemas.push('«' + archivo.name + '» no es una imagen ' + nombresDeTipos + '.');
        } else if (archivo.size > bytesMaximos) {
          problemas.push('«' + archivo.name + '» pesa más de ' + zona.dataset.megas + ' MB.');
        } else if (elegidas.length >= maximo) {
          problemas.push(maximo === 1 ? 'Se puede subir una sola foto: quitá la elegida para cambiarla.'
            : 'Ya elegiste las ' + maximo + ' fotos permitidas.');
        } else {
          elegidas.push({ archivo: archivo });
        }
      });
      mostrarError(problemas.filter(function (p, i, todos) { return todos.indexOf(p) === i; }).join(' '));
      sincronizarInput();
      dibujar();
    }

    function quitarFoto(indice) {
      elegidas.splice(indice, 1);
      mostrarError('');
      sincronizarInput();
      dibujar();
      // El foco pasa al botón que quedó en ese lugar o, si no hay, a la zona.
      const botones = lista.querySelectorAll('.zona-fotos-quitar');
      (botones[Math.min(indice, botones.length - 1)] || drop).focus();
    }

    function abrirSelector() {
      if (elegidas.length < maximo) {
        input.click();
      } else {
        mostrarError(maximo === 1 ? 'Se puede subir una sola foto: quitá la elegida para cambiarla.'
          : 'Ya elegiste las ' + maximo + ' fotos permitidas.');
      }
    }

    // El selector reemplaza input.files; las elegidas se acumulan en "elegidas".
    input.addEventListener('change', function () {
      const nuevas = Array.from(input.files);
      sincronizarInput();
      if (nuevas.length) agregar(nuevas);
    });

    drop.addEventListener('click', abrirSelector);
    drop.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        abrirSelector();
      }
    });
    ['dragenter', 'dragover'].forEach(function (evento) {
      drop.addEventListener(evento, function (e) {
        e.preventDefault();
        drop.classList.add('arrastrando');
      });
    });
    ['dragleave', 'drop'].forEach(function (evento) {
      drop.addEventListener(evento, function () { drop.classList.remove('arrastrando'); });
    });
    drop.addEventListener('drop', function (e) {
      e.preventDefault();
      if (e.dataTransfer && e.dataTransfer.files.length) agregar(e.dataTransfer.files);
    });

    // Para empezar de cero, por ejemplo al abrir el modal para otra entrega.
    zona.addEventListener('zona-fotos:vaciar', function () {
      elegidas = [];
      mostrarError('');
      sincronizarInput();
      dibujar();
    });

    dibujar();
  }

  window.iniciarZonaDeFotos = iniciar;
  document.querySelectorAll('.zona-fotos').forEach(iniciar);
})();
