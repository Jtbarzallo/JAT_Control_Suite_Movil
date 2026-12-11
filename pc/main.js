// JAT Control Suite PC — aplicación de escritorio (Windows).
// Abre el verificador como programa propio y guarda directo en la carpeta de trabajo
// (OneDrive › BODEGA RICAURTE › REVISION DIGITAL), sin pedir permisos cada vez.
const { app, BrowserWindow, ipcMain, dialog, shell, Menu, net } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');

const CARPETA_DEFECTO = path.join('BODEGA RICAURTE', 'REVISION DIGITAL');
const SUBCARPETAS = ['Egresos', 'Backups', 'Reportes', 'Imprimir', 'Config'];

let ventana = null;

// ---------------------------------------------------------------- registro de fallas (11 dic 2026)
// Todo error queda anotado en Config/registro_fallas.txt (y en la carpeta del programa) para poder ver
// después por qué se cerró o qué falló, en vez de que el programa se cierre sin explicación.
function registrarFalla(origen, detalle) {
  const linea = new Date().toISOString() + ' [' + origen + '] ' + String(detalle && detalle.stack || detalle || '').slice(0, 2000) + '\n';
  try { fs.appendFileSync(path.join(app.getPath('userData'), 'registro_fallas.txt'), linea); } catch (_) {}
  try { const b = carpetaBase(); if (b) fs.appendFileSync(path.join(b, 'Config', 'registro_fallas.txt'), linea); } catch (_) {}
}
process.on('uncaughtException', e => registrarFalla('principal', e));      // ya no se cierra el programa
process.on('unhandledRejection', e => registrarFalla('principal-promesa', e));

// ---------------------------------------------------------------- configuración
const archivoConfig = () => path.join(app.getPath('userData'), 'config.json');
function leerConfig() {
  try { return JSON.parse(fs.readFileSync(archivoConfig(), 'utf8')); } catch (_) { return {}; }
}
function guardarConfig(c) {
  try {
    fs.mkdirSync(path.dirname(archivoConfig()), { recursive: true });
    fs.writeFileSync(archivoConfig(), JSON.stringify(c, null, 2));
  } catch (e) { console.warn('config', e); }
}

// Busca REVISION DIGITAL dentro de OneDrive de este usuario (sirve en cualquier PC,
// sin depender del nombre de usuario de Windows).
function buscarCarpetaDefecto() {
  const raices = [process.env.OneDrive, process.env.OneDriveConsumer, process.env.OneDriveCommercial,
    path.join(os.homedir(), 'OneDrive'), path.join(os.homedir(), 'OneDrive - Personal')].filter(Boolean);
  for (const r of raices) {
    const p = path.join(r, CARPETA_DEFECTO);
    if (fs.existsSync(p)) return p;
  }
  return null;
}

let cacheBase = { t: 0, v: null };
function carpetaBase() {
  // 11 dic: se recuerda 5 s (antes leía la configuración del disco en CADA archivo que guardaba)
  if (Date.now() - cacheBase.t < 5000 && cacheBase.v) return cacheBase.v;
  const v = carpetaBaseLeer(); cacheBase = { t: Date.now(), v }; return v;
}
function carpetaBaseLeer() {
  const c = leerConfig();
  if (c.carpeta && fs.existsSync(c.carpeta)) return c.carpeta;
  const d = buscarCarpetaDefecto();
  if (d) { guardarConfig({ ...c, carpeta: d }); return d; }
  return null;
}

function prepararSubcarpetas(base) {
  for (const s of SUBCARPETAS) {
    try { fs.mkdirSync(path.join(base, s), { recursive: true }); } catch (_) {}
  }
}

// Ruta segura: nunca sale de la carpeta de trabajo.
function ruta(rel) {
  const base = carpetaBase();
  if (!base) throw new Error('SIN_CARPETA');
  const partes = String(rel || '').replace(/\\/g, '/').split('/').filter(p => p && p !== '.');
  if (partes.some(p => p === '..')) throw new Error('Ruta no permitida');
  const r = path.join(base, ...partes);
  if (r !== base && !r.startsWith(base + path.sep)) throw new Error('Ruta no permitida');
  return r;
}

// ---------------------------------------------------------------- archivos
ipcMain.handle('carpeta:info', () => {
  const base = carpetaBase();
  if (base) prepararSubcarpetas(base);
  return base ? { ruta: base, nombre: path.basename(base) } : null;
});

ipcMain.handle('carpeta:elegir', async () => {
  const actual = carpetaBase();
  const r = await dialog.showOpenDialog(ventana, {
    title: 'Elige la carpeta de trabajo (REVISION DIGITAL)',
    defaultPath: actual || process.env.OneDrive || os.homedir(),
    properties: ['openDirectory', 'createDirectory']
  });
  if (r.canceled || !r.filePaths[0]) return null;
  const base = r.filePaths[0];
  guardarConfig({ ...leerConfig(), carpeta: base });
  cacheBase = { t: 0, v: null };
  prepararSubcarpetas(base);
  return { ruta: base, nombre: path.basename(base) };
});

ipcMain.handle('carpeta:abrir', async () => {
  const base = carpetaBase();
  if (base) await shell.openPath(base);
});

ipcMain.handle('fs:tipo', (_e, rel) => {
  try { const st = fs.statSync(ruta(rel)); return st.isDirectory() ? 'directory' : 'file'; }
  catch (_) { return null; }
});

ipcMain.handle('fs:mkdir', (_e, rel) => { fs.mkdirSync(ruta(rel), { recursive: true }); return true; });

ipcMain.handle('fs:listar', (_e, rel) => {
  const dir = ruta(rel);
  return fs.readdirSync(dir, { withFileTypes: true })
    .filter(d => d.isFile() || d.isDirectory())
    .map(d => ({ nombre: d.name, tipo: d.isDirectory() ? 'directory' : 'file' }));
});

// 11 dic 2026: OneDrive bloquea los archivos unos instantes mientras los sube (EBUSY/EPERM/EACCES).
// Antes eso hacía fallar el guardado o la apertura; ahora se reintenta con pausas cortas.
const esperar = ms => new Promise(ok => setTimeout(ok, ms));
const BLOQUEO = /EBUSY|EPERM|EACCES|UNKNOWN|EAGAIN/;
async function conReintento(fn, veces = 8) {
  for (let i = 0; ; i++) {
    try { return fn(); } catch (e) {
      if (i >= veces || !BLOQUEO.test(e.code || e.message)) throw e;
      await esperar(80 * (i + 1));
    }
  }
}
let contadorTmp = 0;
ipcMain.handle('fs:leer', async (_e, rel) => {
  const r = ruta(rel);
  return conReintento(() => { const st = fs.statSync(r); return { datos: fs.readFileSync(r), modificado: st.mtimeMs }; });
});

ipcMain.handle('fs:escribir', async (_e, rel, datos) => {
  const r = ruta(rel);
  fs.mkdirSync(path.dirname(r), { recursive: true });
  // Nombre temporal único: dos guardados a la vez ya no chocan en el mismo archivo temporal
  const tmp = r + '.' + process.pid + '-' + (++contadorTmp) + '.jatpc-tmp';
  const buf = Buffer.from(datos);
  try {
    await conReintento(() => fs.writeFileSync(tmp, buf));
    try {
      await conReintento(() => fs.renameSync(tmp, r)); // escritura segura: el archivo nunca queda a medias
    } catch (e) {
      // Si OneDrive no suelta el archivo: se copia encima (sigue siendo completo) y se borra el temporal
      await conReintento(() => fs.copyFileSync(tmp, r));
      try { fs.rmSync(tmp, { force: true }); } catch (_) {}
    }
    return true;
  } catch (e) {
    try { fs.rmSync(tmp, { force: true }); } catch (_) {}
    registrarFalla('guardar ' + rel, e);
    throw e;
  }
});

ipcMain.on('app:registrarFalla', (_e, origen, detalle) => registrarFalla('pagina ' + origen, detalle));

ipcMain.handle('fs:borrar', (_e, rel, recursivo) => {
  fs.rmSync(ruta(rel), { recursive: !!recursivo, force: false });
  return true;
});

// ---------------------------------------------------------------- actualización (7 dic 2026)
// Busca en GitHub Releases la última versión de PC (etiqueta pc-v1.0.N), baja el instalador
// y lo abre en modo silencioso: se instala encima y el programa se vuelve a abrir solo.
// Los datos no se tocan: están en la carpeta de OneDrive y en la configuración del usuario.
const REPO_API = 'https://api.github.com/repos/Jtbarzallo/JAT_Control_Suite_Movil/releases?per_page=60';
const NOMBRE_INSTALADOR = 'JAT_Control_Suite_PC_Instalador.exe';
let actualizacionInfo = null;
let instalando = false;

function numeros(v) { return String(v || '').replace(/^[^0-9]*/, '').split('.').map(n => parseInt(n, 10) || 0); }
function esMasNueva(a, b) { // a > b
  const x = numeros(a), y = numeros(b);
  for (let i = 0; i < Math.max(x.length, y.length); i++) {
    if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) > (y[i] || 0);
  }
  return false;
}

ipcMain.handle('app:version', () => app.getVersion());

ipcMain.handle('app:buscarActualizacion', async () => {
  const actual = app.getVersion();
  try {
    const r = await net.fetch(REPO_API, { headers: { 'User-Agent': 'JAT-Control-Suite-PC', 'Accept': 'application/vnd.github+json' } });
    if (!r.ok) return { ok: false, actual, error: 'GitHub respondió ' + r.status };
    const lista = await r.json();
    let mejor = null;
    for (const rel of Array.isArray(lista) ? lista : []) {
      if (!rel || rel.draft || !/^pc-v\d+\.\d+\.\d+$/.test(rel.tag_name || '')) continue;
      const exe = (rel.assets || []).find(a => a.name === NOMBRE_INSTALADOR);
      if (!exe) continue;
      const version = rel.tag_name.replace(/^pc-v/, '');
      if (!mejor || esMasNueva(version, mejor.version)) {
        mejor = { version, url: exe.browser_download_url, tamano: exe.size, fecha: rel.published_at };
      }
    }
    if (!mejor) return { ok: false, actual, error: 'No se encontró el instalador en GitHub' };
    actualizacionInfo = mejor;
    return { ok: true, actual, nueva: mejor.version, hay: esMasNueva(mejor.version, actual), tamano: mejor.tamano, fecha: mejor.fecha };
  } catch (e) {
    return { ok: false, actual, error: 'Sin internet o GitHub no responde' };
  }
});

ipcMain.handle('app:instalarActualizacion', async (e) => {
  if (instalando) return { ok: false, error: 'Ya se está descargando' };
  const info = actualizacionInfo;
  if (!info || !esMasNueva(info.version, app.getVersion())) return { ok: false, error: 'No hay versión nueva' };
  instalando = true;
  const destino = path.join(app.getPath('temp'), 'JAT_Control_Suite_PC_' + info.version + '.exe');
  const avisar = (datos) => { try { e.sender.send('app:progresoActualizacion', datos); } catch (_) {} };
  try {
    const r = await net.fetch(info.url, { headers: { 'User-Agent': 'JAT-Control-Suite-PC' } });
    if (!r.ok || !r.body) throw new Error('No se pudo descargar (' + r.status + ')');
    const total = Number(r.headers.get('content-length')) || info.tamano || 0;
    const tmp = destino + '.parcial';
    const salida = fs.createWriteStream(tmp);
    let bajado = 0, ultimoAviso = 0;
    const lector = r.body.getReader();
    for (;;) {
      const { done, value } = await lector.read();
      if (done) break;
      bajado += value.length;
      if (!salida.write(Buffer.from(value))) await new Promise(ok => salida.once('drain', ok));
      const ahora = Date.now();
      if (ahora - ultimoAviso > 300) { ultimoAviso = ahora; avisar({ bajado, total }); }
    }
    await new Promise((ok, mal) => salida.end(err => (err ? mal(err) : ok())));
    if (info.tamano && bajado !== info.tamano) throw new Error('La descarga quedó incompleta. Intenta de nuevo.');
    fs.renameSync(tmp, destino);
    avisar({ bajado, total, listo: true });
    // Instalación silenciosa encima de la actual; --force-run vuelve a abrir el programa al terminar.
    const { spawn } = require('child_process');
    const p = spawn(destino, ['/S', '--force-run'], { detached: true, stdio: 'ignore' });
    p.unref();
    setTimeout(() => app.quit(), 800);
    return { ok: true };
  } catch (err) {
    instalando = false;
    try { fs.rmSync(destino + '.parcial', { force: true }); } catch (_) {}
    return { ok: false, error: err.message || String(err) };
  }
});

// ---------------------------------------------------------------- impresoras (8 dic 2026)
// Forma de impresión: lista las impresoras de Windows e imprime directo en la que Jorge dejó elegida,
// sin abrir la ventana de impresión. Si falla, la página abre la ventana normal.
ipcMain.handle('imp:lista', async (e) => {
  try {
    const l = await e.sender.getPrintersAsync();
    return l.map(p => ({ nombre: p.name, visible: p.displayName || p.name, predeterminada: !!p.isDefault }));
  } catch (_) { return []; }
});

ipcMain.handle('imp:imprimir', async (_e, html, o) => {
  o = o || {};
  const tmp = path.join(app.getPath('temp'), 'jat_imprimir_' + Date.now() + '.html');
  let w = null;
  try {
    fs.writeFileSync(tmp, String(html || ''), 'utf8');
    w = new BrowserWindow({ show: false, width: 1200, height: 1600, webPreferences: { contextIsolation: true, nodeIntegration: false } });
    await w.loadFile(tmp);
    await new Promise(r => setTimeout(r, 700)); // deja que la hoja se acomode (letra y saltos)
    const tam = o.pageSize;
    const pageSize = (tam && typeof tam === 'object') ? { width: Number(tam.width) || 215900, height: Number(tam.height) || 330200 }
      : (['A3', 'A4', 'Letter', 'Legal'].includes(tam) ? tam : 'A3');
    return await new Promise(res => {
      // Etiquetas térmicas (Zebra / TSC): se imprime con la configuración de la impresora (tamaño y márgenes del controlador)
      const op = o.porDefecto ? { silent: true, deviceName: String(o.impresora || ''), printBackground: true }
        : { silent: true, deviceName: String(o.impresora || ''), printBackground: true, landscape: !!o.horizontal, pageSize };
      if (o.sinMargen && !o.porDefecto) op.margins = { marginType: 'none' };
      w.webContents.print(op,
        (ok, motivo) => res({ ok: !!ok, motivo: motivo ? String(motivo) : '' }));
    });
  } catch (err) {
    return { ok: false, motivo: err.message || String(err) };
  } finally {
    setTimeout(() => {
      try { if (w && !w.isDestroyed()) w.destroy(); } catch (_) {}
      try { fs.rmSync(tmp, { force: true }); } catch (_) {}
    }, 3000);
  }
});

// ---------------------------------------------------------------- PDF de la revisión (11 dic 2026)
// Convierte el reporte en PDF (A4) y lo guarda en REVISION DIGITAL › Reportes › <año-mes>; si no hay carpeta, en Descargas.
ipcMain.handle('pdf:guardar', async (_e, html, nombre) => {
  const tmp = path.join(app.getPath('temp'), 'jat_pdf_' + Date.now() + '.html');
  let w = null;
  try {
    fs.writeFileSync(tmp, String(html || ''), 'utf8');
    w = new BrowserWindow({ show: false, width: 1000, height: 1400, webPreferences: { contextIsolation: true, nodeIntegration: false } });
    await w.loadFile(tmp);
    await esperar(400);
    const pdf = await w.webContents.printToPDF({ pageSize: 'A4', printBackground: true, preferCSSPageSize: true });
    const d = new Date(), mes = d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0');
    const limpio = String(nombre || 'REVISION').replace(/[^\p{L}\p{N} ._-]/gu, '_').slice(0, 120);
    const hh = String(d.getHours()).padStart(2, '0') + String(d.getMinutes()).padStart(2, '0');
    const base = carpetaBase();
    const dir = base ? path.join(base, 'Reportes', mes) : app.getPath('downloads');
    fs.mkdirSync(dir, { recursive: true });
    const archivo = path.join(dir, limpio + '_' + d.toISOString().slice(0, 10) + '_' + hh + '.pdf');
    await conReintento(() => fs.writeFileSync(archivo, pdf));
    shell.openPath(archivo);
    return { ok: true, ruta: archivo, donde: base ? 'Reportes › ' + mes + ' › ' + path.basename(archivo) : 'Descargas › ' + path.basename(archivo) };
  } catch (err) {
    registrarFalla('pdf', err);
    return { ok: false, error: err.message || String(err) };
  } finally {
    try { if (w && !w.isDestroyed()) w.destroy(); } catch (_) {}
    try { fs.rmSync(tmp, { force: true }); } catch (_) {}
  }
});

// ---------------------------------------------------------------- ventana
function crearVentana() {
  ventana = new BrowserWindow({
    width: 1440, height: 900, minWidth: 1000, minHeight: 650,
    title: 'JAT Control Suite PC',
    icon: path.join(__dirname, 'app', 'icon-pc-512.png'),
    backgroundColor: '#061b34',
    show: false,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      spellcheck: false,
      plugins: true // visor de PDF para imprimir los PDF revisados
    }
  });
  ventana.maximize();
  ventana.once('ready-to-show', () => ventana.show());

  // ---- 11 dic 2026: el programa ya no se "sale solo" ----
  // 1) Si la página se cae (memoria, error grave), se vuelve a abrir sola; lo marcado está en el diario.
  ventana.webContents.on('render-process-gone', (_e, d) => {
    registrarFalla('pagina-caida', d && d.reason);
    if (d && d.reason !== 'clean-exit' && ventana && !ventana.isDestroyed()) setTimeout(() => { try { ventana.reload(); } catch (_) {} }, 500);
  });
  // 2) Si se queda congelada más de 15 s, se anota y se recarga (el diario recupera las marcaciones).
  let congelada = null;
  ventana.on('unresponsive', () => {
    registrarFalla('congelada', 'sin responder');
    clearTimeout(congelada);
    congelada = setTimeout(() => { try { ventana.webContents.forcefullyCrashRenderer(); ventana.reload(); } catch (_) {} }, 15000);
  });
  ventana.on('responsive', () => clearTimeout(congelada));
  // 3) Un enlace o un archivo (PDF, descarga) ya no reemplaza al programa dentro de la ventana.
  ventana.webContents.on('will-navigate', (ev, url) => {
    const actual = ventana.webContents.getURL();
    if (url.split('#')[0] === actual.split('#')[0]) return;
    ev.preventDefault();
    registrarFalla('navegacion-bloqueada', url.slice(0, 200));
    if (/^https?:/i.test(url)) shell.openExternal(url);
  });
  // 4) Al cerrar con la X: se guarda lo pendiente antes de cerrar (máx. 3 s de espera).
  let cerrando = false;
  ventana.on('close', ev => {
    if (cerrando) return;
    ev.preventDefault(); cerrando = true;
    const fin = () => { try { ventana.destroy(); } catch (_) {} };
    const t = setTimeout(fin, 3000);
    ventana.webContents.executeJavaScript('(async()=>{try{if(typeof guardarTodoAhora==="function")guardarTodoAhora();if(typeof syncOneDriveNow==="function")await syncOneDriveNow(false);}catch(e){}return true})()')
      .then(() => { clearTimeout(t); fin(); }, () => { clearTimeout(t); fin(); });
  });
  ventana.loadFile(path.join(__dirname, 'app', 'index.html'));

  // Ventanas de reportes e impresión que abre el programa
  ventana.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https?:/i.test(url)) { shell.openExternal(url); return { action: 'deny' }; }
    return { action: 'allow', overrideBrowserWindowOptions: { width: 1100, height: 850, autoHideMenuBar: true } };
  });

  // Lo que el programa "descarga" va directo a Descargas, sin preguntar
  ventana.webContents.session.on('will-download', (_e, item) => {
    item.setSavePath(path.join(app.getPath('downloads'), item.getFilename()));
  });

  // Zoom con Ctrl + / Ctrl - / Ctrl 0 (letra más grande) y se recuerda
  const z = leerConfig().zoom;
  ventana.webContents.on('did-finish-load', () => { if (z) ventana.webContents.setZoomFactor(z); });
  ventana.webContents.on('before-input-event', (ev, input) => {
    if (input.type !== 'keyDown' || !input.control || input.alt) return;
    const wc = ventana.webContents;
    let f = null;
    if (input.key === '+' || input.key === '=' ) f = Math.min(3, wc.getZoomFactor() + 0.1);
    else if (input.key === '-') f = Math.max(0.5, wc.getZoomFactor() - 0.1);
    else if (input.key === '0') f = 1;
    if (f !== null) { ev.preventDefault(); wc.setZoomFactor(f); guardarConfig({ ...leerConfig(), zoom: f }); }
  });

  // Micrófono para el dictado
  ventana.webContents.session.setPermissionRequestHandler((_wc, permiso, cb) => {
    cb(['media', 'clipboard-read', 'clipboard-sanitized-write', 'notifications', 'fullscreen'].includes(permiso));
  });
}

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (ventana) { if (ventana.isMinimized()) ventana.restore(); ventana.focus(); }
  });
  app.whenReady().then(() => {
    Menu.setApplicationMenu(null);
    crearVentana();
  });
  app.on('window-all-closed', () => app.quit());
}
