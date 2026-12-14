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
 */
class OneViewImprimir(private val web: WebView, private val lector: String) {

    /** Lo que se obtuvo: datos leídos de la página, o el PDF; si nada, el error con lo que se vio. */
    class Captura(val datos: JSONObject?, val pdf: ByteArray?, val error: String?)

    private val ui = Handler(Looper.getMainLooper())
    private var fin: ((Captura) -> Unit)? = null
    private var vuelta = 0
    private var leyendo = false

    /** Empieza a esperar lo que abra "Imprimir" (el clic lo hace quien llama, justo después). */
    fun esperar(listo: (Captura) -> Unit) {
        leyendo = false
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
                intento < REINTENTOS -> ui.postDelayed({ if (v == vuelta) leerPagina(url, intento + 1) }, 700)
                else -> entregar(Captura(null, null, "Imprimir abrió una página que no pude leer.\nSe veía: " +
                    r.optString("vi").ifEmpty { r.optString("error") }))
            }
        }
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
        const val ESPERA_S = 25
        const val REINTENTOS = 12
    }
}
