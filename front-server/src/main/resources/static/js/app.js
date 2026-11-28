(function () {
  'use strict';

  // Botones y links que disparan algo que tarda: muestran un indicador mientras el
  // servidor responde. data-cargando trae el texto que se muestra en ese momento.
  const ocupados = [];
  function mostrarCargando(boton) {
    if (!boton || boton.getAttribute('aria-busy') === 'true') return;
    ocupados.push({ boton: boton, contenido: Array.prototype.slice.call(boton.childNodes) });
    boton.setAttribute('aria-busy', 'true');
    const girando = document.createElement('span');
    girando.className = 'girando';
    girando.setAttribute('aria-hidden', 'true');
    if (boton.dataset.cargando) {
      boton.replaceChildren(girando, document.createTextNode(' ' + boton.dataset.cargando));
    } else {
      boton.prepend(girando);
    }
  }

  const carga = document.createElement('div');
  carga.className = 'carga-pagina';
  carga.setAttribute('role', 'status');
  carga.innerHTML = '<span class="carga-barra" aria-hidden="true"></span><span class="sr-only"></span>';
  document.body.appendChild(carga);
  let esperaDeCarga = null;
  function indicarCarga(texto) {
    clearTimeout(esperaDeCarga);
    esperaDeCarga = setTimeout(function () {
      carga.dataset.visible = 'true';
      carga.lastChild.textContent = texto || 'Cargando…';
    }, 300);
  }
  function terminarCarga() {
    clearTimeout(esperaDeCarga);
    carga.dataset.visible = 'false';
    carga.lastChild.textContent = '';
    ocupados.splice(0).forEach(function (o) {
      o.boton.removeAttribute('aria-busy');
      o.boton.replaceChildren.apply(o.boton, o.contenido);
    });
  }
  window.addEventListener('pageshow', terminarCarga);

  const esDescarga = function (url) { return /\.csv$/i.test(url.pathname); };

  let confirmado = null;
  let dialogoDeConfirmacion = null;
  function pedirConfirmacion(boton, form) {
    if (!dialogoDeConfirmacion) {
      dialogoDeConfirmacion = document.createElement('dialog');
      dialogoDeConfirmacion.className = 'confirmar';
      dialogoDeConfirmacion.setAttribute('role', 'alertdialog');
      dialogoDeConfirmacion.setAttribute('aria-labelledby', 'confirmar-titulo');
      dialogoDeConfirmacion.setAttribute('aria-describedby', 'confirmar-texto');
      dialogoDeConfirmacion.innerHTML = '<h2 id="confirmar-titulo"></h2><p id="confirmar-texto"></p>'
        + '<div class="confirmar-acciones"><button type="button" class="btn-sm bs-ghost" data-respuesta="no">Cancelar</button>'
        + '<button type="button" class="btn-sm bs-coral" data-respuesta="si"></button></div>';
      document.body.appendChild(dialogoDeConfirmacion);
      dialogoDeConfirmacion.addEventListener('click', function (e) {
        if (e.target === dialogoDeConfirmacion) dialogoDeConfirmacion.close();
      });
      dialogoDeConfirmacion.addEventListener('keydown', function (e) {
        if (e.key !== 'Tab') return;
        const botones = dialogoDeConfirmacion.querySelectorAll('button');
        const primero = botones[0], ultimo = botones[botones.length - 1];
        if (e.shiftKey && document.activeElement === primero) {
          e.preventDefault();
          ultimo.focus();
        } else if (!e.shiftKey && document.activeElement === ultimo) {
          e.preventDefault();
          primero.focus();
        }
      });
    }
    const verbo = boton.textContent.trim();
    dialogoDeConfirmacion.querySelector('h2').textContent = '¿' + (boton.getAttribute('aria-label') || verbo) + '?';
    dialogoDeConfirmacion.querySelector('p').textContent = boton.dataset.confirmar;
    const si = dialogoDeConfirmacion.querySelector('[data-respuesta="si"]');
    const no = dialogoDeConfirmacion.querySelector('[data-respuesta="no"]');
    si.textContent = verbo;
    si.onclick = function () {
      dialogoDeConfirmacion.close();
      confirmado = boton;
      form.requestSubmit(boton);
    };
    no.onclick = function () { dialogoDeConfirmacion.close(); };
    dialogoDeConfirmacion.onclose = function () { if (confirmado !== boton) boton.focus(); };
    dialogoDeConfirmacion.showModal();
    no.focus();
  }

  document.addEventListener('submit', function (e) {
    const form = e.target;
    if (e.defaultPrevented || (form.target && form.target !== '_self')) return;
    const boton = e.submitter || form.querySelector('[type="submit"]')
        || (form.id && document.querySelector('[type="submit"][form="' + form.id + '"]'));
    if (boton && boton.getAttribute('aria-busy') === 'true') {
      e.preventDefault();
      return;
    }
    if (boton && boton.dataset.confirmar && confirmado !== boton) {
      e.preventDefault();
      pedirConfirmacion(boton, form);
      return;
    }
    confirmado = null;
    if (esDescarga(new URL(form.action, location.href))) return;
    mostrarCargando(boton);
    indicarCarga(boton && boton.dataset.cargando);
  });

  document.addEventListener('click', function (e) {
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    const filtro = e.target.closest('button[data-url]');
    if (filtro) {
      indicarCarga();
      return;
    }
    const a = e.target.closest('a[href]');
    if (!a || a.hasAttribute('download') || (a.target && a.target !== '_self') || a.origin !== location.origin) return;
    if (a.getAttribute('href').charAt(0) === '#' || esDescarga(a)) return;
    if (a.pathname === location.pathname && a.search === location.search && a.hash) return;
    if (a.dataset.cargando) mostrarCargando(a);
    indicarCarga(a.dataset.cargando);
  });

  const btnCopiar = document.getElementById('copy-tel');
  if (btnCopiar) {
    let t;
    btnCopiar.addEventListener('click', function () {
      const valor = btnCopiar.dataset.tel || '';
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(valor).catch(function () {});
      }
      btnCopiar.classList.add('copied');
      clearTimeout(t);
      t = setTimeout(function () { btnCopiar.classList.remove('copied'); }, 1800);
    });
  }

  document.querySelectorAll('.cb[role="checkbox"]').forEach(function (cb) {
    const campo = cb.dataset.campo ? document.getElementById(cb.dataset.campo) : null;
    function toggle() {
      const marcado = cb.getAttribute('aria-checked') !== 'true';
      cb.setAttribute('aria-checked', String(marcado));
      if (campo) campo.value = String(marcado);
    }
    cb.addEventListener('click', toggle);
    cb.addEventListener('keydown', function (e) {
      if (e.key === ' ' || e.key === 'Enter') { e.preventDefault(); toggle(); }
    });
  });

  const cont = document.getElementById('car-cards');
  if (cont) {
    const tarjetas = Array.prototype.slice.call(cont.querySelectorAll('.card'));
    const POR_PAGINA = 3;
    const paginas = Math.max(1, Math.ceil(tarjetas.length / POR_PAGINA));
    const dots = document.getElementById('car-dots');
    let pagina = 0;
    dots.hidden = paginas < 2;
    document.querySelector('.car-nav').hidden = paginas < 2;

    function render() {
      tarjetas.forEach(function (t, i) {
        t.hidden = Math.floor(i / POR_PAGINA) !== pagina;
      });

      dots.innerHTML = '';
      for (let i = 0; i < paginas; i++) {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = 'dot-b';
        b.setAttribute('aria-label', 'Ir al grupo ' + (i + 1) + ' de ' + paginas);
        b.setAttribute('aria-current', i === pagina ? 'true' : 'false');
        b.addEventListener('click', function () { pagina = i; render(); });
        dots.appendChild(b);
      }
    }

    document.getElementById('car-next').addEventListener('click', function () {
      pagina = (pagina + 1) % paginas; render();
    });
    document.getElementById('car-prev').addEventListener('click', function () {
      pagina = (pagina - 1 + paginas) % paginas; render();
    });

    render();
  }

  const formRegistro = document.getElementById('form-registro');
  if (formRegistro && document.getElementById('rol-donante')) {
    const rolDonante  = document.getElementById('rol-donante');
    const rolEntidad  = document.getElementById('rol-entidad');
    const tipoHumana  = document.getElementById('tipo-humana');
    const tipoJuridica = document.getElementById('tipo-juridica');
    const segPersona  = document.getElementById('seg-persona');

    const vista = function (nombre) { return document.querySelector('[data-vista="' + nombre + '"]'); };
    const bloqueHumana = vista('humana');
    const bloqueJuridica = vista('juridica');
    const bloqueEntidad = vista('entidad');
    const bloqueContacto = vista('donante');
    const bloqueReps = vista('representantes');

    const tituloDatos = document.getElementById('titulo-datos');
    const tituloContacto = document.getElementById('titulo-contacto');
    const hintContacto = document.getElementById('hint-contacto');
    const textoContacto = hintContacto.lastChild.textContent;
    const mediosDeDonante = formRegistro.querySelectorAll('[data-medio-donante]');
    const tituloReps = document.getElementById('titulo-reps');
    const hintReps = document.getElementById('hint-reps');
    const labelSubmit = document.getElementById('submit-label');
    const pasoContacto = document.querySelector('[data-step="contacto"]');
    const pasoReps = document.querySelector('[data-step="reps"]');
    const pasoAcceso = document.querySelector('[data-step="acceso"]');

    const campoRol = formRegistro.querySelector('input[name="rol"]');
    const campoTipo = formRegistro.querySelector('input[name="tipoPersona"]');
    let rol = (campoRol && campoRol.value) || 'donante';
    let tipo = (campoTipo && campoTipo.value) || 'humana';

    function mostrar(el, visible) { if (el) el.hidden = !visible; }

    function actualizar() {
      if (campoRol) campoRol.value = rol;
      if (campoTipo) campoTipo.value = tipo;
      const esEntidad = rol === 'entidad';
      const esHumana = !esEntidad && tipo === 'humana';
      const esJuridica = !esEntidad && tipo === 'juridica';

      rolDonante.setAttribute('aria-selected', String(!esEntidad));
      rolEntidad.setAttribute('aria-selected', String(esEntidad));

      segPersona.hidden = esEntidad;
      tipoHumana.setAttribute('aria-selected', String(esHumana));
      tipoJuridica.setAttribute('aria-selected', String(esJuridica));

      mostrar(bloqueHumana, esHumana);
      mostrar(bloqueJuridica, esJuridica);
      mostrar(bloqueEntidad, esEntidad);

      mostrar(bloqueContacto, true);
      mediosDeDonante.forEach(function (medio) { mostrar(medio, !esEntidad); });
      formRegistro.querySelectorAll('[data-dato-juridica]').forEach(function (campo) { mostrar(campo, !esEntidad); });
      tituloContacto.textContent = esEntidad ? 'Correo de contacto' : 'Medios de contacto';
      hintContacto.lastChild.textContent = esEntidad
        ? ' Es el correo de la persona representante titular: ahí van a llegar las notificaciones sobre las donaciones asignadas a la entidad.'
        : textoContacto;

      mostrar(bloqueReps, esJuridica || esEntidad);

      tituloDatos.textContent = esEntidad ? 'Datos de la entidad'
                              : esHumana  ? 'Información personal'
                                          : 'Datos de la organización';

      if (esEntidad) {
        tituloReps.textContent = 'Personas representantes designadas';
        hintReps.lastChild.textContent = ' Cada representante necesita su correo electrónico: ahí van a llegar las notificaciones sobre las donaciones asignadas a la entidad.';
        pasoContacto.textContent = '2';
        pasoReps.textContent = '3';
        if (pasoAcceso) pasoAcceso.textContent = '4';
      } else if (esJuridica) {
        tituloReps.textContent = 'Personas representantes';
        hintReps.lastChild.textContent = ' Son quienes van a poder operar en nombre de la organización. De cada una cargá el nombre, el apellido y el correo electrónico.';
        pasoReps.textContent = '3';
        if (pasoAcceso) pasoAcceso.textContent = '4';
      } else {
        if (pasoAcceso) pasoAcceso.textContent = '3';
      }

      labelSubmit.textContent = formRegistro.dataset.modo === 'perfil'
        ? (esEntidad ? 'Sumar perfil de entidad' : 'Sumar perfil de donante')
        : (esEntidad ? 'Registrar entidad' : 'Registrar donante');
    }

    rolDonante.addEventListener('click', function () { rol = 'donante'; actualizar(); });
    rolEntidad.addEventListener('click', function () { rol = 'entidad'; actualizar(); });
    tipoHumana.addEventListener('click', function () { tipo = 'humana'; actualizar(); });
    tipoJuridica.addEventListener('click', function () { tipo = 'juridica'; actualizar(); });

    const listaReps = document.getElementById('lista-reps');
    const addRep = document.getElementById('add-rep');
    if (listaReps && addRep) {
      let nRep = Number(listaReps.dataset.siguiente || 0);

      function conectarQuitar(fila) {
        const x = fila.querySelector('.x');
        if (!x) return;
        x.addEventListener('click', function () {
          const error = fila.nextElementSibling;
          if (error && error.classList.contains('f-error')) error.remove();
          fila.remove();
        });
      }

      addRep.addEventListener('click', function () {
        const n = nRep++;
        const campo = function (dato, etiqueta, tipo, ayuda, soloJuridica) {
          return '<label class="sr-only" for="rep-' + dato + '-' + n + '">' + etiqueta + '</label>' +
            '<input id="rep-' + dato + '-' + n + '" name="representantes[' + n + '].' + dato + '" type="' + tipo + '"' +
            ' placeholder="' + ayuda + '" autocomplete="off"' + (soloJuridica ? ' data-dato-juridica' + (rol === 'entidad' ? ' hidden' : '') : '') + '>';
        };
        const fila = document.createElement('div');
        fila.className = 'rep rep-nuevo';
        fila.innerHTML =
          '<span class="av" aria-hidden="true">+</span>' +
          '<span class="campos-rep">' +
            campo('nombre', 'Nombre del representante', 'text', 'Nombre', true) +
            campo('apellido', 'Apellido del representante', 'text', 'Apellido', true) +
            campo('email', 'Correo del representante', 'email', 'Correo electrónico', false) +
          '</span>' +
          '<button type="button" class="x" aria-label="Quitar este representante">' +
            '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" aria-hidden="true"><path d="M6 6 L18 18 M18 6 L6 18"/></svg>' +
          '</button>';
        listaReps.appendChild(fila);
        conectarQuitar(fila);
        fila.querySelector('input:not([hidden])').focus();
      });

      listaReps.querySelectorAll('.rep').forEach(conectarQuitar);
    }

    const prefs = document.querySelectorAll('.pref[data-pref]');
    const campoPredeterminado = document.getElementById('medio-predeterminado');
    prefs.forEach(function (p) {
      p.addEventListener('click', function () {
        prefs.forEach(function (o) { o.setAttribute('aria-checked', String(o === p)); });
        if (campoPredeterminado) campoPredeterminado.value = p.dataset.pref;
      });
    });

    const params = new URLSearchParams(window.location.search);
    if (params.get('rol') === 'entidad') rol = 'entidad';
    actualizar();
  }

  const dropdowns = [];
  function registrarDropdown(idBoton, idPanel) {
    const boton = document.getElementById(idBoton);
    const panel = document.getElementById(idPanel);
    if (!boton || !panel) return null;
    const d = { boton: boton, panel: panel };
    function abrir(v) {
      d.panel.dataset.open = String(v);
      d.boton.setAttribute('aria-expanded', String(v));
    }
    d.cerrar = function () { abrir(false); };
    boton.addEventListener('click', function (e) {
      e.stopPropagation();
      const abierto = panel.dataset.open === 'true';
      dropdowns.forEach(function (o) { o.cerrar(); });
      abrir(!abierto);
    });
    panel.addEventListener('click', function (e) { e.stopPropagation(); });
    dropdowns.push(d);
    return d;
  }

  let ddPerfiles = null;
  function registrarDropdownsDelHeader() {
    ddPerfiles = registrarDropdown('btn-perfil', 'dd-perfiles') || ddPerfiles;
    registrarDropdown('btn-notis', 'dd-notis');
    registrarDropdown('btn-cuenta', 'dd-cuenta');
  }
  registrarDropdownsDelHeader();

  if (true) {
    document.addEventListener('click', function () { dropdowns.forEach(function (d) { d.cerrar(); }); });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') {
        dropdowns.forEach(function (d) {
          if (d.panel.dataset.open === 'true') { d.cerrar(); d.boton.focus(); }
        });
      }
    });
  }

  const navPublico = document.querySelector('.hdr nav[aria-label="Navegación principal"] ul');
  const esPantallaAuth = document.body.classList.contains('page-form');

  if (navPublico && !esPantallaAuth && !document.getElementById('btn-menu')) {
    const enlaces = Array.prototype.slice.call(navPublico.querySelectorAll('a.hide-sm'));
    if (enlaces.length) {
      const li = document.createElement('li');
      li.className = 'menu-wrap dd-wrap';
      li.innerHTML =
        '<button type="button" class="icon-btn menu-btn" id="btn-menu" aria-expanded="false" aria-haspopup="menu" aria-controls="dd-menu" aria-label="Abrir el menú de secciones">' +
          '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" aria-hidden="true"><path d="M4 7 h16"/><path d="M4 12 h16"/><path d="M4 17 h16"/></svg>' +
        '</button>' +
        '<div class="dd menu-dd" id="dd-menu" data-open="false" role="menu" aria-label="Secciones del sitio">' +
          '<div class="wrap menu-in">' +
            '<p class="dd-title">Secciones</p>' +
            enlaces.map(function (a) {
              const actual = a.getAttribute('aria-current') ? ' aria-current="page"' : '';
              return '<a class="dd-item" href="' + a.getAttribute('href') + '" role="menuitem"' + actual + '>' +
                     a.textContent.trim() + '</a>';
            }).join('') +
          '</div>' +
        '</div>';
      navPublico.insertBefore(li, navPublico.firstChild);
      registrarDropdown('btn-menu', 'dd-menu');
    }
  }

  (function precargarAlApuntar() {
    const ahorroDatos = navigator.connection && (navigator.connection.saveData ||
      /2g/.test(navigator.connection.effectiveType || ''));
    if (ahorroDatos) return;

    const yaPedidas = new Set([location.pathname]);

    function precargar(href) {
      const ruta = href.split('?')[0].split('#')[0];
      if (!ruta.startsWith('/') || ruta === '' || yaPedidas.has(ruta)) return;
      yaPedidas.add(ruta);
      const link = document.createElement('link');
      link.rel = 'prefetch';
      link.href = ruta;
      link.as = 'document';
      document.head.appendChild(link);
    }

    document.addEventListener('mouseover', function (e) {
      const a = e.target.closest('a[href]');
      if (a && a.origin === location.origin) precargar(a.getAttribute('href'));
    }, { passive: true });

    document.addEventListener('touchstart', function (e) {
      const a = e.target.closest('a[href]');
      if (a && a.origin === location.origin) precargar(a.getAttribute('href'));
    }, { passive: true });
  })();

  const pwToggle = document.getElementById('pw-toggle');
  if (pwToggle) {
    const input = document.getElementById('login-pw');
    pwToggle.addEventListener('click', function () {
      const oculta = input.type === 'password';
      input.type = oculta ? 'text' : 'password';
      pwToggle.setAttribute('aria-pressed', String(oculta));
      pwToggle.setAttribute('aria-label', oculta ? 'Ocultar contraseña' : 'Mostrar contraseña');
    });
  }

  const dialogos = document.querySelectorAll('.modal-fondo');
  if (dialogos.length) {
    const FOCO = 'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

    function visibles(dlg) {
      return Array.prototype.slice.call(dlg.querySelectorAll(FOCO))
        .filter(function (el) { return el.offsetWidth > 0 || el.offsetHeight > 0; });
    }

    dialogos.forEach(function (dlg) {
      new MutationObserver(function () {
        if (dlg.dataset.open !== 'true') return;
        setTimeout(function () {
          if (dlg.contains(document.activeElement)) return;
          const f = visibles(dlg);
          if (f.length) f[0].focus();
        }, 20);
      }).observe(dlg, { attributes: true, attributeFilter: ['data-open'] });
    });

    document.addEventListener('keydown', function (e) {
      if (e.key !== 'Tab') return;
      const abierto = document.querySelector('.modal-fondo[data-open="true"]');
      if (!abierto) return;
      const f = visibles(abierto);
      if (!f.length) return;
      const primero = f[0], ultimo = f[f.length - 1];
      if (!abierto.contains(document.activeElement)) {
        e.preventDefault();
        (e.shiftKey ? ultimo : primero).focus();
      } else if (e.shiftKey && document.activeElement === primero) {
        e.preventDefault(); ultimo.focus();
      } else if (!e.shiftKey && document.activeElement === ultimo) {
        e.preventDefault(); primero.focus();
      }
    });
  }

  document.querySelectorAll('[data-reintentar]').forEach(function (boton) {
    boton.addEventListener('click', function () { window.location.reload(); });
  });

  document.querySelectorAll('.flash').forEach(function (aviso) {
    const cerrar = function () { aviso.remove(); };
    const x = aviso.querySelector('.flash-x');
    if (x) x.addEventListener('click', cerrar);
    if (aviso.classList.contains('flash-error') || aviso.classList.contains('flash-no-disponible')) return;
    let espera = setTimeout(cerrar, 5000);
    const pausar = function () { clearTimeout(espera); };
    const seguir = function () {
      if (aviso.matches(':hover') || aviso.contains(document.activeElement)) return;
      clearTimeout(espera);
      espera = setTimeout(cerrar, 3000);
    };
    aviso.addEventListener('mouseenter', pausar);
    aviso.addEventListener('focusin', pausar);
    aviso.addEventListener('mouseleave', seguir);
    aviso.addEventListener('focusout', seguir);
  });

  document.querySelectorAll('.modal-fondo[data-cerrar-a]').forEach(function (modal) {
    const volver = function () { window.location.href = modal.dataset.cerrarA; };
    document.body.style.overflow = 'hidden';
    modal.addEventListener('click', function (e) { if (e.target === modal) volver(); });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape') volver(); });
    const primerCampo = modal.querySelector('input:not([type="hidden"]):not([disabled]), select');
    if (primerCampo) primerCampo.focus();
  });

  const modalPerfil = document.getElementById('modal-perfil');
  const abrirPerfil = document.getElementById('editar-datos');
  if (modalPerfil && abrirPerfil) {
    function cerrarPerfil() {
      modalPerfil.dataset.open = 'false';
      document.body.style.overflow = '';
      abrirPerfil.focus();
    }
    abrirPerfil.addEventListener('click', function () {
      modalPerfil.dataset.open = 'true';
      document.body.style.overflow = 'hidden';
    });
    modalPerfil.querySelectorAll('[data-cerrar-modal]').forEach(function (b) { b.addEventListener('click', cerrarPerfil); });
    modalPerfil.addEventListener('click', function (e) { if (e.target === modalPerfil) cerrarPerfil(); });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && modalPerfil.dataset.open === 'true') cerrarPerfil();
    });
    if (modalPerfil.dataset.open === 'true') document.body.style.overflow = 'hidden';
  }

  const conLeyenda = new Set();
  document.querySelectorAll('.req').forEach(function (marca) {
    const zona = marca.closest('.modal, .fcard, main');
    if (!zona || conLeyenda.has(zona)) return;
    conLeyenda.add(zona);
    const leyenda = document.createElement('p');
    leyenda.className = 'hint hint-encabezado leyenda-obligatorios';
    leyenda.innerHTML = 'Los campos marcados con <span class="req" aria-hidden="true">*</span> son obligatorios.';
    const cuerpo = zona.querySelector('.modal-b, .fbody, .login-body');
    const encabezado = zona.querySelector(':scope > .page-head');
    const pestanias = cuerpo && cuerpo.querySelector(':scope > [role="tablist"]');
    if (pestanias) pestanias.after(leyenda);
    else if (cuerpo) cuerpo.prepend(leyenda);
    else if (encabezado) encabezado.after(leyenda);
    else zona.prepend(leyenda);
  });

  let primerCampoConError = null;
  document.querySelectorAll('.f-error').forEach(function (error, i) {
    if (!error.textContent.trim()) return;
    const CAMPO = 'input:not([type="hidden"]), select, textarea, [role="checkbox"]';
    const contenedor = error.closest('.f');
    const previo = error.previousElementSibling;
    const campo = (contenedor && contenedor.querySelector(CAMPO))
        || (previo && (previo.matches(CAMPO) ? previo : previo.querySelector(CAMPO)));
    if (!campo) return;
    if (!error.id) error.id = 'error-' + (campo.id || i);
    campo.setAttribute('aria-invalid', 'true');
    const descripcion = campo.getAttribute('aria-describedby');
    if (!descripcion || descripcion.split(' ').indexOf(error.id) === -1) {
      campo.setAttribute('aria-describedby', descripcion ? descripcion + ' ' + error.id : error.id);
    }
    if (!primerCampoConError && !campo.closest('[hidden]')) primerCampoConError = campo;
  });
  if (primerCampoConError) primerCampoConError.focus();

  document.querySelectorAll('.tabla-scroll, .gr-scroll').forEach(function (caja) {
    if (caja.querySelector('a[href], button, input, select, textarea, [tabindex="0"]')) return;
    const box = caja.closest('.box, .algoritmo, section');
    const titulo = box && box.querySelector('h2, h3');
    caja.setAttribute('tabindex', '0');
    caja.setAttribute('role', 'region');
    caja.setAttribute('aria-label', titulo ? titulo.textContent.trim() : 'Tabla');
  });

  document.querySelectorAll('.ver-detalle-fila').forEach(function (btn) {
    const detalle = document.getElementById(btn.getAttribute('aria-controls'));
    if (!detalle) return;
    btn.addEventListener('click', function () {
      const abrir = btn.getAttribute('aria-expanded') !== 'true';
      detalle.hidden = !abrir;
      btn.setAttribute('aria-expanded', String(abrir));
      btn.textContent = abrir ? 'Ocultar detalle' : 'Ver detalle';
    });
  });

  let localidadesPorProvincia = null;
  document.querySelectorAll('select[data-localidades]').forEach(function (provincia) {
    const localidad = document.getElementById(provincia.dataset.localidades);
    if (!localidad) return;
    const indicacion = localidad.options[0];

    function indicar() {
      indicacion.textContent = provincia.value ? 'Elegí la localidad' : 'Elegí primero la provincia';
    }

    provincia.addEventListener('change', function () {
      const elegida = provincia.value;
      while (localidad.options.length > 1) localidad.remove(1);
      localidad.value = '';
      indicar();
      if (!elegida) return;
      if (!localidadesPorProvincia) {
        localidadesPorProvincia = fetch(provincia.dataset.url).then(function (r) { return r.json(); });
      }
      indicacion.textContent = 'Cargando las localidades…';
      localidad.setAttribute('aria-busy', 'true');
      localidadesPorProvincia.then(function (porProvincia) {
        if (provincia.value !== elegida) return;
        (porProvincia[elegida] || []).forEach(function (nombre) {
          localidad.add(new Option(nombre, nombre));
        });
        indicar();
      }).catch(function () {
        localidadesPorProvincia = null;
        indicacion.textContent = 'No pudimos cargar las localidades. Elegí la provincia de nuevo.';
      }).finally(function () {
        localidad.removeAttribute('aria-busy');
      });
    });

    indicar();
  });
})();
