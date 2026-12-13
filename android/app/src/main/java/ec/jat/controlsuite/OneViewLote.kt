package ec.jat.controlsuite

import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject

/**
 * Traer egresos desde la lista de OneView (13 dic 2026).
 * Lee la tabla de "Egreso por transferencia" (Secuencial, Fecha, Bodega origen, Bodega destino, Concepto, Evento),
 * se queda con los que dicen LISTO (o con el número que buscó Jorge), abre "Detalles" de cada uno (ventanita solo
 * para ver), lee sus productos con oneview/jat-oneview.js y la cierra. Nunca toca Editar, Eliminar, Imprimir ni
 * Contabilización. Los scripts se prueban fuera del teléfono con android/pruebas/oneview_lote.test.js.
 */
object OneViewLoteJS {

    /** Lee la página de la lista. filtro = {"evento":"LISTO"}, {"numero":"8327"} o {"secs":[…]} (reintentar). */
    const val LISTAR = """
(function(f){
  function docs(w, l){
    try { l.push(w.document); } catch(e) { return l; }
    for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l);
    return l;
  }
  function limpio(t){ return String(t == null ? '' : t).replace(/ /g, ' ').replace(/\s+/g, ' ').trim(); }
  function res(o){ return JSON.stringify(o); }
  var todos = docs(window, []);
  for (var a = 0; a < todos.length; a++) {
    var b = todos[a].body;
    if (b && /sesi[oó]n ha caducado/i.test(b.textContent || '')) return res({r:'caducada'});
    if (todos[a].querySelector('input[type=password]')) return res({r:'login'});
  }
  var meta = String(f.numero || '').replace(/\D/g, '').replace(/^0+/, '');
  function esNumero(sec){
    if (!meta) return false;
    var g = sec.split('-'), ult = g[g.length - 1].replace(/\D/g, '').replace(/^0+/, '');
    return ult === meta || sec.replace(/\D/g, '').replace(/^0+/, '') === meta;
  }
  function celdas(tr){
    var c = [];
    for (var k = 0; k < tr.children.length; k++) if (/^T[DH]$/.test(tr.children[k].tagName)) c.push(tr.children[k]);
    return c;
  }
  for (var d = 0; d < todos.length; d++) {
    var trs = todos[d].querySelectorAll('tr');
    for (var h = 0; h < trs.length; h++) {
      var cab = celdas(trs[h]).map(function(c){ return limpio(c.textContent).toLowerCase(); });
      var ix = {};
      cab.forEach(function(t, i){
        if (ix.sec === undefined && /secuencial|uencial$/.test(t)) ix.sec = i;
        else if (ix.fecha === undefined && /^fecha/.test(t)) ix.fecha = i;
        else if (ix.origen === undefined && /origen/.test(t)) ix.origen = i;
        else if (ix.destino === undefined && /destino/.test(t)) ix.destino = i;
        else if (ix.concepto === undefined && /^concepto/.test(t)) ix.concepto = i;
        else if (ix.evento === undefined && /^evento/.test(t)) ix.evento = i;
      });
      if (ix.sec === undefined || ix.evento === undefined || ix.origen === undefined || ix.destino === undefined) continue;
      var tabla = trs[h].closest('table') || todos[d], filas = [], todas = 0, primera = '';
      var resto = tabla.querySelectorAll('tr');
      for (var r = 0; r < resto.length; r++) {
        var tr = resto[r];
        if (tr === trs[h] || tr.closest('table') !== tabla) continue;
        var c = celdas(tr);
        if (c.length <= ix.evento) continue;
        var sec = limpio(c[ix.sec].textContent).replace(/\s+/g, '');
        if (!/\d{3,}/.test(sec)) continue;
        todas++;
        if (!primera) primera = sec;
        var ev = limpio(c[ix.evento].textContent).toUpperCase();
        var ok = f.secs ? f.secs.indexOf(sec) >= 0 : f.numero ? esNumero(sec) : ev === String(f.evento || '').toUpperCase();
        if (!ok) continue;
        var det = false, ls = tr.querySelectorAll('a,button,input[type=button],span[onclick]');
        for (var q = 0; q < ls.length; q++) if (/detalle/i.test(limpio(ls[q].textContent || ls[q].value))) det = true;
        filas.push({ sec: sec, fecha: ix.fecha === undefined ? '' : limpio(c[ix.fecha].textContent),
          origen: limpio(c[ix.origen].textContent), destino: limpio(c[ix.destino].textContent),
          concepto: ix.concepto === undefined ? '' : limpio(c[ix.concepto].textContent), evento: ev, detalles: det });
      }
      var sig = null, activa = '', els = todos[d].querySelectorAll('a,li,span,button,input[type=button],input[type=submit]');
      for (var e = 0; e < els.length; e++) {
        var t = limpio(els[e].textContent || els[e].value);
        if (!sig && /^siguiente$/i.test(t)) sig = els[e];
        if (!activa && /^\d{1,3}$/.test(t) && /(^|\s)(active|actual|current|selected)(\s|$)/i.test((els[e].className || '') + ' ' + ((els[e].parentElement && els[e].parentElement.className) || ''))) activa = t;
      }
      var hayMas = !!sig && !/disabled/i.test((sig.className || '') + ' ' + ((sig.parentElement && sig.parentElement.className) || '')) && !sig.disabled;
      return res({r:'ok', filas: filas, todas: todas, firma: primera, pagina: activa, hayMas: hayMas});
    }
  }
  var busqueda = false;
  for (var z = 0; z < todos.length; z++) if (/fecha[^\n]{0,40}desde/i.test((todos[z].body && todos[z].body.textContent) || '')) busqueda = true;
  return res({r:'sin-lista', busqueda: busqueda});
})(FILTRO)
"""

    /**
     * Pone las fechas de la Búsqueda de OneView (13 dic 2026: al abrir la lista, OneView pone solo el día de hoy y
     * la lista puede salir vacía), vacía la casilla "Buscar" si se pide y toca el botón Buscar.
     * Devuelve {r:"ok"} (tocó Buscar), {r:"ya"} (ya estaba así) o {r:"no"} (no está el formulario); firma = primer
     * egreso que se veía antes, para esperar a que cambie la lista.
     */
    const val FILTRAR = """
(function(desde, hasta, limpiar){
  function docs(w, l){ try { l.push(w.document); } catch(e) { return l; } for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l); return l; }
  var todos = docs(window, []);
  for (var d = 0; d < todos.length; d++) {
    // 13 dic: el texto que va antes de cada casilla, venga en <label>, <span>, <div> o celda (antes solo <label>)
    var doc = todos[d], rotulo = '', campos = {}, fechas = [], textos = [];
    var cam = doc.createTreeWalker(doc.body || doc, 5 /* elementos y textos */);
    for (var nd = cam.nextNode(); nd; nd = cam.nextNode()) {
      if (nd.nodeType === 3) {
        var p = nd.parentElement && nd.parentElement.tagName;
        var t = String(nd.nodeValue || '').replace(/\s+/g, ' ').trim();
        if (t && !/^(SCRIPT|STYLE|OPTION|BUTTON|A)$/.test(p)) rotulo = t;
        continue;
      }
      if (nd.tagName !== 'INPUT') continue;
      var tipo = (nd.getAttribute('type') || 'text').toLowerCase();
      if (!/^(text|search)$/.test(tipo)) continue;
      if (/^\d{2}\/\d{2}\/\d{4}$/.test(nd.value)) fechas.push(nd); else textos.push(nd);
      if (/desde/i.test(rotulo) && !campos.desde) campos.desde = nd;
      else if (/hasta/i.test(rotulo) && !campos.hasta) campos.hasta = nd;
      else if (/^buscar:?$/i.test(rotulo) && !campos.buscar) campos.buscar = nd;
      rotulo = '';
    }
    // Si no se reconocen por el texto: las dos casillas con fecha (dd/mm/aaaa) son desde y hasta
    if ((!campos.desde || !campos.hasta) && fechas.length === 2) { campos.desde = fechas[0]; campos.hasta = fechas[1]; }
    if (campos.hasta && !campos.buscar) {
      for (var q = 0; q < textos.length; q++)
        if (campos.hasta.compareDocumentPosition(textos[q]) & 4) { campos.buscar = textos[q]; break; }
    }
    if (!campos.desde || !campos.hasta) continue;
    var m = String(doc.body.textContent || '').match(/EGR-\d{3}-\d{3}-\d{3}-\d+/);
    var firma = m ? m[0] : '';
    var cambia = campos.desde.value !== desde || campos.hasta.value !== hasta || (limpiar && campos.buscar && campos.buscar.value);
    if (!cambia) return JSON.stringify({r:'ya', firma: firma});
    var poner = function(c, v){
      c.value = v;
      try { if (window.jQuery) window.jQuery(c).val(v); } catch(x) {}
      ['input', 'change'].forEach(function(t){ c.dispatchEvent(new Event(t, {bubbles: true})); });
    };
    poner(campos.desde, desde); poner(campos.hasta, hasta);
    if (limpiar && campos.buscar) poner(campos.buscar, '');
    var bs = doc.querySelectorAll('button, input[type=submit], input[type=button], a');
    for (var b = 0; b < bs.length; b++) {
      if (/^buscar$/i.test(String(bs[b].textContent || bs[b].value || '').replace(/\s+/g, ' ').trim())) { bs[b].click(); return JSON.stringify({r:'ok', firma: firma}); }
    }
    var f = campos.desde.form;
    if (f) { if (f.requestSubmit) f.requestSubmit(); else f.submit(); return JSON.stringify({r:'ok', firma: firma}); }
    return JSON.stringify({r:'no'});
  }
  return JSON.stringify({r:'no'});
})(DESDE, HASTA, LIMPIAR)
"""

    /** Toca "siguiente" en la lista. */
    const val SIGUIENTE = """
(function(){
  function docs(w, l){ try { l.push(w.document); } catch(e) { return l; } for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l); return l; }
  var todos = docs(window, []);
  for (var d = 0; d < todos.length; d++) {
    var els = todos[d].querySelectorAll('a,button,input[type=button],input[type=submit],span,li');
    for (var e = 0; e < els.length; e++) {
      var t = String(els[e].textContent || els[e].value || '').replace(/\s+/g, ' ').trim();
      if (/^siguiente$/i.test(t) && !els[e].querySelector('a')) { els[e].click(); return 'ok'; }
    }
  }
  return 'no';
})()
"""

    /** Abre "Detalles" de la fila con ese secuencial. Nunca toca otro enlace de la fila. */
    const val ABRIR = """
(function(sec){
  function docs(w, l){ try { l.push(w.document); } catch(e) { return l; } for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l); return l; }
  var todos = docs(window, []);
  for (var d = 0; d < todos.length; d++) {
    var trs = todos[d].querySelectorAll('tr');
    for (var r = 0; r < trs.length; r++) {
      var tr = trs[r];
      if (tr.querySelector('tr')) continue;
      var c = tr.children, igual = false;
      for (var k = 0; k < c.length; k++) if (String(c[k].textContent || '').replace(/\s+/g, '') === sec) igual = true;
      if (!igual) continue;
      var ls = tr.querySelectorAll('a,button,input[type=button],span[onclick]');
      for (var q = 0; q < ls.length; q++) {
        var t = String(ls[q].textContent || ls[q].value || '').replace(/\s+/g, ' ').trim();
        if (/^detalles?$/i.test(t)) { ls[q].click(); return 'ok'; }
      }
      return 'sin-detalles';
    }
  }
  return 'no-fila';
})(SEC)
"""

    /** Cierra la ventanita de Detalles que está a la vista (la ✖ de arriba). */
    const val CERRAR = """
(function(){
  function docs(w, l){ try { l.push(w.document); } catch(e) { return l; } for (var i = 0; i < w.frames.length; i++) docs(w.frames[i], l); return l; }
  var todos = docs(window, []);
  for (var d = 0; d < todos.length; d++) {
    var els = todos[d].querySelectorAll('.close,[data-dismiss=modal],[data-bs-dismiss=modal],.ui-dialog-titlebar-close,.modal-header button,.modal-header a');
    for (var e = 0; e < els.length; e++) {
      try { if (!els[e].getClientRects().length) continue; } catch(x) {}
      els[e].click(); return 'ok';
    }
  }
  return 'no';
})()
"""

    fun filtrar(desde: String, hasta: String, limpiar: Boolean) = FILTRAR.replace("(DESDE, HASTA, LIMPIAR)",
        "(" + JSONObject.quote(desde) + ", " + JSONObject.quote(hasta) + ", " + limpiar + ")")
    fun listar(filtro: JSONObject) = LISTAR.replace("(FILTRO)", "(" + filtro.toString() + ")")
    fun abrir(sec: String) = ABRIR.replace("(SEC)", "(" + JSONObject.quote(sec) + ")")
}

/** Recorre la lista y lee los Detalles uno por uno. Todo va por evaluateJavascript, con esperas cortas. */
class LoteOneView(
    private val web: WebView,
    private val lector: String,
    private val filtro: JSONObject,
    private val maxPaginas: Int,
    private val alReentrar: () -> Unit,
    private val progreso: (String) -> Unit,
    private val fin: (Resultado) -> Unit,
    private val filtrarFechas: Boolean = true, // poner los últimos DIAS_ATRAS días en la Búsqueda de OneView
) {
    class Leido(val fila: JSONObject, val datos: JSONObject?, val error: String?)
    class Resultado(val leidos: List<Leido>, val hallado: Boolean, val error: String?, val detenido: Boolean)

    private val leidos = LinkedHashMap<String, Leido>()
    private var hallado = false
    private var detenido = false
    private var terminado = false
    private var paginas = 0
    private var reingresos = 0
    private var firmaPagina = ""
    private var ultimaFirma = ""
    private var listosPagina = 0
    private var filtradoEn = 0L

    fun empezar() {
        if (filtrarFechas) ponerFechas(ahora() + ESPERA_LISTA)
        else leerPagina(esperaCambio = false, hasta = ahora() + ESPERA_LISTA)
    }

    /** Pone "desde hace DIAS_ATRAS días hasta hoy" y vacía "Buscar"; luego lee la lista ya filtrada. */
    private fun ponerFechas(hasta: Long) {
        val f = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val hoy = java.time.LocalDate.now()
        progreso("Buscando egresos de los últimos $DIAS_ATRAS días…")
        js(OneViewLoteJS.filtrar(hoy.minusDays(DIAS_ATRAS).format(f), hoy.format(f), filtro.has("evento") || filtro.has("secs") || filtro.has("numero"))) { texto ->
            val r = try { JSONObject(texto) } catch (e: Exception) { JSONObject() }
            when {
                r.optString("r") == "ok" -> {
                    filtradoEn = ahora()
                    luego(1500) { leerPagina(false, ahora() + ESPERA_LISTA, distintaDe = r.optString("firma"), cambioHasta = ahora() + ESPERA_PAGINA) }
                }
                r.optString("r") == "ya" -> { filtradoEn = ahora(); leerPagina(false, ahora() + ESPERA_LISTA) }
                ahora() < hasta -> luego(PASO) { ponerFechas(hasta) } // la página aún carga, o pide la clave
                else -> leerPagina(false, ahora() + ESPERA_LISTA)
            }
        }
    }

    fun detener() {
        detenido = true
        terminar(null)
    }

    private fun ahora() = System.currentTimeMillis()
    private fun luego(ms: Long, f: () -> Unit) = web.postDelayed({ if (!terminado) f() }, ms)
    private fun js(codigo: String, f: (String) -> Unit) = web.evaluateJavascript(codigo) { crudo ->
        if (terminado) return@evaluateJavascript
        f(try { JSONArray("[$crudo]").getString(0) } catch (e: Exception) { "" })
    }

    private fun terminar(error: String?) {
        if (terminado) return
        terminado = true
        fin(Resultado(leidos.values.toList(), hallado, error, detenido))
    }

    private fun leerPagina(esperaCambio: Boolean, hasta: Long, distintaDe: String = "", cambioHasta: Long = 0L) {
        js(OneViewLoteJS.listar(filtro)) { texto ->
            val r = try { JSONObject(texto) } catch (e: Exception) { JSONObject() }
            when (r.optString("r")) {
                "ok" -> {
                    hallado = true
                    if (esperaCambio && r.optString("firma") == firmaPagina) {
                        if (ahora() < hasta) luego(PASO) { leerPagina(true, hasta) } else terminar(null)
                        return@js
                    }
                    // tras tocar Buscar: esperar la lista nueva (si no cambia en un rato, se usa la que hay)
                    if (distintaDe.isNotEmpty() && r.optString("firma") == distintaDe && ahora() < cambioHasta) {
                        luego(PASO) { leerPagina(false, hasta, distintaDe, cambioHasta) }
                        return@js
                    }
                    paginas++
                    firmaPagina = r.optString("firma")
                    val filas = r.optJSONArray("filas") ?: JSONArray()
                    listosPagina = filas.length()
                    val nuevas = (0 until filas.length()).map { filas.getJSONObject(it) }.filter { !leidos.containsKey(it.optString("sec")) }
                    progreso("Página ${r.optString("pagina").ifEmpty { paginas.toString() }}: ${filas.length()} egreso(s) encontrados")
                    procesar(nuevas, 0, r.optBoolean("hayMas"))
                }
                "caducada", "login" -> {
                    if (reingresos >= 2) { terminar("OneView cerró la sesión. Vuelve a intentar."); return@js }
                    reingresos++
                    paginas = 0
                    progreso("La sesión de OneView venció. Entrando de nuevo…")
                    alReentrar()
                    // al entrar de nuevo OneView vuelve a poner solo el día de hoy: se ponen otra vez las fechas
                    luego(3000) { if (filtrarFechas) ponerFechas(ahora() + ESPERA_LISTA + 15000) else leerPagina(false, ahora() + ESPERA_LISTA + 15000) }
                }
                else -> when {
                    // búsqueda hecha y la lista no aparece: no hay egresos en esas fechas
                    r.optBoolean("busqueda") && filtradoEn > 0 && ahora() - filtradoEn > ESPERA_VACIA -> { hallado = true; terminar(null) }
                    ahora() < hasta -> luego(PASO) { leerPagina(esperaCambio, hasta, distintaDe, cambioHasta) }
                    else -> terminar(when {
                        hallado -> null
                        r.optBoolean("busqueda") -> "OneView no mostró la lista: no pude poner las fechas de la Búsqueda. Pon tú las fechas, toca Buscar y vuelve a tocar 📦."
                        else -> "No encontré la lista de egresos de OneView."
                    })
                }
            }
        }
    }

    private fun procesar(filas: List<JSONObject>, i: Int, hayMas: Boolean) {
        if (i >= filas.size) { otraPagina(hayMas); return }
        val fila = filas[i]
        val sec = fila.optString("sec")
        progreso("Leyendo ${leidos.size + 1}: $sec\n${fila.optString("origen")} → ${fila.optString("destino")}")
        js(OneViewLoteJS.abrir(sec)) { r ->
            if (r == "ok") luego(800) { esperarDetalle(filas, i, hayMas, ahora()) }
            else {
                leidos[sec] = Leido(fila, null, if (r == "sin-detalles") "No tiene botón Detalles" else "No encontré la fila")
                procesar(filas, i + 1, hayMas)
            }
        }
    }

    private fun esperarDetalle(filas: List<JSONObject>, i: Int, hayMas: Boolean, desde: Long) {
        val fila = filas[i]
        val sec = fila.optString("sec")
        val codigo = "(function(){try{window.__JAT_SOLO_EXTRAER=true;\n$lector\n;return JSON.stringify(window.JATOneViewDetalle());}catch(e){return JSON.stringify({ok:false});}})()"
        js(codigo) { texto ->
            val d = try { JSONObject(texto) } catch (e: Exception) { JSONObject() }
            val pasado = ahora() - desde
            val firma = d.optString("firma")
            val nueva = d.optBoolean("ok") && firma != ultimaFirma
            val mismoConcepto = d.optBoolean("ok") && pasado > ESPERA_IGUAL && mismo(d.optString("concepto"), fila.optString("concepto"))
            when {
                nueva || mismoConcepto -> {
                    leidos[sec] = Leido(fila, armar(fila, d, repetido = !nueva), null)
                    ultimaFirma = firma
                    js(OneViewLoteJS.CERRAR) { luego(700) { procesar(filas, i + 1, hayMas) } }
                }
                pasado > ESPERA_DETALLE -> {
                    val diag = d.optString("diag").ifEmpty { "sin respuesta" }
                    leidos[sec] = Leido(fila, null, "No se pudo leer Detalles ($diag)")
                    js(OneViewLoteJS.CERRAR) { luego(700) { procesar(filas, i + 1, hayMas) } }
                }
                else -> luego(PASO) { esperarDetalle(filas, i, hayMas, desde) }
            }
        }
    }

    private fun mismo(a: String, b: String): Boolean {
        val x = a.uppercase().replace(Regex("\\s+"), " ").trim()
        val y = b.uppercase().replace(Regex("\\s+"), " ").trim()
        return x.isNotEmpty() && y.isNotEmpty() && (x.startsWith(y) || y.startsWith(x))
    }

    private fun armar(fila: JSONObject, d: JSONObject, repetido: Boolean): JSONObject {
        val meta = JSONObject()
            .put("secuencial", fila.optString("sec"))
            .put("fechaComprobante", fila.optString("fecha"))
            .put("bodegaOrigen", fila.optString("origen"))
            .put("bodegaDestino", fila.optString("destino"))
            .put("concepto", fila.optString("concepto"))
        if (!d.isNull("totalDocumento") && d.has("totalDocumento")) meta.put("totalDocumento", d.optDouble("totalDocumento"))
        if (repetido) meta.put("aviso", "Tiene los mismos productos que el egreso anterior. Revísalo en OneView.")
        return JSONObject()
            .put("jatOneView", 1)
            .put("leido", java.time.Instant.now().toString())
            .put("meta", meta)
            .put("productos", d.optJSONArray("productos") ?: JSONArray())
            .put("totalLeido", d.optDouble("totalLeido", 0.0))
    }

    private fun otraPagina(hayMas: Boolean) {
        val buscarNumero = filtro.has("numero")
        val faltan = filtro.optJSONArray("secs")?.let { leidos.size < it.length() }
        val seguir = hayMas && paginas < maxPaginas && when {
            faltan != null -> faltan
            buscarNumero -> leidos.isEmpty()
            else -> listosPagina > 0 || paginas < MIN_PAGINAS
        }
        if (!seguir) { terminar(null); return }
        progreso("Pasando a la página siguiente…")
        js(OneViewLoteJS.SIGUIENTE) { r ->
            if (r == "ok") luego(1200) { leerPagina(true, ahora() + ESPERA_PAGINA) } else terminar(null)
        }
    }

    companion object {
        const val PASO = 700L
        const val ESPERA_LISTA = 25000L
        const val ESPERA_PAGINA = 15000L
        const val ESPERA_DETALLE = 15000L
        const val ESPERA_IGUAL = 4000L
        const val MIN_PAGINAS = 2
        const val DIAS_ATRAS = 15L
        const val ESPERA_VACIA = 8000L
    }
}
