package ec.jat.controlsuite

import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject

/**
 * Llegar a la lista de egresos POR EL MENÚ de OneView, como lo hace Jorge (14 dic 2026, capturas 19:26–19:29).
 * Abrir la lista con su dirección directa (loadUrl) deja a OneView con una página que no reconoce: al tocar
 * Imprimir responde "Session Expired". La receta de Jorge, que sí funciona:
 *   1) menú → "Cambiar grupo"  (OneView muestra "Session Expired")
 *   2) "Back to Home"          (queda en "Bienvenido", con la sesión al día)
 *   3) menú → "Transferencias de Mercadería" → "Egreso por transferencia"
 *   4) las fechas de los últimos 15 días las pone después LoteOneView (FILTRAR).
 * Si OneView pide la clave en medio, se espera: la ventana entra sola con la clave guardada.
 * El script se prueba fuera del teléfono con android/pruebas/oneview_menu.test.js.
 */
object OneViewMenuJS {

    /**
     * accion: "ver" (solo mira la pantalla), "grupo", "home", "transferencias", "egresos" (toca ese enlace).
     * Devuelve {pantalla: "login"|"caducada"|"lista"|"otra", toco: true/false}.
     */
    const val PASO = """
(function(accion){
  function docs(w, l){ try { l.push(w.document); } catch(e) { return l; } for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l); return l; }
  function limpio(t){ return String(t == null ? '' : t).replace(/ /g, ' ').replace(/\s+/g, ' ').trim(); }
  var todos = docs(window, []), pantalla = 'otra';
  for (var a = 0; a < todos.length; a++) {
    var d = todos[a], b = d.body;
    if (!b) continue;
    if (d.querySelector('input[type=password]')) { pantalla = 'login'; break; }
    var tx = b.textContent || '';
    if (/session expired|invalid or expired session|sesi[oó]n ha caducado/i.test(tx)) { pantalla = 'caducada'; break; }
    if (/fecha de comprobante desde/i.test(tx) && /egresos? por transferencia/i.test(tx)) pantalla = 'lista';
  }
  var textos = { grupo: /^cambiar grupo$/i, home: /^back to home$|^volver al inicio$/i,
    transferencias: /^transferencias de mercader[ií]a$/i, egresos: /^egreso por transferencia$/i };
  var meta = textos[accion], toco = false;
  if (meta && pantalla !== 'login') {
    var mejor = null, puntos = -1;
    for (var k = 0; k < todos.length; k++) {
      var els = todos[k].querySelectorAll('a,button,li,span,div');
      for (var e = 0; e < els.length; e++) {
        var el = els[e];
        if (!meta.test(limpio(el.textContent))) continue;
        // lo más adentro posible (el <a>, no el <li> que lo envuelve), y nunca las migas de pan ni el título
        if (el.querySelector('a,button') && !/^(A|BUTTON)$/.test(el.tagName)) continue;
        var cls = '', p = el;
        for (var n = 0; p && n < 6; n++, p = p.parentElement) cls += ' ' + (p.className && p.className.baseVal === undefined ? p.className : '') + ' ' + (p.id || '');
        if (/breadcrumb|miga|titulo|page-header|content-header/i.test(cls)) continue;
        var pts = (el.tagName === 'A' ? 3 : el.tagName === 'BUTTON' ? 2 : 0) + (/menu|sidebar|nav/i.test(cls) ? 2 : 0) + (el.getAttribute('href') || el.onclick ? 1 : 0);
        if (pts > puntos) { mejor = el; puntos = pts; }
      }
    }
    if (mejor) { mejor.click(); toco = true; }
  }
  return JSON.stringify({ pantalla: pantalla, toco: toco });
})(ACCION)
"""

    fun paso(accion: String) = PASO.replace("(ACCION)", "(" + JSONObject.quote(accion) + ")")
}

/**
 * Hace la receta paso a paso, mirando la pantalla cada PASO_MS. fin(true) = ya está en la lista de egresos;
 * fin(false) = no se pudo (quien llama abre la lista con la dirección directa, como antes).
 */
class MenuOneView(
    private val web: WebView,
    private val progreso: (String) -> Unit,
    private val fin: (Boolean) -> Unit,
) {
    private var fase = "grupo"      // grupo → caducar → home → transferencias → egresos → lista
    private var faseDesde = 0L
    private var ultimoToque = 0L
    private var limite = 0L
    private var terminado = false

    val activo get() = !terminado

    fun empezar() {
        limite = ahora() + LIMITE_MS
        cambiarFase("grupo")
        mirar()
    }

    fun detener() { terminado = true }

    private fun ahora() = System.currentTimeMillis()
    private fun cambiarFase(f: String) { fase = f; faseDesde = ahora(); ultimoToque = 0L }
    private fun enFase() = ahora() - faseDesde

    private fun acabar(ok: Boolean) {
        if (terminado) return
        terminado = true
        fin(ok)
    }

    private fun luego(f: () -> Unit) = web.postDelayed({ if (!terminado) f() }, PASO_MS)

    private fun js(accion: String, f: (JSONObject) -> Unit) = web.evaluateJavascript(OneViewMenuJS.paso(accion)) { crudo ->
        if (terminado) return@evaluateJavascript
        f(try { JSONObject(JSONArray("[$crudo]").getString(0)) } catch (e: Exception) { JSONObject() })
    }

    /** Toca el enlace solo si pasó un rato desde el último toque (para no tocar dos veces lo mismo). */
    private fun tocarSiToca(accion: String, siguiente: String) {
        if (ahora() - ultimoToque < RETOQUE_MS) { luego { mirar() }; return }
        js(accion) { r ->
            if (r.optBoolean("toco")) { ultimoToque = ahora(); if (siguiente != fase) { cambiarFase(siguiente); ultimoToque = ahora() } }
            luego { mirar() }
        }
    }

    private fun mirar() {
        if (ahora() > limite) { acabar(false); return }
        js("ver") { r ->
            val pantalla = r.optString("pantalla")
            when {
                pantalla == "login" -> { progreso("OneView pide la clave. Entrando…"); luego { mirar() } }
                // Session Expired en cualquier momento: "Back to Home"
                pantalla == "caducada" -> {
                    progreso("Session Expired → Back to Home…")
                    if (fase != "home") cambiarFase("home")
                    tocarSiToca("home", "home")
                }
                fase == "grupo" -> {
                    progreso("Menú → Cambiar grupo…")
                    js("grupo") { g ->
                        // sin "Cambiar grupo" en la pantalla: se sigue directo al menú de Transferencias
                        cambiarFase(if (g.optBoolean("toco")) "caducar" else "transferencias")
                        luego { mirar() }
                    }
                }
                // tocó Cambiar grupo y no salió Session Expired: se sigue igual
                fase == "caducar" -> if (enFase() > ESPERA_CADUCA_MS) { cambiarFase("transferencias"); mirar() } else luego { mirar() }
                // ya volvió a Bienvenido (o a otra página sin error): menú de Transferencias
                fase == "home" -> { cambiarFase("transferencias"); mirar() }
                fase == "transferencias" -> {
                    progreso("Menú → Transferencias de Mercadería…")
                    js("transferencias") { t ->
                        if (t.optBoolean("toco")) cambiarFase("egresos")
                        luego { mirar() }
                    }
                }
                fase == "egresos" -> {
                    if (enFase() < ABRIR_MS) { luego { mirar() }; return@js } // que se despliegue el submenú
                    progreso("Menú → Egreso por transferencia…")
                    js("egresos") { e ->
                        if (e.optBoolean("toco")) cambiarFase("lista")
                        else if (enFase() > REINTENTO_MS) cambiarFase("transferencias") // el submenú no se abrió: otra vez
                        luego { mirar() }
                    }
                }
                fase == "lista" -> when {
                    pantalla == "lista" && enFase() > ABRIR_MS -> acabar(true)
                    enFase() > REINTENTO_MS -> { cambiarFase("transferencias"); mirar() }
                    else -> luego { mirar() }
                }
                else -> luego { mirar() }
            }
        }
    }

    companion object {
        const val PASO_MS = 700L
        const val RETOQUE_MS = 4000L
        const val ESPERA_CADUCA_MS = 6000L
        const val ABRIR_MS = 900L
        const val REINTENTO_MS = 9000L
        const val LIMITE_MS = 60000L
    }
}
