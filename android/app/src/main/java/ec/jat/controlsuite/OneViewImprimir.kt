package ec.jat.controlsuite

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lee lo que abre el botón "Imprimir" de la lista de OneView (13 dic 2026, idea de Jorge).
 * Imprimir abre, en la misma ventana, una página con el egreso completo (Información general, Detalle y
 * No. artículos) que en Chrome además manda a la impresora; dentro de la app no se imprime: se lee.
 * Si alguna vez OneView entrega un PDF (descarga), se descarga con la misma sesión.
 * (Se probó abrirla en una ventana aparte: OneView respondía "Session Expired".)
 * v1.0.40: dos maneras de abrirla. "internet": la app pide la página a OneView con la misma sesión, presentándose
 * como Chrome (sin la marca de app X-Requested-With) y con la lista como página de origen; "toque": un toque de
 * dedo real sobre el botón (no un clic hecho con código). Si OneView responde "Session Expired" se sabe al instante.
 */
class OneViewImprimir(private val web: WebView, private val lector: String) {

    /** Lo que se obtuvo: datos leídos de la página, o el PDF; si nada, el error con lo que se vio. */
    class Captura(val datos: JSONObject?, val pdf: ByteArray?, val error: String?, val expirada: Boolean = false)

    private val ui = Handler(Looper.getMainLooper())
    private var fin: ((Captura) -> Unit)? = null
    private var vuelta = 0
    private var leyendo = false
    /** true si "por internet" llegó a mostrar una página (la ventana ya no está en la lista). */
    var movioVentana = false
        private set

    /** Empieza a esperar lo que abra "Imprimir" (el clic lo hace quien llama, justo después). */
    fun esperar(listo: (Captura) -> Unit) {
        leyendo = false
        movioVentana = false
        fin = listo
        val v = ++vuelta
        ui.postDelayed({ if (v == vuelta) entregar(Captura(null, null, "Imprimir no abrió nada en $ESPERA_S s")) }, ESPERA_S * 1000L)
    }

    fun cancelar(motivo: String) { if (fin != null) entregar(Captura(null, null, motivo)) }

    private fun entregar(c: Captura) {
        val f = fin ?: return
        fin = null
        vuelta++
        f(c)
    }

    /** Lo llama la ventana de OneView al terminar de cargar una página: si es la de Imprimir, la lee. */
    fun paginaCargada(url: String): Boolean {
        if (fin == null || url.contains("ListaEgresos")) return false
        leerPagina(url, 0)
        return true
    }

    /** Lo llama la ventana de OneView cuando algo se descarga. Devuelve true si era nuestro (un PDF de Imprimir). */
    fun descarga(url: String): Boolean {
        if (fin == null) return false
        descargar(url)
        return true
    }

    /** Lee el egreso de la página; se reintenta unos segundos por si la página termina de armarse después. */
    private fun leerPagina(url: String, intento: Int) {
        if (intento == 0) { if (leyendo) return; leyendo = true }
        val v = vuelta
        val js = "(function(){try{window.__JAT_SOLO_EXTRAER=true;\n$lector\n;var r=window.JATOneViewExtraer();" +
            "var b=document.body;r.vi=(document.title||'')+' | '+document.querySelectorAll('tr').length+' filas | '+" +
            "String(b?(b.innerText||b.textContent):'').replace(/\\s+/g,' ').slice(0,160);" +
            "return JSON.stringify(r);}catch(x){return JSON.stringify({ok:false,error:String(x)});}})()"
        web.evaluateJavascript(js) { crudo ->
            if (v != vuelta) return@evaluateJavascript
            val r = try { JSONObject(JSONArray("[$crudo]").getString(0)) } catch (e: Exception) { JSONObject() }
            when {
                r.optBoolean("ok") -> entregar(Captura(r.optJSONObject("datos"), null, null))
                expirada(r.optString("vi")) -> entregar(Captura(null, null, "OneView respondió Session Expired", expirada = true))
                intento < REINTENTOS -> ui.postDelayed({ if (v == vuelta) leerPagina(url, intento + 1) }, 700)
                else -> entregar(Captura(null, null, "Imprimir abrió una página que no pude leer.\nSe veía: " +
                    r.optString("vi").ifEmpty { r.optString("error") }))
            }
        }
    }

    /**
     * Pide la página de Imprimir a OneView sin mover la ventana: misma sesión (cookies), identidad de Chrome, la lista
     * como página de origen (Referer) y sin la marca de app. Si llega el egreso, se muestra en la ventana y se lee.
     */
    fun porInternet(url: String, origen: String, listo: (Captura) -> Unit) {
        esperar(listo)
        val v = vuelta
        val ua = web.settings.userAgentString
        val cm = CookieManager.getInstance()
        Thread {
            var html: String? = null
            val c: Captura? = try {
                var dir = url
                var res: Captura? = null
                for (salto in 0..4) { // redirecciones a mano, para llevar las cookies en cada una
                    val con = URL(dir).openConnection() as HttpURLConnection
                    con.instanceFollowRedirects = false
                    con.connectTimeout = 20000
                    con.readTimeout = 30000
                    con.setRequestProperty("User-Agent", ua)
                    con.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    con.setRequestProperty("Accept-Language", "es-EC,es;q=0.9")
                    con.setRequestProperty("Referer", origen)
                    cm.getCookie(dir)?.let { con.setRequestProperty("Cookie", it) }
                    val codigo = con.responseCode
                    con.headerFields["Set-Cookie"]?.forEach { cm.setCookie(dir, it) } // la sesión sigue igual en la ventana
                    if (codigo in 300..399 && con.getHeaderField("Location") != null) {
                        dir = URL(URL(dir), con.getHeaderField("Location")).toString()
                        con.disconnect()
                        continue
                    }
                    val bytes = (if (codigo >= 400) con.errorStream else con.inputStream)?.use { it.readBytes() } ?: ByteArray(0)
                    val tipo = con.contentType ?: ""
                    con.disconnect()
                    res = when {
                        bytes.size > 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "%PDF" -> Captura(null, bytes, null)
                        else -> {
                            val t = texto(bytes, tipo)
                            if (expirada(t)) Captura(null, null, "OneView respondió Session Expired (por internet)", expirada = true)
                            else { html = t; null }
                        }
                    }
                    break
                }
                res
            } catch (e: Exception) {
                Captura(null, null, "No se pudo pedir la página: " + (e.message ?: e.javaClass.simpleName))
            }
            cm.flush()
            ui.post {
                if (v != vuelta) return@post
                val h = html
                if (c != null || h == null) { entregar(c ?: Captura(null, null, "OneView no respondió")); return@post }
                // se muestra la página que llegó (con su dirección real) y se lee como si se hubiera abierto
                leyendo = false
                movioVentana = true
                web.loadDataWithBaseURL(url, h, "text/html", "UTF-8", url)
                ui.postDelayed({ if (v == vuelta) leerPagina(url, 0) }, 900)
            }
        }.start()
    }

    private fun texto(b: ByteArray, tipo: String): String {
        val cs = Regex("charset=([\\w-]+)", RegexOption.IGNORE_CASE).find(tipo)?.groupValues?.get(1)
            ?: Regex("charset=[\"']?([\\w-]+)", RegexOption.IGNORE_CASE).find(String(b, 0, minOf(b.size, 2048), Charsets.ISO_8859_1))?.groupValues?.get(1)
        return try { String(b, charset(cs ?: "UTF-8")) } catch (e: Exception) { String(b, Charsets.UTF_8) }
    }

    /** Descarga con la misma sesión (cookies) y la misma identidad de navegador que la ventana de OneView. */
    private fun descargar(url: String) {
        val ua = web.settings.userAgentString
        val cookies = CookieManager.getInstance().getCookie(url)
        Thread {
            val c = try {
                val con = URL(url).openConnection() as HttpURLConnection
                con.connectTimeout = 20000
                con.readTimeout = 30000
                con.setRequestProperty("User-Agent", ua)
                if (cookies != null) con.setRequestProperty("Cookie", cookies)
                val bytes = con.inputStream.use { it.readBytes() }
                val tipo = con.contentType ?: "?"
                con.disconnect()
                if (bytes.size > 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "%PDF") Captura(null, bytes, null)
                else Captura(null, null, "Imprimir no entregó un PDF ($tipo)")
            } catch (e: Exception) {
                Captura(null, null, "No se pudo descargar el PDF: " + (e.message ?: e.javaClass.simpleName))
            }
            ui.post { entregar(c) }
        }.start()
    }

    companion object {
        fun expirada(t: String) = Regex("session expired|invalid or expired session", RegexOption.IGNORE_CASE).containsMatchIn(t)

        const val ESPERA_S = 25
        const val REINTENTOS = 12
    }
}
