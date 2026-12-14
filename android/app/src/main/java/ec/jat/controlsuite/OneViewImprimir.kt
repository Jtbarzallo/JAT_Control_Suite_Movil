package ec.jat.controlsuite

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.print.PdfSilencioso
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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
 * v1.0.42 (14 dic, idea de Jorge, captura 09:22 "Session Expired"): Imprimir no muestra el documento directo, abre la
 * VENTANA DE IMPRESIÓN (window.print) y ahí se elige guardar como PDF o imprimir. Antes la app no atendía ese pedido
 * y daba por perdido el egreso al primer "Session Expired". Ahora:
 *  - el pedido de imprimir de OneView se atrapa desde que empieza la página (en la ventana nueva y en la de OneView);
 *  - a mano: se abre la ventana de impresión del teléfono (Guardar como PDF o la impresora, como en Chrome);
 *  - en el paquete: ese pedido es la señal de que el egreso ya está listo: se lee y se guarda el PDF solo;
 *  - un "Session Expired" en la ventana nueva ya no corta: se espera unos segundos más por si OneView sigue cargando.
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
    private var expiradaVista = false      // la ventana nueva mostró "Session Expired" (puede ser solo de paso)
    private var pidioImprimir = false      // OneView ya pidió la ventana de impresión en esta vuelta
    private var hijaExpirada = false       // la ventana nueva (no solo la de OneView) mostró "Session Expired"

    val hijaAbierta get() = hija != null

    /** Empieza a esperar lo que abra "Imprimir" (el toque lo hace quien llama, justo después). */
    fun esperar(listo: (Captura) -> Unit) {
        cerrarHija()
        leyendo = false
        expiradaVista = false
        hijaExpirada = false
        pidioImprimir = false
        fin = listo
        val v = ++vuelta
        ui.postDelayed({
            if (v != vuelta) return@postDelayed
            if (expiradaVista) entregar(Captura(null, null, "OneView respondió Session Expired", expirada = true))
            else entregar(Captura(null, null, "Imprimir no abrió nada en $ESPERA_S s"))
        }, ESPERA_S * 1000L)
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
        hijaExpirada = false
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
        prepararVentana(h)
        h.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = afuera(request?.url)
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                leyendo = false // página nueva (p. ej. después de "Procesando"): se vuelve a leer
                atraparImprimirTarde(h)
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                atraparImprimirTarde(h)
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

    /**
     * Prepara una ventana (la de OneView o la nueva de Imprimir) para atrapar window.print():
     * en vez de no hacer nada (así es dentro de las apps), avisa a la app. Se pone antes de que cargue la página.
     */
    @SuppressLint("JavascriptInterface")
    fun prepararVentana(w: WebView) {
        w.addJavascriptInterface(PuenteImprimir(w), "JATImpresora")
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT))
                WebViewCompat.addDocumentStartJavaScript(w, ATRAPAR_PRINT, setOf("*"))
        } catch (e: Exception) { }
    }

    /** Por si el teléfono no deja poner el script al empezar la página: se pone también al cargar. */
    fun atraparImprimirTarde(w: WebView) {
        try { w.evaluateJavascript(ATRAPAR_PRINT, null) } catch (e: Exception) { }
    }

    private inner class PuenteImprimir(private val w: WebView) {
        @JavascriptInterface
        fun imprimir() { ui.post { pedidoDeImprimir(w) } }
    }

    /** OneView pidió la ventana de impresión (lo que en Chrome sale al tocar Imprimir). */
    private fun pedidoDeImprimir(w: WebView) {
        if (fin == null) { ventanaDeImpresion(w); return } // a mano: Guardar como PDF o imprimir, lo elige Jorge
        if (pidioImprimir) return
        pidioImprimir = true
        if (!leyendo) leerPagina(w, w.url ?: "", 0, trasImprimir = true) // si ya se está leyendo, esa lectura sigue
    }

    /** La ventana de impresión del teléfono, con la página tal como OneView la quiere imprimir. */
    private fun ventanaDeImpresion(w: WebView) {
        try {
            val gestor = w.context.getSystemService(android.content.Context.PRINT_SERVICE) as PrintManager
            val nombre = (w.title ?: "").ifBlank { "Egreso OneView" }
            gestor.print(nombre, w.createPrintDocumentAdapter(nombre), null)
        } catch (e: Exception) { }
    }

    /** Guarda en PDF (sin mostrar nada) lo que imprimiría esa ventana; si no se puede, sigue sin PDF. */
    private fun conPdf(w: WebView, datos: JSONObject?, siNada: String) {
        val v = vuelta
        val archivo = File(w.context.cacheDir, "oneview_imprimir.pdf")
        var listo = false
        val seguir: (ByteArray?) -> Unit = seguir@{ pdf ->
            if (listo || v != vuelta) return@seguir
            listo = true
            if (datos == null && pdf == null) entregar(Captura(null, null, siNada))
            else entregar(Captura(datos, pdf, null))
        }
        ui.postDelayed({ seguir(null) }, ESPERA_PDF_MS) // si el PDF se demora, se sigue con lo leído
        try {
            PdfSilencioso.generar(w.createPrintDocumentAdapter("egreso"), archivo) { ok ->
                val bytes = if (ok) try { archivo.readBytes().takeIf { it.size > 4 && String(it, 0, 4, Charsets.ISO_8859_1) == "%PDF" } } catch (e: Exception) { null } else null
                ui.post { seguir(bytes) }
            }
        } catch (e: Throwable) { seguir(null) }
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

    /**
     * Lee el egreso de la página; se reintenta unos segundos por si la página termina de armarse después.
     * v1.0.42: un "Session Expired" en la ventana nueva puede ser solo de paso (OneView aún "Procesando"): se anota
     * y se sigue esperando la página buena o el pedido de imprimir; si no llega, se avisa al acabar la espera.
     * v1.0.43 (captura 09:42, Jorge: "cuando mando a imprimir se sale de sesión"): la ventana de OneView también
     * cae en "Session Expired" al imprimir; eso ya no corta: se sigue esperando la ventana nueva con el egreso.
     */
    private fun leerPagina(w: WebView, url: String, intento: Int, trasImprimir: Boolean = false) {
        if (intento == 0) { if (leyendo) return; leyendo = true }
        val v = vuelta
        val js = "(function(){try{window.__JAT_SOLO_EXTRAER=true;\n$lector\n;var r=window.JATOneViewExtraer();" +
            "var b=document.body;r.vi=(document.title||'')+' | '+document.querySelectorAll('tr').length+' filas | '+" +
            "String(b?(b.innerText||b.textContent):'').replace(/\\s+/g,' ').slice(0,160);" +
            "return JSON.stringify(r);}catch(x){return JSON.stringify({ok:false,error:String(x)});}})()"
        w.evaluateJavascript(js) { crudo ->
            if (v != vuelta) return@evaluateJavascript
            val r = try { JSONObject(JSONArray("[$crudo]").getString(0)) } catch (e: Exception) { JSONObject() }
            val vio = r.optString("vi").ifEmpty { r.optString("error") }
            when {
                r.optBoolean("ok") -> { leyendo = true; conPdf(w, r.optJSONObject("datos"), "") }
                expirada(vio) -> { // de paso: se espera la página siguiente o el pedido de imprimir
                    leyendo = false
                    if (w === hija) hijaExpirada = true
                    if (!expiradaVista) {
                        expiradaVista = true
                        esperarTrasExpirada(v)
                    }
                }
                intento < REINTENTOS -> ui.postDelayed({ if (v == vuelta) leerPagina(w, url, intento + 1, trasImprimir) }, 700)
                trasImprimir || pidioImprimir -> conPdf(w, null, "Imprimir abrió una página que no pude leer.\nSe veía: $vio\nDirección: " + url.take(120))
                else -> entregar(Captura(null, null, "Imprimir abrió una página que no pude leer.\nSe veía: " +
                    vio + "\nDirección: " + url.take(120)))
            }
        }
    }

    /** Tras un "Session Expired" se da un rato; si llegó la ventana nueva y se está leyendo bien, se le da más. */
    private fun esperarTrasExpirada(v: Int) {
        ui.postDelayed({
            if (v != vuelta) return@postDelayed
            if (hija == null || hijaExpirada) entregar(Captura(null, null, "OneView respondió Session Expired", expirada = true))
            // si no, la espera general (ESPERA_S) decide
        }, ESPERA_EXPIRADA_MS)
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
        const val ESPERA_PDF_MS = 15000L
        const val ESPERA_EXPIRADA_MS = 15000L
        /** window.print() de OneView avisa a la app (dentro de una app no hace nada). Se pone una sola vez. */
        const val ATRAPAR_PRINT = "(function(){try{if(window.__jatPrint||!window.JATImpresora)return;window.__jatPrint=1;" +
            "window.print=function(){try{JATImpresora.imprimir();}catch(e){}};}catch(e){}})();"
        fun expirada(t: String) = Regex("session expired|invalid or expired session", RegexOption.IGNORE_CASE).containsMatchIn(t)
    }
}
