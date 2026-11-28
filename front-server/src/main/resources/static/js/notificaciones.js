(function () {
  'use strict';

  const listaNotis = document.getElementById('lista-notis');
  const cuenta = document.getElementById('cuenta-notis');

  function textoSinLeer(n) {
    return n === 0 ? 'Todas leídas' : n === 1 ? '1 sin leer' : n + ' sin leer';
  }

  function refrescarCuenta() {
    if (!cuenta || !cuenta.dataset.sinLeer) return;
    const n = Math.max(0, parseInt(cuenta.dataset.sinLeer, 10) - 1);
    cuenta.dataset.sinLeer = String(n);
    cuenta.textContent = textoSinLeer(n);
  }

  function marcarFilaLeida(fila) {
    fila.classList.remove('sin-leer');
    const punto = fila.querySelector('.punto-nuevo');
    if (punto) punto.remove();
    refrescarCuenta();
  }

  function cabecerasCsrf() {
    const token = document.querySelector('meta[name="_csrf"]');
    const nombre = document.querySelector('meta[name="_csrf_header"]');
    const cabeceras = {};
    if (token && nombre && token.content && nombre.content) cabeceras[nombre.content] = token.content;
    return cabeceras;
  }

  function descontarDeLaCampana(id) {
    const enElDesplegable = document.querySelector('#dd-notis .noti[data-id="' + id + '"]');
    if (enElDesplegable) enElDesplegable.classList.remove('nueva');

    document.querySelectorAll('.side-punto').forEach(function (punto) {
      const quedan = Math.max(0, parseInt(punto.dataset.sinLeer, 10) - 1);
      const lector = punto.closest('a') && punto.closest('a').querySelector('.sr-only');
      if (quedan === 0) {
        if (lector) lector.remove();
        punto.remove();
        return;
      }
      punto.dataset.sinLeer = String(quedan);
      if (lector) lector.textContent = ' (' + quedan + ' sin leer)';
    });

    const badge = document.querySelector('#btn-notis .badge');
    if (!badge || !badge.dataset.sinLeer) return;
    const n = Math.max(0, parseInt(badge.dataset.sinLeer, 10) - 1);
    const boton = document.getElementById('btn-notis');
    const encabezado = document.getElementById('notis-sin-leer');
    if (encabezado) encabezado.textContent = textoSinLeer(n);
    if (n === 0) {
      badge.remove();
      boton.setAttribute('aria-label', 'Notificaciones');
      return;
    }
    badge.dataset.sinLeer = String(n);
    badge.textContent = n > 9 ? '9+' : String(n);
    boton.setAttribute('aria-label', 'Notificaciones: ' + n + ' sin leer');
  }

  const soloLectura = listaNotis && listaNotis.dataset.soloLectura === 'true';

  function leer(fila) {
    const id = fila.dataset.id;
    if (soloLectura || !id || !fila.classList.contains('sin-leer')) return;
    fetch('/notificaciones/' + encodeURIComponent(id) + '/leida', {
      method: 'POST',
      headers: cabecerasCsrf(),
      credentials: 'same-origin',
      redirect: 'manual'
    }).then(function (r) {
      if (r.status === 204) {
        marcarFilaLeida(fila);
        descontarDeLaCampana(id);
      }
    }).catch(function () { });
  }

  const PERFIL = document.body.dataset.perfil || 'donante';

  const AVISOS = {
    donante: {
      _pie:              ['/mis-donaciones', 'Ir a mis donaciones'],
      DONACION_ASIGNADA: { paso: 'La donación sale del depósito en la próxima ruta de entrega.' },
      RUTA_INICIADA:     { paso: 'Podés seguir el camión en tiempo real.', pie: ['/seguimiento', 'Seguir la entrega'] },
      ENTREGA_EXITOSA:   { paso: 'La entrega quedó cerrada con fotos y comprobante.' },
      ENTREGA_FALLIDA:   { paso: 'El equipo de administración está revisando el caso para reprogramar la entrega.' },
      MISION_COMPLETADA: { paso: 'La insignia ya aparece en tu sección de incentivos.', pie: ['/incentivos', 'Ver mis misiones'] },
      CAMBIO_CATEGORIA:  { paso: 'Tu nuevo rango se ve en la sección de incentivos.', pie: ['/incentivos', 'Ver mis incentivos'] },
      DONANTE_INACTIVO:  { paso: 'Podés acercar tu donación al depósito en cualquier momento.' }
    },
    entidad: {
      _pie:              ['/entidad/donaciones', 'Ir a donaciones asignadas'],
      DONACION_ASIGNADA: { paso: 'La donación sale del depósito hacia tu entidad en la próxima ruta.' },
      RUTA_INICIADA:     { paso: 'Podés seguir el camión desde el seguimiento de entregas.',
                           pie: ['/entidad/seguimiento', 'Seguir la entrega'] },
      ENTREGA_EXITOSA:   { paso: 'La recepción quedó registrada con fotos y firma.' },
      ENTREGA_FALLIDA:   { paso: 'El equipo de administración se va a comunicar para reprogramarla.' }
    },
    admin: {
      _pie:            ['/admin/inventario', 'Ir al inventario'],
      ENTREGA_FALLIDA: { paso: 'Los bienes volvieron al depósito y hay que reprogramar la entrega.',
                         pie: ['/admin/rutas', 'Ver las rutas del día'] }
    }
  };

  function cuandoSeRecibio(time) {
    const fecha = time.dateTime ? new Date(time.dateTime) : null;
    if (!fecha || isNaN(fecha)) return time.textContent;
    return fecha.toLocaleString('es-AR', { dateStyle: 'long', timeStyle: 'short' });
  }

  function enlazarLaUltimaFrase(dd, texto, enlace) {
    const finDeLinea = texto.lastIndexOf('\n');
    const finDeOracion = texto.lastIndexOf('. ');
    const corte = Math.max(finDeLinea, finDeOracion >= 0 ? finDeOracion + 1 : -1);
    const frase = texto.slice(corte + 1).trim();
    const a = document.createElement('a');
    a.href = enlace;
    a.textContent = frase || 'Abrir el enlace';
    dd.append(texto.slice(0, corte + 1), a);
  }

  let nDetalle = 0;

  document.querySelectorAll('.ver-detalle').forEach(function (btn) {
    const fila = btn.closest('.noti-fila');
    const tabla = AVISOS[PERFIL] || AVISOS.donante;
    const aviso = tabla[fila.dataset.motivo || fila.dataset.tipo] || {};
    const idPanel = 'detalle-noti-' + (++nDetalle);
    let panel = null;

    btn.setAttribute('aria-controls', idPanel);

    function construir() {
      const titulo = fila.querySelector('.cuerpo > b').textContent;
      const texto = fila.dataset.mensaje || fila.querySelector('.cuerpo p').textContent;
      const enlace = fila.dataset.enlace;
      const filas = [['Notificación', titulo], ['Detalle', texto]];
      const idm = texto.match(/DON-\d+/);
      if (idm) filas.push(['Donación', idm[0]]);
      filas.push(['Recibida', cuandoSeRecibio(fila.querySelector('time'))]);
      if (aviso.paso) filas.push(['Próximo paso', aviso.paso]);

      const d = document.createElement('div');
      d.className = 'noti-detalle';
      d.id = idPanel;

      const dl = document.createElement('dl');
      filas.forEach(function (f) {
        const dt = document.createElement('dt');
        dt.textContent = f[0];
        const dd = document.createElement('dd');
        if (f[0] === 'Detalle' && enlace) {
          enlazarLaUltimaFrase(dd, f[1], enlace);
        } else {
          dd.textContent = f[1];
        }
        dl.appendChild(dt);
        dl.appendChild(dd);
      });
      d.appendChild(dl);

      const pie = aviso.pie || tabla._pie;
      const contenedorPie = document.createElement('div');
      contenedorPie.className = 'pie';
      const boton = document.createElement('a');
      boton.className = 'btn-sm bs-ghost';
      boton.href = enlace && enlace.indexOf('/seguir/') >= 0 ? enlace : pie[0];
      boton.textContent = pie[1];
      contenedorPie.appendChild(boton);
      d.appendChild(contenedorPie);
      return d;
    }

    btn.addEventListener('click', function () {
      const abierto = btn.getAttribute('aria-expanded') === 'true';
      if (abierto) {
        if (panel) panel.remove();
        panel = null;
        btn.setAttribute('aria-expanded', 'false');
        btn.firstChild.textContent = 'Ver detalle ';
      } else {
        panel = construir();
        fila.appendChild(panel);
        btn.setAttribute('aria-expanded', 'true');
        btn.firstChild.textContent = 'Ocultar detalle ';
        leer(fila);
      }
    });
  });

})();
