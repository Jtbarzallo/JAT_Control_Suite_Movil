package ec.jat.controlsuite

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lee lo que abre el botón "Imprimir" de la lista de OneView (13 dic 2026, idea de Jorge).
 * Cómo es Imprimir (capturas de Jorge 21:38-21:40, v1.0.41): OneView muestra "Procesando", abre una **ventana nueva
 * en blanco** (about:blank) y ahí carga la página del egreso (Información general, Detalle, No. artículos), que en
 * Chrome además va a la impresora. Abrir el enlace directo da "Session Expired" (falta ese paso de "Procesando").
 * Antes la app mandaba esa ventana en blanco a Chrome y se perdía. Ahora la ventana nueva se abre DENTRO de la app,
 * encima de OneView: en el paquete se lee y se cierra sola; si Jorge toca Imprimir a mano, la ve y la cierra con Atrás.
 * Si alguna vez OneView entrega un PDF (descarga), se descarga con la misma sesión.
 */
class OneViewImprimir(
    private val web: WebView,
    private val lector: String,
    private val mostrar: (WebView) -> Unit,
    private val quitar: (WebView) -> Unit,
) {

    /** Lo que se obtuvo: datos leídos de la página, o el PDF; si nada, el error con lo que se vio. */
    class Captura(val datos: JSONObject?, val pdf: ByteArray?, val error: String?, val expirada: Boolean = false)

    private val ui = Handler(Looper.getMainLooper())
    private var fin: ((Captura) -> Unit)? = null
    private var vuelta = 0
    private var leyendo = false
    private var hija: WebView? = null

    val hijaAbierta get() = hija != null

    /** Empieza a esperar lo que abra "Imprimir" (el toque lo hace quien llama, justo después). */
    fun esperar(listo: (Captura) -> Unit) {
        cerrarHija()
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
        ui.post { cerrarHija() }
        f(c)
    }

    /** Cierra la ventana de Imprimir (también con el botón Atrás). */
    fun cerrarHija() {
        val h = hija ?: return
        hija = null
        try { quitar(h) } catch (e: Exception) { }
        try { h.stopLoading(); h.destroy() } catch (e: Exception) { }
    }

    /** Lo llama la ventana de OneView (onCreateWindow): la ventana nueva de Imprimir se abre aquí dentro. */
    @SuppressLint("SetJavaScriptEnabled")
    fun ventanaNueva(msg: Message?): Boolean {
        val transporte = msg?.obj as? WebView.WebViewTransport ?: return false
        cerrarHija()
        val h = WebView(web.context)
        hija = h
        h.setBackgroundColor(android.graphics.Color.WHITE)
        val s = h.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.javaScriptCanOpenWindowsAutomatically = true
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.builtInZoomControls = true
        s.displayZoomControls = false
        s.allowFileAccess = false
        s.userAgentString = web.settings.userAgentString
        CookieManager.getInstance().setAcceptThirdPartyCookies(h, true)
        h.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = afuera(request?.url)
            override fun onPageFinished(view: WebView?, url: String?) {
                if (fin != null && url != null && url != "about:blank") leerPagina(h, url, 0)
            }
        }
        h.webChromeClient = object : WebChromeClient() {
            override fun onCloseWindow(window: WebView?) { if (fin == null) cerrarHija() }
        }
        h.setDownloadListener { url, _, _, _, _ -> if (fin != null) descargar(url) else afuera(Uri.parse(url)) }
        mostrar(h)
        transporte.webView = h
        msg.sendToTarget()
        return true
    }

    /** Solo http/https/about/blob/data se quedan dentro; lo demás (whatsapp, mailto…) se abre afuera. */
    fun afuera(u: Uri?): Boolean {
        if (u == null) return false
        if (u.scheme in setOf("http", "https", "about", "blob", "data", "javascript")) return false
        try { web.context.startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (e: Exception) { }
        return true
    }

    /** Lo llama la ventana de OneView al terminar de cargar: si Imprimir abrió en la misma ventana, la lee. */
    fun paginaCargada(url: String): Boolean {
        if (fin == null || hija != null || url == "about:blank" || url.contains("ListaEgresos")) return false
        leerPagina(web, url, 0)
        return true
    }

    /** Lo llama la ventana de OneView cuando algo se descarga. Devuelve true si era nuestro (un PDF de Imprimir). */
    fun descarga(url: String): Boolean {
        if (fin == null) return false
        descargar(url)
        return true
    }

    /** Lee el egreso de la página; se reintenta unos segundos por si la página termina de armarse después. */
    private fun leerPagina(w: WebView, url: String, intento: Int) {
        if (intento == 0) { if (leyendo) return; leyendo = true }
        val v = vuelta
        val js = "(function(){try{window.__JAT_SOLO_EXTRAER=true;\n$lector\n;var r=window.JATOneViewExtraer();" +
            "var b=document.body;r.vi=(document.title||'')+' | '+document.querySelectorAll('tr').length+' filas | '+" +
            "String(b?(b.innerText||b.textContent):'').replace(/\\s+/g,' ').slice(0,160);" +
            "return JSON.stringify(r);}catch(x){return JSON.stringify({ok:false,error:String(x)});}})()"
        w.evaluateJavascript(js) { crudo ->
            if (v != vuelta) return@evaluateJavascript
            val r = try { JSONObject(JSONArray("[$crudo]").getString(0)) } catch (e: Exception) { JSONObject() }
            when {
                r.optBoolean("ok") -> entregar(Captura(r.optJSONObject("datos"), null, null))
                expirada(r.optString("vi")) -> entregar(Captura(null, null, "OneView respondió Session Expired", expirada = true))
                intento < REINTENTOS -> ui.postDelayed({ if (v == vuelta) leerPagina(w, url, intento + 1) }, 700)
                else -> entregar(Captura(null, null, "Imprimir abrió una página que no pude leer.\nSe veía: " +
                    r.optString("vi").ifEmpty { r.optString("error") } + "\nDirección: " + url.take(120)))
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
        const val ESPERA_S = 30
        const val REINTENTOS = 12
        fun expirada(t: String) = Regex("session expired|invalid or expired session", RegexOption.IGNORE_CASE).containsMatchIn(t)
    }
}
