(function () {
  'use strict';

  function alternar(cbx, valor) {
    const nuevo = typeof valor === 'boolean' ? valor : cbx.getAttribute('aria-checked') !== 'true';
    cbx.setAttribute('aria-checked', String(nuevo));
    return nuevo;
  }
  document.querySelectorAll('.cbx').forEach(function (cbx) {
    cbx.addEventListener('keydown', function (e) {
      if (e.key === ' ' || e.key === 'Enter') { e.preventDefault(); cbx.click(); }
    });
  });

  document.querySelectorAll('.chips[role="group"]').forEach(function (grupo) {
    if (grupo.getAttribute('aria-label') === 'Filtrar flota') return;
    const unico = false;
    grupo.querySelectorAll('button.chip').forEach(function (chip) {
      chip.addEventListener('click', function () {
        if (unico) {
          grupo.querySelectorAll('.chip').forEach(function (o) { o.setAttribute('aria-pressed', String(o === chip)); });
        } else {
          chip.setAttribute('aria-pressed', chip.getAttribute('aria-pressed') === 'true' ? 'false' : 'true');
        }
      });
    });
  });

  // Recepción de un lote: una fila por bien. Cada fila filtra sus subcategorías y pregunta
  // el estado (durable) o el vencimiento (perecedero) según la subcategoría elegida.
  const listaBienes = document.getElementById('bienes');
  if (listaBienes) {
    const plantilla = document.getElementById('plantilla-bien');
    const ATRIBUTOS = ['id', 'name', 'for', 'aria-labelledby', 'aria-describedby'];

    function iniciarFila(fila) {
      const selCat = fila.querySelector('.bien-categoria');
      const selSub = fila.querySelector('.bien-subcategoria');
      const grupos = selSub.querySelectorAll('optgroup');

      function mostrarCamposDeLaCondicion() {
        const elegida = selSub.selectedOptions[0];
        const condicion = elegida ? elegida.dataset.condicion : '';
        fila.querySelectorAll('[data-para]').forEach(function (campo) {
          const aplica = campo.dataset.para === condicion;
          campo.hidden = !aplica;
          campo.querySelectorAll('input').forEach(function (i) { i.disabled = !aplica; });
        });
      }

      function mostrarSubcategorias() {
        const cat = selCat.value;
        grupos.forEach(function (g) {
          g.hidden = g.label !== cat;
          g.disabled = g.label !== cat;
        });
        selSub.disabled = !cat;
        const elegida = selSub.selectedOptions[0];
        if (elegida && elegida.parentNode.label !== cat) selSub.value = '';
        mostrarCamposDeLaCondicion();
      }

      selCat.addEventListener('change', mostrarSubcategorias);
      selSub.addEventListener('change', mostrarCamposDeLaCondicion);

      fila.querySelectorAll('.estado-bien').forEach(function (b) {
        b.addEventListener('click', function () {
          fila.querySelectorAll('.estado-bien').forEach(function (o) { o.setAttribute('aria-checked', String(o === b)); });
          fila.querySelector('.bien-estado').value = b.dataset.estado;
        });
      });

      fila.querySelector('.quitar-bien').addEventListener('click', function () {
        const siguiente = fila.nextElementSibling || fila.previousElementSibling;
        fila.remove();
        numerar();
        if (siguiente) siguiente.querySelector('.bien-categoria').focus();
      });

      mostrarSubcategorias();
    }

    // Spring arma la lista por posición (bienes[0], bienes[1]…): al quitar una fila del
    // medio se renumeran las que siguen para que no queden huecos.
    function numerar() {
      const filas = listaBienes.querySelectorAll('.bien-fila');
      filas.forEach(function (fila, n) {
        fila.querySelector('.bien-numero').textContent = n + 1;
        fila.querySelectorAll('*').forEach(function (el) {
          ATRIBUTOS.forEach(function (atributo) {
            const valor = el.getAttribute(atributo);
            if (valor) {
              el.setAttribute(atributo, valor.replace(/\bb\d+-/g, 'b' + n + '-').replace(/bienes\[\d+\]/g, 'bienes[' + n + ']'));
            }
          });
        });
        const quitar = fila.querySelector('.quitar-bien');
        quitar.hidden = filas.length === 1;
        quitar.setAttribute('aria-label', 'Quitar el bien ' + (n + 1));
      });
    }

    document.getElementById('agregar-bien').addEventListener('click', function () {
      const n = listaBienes.querySelectorAll('.bien-fila').length;
      const contenedor = document.createElement('div');
      contenedor.innerHTML = plantilla.innerHTML.replace(/IDX/g, n).trim();
      const fila = contenedor.firstElementChild;
      listaBienes.appendChild(fila);
      iniciarFila(fila);
      if (window.iniciarZonaDeFotos) fila.querySelectorAll('.zona-fotos').forEach(window.iniciarZonaDeFotos);
      numerar();
      fila.querySelector('.bien-categoria').focus();
    });

    listaBienes.querySelectorAll('.bien-fila').forEach(iniciarFila);
    numerar();
  }

  const tbodyInv = document.getElementById('tbody-inv');
  if (tbodyInv) {
    const checkTodos = document.getElementById('check-todos');
    const cuentaSel = document.getElementById('cuenta-sel');
    const selectEstado = document.getElementById('nuevo-estado');
    const btnAplicar = document.getElementById('btn-aplicar-estado');
    const filas = Array.prototype.slice.call(tbodyInv.querySelectorAll('.fila-check'));

    function refrescar() {
      const n = filas.filter(function (c) { return c.getAttribute('aria-checked') === 'true'; }).length;
      cuentaSel.textContent = n === 0 ? 'Ninguna donación seleccionada'
                            : n === 1 ? '1 donación seleccionada'
                                      : n + ' donaciones seleccionadas';
      btnAplicar.disabled = n === 0 || selectEstado.value === '';
      checkTodos.setAttribute('aria-checked', String(n === filas.length && n > 0));
    }

    filas.forEach(function (c) {
      c.addEventListener('click', function () { alternar(c); refrescar(); });
    });
    checkTodos.addEventListener('click', function () {
      const todos = alternar(checkTodos);
      filas.forEach(function (c) { c.setAttribute('aria-checked', String(todos)); });
      refrescar();
    });
    selectEstado.addEventListener('change', refrescar);

    const formEstado = document.getElementById('form-estado');
    if (formEstado) formEstado.addEventListener('submit', function () {
      formEstado.querySelectorAll('input[name="donacionIds"]').forEach(function (i) { i.remove(); });
      filas.forEach(function (c) {
        if (c.getAttribute('aria-checked') !== 'true') return;
        const id = document.createElement('input');
        id.type = 'hidden';
        id.name = 'donacionIds';
        id.value = c.dataset.id;
        formEstado.appendChild(id);
      });
    });

    refrescar();

    const modalDonacion = document.getElementById('modal-donacion');
    if (modalDonacion) {
      const titulo = document.getElementById('modal-donacion-titulo');
      const cuerpo = document.getElementById('modal-donacion-cuerpo');
      let filaAbierta = null;

      function abrirDetalle(fila) {
        const detalle = document.getElementById(fila.dataset.detalle);
        if (!detalle) return;
        filaAbierta = fila;
        titulo.textContent = detalle.dataset.titulo;
        cuerpo.replaceChildren(detalle.content.cloneNode(true));
        modalDonacion.dataset.open = 'true';
        document.body.style.overflow = 'hidden';
      }
      function cerrarDetalle() {
        modalDonacion.dataset.open = 'false';
        document.body.style.overflow = '';
        if (filaAbierta) filaAbierta.querySelector('.ver-donacion').focus();
      }

      tbodyInv.addEventListener('click', function (e) {
        const fila = e.target.closest('.fila-donacion');
        if (fila && !e.target.closest('.fila-check')) abrirDetalle(fila);
      });
      modalDonacion.querySelectorAll('[data-cerrar-modal]').forEach(function (b) { b.addEventListener('click', cerrarDetalle); });
      modalDonacion.addEventListener('click', function (e) { if (e.target === modalDonacion) cerrarDetalle(); });
      document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && modalDonacion.dataset.open === 'true') cerrarDetalle();
      });
    }

    const fBuscar = document.getElementById('buscar-inv');
    const fTipo   = document.getElementById('fi-tipo');
    const fEstado = document.getElementById('fi-estado');
    const fUbic   = document.getElementById('fi-ubic');
    const fDesde  = document.getElementById('fi-desde');
    const fHasta  = document.getElementById('fi-hasta');
    const cuentaInv = document.getElementById('cuenta-inv');
    const sinInv    = document.getElementById('sin-inv');
    const tablaInv  = tbodyInv.closest('.tabla-scroll');

    if (fTipo && fEstado) {
      const trs = Array.prototype.slice.call(tbodyInv.querySelectorAll('tr'));
      const elegido = function (sel) {
        return sel.selectedIndex > 0 ? sel.options[sel.selectedIndex].textContent.trim() : '';
      };

      function filtrarInv() {
        const q = (fBuscar ? fBuscar.value : '').trim().toLowerCase();
        const tipo = elegido(fTipo), estado = elegido(fEstado);
        const ubic = (fUbic ? fUbic.value : '').trim().toLowerCase();
        const desde = fDesde ? fDesde.value : '', hasta = fHasta ? fHasta.value : '';
        let visibles = 0;

        trs.forEach(function (tr) {
          const pasa =
            (!q || tr.textContent.toLowerCase().indexOf(q) !== -1) &&
            (!tipo || tr.dataset.tipo === tipo) &&
            (!estado || tr.dataset.estado === estado) &&
            (!ubic || (tr.dataset.ubic || '').toLowerCase().indexOf(ubic) !== -1) &&
            (!desde || tr.dataset.fecha >= desde) &&
            (!hasta || tr.dataset.fecha <= hasta);
          tr.hidden = !pasa;
          if (pasa) visibles++;
          if (!pasa) {
            const c = tr.querySelector('.fila-check');
            if (c) c.setAttribute('aria-checked', 'false');
          }
        });

        if (cuentaInv) {
          cuentaInv.textContent = visibles === 1 ? '1 donación en esta página'
                                                 : visibles + ' donaciones en esta página';
        }
        if (sinInv) sinInv.hidden = visibles !== 0;
        if (tablaInv) tablaInv.hidden = visibles === 0;
        refrescar();
      }

      [fTipo, fEstado, fDesde, fHasta].forEach(function (c) { if (c) c.addEventListener('change', filtrarInv); });
      [fBuscar, fUbic].forEach(function (c) { if (c) c.addEventListener('input', filtrarInv); });
      filtrarInv();
    }
  }

  const modal = document.getElementById('modal-asignacion');
  if (modal) {
    let ultimoFoco = null;

    function abrirModal(datos) {
      document.getElementById('m-id').textContent = datos.id;
      document.getElementById('m-tipo').textContent = datos.tipo;
      document.getElementById('m-desc').textContent = datos.desc;
      document.getElementById('m-donante').textContent = datos.donante;
      document.getElementById('m-fecha').textContent = datos.fecha;
      document.getElementById('modal-titulo').textContent = 'Asignar donación ' + datos.id;
      modal.dataset.open = 'true';
      document.body.style.overflow = 'hidden';
      modal.querySelector('.cerrar').focus();
    }
    function cerrarModal() {
      modal.dataset.open = 'false';
      document.body.style.overflow = '';
      if (ultimoFoco) ultimoFoco.focus();
    }

    let filaAsignando = null;

    document.querySelectorAll('.abrir-asignacion').forEach(function (b) {
      b.addEventListener('click', function () {
        ultimoFoco = b;
        filaAsignando = b.closest('tr');
        abrirModal(b.dataset);
      });
    });

    const btnConfirmarAsig = [...modal.querySelectorAll('.modal-f button')]
      .find(function (b) { return /confirmar/i.test(b.textContent); });
    if (btnConfirmarAsig && !btnConfirmarAsig.form) {
      btnConfirmarAsig.addEventListener('click', function () {
        const elegida = modal.querySelector('.elegir-entidad[aria-checked="true"]');
        const entidad = elegida ? (elegida.dataset.entidad || '') : '';
        if (filaAsignando) {
          filaAsignando.remove();
          const cuerpo = document.querySelector('.tabla tbody');
          const quedan = cuerpo ? cuerpo.querySelectorAll('tr').length : 0;
          const aviso = document.getElementById('cuenta-pendientes');
          if (aviso) {
            aviso.textContent = quedan === 0 ? 'Ninguna pendiente'
                              : quedan === 1 ? '1 pendiente' : quedan + ' pendientes';
            aviso.className = quedan === 0 ? 'pill p-ok' : 'pill p-warn';
          }
          const vacio = document.getElementById('sin-pendientes');
          if (vacio && quedan === 0) {
            vacio.hidden = false;
            const tabla = cuerpo.closest('.tabla-scroll');
            if (tabla) tabla.hidden = true;
          }
        }
        filaAsignando = null;
        cerrarModal();
        if (entidad) console.info('Asignada a ' + entidad);
      });
    }
    modal.querySelectorAll('[data-cerrar-modal]').forEach(function (b) {
      b.addEventListener('click', cerrarModal);
    });
    modal.addEventListener('click', function (e) { if (e.target === modal) cerrarModal(); });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && modal.dataset.open === 'true') cerrarModal();
    });

    const entidadFinal = document.getElementById('entidad-final');
    const necesidadElegida = document.getElementById('necesidad-elegida');
    modal.querySelectorAll('.elegir-entidad').forEach(function (r) {
      r.addEventListener('click', function () {
        modal.querySelectorAll('.elegir-entidad').forEach(function (o) {
          o.setAttribute('aria-checked', String(o === r));
          o.closest('tr').classList.toggle('elegida', o === r);
        });
        entidadFinal.textContent = r.dataset.entidad;
        if (necesidadElegida && r.dataset.necesidad) necesidadElegida.value = r.dataset.necesidad;
      });
    });

    if (modal.dataset.open === 'true') document.body.style.overflow = 'hidden';
  }

  const buscarDonante = document.getElementById('buscar-donante');
  if (buscarDonante) {
    const resultados = document.getElementById('resultados-donante');
    const elegido = document.getElementById('donante-elegido');
    const campoId = document.getElementById('donante-id');
    const buscador = buscarDonante.closest('.buscador');
    let espera = null;
    let ultimoPedido = 0;

    function elegir(donante) {
      campoId.value = donante.id;
      document.getElementById('de-nombre').textContent = donante.nombre;
      document.getElementById('de-doc').textContent = donante.identificacion;
      document.getElementById('de-ini').textContent = donante.iniciales;
      elegido.hidden = false;
      resultados.hidden = true;
      buscador.hidden = true;
    }

    function aviso(texto, cargando) {
      const p = document.createElement('p');
      p.className = 'resultado';
      p.textContent = texto;
      if (cargando) {
        const girando = document.createElement('span');
        girando.className = 'girando';
        girando.setAttribute('aria-hidden', 'true');
        p.prepend(girando);
      }
      resultados.replaceChildren(p);
      resultados.hidden = false;
    }

    function mostrar(respuesta, texto) {
      const lista = respuesta.donantes;
      if (!lista.length) {
        aviso('No encontramos a nadie con «' + texto + '». Si no está registrada, creala acá abajo.');
        return;
      }
      resultados.replaceChildren();
      if (respuesta.coincidencias > lista.length) {
        const mas = document.createElement('p');
        mas.className = 'resultado';
        mas.textContent = 'Hay ' + respuesta.coincidencias + ' personas que coinciden con «' + texto + '» y se muestran las primeras '
          + lista.length + '. Sumá el DNI o el correo para encontrar a una en particular.';
        resultados.appendChild(mas);
      }
      lista.forEach(function (donante) {
        const boton = document.createElement('button');
        boton.type = 'button';
        boton.className = 'resultado';
        const av = document.createElement('span');
        av.className = 'av';
        av.setAttribute('aria-hidden', 'true');
        av.textContent = donante.iniciales;
        const datos = document.createElement('span');
        const nombre = document.createElement('b');
        nombre.textContent = donante.nombre;
        const doc = document.createElement('span');
        doc.textContent = donante.identificacion;
        datos.append(nombre, doc);
        const accion = document.createElement('span');
        accion.className = 'elegir';
        accion.textContent = 'Seleccionar';
        boton.append(av, datos, accion);
        boton.addEventListener('click', function () { elegir(donante); });
        resultados.appendChild(boton);
      });
      resultados.hidden = false;
    }

    buscarDonante.addEventListener('input', function () {
      clearTimeout(espera);
      const texto = buscarDonante.value.trim();
      if (texto.length < 2) {
        resultados.hidden = true;
        return;
      }
      espera = setTimeout(function () {
        const pedido = ++ultimoPedido;
        aviso('Buscando…', true);
        fetch(buscarDonante.dataset.url + '?texto=' + encodeURIComponent(texto), {
          credentials: 'same-origin',
          headers: { 'Accept': 'application/json' }
        }).then(function (r) {
          if (!r.ok) throw new Error(String(r.status));
          return r.json();
        }).then(function (respuesta) {
          if (pedido === ultimoPedido) mostrar(respuesta, texto);
        }).catch(function () {
          if (pedido === ultimoPedido) aviso('No pudimos buscar en este momento. Probá de nuevo en unos segundos.');
        });
      }, 250);
    });

    document.getElementById('quitar-donante').addEventListener('click', function () {
      campoId.value = '';
      elegido.hidden = true;
      buscador.hidden = false;
      buscarDonante.value = '';
      buscarDonante.focus();
    });
  }

  const altaHumana = document.getElementById('alta-humana');
  if (altaHumana) {
    const altaJuridica = document.getElementById('alta-juridica');
    const altaTipo = document.getElementById('alta-tipo');
    const bloqueH = document.querySelector('[data-alta="humana"]');
    const bloqueJ = document.querySelector('[data-alta="juridica"]');
    function elegirTipo(esHumana) {
      altaHumana.setAttribute('aria-selected', String(esHumana));
      altaJuridica.setAttribute('aria-selected', String(!esHumana));
      bloqueH.hidden = !esHumana;
      bloqueJ.hidden = esHumana;
      if (altaTipo) altaTipo.value = esHumana ? 'humana' : 'juridica';
    }
    altaHumana.addEventListener('click', function () { elegirTipo(true); });
    altaJuridica.addEventListener('click', function () { elegirTipo(false); });
  }

  const flota = document.getElementById('flota');
  if (flota) {
    const tarjetas = Array.prototype.slice.call(flota.querySelectorAll('.camion'));
    const buscar = document.getElementById('buscar-camion');
    const cuenta = document.getElementById('cuenta-flota');
    const vacio = document.getElementById('sin-camiones');
    let estado = '';

    function actualizarFlota() {
      const q = buscar.value.trim().toLowerCase();
      let visibles = 0;
      tarjetas.forEach(function (t) {
        const okEstado = estado === '' || t.dataset.estado === estado;
        const okTexto = q === '' || (t.dataset.busca || '').toLowerCase().indexOf(q) !== -1;
        t.hidden = !(okEstado && okTexto);
        if (!t.hidden) visibles++;
      });
      cuenta.textContent = visibles === 1 ? '1 camión' : visibles + ' camiones';
      vacio.hidden = visibles > 0;
      flota.hidden = visibles === 0;
    }

    document.querySelectorAll('.filtro-flota').forEach(function (chip) {
      chip.addEventListener('click', function () {
        document.querySelectorAll('.filtro-flota').forEach(function (o) {
          o.setAttribute('aria-pressed', String(o === chip));
        });
        estado = chip.dataset.estado;
        actualizarFlota();
      });
    });
    buscar.addEventListener('input', actualizarFlota);
    actualizarFlota();
  }

  const dropzone = document.getElementById('dropzone');
  if (dropzone) {
    const input = document.getElementById('archivo-csv');
    const form = document.getElementById('form-importar');

    function avisar(texto) {
      let aviso = document.getElementById('aviso-archivo');
      if (!aviso) {
        aviso = document.createElement('p');
        aviso.id = 'aviso-archivo';
        aviso.className = 'aviso aviso-error';
        aviso.setAttribute('role', 'alert');
        dropzone.parentNode.insertBefore(aviso, dropzone);
      }
      aviso.textContent = texto;
    }

    function enviar(archivos) {
      if (!archivos || !archivos.length) return;
      if (!/\.csv$/i.test(archivos[0].name)) {
        avisar('El archivo tiene que ser un CSV.');
        input.value = '';
        return;
      }
      if (archivos[0].size > 10 * 1024 * 1024) {
        avisar('El archivo es demasiado grande (máximo 10 MB).');
        input.value = '';
        return;
      }
      if (input.files !== archivos) input.files = archivos;
      form.requestSubmit();
    }

    ['dragenter', 'dragover'].forEach(function (ev) {
      dropzone.addEventListener(ev, function (e) { e.preventDefault(); dropzone.classList.add('activo'); });
    });
    ['dragleave', 'drop'].forEach(function (ev) {
      dropzone.addEventListener(ev, function (e) { e.preventDefault(); dropzone.classList.remove('activo'); });
    });
    dropzone.addEventListener('drop', function (e) { enviar(e.dataTransfer.files); });
    input.addEventListener('change', function () { enviar(input.files); });
  }

  const formConfirmar = document.getElementById('form-confirmar');
  const btnConfirmarImport = document.getElementById('confirmar-import');
  if (formConfirmar && btnConfirmarImport) {
    formConfirmar.addEventListener('submit', function () {
      btnConfirmarImport.disabled = true;
      btnConfirmarImport.lastChild.textContent = ' Empezando la importación…';
    });
  }

  const importacionEnCurso = document.getElementById('importacion-en-curso');
  if (importacionEnCurso) {
    const barra = document.getElementById('avance-barra');
    const texto = document.getElementById('avance-texto');
    const numero = new Intl.NumberFormat('es-AR');

    function consultarAvance() {
      fetch(importacionEnCurso.dataset.url, {
        credentials: 'same-origin',
        headers: { 'Accept': 'application/json' }
      }).then(function (r) {
        if (!r.ok || r.redirected) throw new Error(String(r.status));
        return r.json();
      }).then(function (avance) {
        if (!avance.enCurso) {
          window.location.reload();
          return;
        }
        barra.style.width = avance.porcentaje + '%';
        barra.parentNode.setAttribute('aria-valuenow', avance.porcentaje);
        texto.textContent = numero.format(avance.filasProcesadas) + ' de ' + numero.format(avance.totalDeFilas)
          + ' filas · ' + avance.porcentaje + '%';
        setTimeout(consultarAvance, 2000);
      }).catch(function () {
        setTimeout(consultarAvance, 5000);
      });
    }

    setTimeout(consultarAvance, 2000);
  }

  const modalCamion = document.getElementById('modal-camion');
  if (modalCamion) {
    let foco = null;

    function abrirVacio() {
      foco = document.activeElement;
      const form = document.getElementById('form-camion');
      if (form && form.dataset.alta) {
        form.action = form.dataset.alta;
        form.querySelectorAll('input:not([type="hidden"])').forEach(function (i) { i.value = ''; });
        document.getElementById('titulo-camion').textContent = 'Agregar camión';
      }
      modalCamion.dataset.open = 'true';
      document.body.style.overflow = 'hidden';
      modalCamion.querySelector('.cerrar').focus();
    }
    function cerrar() {
      modalCamion.dataset.open = 'false';
      document.body.style.overflow = '';
      if (foco) foco.focus();
    }

    const alta = document.getElementById('alta-camion');
    if (alta) alta.addEventListener('click', abrirVacio);
    modalCamion.querySelectorAll('button[data-cerrar-modal]').forEach(function (b) {
      b.addEventListener('click', cerrar);
    });
    modalCamion.addEventListener('click', function (e) { if (e.target === modalCamion) cerrar(); });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && modalCamion.dataset.open === 'true') cerrar();
    });
    if (modalCamion.dataset.open === 'true') document.body.style.overflow = 'hidden';
  }

  const avisoCalculando = document.getElementById('aviso-calculando');
  const RECARGAS = 'matchmaking-recargas';
  if (!avisoCalculando || !avisoCalculando.dataset.estado) {
    sessionStorage.removeItem(RECARGAS);
  } else if (Number(sessionStorage.getItem(RECARGAS) || 0) < 3) {
    const consultar = function () {
      fetch(avisoCalculando.dataset.estado, { headers: { Accept: 'application/json' } })
        .then(function (respuesta) { return respuesta.ok ? respuesta.json() : { enCurso: false }; })
        .catch(function () { return { enCurso: true }; })
        .then(function (estado) {
          if (estado.enCurso) {
            setTimeout(consultar, 5000);
            return;
          }
          sessionStorage.setItem(RECARGAS, String(Number(sessionStorage.getItem(RECARGAS) || 0) + 1));
          window.location.reload();
        });
    };
    setTimeout(consultar, 5000);
  }

  const esperaPlanificacion = document.getElementById('espera-planificacion');
  const RECARGAS_RUTAS = 'planificacion-recargas';
  if (!esperaPlanificacion || !esperaPlanificacion.dataset.estado) {
    sessionStorage.removeItem(RECARGAS_RUTAS);
  } else if (Number(sessionStorage.getItem(RECARGAS_RUTAS) || 0) < 3) {
    const desde = Date.now();
    const segundos = esperaPlanificacion.querySelector('.espera-segundos');
    const reloj = setInterval(function () {
      segundos.textContent = ' (hace ' + Math.round((Date.now() - desde) / 1000) + ' s)';
    }, 1000);
    const consultarPlanificacion = function () {
      fetch(esperaPlanificacion.dataset.estado, { headers: { Accept: 'application/json' } })
        .then(function (respuesta) { return respuesta.ok ? respuesta.json() : { enCurso: false }; })
        .catch(function () { return { enCurso: true }; })
        .then(function (estado) {
          if (estado.enCurso) {
            setTimeout(consultarPlanificacion, 5000);
            return;
          }
          clearInterval(reloj);
          sessionStorage.setItem(RECARGAS_RUTAS, String(Number(sessionStorage.getItem(RECARGAS_RUTAS) || 0) + 1));
          window.location.reload();
        });
    };
    setTimeout(consultarPlanificacion, 5000);
  }

})();
