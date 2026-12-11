// Adaptador de la app de PC (Electron).
// La página usa la "carpeta de trabajo" del navegador (File System Access API).
// Aquí esa carpeta se reemplaza por la carpeta real del disco a través de window.jatPC,
// así guarda directo en REVISION DIGITAL sin pedir permisos cada vez que se abre.
(function () {
  if (!window.jatPC) return;
  window.__JAT_PC_APP = true;
  // 11 dic 2026: errores de la página quedan en Config/registro_fallas.txt
  window.addEventListener('error', e => { try { window.jatPC.registrarFalla('error', (e.message || '') + ' @' + (e.filename || '').split('/').pop() + ':' + e.lineno); } catch (_) {} });
  window.addEventListener('unhandledrejection', e => { try { window.jatPC.registrarFalla('promesa', e.reason && (e.reason.stack || e.reason.message) || e.reason); } catch (_) {} });

  const unir = (a, b) => (a ? a + '/' + b : b);
  const noExiste = (n) => new DOMException('No existe: ' + n, 'NotFoundError');

  class ArchivoPC {
    constructor(rel, nombre) { this.kind = 'file'; this.name = nombre; this._rel = rel; }
    async getFile() {
      const r = await window.jatPC.leer(this._rel);
      return new File([r.datos], this.name, { lastModified: Math.round(r.modificado) });
    }
    async createWritable() {
      const rel = this._rel; let partes = [];
      return {
        async write(d) {
          if (d && typeof d === 'object' && d.type === 'write') d = d.data;
          if (d && typeof d === 'object' && (d.type === 'truncate' || d.type === 'seek')) return;
          partes.push(d instanceof Blob ? d : new Blob([d]));
        },
        async truncate() { partes = []; },
        async close() {
          const buf = new Uint8Array(await new Blob(partes).arrayBuffer());
          await window.jatPC.escribir(rel, buf);
        },
        async abort() { partes = []; }
      };
    }
    async queryPermission() { return 'granted'; }
    async requestPermission() { return 'granted'; }
    async isSameEntry(o) { return !!o && o._rel === this._rel; }
  }

  class CarpetaPC {
    constructor(rel, nombre) { this.kind = 'directory'; this.name = nombre; this._rel = rel; }
    async getDirectoryHandle(nombre, op) {
      const rel = unir(this._rel, nombre);
      const t = await window.jatPC.tipo(rel);
      if (t === 'directory') return new CarpetaPC(rel, nombre);
      if (t === 'file') throw new DOMException(nombre + ' es un archivo', 'TypeMismatchError');
      if (op && op.create) { await window.jatPC.mkdir(rel); return new CarpetaPC(rel, nombre); }
      throw noExiste(nombre);
    }
    async getFileHandle(nombre, op) {
      const rel = unir(this._rel, nombre);
      const t = await window.jatPC.tipo(rel);
      if (t === 'file') return new ArchivoPC(rel, nombre);
      if (t === 'directory') throw new DOMException(nombre + ' es una carpeta', 'TypeMismatchError');
      if (op && op.create) { await window.jatPC.escribir(rel, new Uint8Array(0)); return new ArchivoPC(rel, nombre); }
      throw noExiste(nombre);
    }
    async removeEntry(nombre, op) {
      const rel = unir(this._rel, nombre);
      if (!(await window.jatPC.tipo(rel))) throw noExiste(nombre);
      await window.jatPC.borrar(rel, !!(op && op.recursive));
    }
    async *entries() {
      const lista = await window.jatPC.listar(this._rel);
      for (const it of lista) {
        const rel = unir(this._rel, it.nombre);
        yield [it.nombre, it.tipo === 'directory' ? new CarpetaPC(rel, it.nombre) : new ArchivoPC(rel, it.nombre)];
      }
    }
    async *values() { for await (const [, h] of this.entries()) yield h; }
    async *keys() { for await (const [n] of this.entries()) yield n; }
    [Symbol.asyncIterator]() { return this.entries(); }
    async queryPermission() { return 'granted'; }
    async requestPermission() { return 'granted'; }
    async isSameEntry(o) { return !!o && o._rel === this._rel; }
  }

  const raiz = (nombre) => new CarpetaPC('', nombre || 'REVISION DIGITAL');
  window.JATCarpetaPC = { raiz };

  // "Elegir carpeta" abre la ventana de Windows para escoger la carpeta
  window.showDirectoryPicker = async function () {
    const r = await window.jatPC.elegirCarpeta();
    if (!r) throw new DOMException('Cancelado', 'AbortError');
    localStorage.setItem('hat_work_folder_name', r.nombre);
    return raiz(r.nombre);
  };

  // Abrir/guardar archivo: la ventana de Windows no acepta la carpeta simulada como inicio
  ['showOpenFilePicker', 'showSaveFilePicker'].forEach(fn => {
    const orig = window[fn];
    if (typeof orig !== 'function') return;
    window[fn] = function (op) {
      const o = Object.assign({}, op || {});
      if (o.startIn && (o.startIn instanceof CarpetaPC || o.startIn instanceof ArchivoPC)) delete o.startIn;
      return orig.call(window, o);
    };
  });

  // Lo que se ejecuta cuando ya cargó todo el programa
  window.JATPCIniciar = async function () {
    try {
      // La carpeta la recuerda la app (no el navegador)
      window.leerHandleOneDrive = async function () {
        const i = await window.jatPC.carpetaInfo();
        return i ? raiz(i.nombre) : null;
      };
      window.guardarHandleOneDrive = async function () {};
      const i = await window.jatPC.carpetaInfo();
      if (i) {
        localStorage.setItem('oneliv_onedrive_enabled', '1');
        localStorage.setItem('hat_work_folder_name', i.nombre);
      }
      if (typeof iniciarOneDriveGuardado === 'function') await iniciarOneDriveGuardado();
      if (i && typeof setOneDriveStatus === 'function') {
        setOneDriveStatus('Guardado automático activo: ' + i.nombre, 'ok');
      }
      // Respaldos en Descargas si no hubiera carpeta: se intentan de nuevo con la carpeta lista
      document.title = 'JAT Control Suite PC';
    } catch (e) { console.warn('JAT PC', e); }
    try { iniciarActualizacion(); } catch (e) { console.warn('JAT PC actualización', e); }
  };

  // ---------------------------------------------------------------- actualización (7 dic 2026)
  // Botón "Buscar actualización" en Ajustes y aviso solo al abrir si hay versión nueva.
  // Letra grande, negrita y colores fuertes (pedido de Jorge: nada en gris).
  function estilosActualizacion() {
    if (document.getElementById('jatActEstilos')) return;
    const s = document.createElement('style');
    s.id = 'jatActEstilos';
    s.textContent =
      '.jat-act-fondo{position:fixed;inset:0;background:rgba(3,15,30,.72);z-index:99999;display:flex;align-items:center;justify-content:center}' +
      '.jat-act-caja{background:#fff;color:#061b34;border:4px solid #c99a4a;border-radius:18px;padding:26px 30px;width:min(560px,92vw);font-family:inherit}' +
      '.jat-act-caja h2{margin:0 0 14px;font-size:1.6rem;font-weight:800;color:#061b34}' +
      '.jat-act-caja p{margin:8px 0;font-size:1.2rem;font-weight:700;color:#061b34;line-height:1.4}' +
      '.jat-act-caja .ok{color:#0a6b2c}.jat-act-caja .mal{color:#b3121f}' +
      '.jat-act-barra{height:26px;border:3px solid #061b34;border-radius:10px;overflow:hidden;margin:14px 0 6px;background:#fff}' +
      '.jat-act-barra div{height:100%;width:0;background:#0a6b2c;transition:width .25s}' +
      '.jat-act-botones{display:flex;gap:12px;justify-content:flex-end;margin-top:20px;flex-wrap:wrap}' +
      '.jat-act-botones button{font-size:1.15rem;font-weight:800;padding:12px 20px;border-radius:12px;cursor:pointer;border:3px solid #061b34;background:#fff;color:#061b34}' +
      '.jat-act-botones button.si{background:#0a6b2c;border-color:#0a6b2c;color:#fff}' +
      '.jat-act-aviso{position:fixed;right:18px;bottom:18px;z-index:99998;background:#061b34;color:#fff;border:4px solid #c99a4a;border-radius:16px;padding:16px 18px;max-width:420px;font-size:1.15rem;font-weight:800;box-shadow:0 8px 24px rgba(0,0,0,.35)}' +
      '.jat-act-aviso .botones{display:flex;gap:10px;margin-top:12px}' +
      '.jat-act-aviso button{font-size:1.05rem;font-weight:800;padding:10px 16px;border-radius:10px;cursor:pointer;border:3px solid #fff;background:#061b34;color:#fff}' +
      '.jat-act-aviso button.si{background:#0a6b2c;border-color:#0a6b2c}';
    document.head.appendChild(s);
  }

  function ventanaActualizacion() {
    estilosActualizacion();
    const aviso = document.getElementById('jatActAviso');
    if (aviso) aviso.remove(); // una sola ventana a la vez
    let f = document.getElementById('jatActFondo');
    if (!f) {
      f = document.createElement('div');
      f.id = 'jatActFondo';
      f.className = 'jat-act-fondo';
      f.innerHTML = '<div class="jat-act-caja" role="dialog" aria-modal="true"><h2>🔄 Actualización</h2><div class="cuerpo"></div><div class="jat-act-botones"></div></div>';
      document.body.appendChild(f);
    }
    return {
      cuerpo: f.querySelector('.cuerpo'),
      botones: f.querySelector('.jat-act-botones'),
      cerrar: () => f.remove()
    };
  }

  function boton(texto, clase, fn) {
    const b = document.createElement('button');
    b.type = 'button';
    b.textContent = texto;
    if (clase) b.className = clase;
    b.addEventListener('click', fn);
    return b;
  }

  async function guardarAntesDeActualizar() {
    try { if (typeof currentEgreso !== 'undefined' && currentEgreso && typeof autoGuardarEgreso === 'function') autoGuardarEgreso('antes de actualizar'); } catch (_) {}
    try { if (typeof guardarTodoAhora === 'function') guardarTodoAhora(); } catch (_) {}
    try { if (typeof syncOneDriveNow === 'function') await syncOneDriveNow(false); } catch (_) {}
  }

  async function instalar(v) {
    v.cuerpo.innerHTML = '<p>Guardando tu trabajo…</p>';
    v.botones.innerHTML = '';
    await guardarAntesDeActualizar();
    v.cuerpo.innerHTML = '<p>Descargando la versión nueva…</p><div class="jat-act-barra"><div></div></div><p class="pct">0 %</p>';
    const barra = v.cuerpo.querySelector('.jat-act-barra div');
    const pct = v.cuerpo.querySelector('.pct');
    window.jatPC.alProgresoActualizacion(d => {
      const p = d.total ? Math.min(100, Math.round(d.bajado * 100 / d.total)) : 0;
      barra.style.width = p + '%';
      pct.textContent = d.listo ? '100 % · Instalando…' : (p + ' %  (' + (d.bajado / 1048576).toFixed(1) + ' MB)');
    });
    const r = await window.jatPC.instalarActualizacion();
    if (r && r.ok) {
      v.cuerpo.innerHTML = '<p class="ok">✅ Descarga lista.</p><p>El programa se cierra, se instala la versión nueva y se vuelve a abrir solo en unos segundos.</p><p>Tus egresos no se borran.</p>';
      return;
    }
    v.cuerpo.innerHTML = '<p class="mal">⚠️ No se pudo actualizar.</p><p>' + esc((r && r.error) || 'Error desconocido') + '</p><p>Tu programa sigue igual. Revisa el internet e intenta de nuevo.</p>';
    v.botones.innerHTML = '';
    v.botones.appendChild(boton('Intentar de nuevo', 'si', () => buscar(true)));
    v.botones.appendChild(boton('Cerrar', '', v.cerrar));
  }

  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c])); }

  // manual = true: abre la ventana siempre. false: solo muestra el aviso si hay versión nueva.
  async function buscar(manual) {
    let v = null;
    if (manual) {
      v = ventanaActualizacion();
      v.cuerpo.innerHTML = '<p>Buscando si hay una versión nueva…</p>';
      v.botones.innerHTML = '';
    }
    let r;
    try { r = await window.jatPC.buscarActualizacion(); } catch (e) { r = { ok: false, error: e.message }; }
    if (!manual) {
      if (r && r.ok && r.hay) mostrarAviso(r);
      return;
    }
    v.botones.innerHTML = '';
    if (!r || !r.ok) {
      v.cuerpo.innerHTML = '<p>Tienes la versión <b>' + esc(r && r.actual) + '</b>.</p><p class="mal">⚠️ No se pudo revisar: ' + esc((r && r.error) || 'error') + '.</p>';
      v.botones.appendChild(boton('Intentar de nuevo', 'si', () => buscar(true)));
      v.botones.appendChild(boton('Cerrar', '', v.cerrar));
      return;
    }
    if (!r.hay) {
      v.cuerpo.innerHTML = '<p class="ok">✅ Ya tienes la versión más nueva.</p><p>Versión <b>' + esc(r.actual) + '</b>.</p>';
      v.botones.appendChild(boton('Cerrar', 'si', v.cerrar));
      return;
    }
    v.cuerpo.innerHTML = '<p>Tienes la versión <b>' + esc(r.actual) + '</b>.</p><p class="ok">Hay una versión nueva: <b>' + esc(r.nueva) + '</b> (' + (r.tamano / 1048576).toFixed(0) + ' MB).</p><p>Se guarda tu trabajo antes de actualizar.</p>';
    v.botones.appendChild(boton('Después', '', v.cerrar));
    v.botones.appendChild(boton('ACTUALIZAR AHORA', 'si', () => instalar(v)));
  }

  function mostrarAviso(r) {
    estilosActualizacion();
    if (document.getElementById('jatActAviso')) return;
    const a = document.createElement('div');
    a.id = 'jatActAviso';
    a.className = 'jat-act-aviso';
    a.innerHTML = '🔄 Hay una versión nueva del programa (' + esc(r.nueva) + ').<div class="botones"></div>';
    const bs = a.querySelector('.botones');
    bs.appendChild(boton('Actualizar ahora', 'si', () => { a.remove(); const v = ventanaActualizacion(); instalar(v); }));
    bs.appendChild(boton('Después', '', () => a.remove()));
    document.body.appendChild(a);
  }

  async function iniciarActualizacion() {
    if (typeof window.jatPC.buscarActualizacion !== 'function') return;
    let version = '';
    try { version = await window.jatPC.versionApp(); } catch (_) {}
    // Botón en Ajustes (menú lateral)
    const ajustes = document.querySelector('.menu-item[data-action="configOneDrive"]');
    const sub = ajustes && ajustes.parentElement;
    if (sub && !document.getElementById('jatActMenu')) {
      const it = document.createElement('div');
      it.className = 'menu-item';
      it.id = 'jatActMenu';
      it.innerHTML = '<span class="icon">🔄</span> Buscar actualización' + (version ? ' <b style="margin-left:auto">v' + esc(version) + '</b>' : '');
      it.addEventListener('click', () => buscar(true));
      sub.appendChild(it);
    }
    // Revisión silenciosa al abrir (si no hay internet, no molesta)
    setTimeout(() => buscar(false), 6000);
  }
  window.JATActualizacion = { buscar: () => buscar(true) };
})();
