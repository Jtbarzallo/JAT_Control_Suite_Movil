package ec.jat.controlsuite

import org.json.JSONObject

/**
 * Buscar un egreso por su número en la lista de egresos de OneView (13 dic 2026).
 * Jorge escribe el número en la ventana "Buscar egreso" de la app (como la ventana de la clave) y la app:
 *  1. busca en la lista la fila con ese número y toca su enlace para abrir el egreso;
 *  2. si no está a la vista, lo escribe en la casilla de búsqueda de OneView y toca Buscar;
 *  3. nunca toca enlaces de anular, eliminar, imprimir ni exportar.
 * fase "casilla" = no tocar filas, solo escribir en la casilla de búsqueda.
 * Devuelve un JSON: {r:"abrir"} {r:"buscando"} {r:"varios",filas:[...]} {r:"login"} {r:"nada"} {r:"sin-enlace"}.
 * Se prueba fuera del teléfono con android/pruebas/oneview_buscar.test.js.
 */
object OneViewBuscar {

    const val JS = """
(function(num, fase, elegir){
  function docs(w, l){
    try { l.push(w.document); } catch(e) { return l; }
    for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l);
    return l;
  }
  function res(o){ return JSON.stringify(o); }
  var todos = docs(window, []);
  var meta = String(num || '').replace(/\D/g, '').replace(/^0+/, '');
  if (!meta) return res({r:'nada'});
  for (var a = 0; a < todos.length; a++) if (todos[a].querySelector('input[type=password]')) return res({r:'login'});

  function limpio(t){ return (t || '').replace(/\s+/g, ' ').trim(); }
  function coincide(txt){
    var t = (txt || '').replace(/\b\d{1,4}[\/-]\d{1,2}[\/-]\d{1,4}\b/g, ' ')       // fechas
                       .replace(/\b\d{1,3}(?:[.,]\d{3})*[.,]\d{1,2}\b/g, ' ')        // montos
                       .replace(/\b\d{1,2}:\d{2}(?::\d{2})?\b/g, ' ');               // horas
    var toks = t.match(/\d[\d-]*\d|\d/g) || [];
    for (var i = 0; i < toks.length; i++) {
      var g = toks[i].split('-');
      var ult = g[g.length - 1].replace(/^0+/, '');
      var todo = toks[i].replace(/\D/g, '').replace(/^0+/, '');
      if (ult === meta || todo === meta) return true;
    }
    return false;
  }
  var PELIGRO = /anul|elimin|borr|quitar|imprim|pdf|excel|export|descarg|reversa|cancel/i;
  function rotulo(e){
    return limpio((e.textContent || '') + ' ' + (e.value || '') + ' ' + (e.getAttribute('title') || '') + ' ' + (e.getAttribute('alt') || '') +
      ' ' + (e.getAttribute('href') || '') + ' ' + (e.getAttribute('onclick') || ''));
  }
  function enlace(tr){
    var cands = tr.querySelectorAll('a[href],a[onclick],button,input[type=image],input[type=button],input[type=submit],img[onclick],span[onclick],td[onclick],div[onclick]');
    var seguros = [];
    for (var i = 0; i < cands.length; i++) if (!PELIGRO.test(rotulo(cands[i]))) seguros.push(cands[i]);
    for (var j = 0; j < seguros.length; j++) if (coincide(seguros[j].textContent)) return seguros[j];
    for (var k = 0; k < seguros.length; k++) if (/\bver\b|consult|detalle|abrir|mostrar|visualiz/i.test(rotulo(seguros[k]))) return seguros[k];
    if (tr.getAttribute('onclick') || tr.getAttribute('ondblclick')) return tr;
    return seguros[0] || null;
  }

  // 1) la fila con ese número
  var filas = [];
  for (var d = 0; d < todos.length; d++) {
    var trs = todos[d].querySelectorAll('tr');
    for (var f = 0; f < trs.length; f++) {
      var tr = trs[f];
      if (tr.querySelector('tr') || tr.querySelector('input[type=text],input:not([type]),select')) continue;
      if (coincide(tr.textContent)) filas.push(tr);
    }
  }
  if (filas.length && fase !== 'casilla') {
    var tr0 = filas.length === 1 ? filas[0] : (elegir >= 0 && elegir < filas.length ? filas[elegir] : null);
    if (!tr0) {
      var textos = [];
      for (var x = 0; x < filas.length && x < 15; x++) textos.push(limpio(filas[x].textContent).slice(0, 140));
      return res({r:'varios', filas: textos});
    }
    var e = enlace(tr0);
    if (!e) return res({r:'sin-enlace'});
    try { e.scrollIntoView({block:'center'}); } catch(z) {}
    if (e === tr0 && tr0.getAttribute('ondblclick') && !tr0.getAttribute('onclick'))
      tr0.dispatchEvent(new MouseEvent('dblclick', {bubbles:true}));
    else e.click();
    return res({r:'abrir'});
  }
  if (fase === 'buscado') return res({r:'nada'});

  // 2) la casilla de búsqueda de OneView
  var mejor = null, puntos = 0, textos2 = [];
  for (var d2 = 0; d2 < todos.length; d2++) {
    var doc = todos[d2], ins = doc.querySelectorAll('input');
    for (var n = 0; n < ins.length; n++) {
      var c = ins[n], tipo = (c.getAttribute('type') || 'text').toLowerCase();
      if (!/^(text|search|number|tel)$/.test(tipo) || c.disabled || c.readOnly) continue;
      try { var cs = doc.defaultView.getComputedStyle(c); if (cs.display === 'none' || cs.visibility === 'hidden') continue; } catch(z) {}
      textos2.push(c);
      var lab = '';
      if (c.id) { var l = doc.querySelector('label[for="' + c.id + '"]'); if (l) lab = l.textContent; }
      var celda = c.closest('td'), antes = celda && celda.previousElementSibling ? celda.previousElementSibling.textContent : '';
      var txt = [c.name, c.id, c.getAttribute('placeholder'), c.getAttribute('title'), c.getAttribute('aria-label'), lab, antes].join(' ');
      var p = 0;
      if (/n[uú]m|secu|egres|nro|n[°º]|no\.|docum|comprob/i.test(txt)) p += 3;
      if (/busc|search|filtr|consult|criterio|valor|texto/i.test(txt)) p += 2;
      if (/fecha|date|desde|hasta|usuario|clave/i.test(txt)) p -= 5;
      if (p > puntos) { puntos = p; mejor = c; }
    }
  }
  if (!mejor && textos2.length === 1) mejor = textos2[0];
  if (!mejor) return res({r:'nada'});
  var docB = mejor.ownerDocument, caja = mejor.form || docB;
  mejor.focus(); mejor.value = String(num);
  ['input','change','keyup'].forEach(function(t){ mejor.dispatchEvent(new Event(t, {bubbles:true})); });
  var botones = caja.querySelectorAll('button,input[type=submit],input[type=button],input[type=image],a,img,span[onclick],div[onclick]'), btn = null;
  for (var b = 0; b < botones.length; b++) {
    var r = rotulo(botones[b]);
    if (r.length < 80 && /busc|consult|filtr|search|\bir\b|aceptar|\bok\b/i.test(r) && !PELIGRO.test(r)) { btn = botones[b]; break; }
  }
  if (btn) btn.click();
  else if (mejor.form) { if (mejor.form.requestSubmit) mejor.form.requestSubmit(); else mejor.form.submit(); }
  else ['keydown','keypress','keyup'].forEach(function(t){
    mejor.dispatchEvent(new KeyboardEvent(t, {key:'Enter', code:'Enter', keyCode:13, which:13, bubbles:true}));
  });
  return res({r:'buscando'});
})(NUM, FASE, ELEGIR)
"""

    fun script(numero: String, fase: String, elegir: Int = -1): String =
        JS.replace("NUM, FASE, ELEGIR", JSONObject.quote(numero) + ", " + JSONObject.quote(fase) + ", " + elegir)

    /** true si el número del egreso abierto (p. ej. "EGR-001-002-000001234") termina en el número que escribió Jorge. */
    fun mismoNumero(secuencial: String, numero: String): Boolean {
        val n = numero.filter { it.isDigit() }.trimStart('0')
        if (n.isEmpty()) return false
        val grupos = Regex("\\d+").findAll(secuencial).map { it.value.trimStart('0') }.toList()
        return grupos.lastOrNull() == n || secuencial.filter { it.isDigit() }.trimStart('0') == n
    }
}
