// Prueba del buscador de egresos de OneView (OneViewBuscar.kt) con listas simuladas.
// Uso: NODE_PATH=<carpeta con jsdom>/node_modules node android/pruebas/oneview_buscar.test.js
const fs = require('fs'), path = require('path'), { JSDOM } = require('jsdom');
const kt = fs.readFileSync(path.join(__dirname, '../app/src/main/java/ec/jat/controlsuite/OneViewBuscar.kt'), 'utf8');
const JS = kt.split('const val JS = """')[1].split('"""')[0];
let fallas = 0;
function ok(c, m) { console.log((c ? 'OK   ' : 'FALLA') + ' ' + m); if (!c) fallas++; }

function pagina(html) {
  const dom = new JSDOM(html, { runScripts: 'dangerously' });
  const w = dom.window; w.toque = []; w.enviado = 0;
  return { w, r: (num, fase, elegir) => JSON.parse(w.eval(JS.replace('NUM, FASE, ELEGIR',
    JSON.stringify(num) + ', ' + JSON.stringify(fase || '') + ', ' + (elegir === undefined ? -1 : elegir)))) };
}
const fila = (n, fecha, extra) => `<tr><td><a href="#" onclick="toque.push('${n}');return false">EGR-001-002-${n}</a></td>
  <td>${fecha}</td><td>BODEGA RICAURTE</td><td>1.234,50</td>${extra || ''}</tr>`;
const LISTA = `<table><tr><th>Número</th><th>Fecha</th><th>Destino</th><th>Total</th></tr>
  ${fila('000001234', '2026-12-13')}${fila('000001235', '2026-12-13')}${fila('000011234', '2026-12-12')}</table>`;

let t = pagina(LISTA);
let r = t.r('1234');
ok(r.r === 'abrir' && t.w.toque.join() === '000001234', 'número corto 1234 abre EGR-…-000001234 (no el 11234)');
t = pagina(LISTA); r = t.r('000001235');
ok(r.r === 'abrir' && t.w.toque.join() === '000001235', 'con ceros adelante también lo encuentra');
t = pagina(LISTA); r = t.r('13');
ok(r.r !== 'abrir', 'el día de la fecha (13) no se confunde con un egreso');
t = pagina(LISTA); r = t.r('50');
ok(r.r !== 'abrir', 'los centavos de un monto no se confunden con un egreso');

t = pagina(`<table><tr><td>1234</td><td><a href="#" onclick="toque.push('anular');return false">Anular</a>
  <a href="#" onclick="toque.push('ver');return false">Ver</a></td></tr></table>`);
r = t.r('1234');
ok(r.r === 'abrir' && t.w.toque.join() === 'ver', 'nunca toca Anular: toca Ver');
t = pagina(`<table><tr><td>1234</td><td><a href="#" onclick="toque.push('x')">Eliminar</a></td></tr></table>`);
r = t.r('1234');
ok(r.r === 'sin-enlace' && !t.w.toque.length, 'si solo hay Eliminar no toca nada');

t = pagina(`<table><tr onclick="toque.push('fila')"><td>1234</td><td>Quito</td></tr></table>`);
r = t.r('1234');
ok(r.r === 'abrir' && t.w.toque.join() === 'fila', 'fila que se abre con un toque en la fila');

t = pagina(`<table><tr><td><a href="#" onclick="toque.push(1)">EGR-001-001-1234</a></td></tr>
  <tr><td><a href="#" onclick="toque.push(2)">EGR-001-002-1234</a></td></tr></table>`);
r = t.r('1234');
ok(r.r === 'varios' && r.filas.length === 2 && !t.w.toque.length, 'dos egresos con el mismo número: pregunta cuál');
r = t.r('1234', '', 1);
ok(r.r === 'abrir' && t.w.toque.join() === '2', 'abre el que Jorge eligió');

const BUSCADOR = `<form onsubmit="enviado++;return false"><table><tr><td>Fecha desde</td><td><input name=fdesde></td></tr>
  <tr><td>Número</td><td><input name=numero></td></tr>
  <tr><td><input type=button value="Buscar" onclick="toque.push(document.querySelector('[name=numero]').value)"></td></tr></table></form>
  <table><tr><td><a href="#">EGR-001-002-000009999</a></td></tr></table>`;
t = pagina(BUSCADOR); r = t.r('1234');
ok(r.r === 'buscando' && t.w.toque.join() === '1234' && t.w.document.querySelector('[name=fdesde]').value === '',
  'no está a la vista: lo escribe en la casilla "Número" (no en la fecha) y toca Buscar');
t = pagina(BUSCADOR); r = t.r('1234', 'buscado');
ok(r.r === 'nada', 'después de buscar, si no aparece, avisa (no busca en bucle)');

t = pagina(`<form onsubmit="enviado++;return false"><input name=criterio></form>`);
r = t.r('77');
ok(r.r === 'buscando' && t.w.enviado === 1, 'sin botón Buscar: envía el formulario');

t = pagina(`<form><input name=usuario><input type=password name=clave></form>`);
ok(t.r('1234').r === 'login', 'pantalla de clave → espera a que entre');

t = pagina(`<iframe></iframe>`);
t.w.frames[0].document.body.innerHTML = `<table><tr><td><a href="#" onclick="parent.toque.push('marco');return false">1234</a></td></tr></table>`;
r = t.r('1234');
ok(r.r === 'abrir' && t.w.toque.join() === 'marco', 'la lista dentro de un marco');

t = pagina('<p>Inicio</p>');
ok(t.r('1234').r === 'nada', 'página sin lista ni casilla → nada');
ok(t.r('abc').r === 'nada', 'sin números → nada');

console.log(fallas ? `\n${fallas} FALLAS` : '\nTodas bien');
process.exit(fallas ? 1 : 0);
