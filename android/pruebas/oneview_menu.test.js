// Prueba del recorrido por el menú de OneView (OneViewMenu.kt) con páginas simuladas como las capturas del 14 dic.
// Uso: NODE_PATH=<carpeta con jsdom>/node_modules node android/pruebas/oneview_menu.test.js
const fs = require('fs'), path = require('path'), { JSDOM } = require('jsdom');
const kt = fs.readFileSync(path.join(__dirname, '../app/src/main/java/ec/jat/controlsuite/OneViewMenu.kt'), 'utf8');
const JS = kt.split('const val PASO = """')[1].split('"""')[0];
let fallas = 0;
function ok(c, m) { console.log((c ? 'OK   ' : 'FALLA') + ' ' + m); if (!c) fallas++; }

// Menú lateral como el de OneView (Cambiar grupo y Cerrar sesion separados, migas de pan arriba)
const MENU = `<aside class="main-sidebar"><div class="user-panel"><a href="#" onclick="clic('grupo');return false">Cambiar grupo</a>
  <a href="#" onclick="clic('cerrar');return false">Cerrar sesion</a></div>
  <ul class="sidebar-menu"><li class="treeview"><a href="#" onclick="clic('ajustes');return false"><span>Ajustes</span></a></li>
  <li class="treeview"><a href="#" onclick="clic('transf');return false"><span>Transferencias de Mercadería</span><i class="caret"></i></a>
    <ul class="treeview-menu"><li><a href="#" onclick="clic('egreso');return false">Egreso por transferencia</a></li>
    <li><a href="#" onclick="clic('ingreso');return false">Ingreso por transferencia</a></li></ul></li></ul></aside>`;
const MIGAS = `<section class="content-header"><h1>Egreso por transferencia</h1><ol class="breadcrumb"><li><a href="#" onclick="clic('inicio');return false">Incio</a></li>
  <li><a href="#" onclick="clic('miga');return false">Transferencias de Mercadería</a></li><li class="active">Egreso por transferencia</li></ol></section>`;
const LISTA = MENU + MIGAS + `<div><label>Fecha de comprobante desde</label><input value="14/12/2026"></div><h3>Egresos por transferencia</h3>`;
const CADUCA = MENU + `<div class="modal"><h1>Session Expired</h1><p>The request cannot be completed correctly because it references an invalid or expired session.</p>
  <a href="#" onclick="clic('home');return false">Back to Home</a></div>`;
const BIENVENIDO = MENU + `<h1>Bienvenido</h1><p>Powered by redCapital</p>`;

function correr(html, accion) {
  const dom = new JSDOM(html, { runScripts: 'dangerously' });
  const w = dom.window; w.clics = [];
  w.clic = (q) => w.clics.push(q);
  const r = JSON.parse(w.eval(JS.replace('(ACCION)', '(' + JSON.stringify(accion) + ')')));
  return { r, clics: w.clics };
}

let t = correr(LISTA, 'ver');
ok(t.r.pantalla === 'lista' && !t.r.toco && t.clics.length === 0, 'lista de egresos → pantalla "lista", sin tocar nada');
t = correr(CADUCA, 'ver');
ok(t.r.pantalla === 'caducada', '"Session Expired" → pantalla "caducada"');
t = correr(BIENVENIDO, 'ver');
ok(t.r.pantalla === 'otra', 'Bienvenido → pantalla "otra"');
t = correr('<form><input name=u><input type=password></form>', 'grupo');
ok(t.r.pantalla === 'login' && !t.r.toco, 'pantalla de clave: no toca nada');

t = correr(LISTA, 'grupo');
ok(t.r.toco && t.clics.join() === 'grupo', 'toca "Cambiar grupo" y NO "Cerrar sesion"');
t = correr(CADUCA, 'home');
ok(t.r.toco && t.clics.join() === 'home', 'toca "Back to Home"');
t = correr(BIENVENIDO, 'transferencias');
ok(t.r.toco && t.clics.join() === 'transf', 'toca "Transferencias de Mercadería" del menú');
t = correr(LISTA, 'transferencias');
ok(t.r.toco && t.clics.join() === 'transf', 'con migas de pan: toca el menú, no la miga');
t = correr(LISTA, 'egresos');
ok(t.r.toco && t.clics.join() === 'egreso', 'toca "Egreso por transferencia" (no el título ni la miga, no Ingreso)');
t = correr(BIENVENIDO.replace('Cambiar grupo', 'Otra cosa'), 'grupo');
ok(!t.r.toco && t.clics.length === 0, 'sin "Cambiar grupo" en la pantalla: no toca nada');
t = correr(`<div class="user-panel"><a href="#" onclick="clic('mal');return false">Cambiar grupo Cerrar sesion</a></div>`, 'grupo');
ok(!t.r.toco, 'un solo enlace con "Cambiar grupo Cerrar sesion" juntos: no lo toca (podría cerrar sesión)');

// dentro de un marco (iframe del mismo sitio)
const dom = new JSDOM(`<iframe></iframe>`, { runScripts: 'dangerously' });
const w = dom.window; w.clics = [];
const fd = w.frames[0].document; fd.open(); fd.write(CADUCA.replace(/clic\(/g, 'parent.clics.push(')); fd.close();
const r = JSON.parse(w.eval(JS.replace('(ACCION)', '("home")')));
ok(r.pantalla === 'caducada' && r.toco && w.clics.join() === 'home', 'Session Expired dentro de un marco: lo ve y toca Back to Home');

console.log(fallas ? `\n${fallas} FALLA(S)` : '\nTodas bien');
process.exit(fallas ? 1 : 0);
