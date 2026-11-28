(function () {
  'use strict';

  const caja = document.getElementById('mapa-real');
  if (!caja || typeof L === 'undefined') return;

  let puntos = [];
  try { puntos = JSON.parse(caja.dataset.puntos || '[]'); } catch (e) { puntos = []; }

  const CENTRO = [-34.6083, -58.4306];
  const COLOR = { entidad: '#12325C', destino: '#E4572E' };
  const ICONO_CAMION = L.divIcon({
    className: 'icono-camion',
    html: '<span class="camion-pin"><svg xmlns="http://www.w3.org/2000/svg" viewBox="0 -960 960 960" width="22" height="22" aria-hidden="true">'
      + '<path fill="#000" d="M240-160q-50 0-85-35t-35-85H40v-440q0-33 23.5-56.5T120-800h560v160h120l120 160v200h-80q0 50-35 85t-85 35q-50 0-85-35t-35-85H360q0 50-35 85t-85 35Zm0-80q17 0 28.5-11.5T280-280q0-17-11.5-28.5T240-320q-17 0-28.5 11.5T200-280q0 17 11.5 28.5T240-240Zm480 0q17 0 28.5-11.5T760-280q0-17-11.5-28.5T720-320q-17 0-28.5 11.5T680-280q0 17 11.5 28.5T720-240Zm-40-200h170l-90-120h-80v120Z"/>'
      + '</svg></span>',
    iconSize: [32, 32],
    iconAnchor: [16, 46],
    popupAnchor: [0, -46]
  });

  const mapa = L.map(caja, { scrollWheelZoom: false }).setView(CENTRO, 12);
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; colaboradores de <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
  }).addTo(mapa);

  mapa.on('click', function () { mapa.scrollWheelZoom.enable(); });
  mapa.on('mouseout', function () { mapa.scrollWheelZoom.disable(); });

  function popupDe(p) {
    const cuerpo = document.createElement('div');
    const titulo = document.createElement('b');
    titulo.textContent = p.titulo;
    cuerpo.appendChild(titulo);
    if (p.detalle) {
      cuerpo.appendChild(document.createElement('br'));
      cuerpo.appendChild(document.createTextNode(p.detalle));
    }
    if (p.href) {
      cuerpo.appendChild(document.createElement('br'));
      const enlace = document.createElement('a');
      enlace.href = p.href;
      enlace.textContent = 'Ver más';
      cuerpo.appendChild(enlace);
    }
    return cuerpo;
  }

  const porId = new Map();

  function agregar(p) {
    const marcador = (p.tipo === 'camion'
      ? L.marker([p.latitud, p.longitud], { icon: ICONO_CAMION, title: p.titulo || 'Camión' })
      : L.circleMarker([p.latitud, p.longitud], {
        radius: 8,
        color: '#fff', weight: 2,
        fillColor: COLOR[p.tipo] || COLOR.entidad, fillOpacity: 1
      })).addTo(mapa);
    marcador.bindPopup(popupDe(p));
    marcador.on('click', function () {
      caja.dispatchEvent(new CustomEvent('punto-elegido', { detail: { id: p.id } }));
    });
    marcador.tipo = p.tipo;
    if (p.id) porId.set(p.id, marcador);
    return marcador;
  }

  const marcadores = puntos.map(agregar);

  if (marcadores.length === 1) {
    mapa.setView(marcadores[0].getLatLng(), 15);
  } else if (marcadores.length > 1) {
    mapa.fitBounds(L.featureGroup(marcadores).getBounds().pad(0.15));
  }

  // ---- Seguimiento en vivo ----------------------------------------------------------
  // Si la caja trae data-en-vivo, se le pide al front cada data-cada milisegundos dónde
  // están ahora los camiones (EstadoEnVivo en el servidor). Los camiones se mueven sin
  // recargar; los puntos fijos (sedes, destinos) no viajan y quedan como están. Los textos
  // con data-vivo="clave" se reemplazan. Si cambia la huella (llegó o salió una entrega,
  // avanzó una ruta) se recarga la página para redibujar todo.
  const url = caja.dataset.enVivo;
  if (!url) return;
  const cada = Math.max(2000, parseInt(caja.dataset.cada, 10) || 5000);
  const MOVIMIENTO_MS = 800;
  let huella = null;
  let temporizador = null;
  let pidiendo = false;
  let sinSesion = false;

  function deslizar(marcador, destino) {
    const desde = marcador.getLatLng();
    const inicio = performance.now();
    function paso(ahora) {
      const t = Math.min(1, (ahora - inicio) / MOVIMIENTO_MS);
      marcador.setLatLng([desde.lat + (destino[0] - desde.lat) * t, desde.lng + (destino[1] - desde.lng) * t]);
      if (t < 1) requestAnimationFrame(paso);
    }
    requestAnimationFrame(paso);
  }

  function aplicar(estado) {
    if (huella !== null && estado.huella !== huella) {
      if (document.querySelector('.modal-fondo[data-open="true"]')) return;
      window.location.reload();
      return;
    }
    huella = estado.huella;

    const vigentes = new Set();
    (estado.puntos || []).forEach(function (p) {
      vigentes.add(p.id);
      const marcador = porId.get(p.id);
      if (marcador) {
        deslizar(marcador, [p.latitud, p.longitud]);
        marcador.setPopupContent(popupDe(p));
      } else {
        agregar(p);
      }
    });
    porId.forEach(function (marcador, id) {
      if (marcador.tipo === 'camion' && !vigentes.has(id)) {
        mapa.removeLayer(marcador);
        porId.delete(id);
      }
    });

    Object.entries(estado.textos || {}).forEach(function ([clave, valor]) {
      document.querySelectorAll('[data-vivo="' + clave + '"]').forEach(function (el) { el.textContent = valor; });
    });
    Object.entries(estado.clases || {}).forEach(function ([clave, clase]) {
      document.querySelectorAll('[data-vivo="' + clave + '"]').forEach(function (el) {
        el.classList.remove('p-ok', 'p-warn', 'p-mute', 'p-info', 'p-danger');
        el.classList.add(clase);
      });
    });
  }

  function pedir() {
    if (pidiendo || sinSesion || document.hidden) return;
    pidiendo = true;
    fetch(url + window.location.search, { headers: { Accept: 'application/json' }, credentials: 'same-origin' })
      .then(function (respuesta) {
        const tipo = respuesta.headers.get('Content-Type') || '';
        // Sin sesión el front redirige al login (HTML): se deja de preguntar.
        if (respuesta.redirected || respuesta.status === 401 || respuesta.status === 403
            || (respuesta.ok && tipo.indexOf('json') === -1)) {
          sinSesion = true;
          detener();
          return null;
        }
        // Un servicio caído (503) no corta el seguimiento: se reintenta en la próxima vuelta.
        return respuesta.ok ? respuesta.json() : null;
      })
      .then(function (estado) { if (estado) aplicar(estado); })
      .catch(function () { /* sin red: se reintenta en la próxima vuelta */ })
      .finally(function () { pidiendo = false; });
  }

  function arrancar() {
    if (temporizador === null && !sinSesion) temporizador = setInterval(pedir, cada);
  }

  function detener() {
    if (temporizador !== null) clearInterval(temporizador);
    temporizador = null;
  }

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      detener();
    } else {
      pedir();
      arrancar();
    }
  });
  pedir();
  arrancar();
})();
