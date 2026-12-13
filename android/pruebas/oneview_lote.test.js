// Prueba de "Traer todos los LISTO" (OneViewLote.kt + JATOneViewDetalle de oneview/jat-oneview.js)
// con una copia simulada de la lista "Egreso por transferencia" de OneView (13 dic 2026).
// Uso: NODE_PATH=<carpeta con jsdom>/node_modules node android/pruebas/oneview_lote.test.js
const fs = require('fs'), path = require('path'), { JSDOM } = require('jsdom');
const kt = fs.readFileSync(path.join(__dirname, '../app/src/main/java/ec/jat/controlsuite/OneViewLote.kt'), 'utf8');
const lector = fs.readFileSync(path.join(__dirname, '../../oneview/jat-oneview.js'), 'utf8');
const js = n => kt.split('const val ' + n + ' = """')[1].split('"""')[0];
const FILTRAR = js('FILTRAR'), LISTAR = js('LISTAR'), SIGUIENTE = js('SIGUIENTE'), ABRIR = js('ABRIR'), CERRAR = js('CERRAR');
let fallas = 0, dom0;
function ok(c, m) { console.log((c ? 'OK   ' : 'FALLA') + ' ' + m); if (!c) fallas++; }

const EGRESOS = [
  ['EGR-005-001-101-000008327', 'MONAY SHOPPING', 'RICAURTE', 'SOLICITA FERNANDO BACULIMA', 'LISTO', [['059320241123', 'CAO15D3 PARLANTE AMPLIFICADO ACCURACY 400W RMS', 1]]],
  ['EGR-007-001-101-000007503', 'MUSICALES', 'RICAURTE', 'SOLICITA FERNANDO', 'LISTO', [['7501234567890', 'GUITARRA ACUSTICA NEGRA', 2], ['2025122409004GD', 'CABLE PLUG 3M', 5]]],
  ['EGR-001-001-101-000025086', 'RICAURTE', 'CENTRO', 'TRANSFERENCIA VENTA PUNTUAL', 'PASA A INGRESO DE TRANSFERENCIA', [['111111111111', 'X', 1]]],
  ['EGR-001-001-101-000025085', 'RICAURTE', 'BATAN SHOPPING', 'PEDIDO', 'LISTO', [['222222222222', 'MICROFONO', 3]]],
];
const PAG2 = [
  ['EGR-003-001-101-000016510', 'CENTRO', 'RICAURTE', 'FERNANDO', 'LISTO', [['333333333333', 'TECLADO YAMAHA', 1]]],
  ['EGR-003-001-101-000016509', 'CENTRO', 'RICAURTE', 'DANIELITA', 'PASA A INGRESO DE TRANSFERENCIA', [['444444444444', 'Y', 1]]],
];
function fila(e, i) {
  return `<tr><td>${e[0].replace(/-/g, '-<br>')}</td><td>12/12/2026</td><td>${e[1]}</td><td>${e[2]}</td><td></td><td>${e[3]}</td><td>${e[4]}</td>
  <td><a href="#" onclick="toques.push('editar');return false">Editar</a></td><td><a href="#" onclick="toques.push('eliminar');return false">Eliminar</a></td>
  <td><a href="#" onclick="mostrar(${i});return false">Detalles</a></td><td><a href="#" onclick="toques.push('imprimir');return false">Imprimir</a></td>
  <td><a href="#" onclick="toques.push('conta');return false">Contabilizacion</a></td></tr>`;
}
function pagina(lista, opciones) {
  const o = opciones || {};
  const html = `<form><input name=sec><input name=desde><input name=hasta></form>
  <ul class="pagination"><li><a>primero</a></li><li class="${o.pag2 ? '' : 'active'}"><a>1</a></li><li class="${o.pag2 ? 'active' : ''}"><a>2</a></li>
  <li class="${o.ultima ? 'disabled' : ''}"><a href="#" onclick="siguiente();return false">siguiente</a></li></ul>
  <table id=lista><tr><th>Secuencial</th><th>Fecha de comprobante</th><th>Bodega origen</th><th>Bodega destino</th><th>Guía de remisión</th>
  <th>Concepto</th><th>Evento</th><th></th><th></th><th></th><th></th><th></th></tr>${lista.map(fila).join('')}</table>
  <div id=modal style="display:none"><div class="modal-header">Detalles <button class="close" onclick="cerrar()">×</button></div>
  <div><b>Concepto</b><div id=con></div><b>Observaciones</b></div>
  <div>Detalle<table id=det><tr><th>Código de barras</th><th>Producto</th><th>Unidad</th><th>Bodega</th><th>Cantidad</th></tr></table>
  <table><tr><td>No. artículos</td></tr><tr><td id=tot></td></tr></table></div></div>`;
  const dom = new JSDOM(html, { runScripts: 'dangerously' });
  const w = dom.window;
  w.toques = []; w.lista = lista; w.pendiente = null;
  // jsdom no calcula tamaños: "a la vista" = el modal no está oculto
  w.Element.prototype.getClientRects = function () {
    for (let e = this; e; e = e.parentElement) if (e.style && e.style.display === 'none') return [];
    return [1];
  };
  w.eval(`function pintar(i){ var e = lista[i];
      document.getElementById('con').textContent = e[3];
      var t = document.getElementById('det'); while (t.rows.length > 1) t.deleteRow(1);
      var s = 0; e[5].forEach(function(p){ var r = t.insertRow(); [p[0], p[1], 'UNIDAD', e[1], p[2].toFixed(2)].forEach(function(x){ r.insertCell().textContent = x; }); s += p[2]; });
      document.getElementById('tot').textContent = s.toFixed(2); }
    function mostrar(i){ toques.push('detalles'); document.getElementById('modal').style.display = 'block'; pendiente = i; ${o.lento ? '' : 'pintar(i);'} }
    function cerrar(){ document.getElementById('modal').style.display = 'none'; toques.push('cerrar'); }
    function siguiente(){ toques.push('siguiente'); }`);
  return w;
}
const correr = (w, s) => w.eval(s);
const listar = (w, f) => JSON.parse(correr(w, LISTAR.replace('(FILTRO)', '(' + JSON.stringify(f) + ')')));
const abrir = (w, sec) => correr(w, ABRIR.replace('(SEC)', '(' + JSON.stringify(sec) + ')'));
const leer = w => JSON.parse(correr(w, '(function(){window.__JAT_SOLO_EXTRAER=true;\n' + lector + '\n;return JSON.stringify(window.JATOneViewDetalle());})()'));

// ---- lista
let w = pagina(EGRESOS);
let r = listar(w, { evento: 'LISTO' });
ok(r.r === 'ok' && r.todas === 4, 'lee las 4 filas de la lista');
ok(r.filas.length === 3 && r.filas.every(f => f.evento === 'LISTO'), 'se queda solo con los 3 que dicen LISTO (no el PASA A INGRESO)');
ok(r.filas[0].sec === 'EGR-005-001-101-000008327' && r.filas[0].origen === 'MONAY SHOPPING' && r.filas[0].destino === 'RICAURTE',
  'secuencial completo (aunque venga partido en renglones), origen y destino');
ok(r.filas[0].concepto === 'SOLICITA FERNANDO BACULIMA' && r.filas[0].fecha === '12/12/2026' && r.filas[0].detalles, 'concepto, fecha y botón Detalles');
ok(r.hayMas === true && r.pagina === '1' && r.firma === 'EGR-005-001-101-000008327', 'sabe que hay página siguiente y en qué página está');
ok(listar(pagina(EGRESOS, { ultima: true }), { evento: 'LISTO' }).hayMas === false, 'en la última página no sigue');

r = listar(w, { numero: '8327' });
ok(r.filas.length === 1 && r.filas[0].sec === 'EGR-005-001-101-000008327', 'buscar por número 8327 → solo esa fila');
r = listar(w, { numero: '25086' });
ok(r.filas.length === 1 && r.filas[0].evento.startsWith('PASA'), 'buscar por número encuentra también los que no dicen LISTO');
ok(listar(w, { numero: '13' }).filas.length === 0, 'un número que no existe no encuentra nada (no confunde la fecha 12/12)');

r = listar(w, { secs: ['EGR-007-001-101-000007503', 'EGR-001-001-101-000025086'] });
ok(r.filas.length === 2 && r.filas.map(f => f.sec).join() === 'EGR-007-001-101-000007503,EGR-001-001-101-000025086', 'REINTENTAR: busca solo los que fallaron');

// ---- Detalles
ok(abrir(w, 'EGR-005-001-101-000008327') === 'ok' && w.toques.join() === 'detalles', 'abre SOLO Detalles (nunca Editar, Eliminar, Imprimir ni Contabilización)');
let d = leer(w);
ok(d.ok && d.productos.length === 1 && d.productos[0].codigo === '059320241123' && d.productos[0].cantidad === 1, 'lee el producto de la ventanita');
ok(d.totalDocumento === 1 && d.concepto === 'SOLICITA FERNANDO BACULIMA', 'lee No. artículos y el concepto de la ventanita');
ok(correr(w, CERRAR) === 'ok' && w.toques.includes('cerrar'), 'cierra la ventanita con la ✖');
ok(leer(w).ok === false, 'con la ventanita cerrada no lee nada viejo');
const firma1 = d.firma;
abrir(w, 'EGR-007-001-101-000007503'); d = leer(w);
ok(d.productos.length === 2 && d.productos[1].codigo === '2025122409004GD' && d.totalLeido === 7 && d.firma !== firma1, 'el segundo egreso: 2 productos, código con letras, 7 artículos');
ok(abrir(w, 'EGR-999') === 'no-fila', 'fila que no existe → avisa, no toca nada');

// ventanita que tarda en cargar (OneView lento): primero se ve vacía, luego llega
w = pagina(EGRESOS, { lento: true });
abrir(w, 'EGR-005-001-101-000008327');
ok(leer(w).ok === false, 'ventanita abierta pero aún sin productos → espera');
w.eval('pintar(pendiente)');
ok(leer(w).ok === true, 'cuando llegan los productos, los lee');

// la tabla de la lista no se confunde con productos (el secuencial parece un código)
w = pagina(EGRESOS);
ok(leer(w).ok === false, 'sin ventanita abierta, la lista de egresos no se lee como productos');

// ---- OneView real puede variar: encabezado y productos en tablas distintas, o una ventanita oculta por cada fila
dom0 = new JSDOM(`<table><tr><th>Secuencial</th></tr></table>
  <div id=a style="display:none"><table><tr><th>Código de barras</th><th>Producto</th><th>Unidad</th><th>Bodega</th><th>Cantidad</th></tr>
    <tr><td>999999999999</td><td>OCULTO</td><td>UNIDAD</td><td>X</td><td>9.00</td></tr></table></div>
  <div id=b><div>Concepto</div><div>PEDIDO LOCAL</div><div>Observaciones</div>
    <table><thead><tr><th>Código de barras</th><th>Producto</th><th>Unidad</th><th>Bodega</th><th>Cantidad</th></tr></thead></table>
    <table><tbody><tr><td>059320241123</td><td>PARLANTE</td><td>UNIDAD</td><td>RICAURTE</td><td>2.00</td></tr></tbody></table>
    <table><tr><td>No. artículos</td></tr><tr><td>2.00</td></tr></table></div>`, { runScripts: 'dangerously' });
dom0.window.Element.prototype.getClientRects = function () {
  for (let e = this; e; e = e.parentElement) if (e.style && e.style.display === 'none') return [];
  return [1];
};
d = leer(dom0.window);
ok(d.ok && d.productos.length === 1 && d.productos[0].producto === 'PARLANTE' && d.totalDocumento === 2,
  'encabezado y productos en tablas separadas: lee solo la ventanita visible (no la oculta)');
ok(d.concepto === 'PEDIDO LOCAL', 'concepto de la ventanita visible');

// ---- páginas y sesión
w = pagina(EGRESOS);
ok(correr(w, SIGUIENTE) === 'ok' && w.toques.join() === 'siguiente', 'toca "siguiente"');
w = pagina(PAG2, { pag2: true });
r = listar(w, { evento: 'LISTO' });
ok(r.pagina === '2' && r.filas.length === 1 && r.filas[0].sec === 'EGR-003-001-101-000016510', 'página 2: lee su LISTO');
let dom = new JSDOM('<h3>La sesión ha caducado.</h3><a href="#">Volver a la página principal</a>', { runScripts: 'dangerously' });
ok(listar(dom.window, { evento: 'LISTO' }).r === 'caducada', 'detecta "La sesión ha caducado"');
dom = new JSDOM('<form><input name=u><input type=password></form>', { runScripts: 'dangerously' });
ok(listar(dom.window, { evento: 'LISTO' }).r === 'login', 'detecta la pantalla de clave');
dom = new JSDOM('<p>Bienvenido</p>', { runScripts: 'dangerously' });
ok(listar(dom.window, { evento: 'LISTO' }).r === 'sin-lista', 'en Bienvenido dice que no hay lista');

// ---- Búsqueda de OneView (captura del 13 dic: al abrir la lista pone solo el día de hoy y sale vacía)
const BUSQUEDA = `<div>Búsqueda</div><form onsubmit="return false">
  <label>Fecha de comprobante desde</label><input name=fd value="13/12/2026"><button type=button>📅</button>
  <label>Fecha de comprobante hasta</label><input name=fh value="13/12/2026"><button type=button>📅</button>
  <label>Buscar</label><input name=q value="8327">
  <button type=button onclick="var v=function(n){return document.querySelector('[name='+n+']').value};toques.push('buscar:'+v('fd')+'-'+v('fh')+'-['+v('q')+']')">Buscar</button>
  <button type=button onclick="toques.push('limpiar')">Limpiar</button></form><button>Inactivo</button><div>Egresos por transferencia</div>`;
w = new JSDOM(BUSQUEDA, { runScripts: 'dangerously' }).window; w.toques = [];
const filtrar = (w, a, b, l) => JSON.parse(w.eval(FILTRAR.replace('(DESDE, HASTA, LIMPIAR)', '(' + JSON.stringify(a) + ',' + JSON.stringify(b) + ',' + l + ')')));
r = listar(w, { evento: 'LISTO' });
ok(r.r === 'sin-lista' && r.busqueda === true, 'lista vacía de hoy: sabe que hay formulario de Búsqueda');
r = filtrar(w, '28/11/2026', '13/12/2026', true);
ok(r.r === 'ok' && w.toques.join() === 'buscar:28/11/2026-13/12/2026-[]', 'pone los últimos 15 días, vacía "Buscar" y toca Buscar (no Limpiar)');
ok(filtrar(w, '28/11/2026', '13/12/2026', true).r === 'ya', 'si ya está así, no vuelve a buscar');
w.eval("document.querySelector('[name=q]').value='8327'");
ok(filtrar(w, '28/11/2026', '13/12/2026', false).r === 'ya', 'buscar por número (2.ª vuelta): no borra el número escrito');
ok(filtrar(pagina(EGRESOS), '28/11/2026', '13/12/2026', true).r === 'no', 'sin formulario de Búsqueda: no toca nada');

// la Búsqueda armada de otras formas: rótulos en <span>/<div> y casillas sin rótulo reconocible
for (const [nombre, html] of [
  ['rótulos en <span>', `<div><span>Fecha de comprobante desde</span><div><input name=fd value="13/12/2026"></div></div>
     <div><span>Fecha de comprobante hasta</span><div><input name=fh value="13/12/2026"></div></div>
     <div><span>Buscar</span><input name=q value="x"></div>`],
  ['solo por la fecha escrita', `<p>A</p><input name=fd value="13/12/2026"><p>B</p><input name=fh value="13/12/2026"><p>C</p><input name=q value="x">`],
]) {
  const ww = new JSDOM(`<form onsubmit="return false">${html}<button type=button onclick="var v=function(n){return document.querySelector('[name='+n+']').value};toques.push(v('fd')+'-'+v('fh')+'-['+v('q')+']')">Buscar</button><button type=button>Limpiar</button></form>`, { runScripts: 'dangerously' }).window;
  ww.toques = [];
  r = filtrar(ww, '28/11/2026', '13/12/2026', true);
  ok(r.r === 'ok' && ww.toques.join() === '28/11/2026-13/12/2026-[]', 'Búsqueda con ' + nombre + ': pone fechas, vacía Buscar y busca');
}

// ---- el lector de siempre sigue igual
dom = new JSDOM(`<p>EGR-001-002-003-000001234</p><table><tr><th>Código de barras</th><th>Producto</th><th>Unidad</th><th>Bodega</th><th>Cantidad</th></tr>
  <tr><td>059320241123</td><td>PARLANTE</td><td>UNIDAD</td><td>RICAURTE</td><td>2.00</td></tr></table>`, { runScripts: 'dangerously' });
const v = JSON.parse(dom.window.eval('(function(){window.__JAT_SOLO_EXTRAER=true;\n' + lector + '\n;return JSON.stringify(window.JATOneViewExtraer());})()'));
ok(v.ok && v.datos.productos.length === 1 && v.datos.meta.secuencial === 'EGR-001-002-003-000001234', 'IMPORTAR ESTE EGRESO (pantalla completa) funciona igual que antes');

console.log(fallas ? `\n${fallas} FALLAS` : '\nTodas bien');
process.exit(fallas ? 1 : 0);
