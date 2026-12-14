// Prueba del atrapador de window.print() de OneView (OneViewImprimir.kt, ATRAPAR_PRINT, v1.0.42, 14 dic 2026).
// Idea de Jorge: Imprimir no abre el documento directo, abre la ventana de impresión; la app debe enterarse.
// Uso: NODE_PATH=<carpeta con jsdom>/node_modules node android/pruebas/oneview_imprimir.test.js
const fs = require('fs'), path = require('path'), { JSDOM } = require('jsdom');
const kt = fs.readFileSync(path.join(__dirname, '../app/src/main/java/ec/jat/controlsuite/OneViewImprimir.kt'), 'utf8');
const bloque = kt.split('const val ATRAPAR_PRINT = ')[1].split('})();"')[0] + '})();"';
// une las cadenas de Kotlin "a" + "b"
const ATRAPAR = eval(bloque.replace(/\n/g, ' ').replace(/^\s+|\s+$/g, ''));
let fallas = 0;
function ok(c, m) { console.log((c ? 'OK   ' : 'FALLA') + ' ' + m); if (!c) fallas++; }

function ventana(html, conPuente = true) {
  const dom = new JSDOM(html || '<body></body>', { runScripts: 'outside-only' });
  const w = dom.window, pedidos = [];
  if (conPuente) w.JATImpresora = { imprimir: () => pedidos.push(1) };
  w.print = () => pedidos.push('nativo');
  return { w, pedidos };
}

// 1. OneView llama print() al cargar el egreso → la app se entera (no el print nativo)
let a = ventana(); a.w.eval(ATRAPAR); a.w.eval('window.print()');
ok(a.pedidos.length === 1 && a.pedidos[0] === 1, 'print() de OneView avisa a la app');

// 2. Puesto dos veces (al empezar y al cargar) → un solo aviso por print()
a = ventana(); a.w.eval(ATRAPAR); a.w.eval(ATRAPAR); a.w.eval('window.print()');
ok(a.pedidos.length === 1, 'puesto dos veces no duplica el aviso');

// 3. Sin el puente (página ajena) → no rompe y print sigue igual
a = ventana('', false); let err = null;
try { a.w.eval(ATRAPAR); a.w.eval('window.print()'); } catch (e) { err = e; }
ok(!err && a.pedidos[0] === 'nativo', 'sin puente no rompe la página');

// 4. Puente que falla → la página de OneView no se cae
a = ventana(); a.w.JATImpresora = { imprimir: () => { throw new Error('x'); } }; err = null;
try { a.w.eval(ATRAPAR); a.w.eval('window.print(); window.sigue = 1'); } catch (e) { err = e; }
ok(!err && a.w.sigue === 1, 'si el puente falla, OneView sigue');

// 5. Varios print() (OneView a veces repite) → la app recibe cada uno (ella decide ignorar los repetidos)
a = ventana(); a.w.eval(ATRAPAR); a.w.eval('print(); print(); print()');
ok(a.pedidos.length === 3, 'print() sin "window." también se atrapa');

// 6. Patrón típico: onload → print
a = ventana(); a.w.eval(ATRAPAR); a.w.eval('window.onload = function(){ window.print(); }; window.onload()');
ok(a.pedidos.length === 1, 'onload → print() se atrapa');

// 7. Revisión en el código: "Session Expired" en la ventana nueva ya no corta al instante
ok(/expirada\(vio\) && w !== hija ->/.test(kt) && /ESPERA_EXPIRADA_MS/.test(kt), 'Session Expired de paso en la ventana nueva espera');
// 8. A mano abre la ventana de impresión del teléfono
ok(/fin == null\) \{ ventanaDeImpresion\(w\)/.test(kt) && /gestor\.print\(/.test(kt), 'a mano abre la ventana de impresión del teléfono');

console.log(fallas ? `\n${fallas} FALLAS` : '\nTodas bien');
process.exit(fallas ? 1 : 0);
