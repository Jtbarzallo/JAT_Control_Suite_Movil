// Prueba del lector de inicio de sesión de OneView (OneViewLogin.kt) con páginas simuladas.
// Uso: NODE_PATH=<carpeta con jsdom>/node_modules node android/pruebas/oneview_login.test.js
const fs = require('fs'), path = require('path'), { JSDOM } = require('jsdom');
const kt = fs.readFileSync(path.join(__dirname, '../app/src/main/java/ec/jat/controlsuite/OneViewLogin.kt'), 'utf8');
const JS = kt.split('const val JS = """')[1].split('"""')[0];
let fallas = 0;
function ok(c, m) { console.log((c ? 'OK   ' : 'FALLA') + ' ' + m); if (!c) fallas++; }

function pagina(html, guardado, auto, forzar) {
  const dom = new JSDOM(html, { runScripts: 'dangerously' });
  const w = dom.window, cap = [];
  w.JATClave = { capturar: (u, c) => cap.push([u, c]) };
  w.enviado = 0;
  const s = JS.replace('GUARDADO, AUTO, FORZAR', JSON.stringify(guardado) + ', ' + auto + ', ' + !!forzar);
  return { w, cap, r: () => w.eval(s) };
}
const G = { u: 'jtoledo', c: 'cl"a\\ve$1' };
const FORM = `<form onsubmit="return false"><input type=hidden name=x>
  <input type=text name=usuario><input type=password name=clave><input type=submit value=Ingresar onclick="window.enviado++;return false"></form>`;

let t = pagina('<p>Menú principal</p>', null, false);
ok(t.r() === 'sin-login', 'página sin clave → sin-login');

t = pagina(FORM, null, false);
ok(t.r() === 'login|', 'pantalla de clave sin datos guardados → login');
const d = t.w.document;
d.querySelector('[name=usuario]').value = 'pepe'; d.querySelector('[name=clave]').value = 'abc';
d.querySelector('[type=submit]').click();
ok(t.cap.length >= 1 && t.cap[0][0] === 'pepe' && t.cap[0][1] === 'abc', 'al tocar Ingresar avisa usuario y clave a la app');
ok(t.w.enviado === 1, 'el formulario se envía normal');
t.r(); d.querySelector('[type=submit]').click();
ok(t.w.enviado === 2 && t.cap.length <= 4, 'correr el lector dos veces no duplica avisos raros');

t = pagina(FORM, G, false);
ok(t.r() === 'login|jtoledo', 'con datos guardados y sin auto → llena y devuelve el usuario');
ok(t.w.document.querySelector('[name=usuario]').value === 'jtoledo' && t.w.document.querySelector('[name=clave]').value === G.c, 'llena usuario y clave (con comillas y símbolos)');
ok(t.w.enviado === 0, 'sin auto no envía');

t = pagina(FORM, G, true);
ok(t.r() === 'auto' && t.w.enviado === 1, 'con auto toca Ingresar una vez');

t = pagina(`<div><input id=u type=text><input type=password id=p>
  <span onclick="window.enviado++">Ingresar</span></div>`, G, true);
ok(t.r() === 'auto' && t.w.enviado === 1, 'sin <form>: encuentra el botón por el texto "Ingresar"');

t = pagina(`<form><input name=u><input type=password name=p></form>`, G, true);
t.w.HTMLFormElement.prototype.submit = function () { t.w.enviado++; };
ok(t.r() === 'auto' && t.w.enviado === 1, 'sin botón: envía el formulario');

t = pagina(FORM, G, false);
t.w.document.querySelector('[name=usuario]').value = 'otro';
t.r();
ok(t.w.document.querySelector('[name=usuario]').value === 'otro', 'no pisa lo que ya escribió Jorge');

// dentro de un marco
t = pagina('<iframe></iframe>', G, true);
const fd = t.w.frames[0].document; fd.open(); fd.write(FORM); fd.close();
t.w.frames[0].enviado = 0;
ok(t.r() === 'auto' && t.w.frames[0].enviado === 1, 'pantalla de clave dentro de un marco');

t = pagina(FORM, null, false);
t.w.document.querySelector('[name=usuario]').value = 'jtoledo';
ok(t.r() === 'login|jtoledo', 'devuelve el usuario que ya está escrito en la página');

t = pagina(FORM, { u: 'jtoledo', c: 'nueva' }, true, true);
t.w.document.querySelector('[name=usuario]').value = 'Jtoledo ';
t.w.document.querySelector('[name=clave]').value = 'vieja';
ok(t.r() === 'auto' && t.w.document.querySelector('[name=usuario]').value === 'jtoledo' && t.w.document.querySelector('[name=clave]').value === 'nueva' && t.w.enviado === 1,
   'desde la ventana de la app: reemplaza lo escrito (mayúscula, espacio) y toca Iniciar sesión');

t = pagina(`<form><input name=u><input type=password name=p><button type=button onclick="window.enviado++">Iniciar sesión</button></form>`, G, true);
ok(t.r() === 'auto' && t.w.enviado === 1, 'botón "Iniciar sesión" de tipo button (como el de OneView)');

// 14 dic: "incorrectos" solo cuando OneView lo escribe en la página
t = pagina(FORM, null, false);
ok(t.r() === 'login|', 'pantalla de clave normal → sin marca de error');
t = pagina('<p>Usuario y/o contraseña incorrectos</p>' + FORM, null, false);
ok(t.r() === 'login||e', 'OneView dice "Usuario y/o contraseña incorrectos" → marca |e');
t = pagina('<p>Usuario y/o contraseña incorrectos</p>' + FORM, G, false);
ok(t.r() === 'login|jtoledo|e', 'con usuario guardado y error → login|jtoledo|e');

console.log(fallas ? `\n${fallas} FALLAS` : '\nTodas las pruebas pasaron');
process.exit(fallas ? 1 : 0);
