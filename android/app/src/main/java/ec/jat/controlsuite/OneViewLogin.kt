package ec.jat.controlsuite

import org.json.JSONObject

/**
 * Lector de la pantalla de inicio de sesión de OneView (12 dic 2026).
 * Busca la casilla de clave (también dentro de marcos), avisa a la app el usuario y la clave cuando
 * Jorge toca Ingresar (para preguntarle si se guardan) y, si ya están guardados, los escribe y entra solo.
 * Devuelve: "sin-login", "login|<usuario escrito en la página>[|e si OneView dice que están incorrectos]" (pantalla de clave) o "auto" (tocó Iniciar sesión).
 * forzar = escribir aunque la casilla ya tenga algo (cuando Jorge entra desde la ventana de la app).
 * La misma función se prueba fuera del teléfono con android/pruebas/oneview_login.test.js.
 */
object OneViewLogin {

    const val JS = """
(function(guardado, auto, forzar){
  function docs(w, lista){
    try { lista.push(w.document); } catch(e) { return lista; }
    for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], lista);
    return lista;
  }
  var todos = docs(window, []), d = null, p = null;
  for (var i = 0; i < todos.length && !p; i++) {
    var q = todos[i].querySelector('input[type=password]');
    if (q) { d = todos[i]; p = q; }
  }
  if (!p) return 'sin-login';
  var caja = p.form || d;
  var ins = caja.querySelectorAll('input'), u = null;
  for (var j = 0; j < ins.length; j++) {
    var e = ins[j];
    if (e === p) break;
    var t = (e.getAttribute('type') || 'text').toLowerCase();
    if (t === 'text' || t === 'email' || t === 'tel') u = e;
  }
  function avisar(){
    try { if (window.JATClave && p.value) window.JATClave.capturar(u ? u.value : '', p.value); } catch(x) {}
  }
  if (!p.__jat) {
    p.__jat = 1;
    if (p.form) p.form.addEventListener('submit', avisar, true);
    d.addEventListener('click', function(ev){
      var b = ev.target && ev.target.closest && ev.target.closest('button,input[type=submit],input[type=button],input[type=image],a');
      if (b) avisar();
    }, true);
    [u, p].forEach(function(c){
      if (c) c.addEventListener('keydown', function(ev){ if (ev.key === 'Enter' || ev.keyCode === 13) avisar(); }, true);
    });
  }
  // 14 dic: "|e" solo si OneView escribió en la página que el usuario o la clave están mal
  var malo = false;
  for (var m = 0; m < todos.length && !malo; m++) {
    var tx = (todos[m].body && todos[m].body.textContent) || '';
    malo = /(usuario|contrase[nñ]a|clave)[^.\n]{0,40}(incorrect|inv[aá]lid|no coincide)/i.test(tx);
  }
  function pantalla(){ return 'login|' + (u ? u.value : '') + (malo ? '|e' : ''); }
  if (!guardado) return pantalla();
  function poner(c, v){
    if (!c || (c.value && !forzar)) return;
    c.focus(); c.value = v;
    c.dispatchEvent(new Event('input', {bubbles: true}));
    c.dispatchEvent(new Event('change', {bubbles: true}));
  }
  poner(u, guardado.u);
  poner(p, guardado.c);
  if (!auto) return pantalla();
  var boton = caja.querySelector('button[type=submit],input[type=submit],input[type=image]');
  function porTexto(sel, masAdentro){
    var cand = caja.querySelectorAll(sel), elegido = null;
    for (var k = 0; k < cand.length; k++) {
      var txt = (cand[k].value || cand[k].textContent || '').trim();
      if (txt.length < 25 && /ingres|entrar|aceptar|iniciar|login|acceder/i.test(txt)) {
        if (!elegido) elegido = cand[k];
        else if (masAdentro && elegido.contains(cand[k])) elegido = cand[k];
        if (!masAdentro) break;
      }
    }
    return elegido;
  }
  if (!boton) boton = porTexto('button,input[type=button],a', false);
  if (!boton) boton = porTexto('span,div,td,img', true);
  avisar();
  if (boton) boton.click();
  else if (p.form) p.form.submit();
  else return pantalla();
  return 'auto';
})(GUARDADO, AUTO, FORZAR)
"""

    /** Script listo para evaluateJavascript, con los datos guardados (o null) ya escapados. */
    fun script(guardado: Clave.Datos?, auto: Boolean, forzar: Boolean = false): String {
        val g = if (guardado == null) "null"
        else JSONObject().put("u", guardado.usuario).put("c", guardado.clave).toString()
        return JS.replace("GUARDADO, AUTO, FORZAR", "$g, $auto, $forzar")
    }
}
