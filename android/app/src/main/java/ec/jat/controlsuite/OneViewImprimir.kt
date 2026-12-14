package ec.jat.controlsuite

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Atrapa lo que abre el botón "Imprimir" de la lista de OneView (13 dic 2026, idea de Jorge).
 * - Si OneView entrega un PDF (descarga o ventana nueva con el PDF): se descarga con la sesión de OneView.
 * - Si abre una página de impresión: se lee con oneview/jat-oneview.js como cualquier egreso en pantalla.
 * Mientras espera, la ventana de OneView acepta ventanas nuevas; al terminar vuelve a abrir todo en la misma.
 */
class OneViewImprimir(private val web: WebView, private val lector: String) {

    /** Lo que se obtuvo: datos leídos de una página, o el PDF; si nada, error con lo que se vio. */
    class Captura(val datos: JSONObject?, val pdf: ByteArray?, val error: String?)

    private val ui = Handler(Looper.getMainLooper())
    private var fin: ((Captura) -> Unit)? = null
    private var hija: WebView? = null
    private var vuelta = 0
    private var leyendo = false

    /** Empieza a esperar lo que abra "Imprimir" (el clic lo hace quien llama, justo después). */
    fun esperar(listo: (Captura) -> Unit) {
        cerrarHija()
        leyendo = false
        fin = listo
        web.settings.setSupportMultipleWindows(true)
        val v = ++vuelta
        ui.postDelayed({ if (v == vuelta) entregar(Captura(null, null, "Imprimir no abrió nada en $ESPERA_S s")) }, ESPERA_S * 1000L)
    }

    fun cancelar(motivo: String) { if (fin != null) entregar(Captura(null, null, motivo)) }

    private fun entregar(c: Captura) {
        val f = fin ?: return
        fin = null
        vuelta++
        web.settings.setSupportMultipleWindows(false)
        ui.post { cerrarHija() }
        f(c)
    }

    private fun cerrarHija() {
        hija?.let { try { it.stopLoading(); it.destroy() } catch (e: Exception) { } }
        hija = null
    }

    /** Lo llama la ventana de OneView (WebChromeClient.onCreateWindow). */
    @SuppressLint("SetJavaScriptEnabled")
    fun ventanaNueva(msg: Message?): Boolean {
        if (fin == null || msg == null) return false
        val h = WebView(web.context)
        hija = h
        h.settings.javaScriptEnabled = true
        h.settings.domStorageEnabled = true
        h.settings.userAgentString = web.settings.userAgentString
        CookieManager.getInstance().setAcceptThirdPartyCookies(h, true)
        h.setDownloadListener { url, _, _, _, _ -> descargar(url) }
        h.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (fin != null && url != null && url != "about:blank") leerPagina(h, url)
            }
        }
        (msg.obj as? WebView.WebViewTransport)?.webView = h
        msg.sendToTarget()
        return true
    }

    /** Lo llama la ventana de OneView cuando algo se descarga (setDownloadListener). Devuelve true si era nuestro. */
    fun descarga(url: String): Boolean {
        if (fin == null) return false
        descargar(url)
        return true
    }

    /** Imprimir abrió la página en la misma ventana de OneView: se lee y se vuelve a la lista. */
    fun mismaVentana(url: String): Boolean {
        if (fin == null || url.contains("ListaEgresos")) return false
        leerPagina(web, url, despues = { if (web.canGoBack()) web.goBack() })
        return true
    }

    /**
     * Página de impresión: se lee el egreso; si trae el PDF incrustado, se descarga el PDF.
     * 13 dic 2026: se reintenta unos segundos (la página de Imprimir de OneView puede terminar de armarse después
     * de "cargar"), y si no se puede, el aviso dice qué había en la página.
     */
    private fun leerPagina(h: WebView, url: String, despues: () -> Unit = {}, intento: Int = 0) {
        if (intento == 0) { if (leyendo) return; leyendo = true }
        val v = vuelta
        val js = "(function(){try{window.__JAT_SOLO_EXTRAER=true;\n$lector\n;var r=window.JATOneViewExtraer();" +
            "var e=document.querySelector('embed[src],iframe[src],object[data]');r.pdf=e?(e.src||e.data||''):'';" +
            "var b=document.body;r.vi=(document.title||'')+' | '+document.querySelectorAll('tr').length+' filas, '+" +
            "document.querySelectorAll('iframe,frame').length+' marcos | '+String(b?(b.innerText||b.textContent):'').replace(/\\s+/g,' ').slice(0,160);" +
            "return JSON.stringify(r);}catch(x){return JSON.stringify({ok:false,error:String(x)});}})()"
        h.evaluateJavascript(js) { crudo ->
            if (v != vuelta) return@evaluateJavascript
            val r = try { JSONObject(JSONArray("[$crudo]").getString(0)) } catch (e: Exception) { JSONObject() }
            val pdf = r.optString("pdf")
            val listo = r.optBoolean("ok") || pdf.startsWith("http") || url.lowercase().contains("pdf")
            if (!listo && intento < REINTENTOS) {
                ui.postDelayed({ if (v == vuelta) leerPagina(h, url, despues, intento + 1) }, 700)
                return@evaluateJavascript
            }
            despues()
            when {
                r.optBoolean("ok") -> entregar(Captura(r.optJSONObject("datos"), null, null))
                pdf.startsWith("http") -> descargar(pdf)
                url.lowercase().contains("pdf") -> descargar(url)
                else -> entregar(Captura(null, null, "Imprimir abrió una página que no pude leer.\nSe veía: " +
                    r.optString("vi").ifEmpty { r.optString("error") } + "\nDirección: " + url.take(90)))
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
                con.disconnect()
                if (bytes.size > 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "%PDF") Captura(null, bytes, null)
                else Captura(null, null, "Imprimir no entregó un PDF (" + (con.contentType ?: "?") + ")")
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
