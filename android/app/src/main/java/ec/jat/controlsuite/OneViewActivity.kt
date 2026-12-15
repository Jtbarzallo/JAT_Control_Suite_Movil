package ec.jat.controlsuite

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.KeyEvent
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/**
 * Ventana "OneView" dentro de la app (24 nov 2026).
 * Jorge inicia sesión aquí mismo (la app no guarda usuario ni contraseña; solo la sesión, como Chrome),
 * abre el egreso y toca IMPORTAR ESTE EGRESO A JAT. Se lee la tabla con oneview/jat-oneview.js
 * (el mismo lector del marcador de Chrome) y el egreso entra a JAT por el mismo camino que el PDF.
 */
class OneViewActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var titulo: TextView
    private lateinit var carga: ProgressBar

    // Inicio de sesión (12 dic 2026): usuario/clave que Jorge acaba de escribir, esperando a ver si entró
    private var capturado: Clave.Datos? = null
    private var autoIntentado = false
    private var intentoVentana = false   // entró desde la ventana "Entrar a OneView" de la app
    private var guardarAlEntrar = false  // marcó "Guardar en este teléfono" en esa ventana
    private var ventanaAbierta = false
    private var cargas = 0
    private var ventanaEnCarga = -1
    private var irAEgresos = true // al abrir la ventana, la primera página de OneView ya dentro lleva a Egresos

    // Buscar egreso por número (13 dic 2026): Jorge escribe el número y la app lo abre y pregunta si lo importa
    private var pedirNumero = true       // al llegar a la lista de egresos se abre sola la ventana "Buscar egreso"
    private var buscando: String? = null
    private var faseBusqueda = ""        // "", "buscado" (ya lo escribió en la casilla de OneView), "abrir" (tocó el egreso)
    private var elegido = -1
    private var limiteBusqueda = 0L
    private var vueltaBusqueda = 0
    private var lote: LoteOneView? = null   // "Todos los LISTO" o búsqueda por número en la lista
    private val impresora by lazy { OneViewImprimir(web, lector(), ::mostrarImprimir, ::quitarImprimir) } // atrapa lo que abre "Imprimir"
    private var menu: MenuOneView? = null   // v1.0.44: llegar a la lista por el menú (receta de Jorge, 14 dic)

    private val azul = Color.parseColor("#0A1F44")
    private val oro = Color.parseColor("#C9A227")
    private val fondo = Color.parseColor("#0A1322")

    private fun dp(v: Int): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun boton(texto: String, colorFondo: Int, colorTexto: Int, tam: Float, borde: Int? = null): Button {
        val b = Button(this)
        b.text = texto
        b.isAllCaps = false
        b.setTextColor(colorTexto)
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, tam)
        b.typeface = Typeface.DEFAULT_BOLD
        val g = GradientDrawable()
        g.setColor(colorFondo)
        g.cornerRadius = dp(12).toFloat()
        if (borde != null) g.setStroke(dp(2), borde)
        b.background = g
        b.setPadding(dp(10), dp(6), dp(10), dp(6))
        b.stateListAnimator = null
        return b
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val raiz = LinearLayout(this)
        raiz.orientation = LinearLayout.VERTICAL
        raiz.setBackgroundColor(fondo)

        // ---- barra de arriba
        val barra = LinearLayout(this)
        barra.orientation = LinearLayout.HORIZONTAL
        barra.gravity = Gravity.CENTER_VERTICAL
        barra.setPadding(dp(8), dp(8), dp(8), dp(8))
        val volver = boton("← JAT", azul, Color.WHITE, 18f, oro)
        volver.setOnClickListener { finish() }
        titulo = TextView(this)
        titulo.text = "OneView"
        titulo.setTextColor(Color.WHITE)
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        titulo.typeface = Typeface.DEFAULT_BOLD
        titulo.maxLines = 1
        titulo.setPadding(dp(10), 0, dp(10), 0)
        val egresos = boton("🔍 Egreso", oro, Color.parseColor("#0A1322"), 17f)
        egresos.setOnClickListener { ventanaBuscar() }
        val mas = boton("Más", azul, Color.WHITE, 16f, oro)
        mas.setOnClickListener { opciones() }
        val recargar = boton("⟳", azul, Color.WHITE, 20f, oro)
        recargar.setOnClickListener { web.reload() }
        barra.addView(volver, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)))
        barra.addView(titulo, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        barra.addView(egresos, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)).apply { marginEnd = dp(6) })
        barra.addView(recargar, LinearLayout.LayoutParams(dp(56), dp(52)).apply { marginEnd = dp(6) })
        barra.addView(mas, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)))
        raiz.addView(barra, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        carga = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        carga.max = 100
        carga.visibility = View.GONE
        raiz.addView(carga, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)))

        // ---- OneView
        web = WebView(this)
        web.setBackgroundColor(Color.WHITE)
        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.javaScriptCanOpenWindowsAutomatically = true
        s.setSupportMultipleWindows(true) // v1.0.41: Imprimir abre una ventana nueva (about:blank) y ahí el egreso
        s.useWideViewPort = true
        s.loadWithOverviewMode = true
        s.setSupportZoom(true)
        s.builtInZoomControls = true
        s.displayZoomControls = false
        s.allowFileAccess = false
        s.allowContentAccess = false
        s.cacheMode = WebSettings.LOAD_DEFAULT
        // OneView se abre como en Chrome (sin la marca "wv" de las apps), que es donde sí deja entrar
        s.userAgentString = s.userAgentString.replace("; wv", "").replace(Regex("Version/\\d+\\.\\d+ "), "")
        s.saveFormData = false
        web.addJavascriptInterface(PuenteClave(), "JATClave")
        impresora.prepararVentana(web) // v1.0.42: el "imprimir" de OneView abre la ventana de impresión del teléfono
        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(web, true)
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                // about:blank (ventana de Imprimir) se queda dentro; antes se iba a Chrome
                return impresora.afuera(request?.url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                carga.visibility = View.GONE
                titulo.text = buscando?.let { "Buscando egreso $it…" } ?: view?.title?.takeIf { it.isNotBlank() } ?: "OneView"
                cargas++
                impresora.atraparImprimirTarde(web)
                if (url != null && impresora.paginaCargada(url)) return // página de "Imprimir" del paquete: se lee
                if (esOneView(url)) {
                    if (pedirNumero && buscando == null && (url ?: "").contains("ListaEgresos")) {
                        pedirNumero = false
                        ventanaBuscar()
                    }
                    revisarLogin(true)
                    // por si la pantalla de clave está en un marco que carga después
                    web.postDelayed({ if (esOneView(web.url)) revisarLogin(false) }, 1200)
                }
            }

            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame != true) return
                carga.visibility = View.GONE
                aviso("No se pudo abrir OneView.\n\n" + (error?.description ?: "Error desconocido") +
                    "\n\nRevisa el internet y toca ⟳. Si sigue igual, envíale a Claude este mensaje.")
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?): Boolean =
                impresora.ventanaNueva(resultMsg)

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                carga.progress = newProgress
                carga.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }

            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                val r = result ?: return false
                dialogo().setMessage(message ?: "")
                    .setPositiveButton("Aceptar") { _, _ -> r.confirm() }
                    .setOnCancelListener { r.confirm() }.mostrar()
                return true
            }

            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                val r = result ?: return false
                dialogo().setMessage(message ?: "")
                    .setPositiveButton("Aceptar") { _, _ -> r.confirm() }
                    .setNegativeButton("Cancelar") { _, _ -> r.cancel() }
                    .setOnCancelListener { r.cancel() }.mostrar()
                return true
            }
        }
        web.setDownloadListener { url, _, _, _, _ ->
            if (impresora.descarga(url)) return@setDownloadListener // PDF de "Imprimir" en el paquete
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) {
            }
        }
        raiz.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // ---- botón grande de abajo
        val importar = boton("📥 IMPORTAR\nESTE EGRESO", oro, Color.parseColor("#0A1322"), 18f)
        importar.setOnClickListener { importar() }
        // 13 dic 2026: trae de una vez todos los egresos que dicen LISTO en la lista
        val listos = boton("📦 TRAER TODOS\nLOS LISTO", azul, Color.WHITE, 18f, oro)
        listos.setOnClickListener { traerListos() }
        val pie = LinearLayout(this)
        pie.setPadding(dp(10), dp(8), dp(10), dp(10))
        pie.addView(importar, LinearLayout.LayoutParams(0, dp(72), 1f).apply { marginEnd = dp(8) })
        pie.addView(listos, LinearLayout.LayoutParams(0, dp(72), 1f))
        raiz.addView(pie, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(raiz)
        // Siempre desde el inicio: un enlace viejo de OneView trae datos de una sesión vencida y no deja entrar
        getSharedPreferences("oneview", MODE_PRIVATE).edit().remove("ultima").apply()
        web.loadUrl(OneView.INICIO)
    }

    private fun esOneView(url: String?): Boolean =
        try { Uri.parse(url ?: "").host?.let { it == "lavictoria.ec" || it.endsWith(".lavictoria.ec") } == true } catch (e: Exception) { false }

    /** Llena y entra solo con la clave guardada; si ya entró, guarda la clave y va a Egresos. */
    private fun revisarLogin(primeraVez: Boolean) {
        val guardado = Clave.leer(this)
        val auto = guardado != null && !autoIntentado
        val carga = cargas
        web.evaluateJavascript(OneViewLogin.script(guardado, auto)) { crudo ->
            val r = try { JSONArray("[$crudo]").getString(0) } catch (e: Exception) { "" }
            val tipo = r.substringBefore('|')
            when {
                tipo == "auto" -> { autoIntentado = true; irAEgresos = true }
                tipo == "login" -> {
                    irAEgresos = true
                    val partes = r.split('|')
                    // 14 dic: solo se dice "incorrectos" si OneView lo escribió en la página (antes salía también
                    // cuando OneView volvía a mostrar la pantalla de clave por otra razón, aunque la clave estaba bien)
                    val fallo = partes.getOrNull(2) == "e"
                    if (!intentoVentana) capturado = null
                    if (ventanaEnCarga != carga && !ventanaAbierta) {
                        ventanaEnCarga = carga
                        val enPagina = partes.getOrElse(1) { "" }
                        ventanaEntrar(enPagina.ifBlank { guardado?.usuario ?: "" }, fallo)
                    }
                }
                tipo == "sin-login" && primeraVez -> yaEntro()
            }
        }
    }

    private fun yaEntro() {
        val nuevo = capturado
        capturado = null
        autoIntentado = false // entró: si la sesión vence, la próxima vez vuelve a entrar solo
        if (nuevo != null && nuevo != Clave.leer(this)) {
            if (intentoVentana && guardarAlEntrar) {
                if (!Clave.guardar(this, nuevo)) aviso("Entraste, pero no se pudo guardar la clave en este teléfono.")
            } else if (!intentoVentana) preguntarGuardar(nuevo)
        }
        intentoVentana = false
        if (irAEgresos) {
            irAEgresos = false
            // si ya va por el menú o hay un paquete en curso, ellos siguen solos (no se interrumpe)
            if (menu == null && lote == null) irPorMenu { preguntarNumero() }
        }
    }

    /** Al llegar a la lista por primera vez se abre sola la ventana "Buscar egreso". */
    private fun preguntarNumero() {
        if (pedirNumero && buscando == null && lote == null) { pedirNumero = false; ventanaBuscar() }
    }

    /**
     * v1.0.44 (14 dic 2026, receta de Jorge): menú → Cambiar grupo → Back to Home → menú → Transferencias de
     * Mercadería → Egreso por transferencia. Si el menú no responde, abre la lista con la dirección directa (como antes).
     */
    private fun irPorMenu(progreso: (String) -> Unit = { titulo.text = it }, siguiente: () -> Unit) {
        menu?.detener()
        val m = MenuOneView(web, progreso) { ok ->
            menu = null
            titulo.text = web.title?.takeIf { it.isNotBlank() } ?: "OneView"
            if (ok) siguiente()
            else { web.loadUrl(OneView.EGRESOS); web.postDelayed({ siguiente() }, 2500) }
        }
        menu = m
        m.empezar()
    }

    /**
     * Ventana propia para entrar (13 dic 2026): en la casilla de la página el teclado podía cambiar la clave
     * sin que Jorge lo viera (mayúscula, espacio) y OneView decía "usuario y/o contraseña incorrectos".
     * Aquí la letra es grande, se puede ver la clave y la app la pone en OneView y toca Iniciar sesión.
     */
    private fun ventanaEntrar(usuarioInicial: String, fallo: Boolean) {
        ventanaAbierta = true
        val caja = LinearLayout(this)
        caja.orientation = LinearLayout.VERTICAL
        caja.setPadding(dp(22), dp(14), dp(22), dp(4))
        fun texto(t: String, color: Int = Color.BLACK, tam: Float = 19f) = TextView(this).apply {
            text = t; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, tam); typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(2))
        }
        if (fallo) caja.addView(texto("OneView dijo que el usuario o la clave están incorrectos. Toca \"Mostrar clave\" y revisa letra por letra.", Color.parseColor("#B00020")))
        val tipoTexto = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        val tipoClave = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        caja.addView(texto("Usuario"))
        val usuario = EditText(this).apply {
            setText(usuarioInicial); inputType = tipoTexto; setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f); setTextColor(Color.BLACK)
            typeface = Typeface.DEFAULT_BOLD; isSingleLine = true
        }
        caja.addView(usuario)
        caja.addView(texto("Clave"))
        val clave = EditText(this).apply {
            inputType = tipoClave; setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f); setTextColor(Color.BLACK)
            typeface = Typeface.DEFAULT_BOLD; isSingleLine = true
        }
        caja.addView(clave)
        val ver = CheckBox(this).apply { text = "Mostrar clave"; setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f); setTextColor(Color.BLACK) }
        ver.setOnCheckedChangeListener { _, si ->
            clave.inputType = if (si) tipoTexto else tipoClave
            clave.typeface = Typeface.DEFAULT_BOLD
            clave.setSelection(clave.text.length)
        }
        caja.addView(ver)
        val guardar = CheckBox(this).apply {
            text = "Guardar en este teléfono (entrar solo la próxima vez)"; isChecked = true
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f); setTextColor(Color.BLACK)
        }
        caja.addView(guardar)
        if (usuarioInicial.isNotEmpty()) clave.requestFocus()

        val d = dialogo().setTitle("Entrar a OneView").setView(caja)
            .setPositiveButton("ENTRAR", null)
            .setNegativeButton("Escribir en la página", null)
            .setOnDismissListener { ventanaAbierta = false }
            .create()
        d.setOnShowListener {
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val u = usuario.text.toString().trim()
                val c = clave.text.toString().trim()
                if (u.isEmpty() || c.isEmpty()) {
                    aviso("Escribe el usuario y la clave."); return@setOnClickListener
                }
                d.dismiss()
                entrar(Clave.Datos(u, c), guardar.isChecked)
            }
        }
        d.mostrar()
    }

    private fun entrar(datos: Clave.Datos, guardarlos: Boolean) {
        // 14 dic: "Primero guarda la clave" (Jorge): se guarda al tocar ENTRAR, ya no se espera a ver si entró
        // (antes se perdía si OneView mostraba otra vez la pantalla de clave en medio)
        if (guardarlos && !Clave.guardar(this, datos)) aviso("No se pudo guardar la clave en este teléfono.")
        intentoVentana = true
        guardarAlEntrar = guardarlos
        autoIntentado = true // que no se mezcle con la clave guardada en esta vuelta
        web.evaluateJavascript(OneViewLogin.script(datos, auto = true, forzar = true)) { crudo ->
            val r = try { JSONArray("[$crudo]").getString(0) } catch (e: Exception) { "" }
            when (r.substringBefore('|')) {
                "auto" -> { capturado = datos; irAEgresos = true }
                "sin-login" -> aviso("Ya no está la pantalla de clave. Toca ⟳ y vuelve a intentar.")
                else -> { capturado = datos; aviso("Escribí tus datos en OneView. Toca el botón rojo \"Iniciar sesión\".") }
            }
        }
    }

    private fun preguntarGuardar(d: Clave.Datos) {
        val t = TextView(this)
        t.text = "¿Guardar tu usuario y clave de OneView en este teléfono?\n\nUsuario: ${d.usuario}\n\n" +
            "Así entras solo la próxima vez. Se guardan cifrados y solo en este teléfono."
        t.setTextColor(Color.BLACK)
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        t.typeface = Typeface.DEFAULT_BOLD
        t.setPadding(dp(22), dp(18), dp(22), dp(6))
        dialogo().setView(t)
            .setPositiveButton("GUARDAR") { _, _ ->
                if (!Clave.guardar(this, d)) aviso("No se pudo guardar la clave en este teléfono.")
            }
            .setNegativeButton("Ahora no", null)
            .mostrar()
    }

    private fun opciones() {
        val usuario = Clave.leer(this)?.usuario
        val items = mutableListOf("Inicio de OneView", "Lista de egresos")
        if (usuario != null) items.add("Borrar usuario y clave guardados ($usuario)")
        dialogo().setTitle("OneView")
            .setItems(items.toTypedArray()) { _, i ->
                if (i == 0) web.loadUrl(OneView.INICIO)
                else if (i == 1) irPorMenu { }
                else dialogo().setMessage("¿Borrar el usuario y la clave guardados de OneView?")
                    .setPositiveButton("BORRAR") { _, _ -> Clave.borrar(this); aviso("Listo. La próxima vez tendrás que escribirlos.") }
                    .setNegativeButton("Cancelar", null).mostrar()
            }
            .setNegativeButton("Cerrar", null).mostrar()
    }

    /** Lo llama la pantalla de OneView cuando Jorge toca Ingresar. Solo se acepta desde OneView. */
    private inner class PuenteClave {
        @JavascriptInterface
        fun capturar(usuario: String?, clave: String?) {
            runOnUiThread {
                if (esOneView(web.url) && !clave.isNullOrEmpty()) capturado = Clave.Datos(usuario ?: "", clave)
            }
        }
    }

    private fun lector(): String = try {
        assets.open("www/jat-oneview.js").bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (e: Exception) {
        ""
    }

    /** 13 dic 2026: todas las ventanas en blanco con letra oscura (antes salían gris oscuro y no se leían). */
    private fun dialogo() = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)

    private fun AlertDialog.Builder.mostrar(): AlertDialog = create().also { it.mostrar() }

    /** Muestra la ventana con los botones grandes, en negrita y azul marino. */
    private fun AlertDialog.mostrar() {
        show()
        listOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL).forEach { b ->
            getButton(b)?.apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f); typeface = Typeface.DEFAULT_BOLD; setTextColor(azul) }
        }
    }

    private fun aviso(texto: String) {
        val t = TextView(this)
        t.text = texto
        t.setTextColor(Color.BLACK)
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        t.typeface = Typeface.DEFAULT_BOLD
        t.setPadding(dp(22), dp(18), dp(22), dp(6))
        dialogo().setView(t).setPositiveButton("Entendido", null).mostrar()
    }

    private fun importar() {
        extraer { datos, error ->
            if (datos != null) confirmar(datos)
            else aviso(error ?: "No encontré la tabla de productos. Abre el egreso (la pantalla con \"Detalle\") y vuelve a tocar IMPORTAR.")
        }
    }

    /** Lee el egreso abierto con oneview/jat-oneview.js. Devuelve los datos, o null y el motivo. */
    private fun extraer(fin: (JSONObject?, String?) -> Unit) {
        val codigo = lector()
        if (codigo.isEmpty()) {
            fin(null, "Falta el lector de OneView en la app. Actualiza JAT Control Suite.")
            return
        }
        val js = "(function(){try{window.__JAT_SOLO_EXTRAER=true;\n" + codigo +
            "\n;return JSON.stringify(window.JATOneViewExtraer());}catch(e){return JSON.stringify({ok:false,error:'No se pudo leer esta pantalla: '+e.message});}})()"
        web.evaluateJavascript(js) { crudo ->
            try {
                // evaluateJavascript devuelve el texto entre comillas
                val r = JSONObject(JSONArray("[$crudo]").getString(0))
                if (r.optBoolean("ok")) fin(r.getJSONObject("datos"), null)
                else fin(null, r.optString("error").ifEmpty { null })
            } catch (e: Exception) {
                fin(null, null)
            }
        }
    }

    /**
     * Ventana "Buscar egreso" (13 dic 2026), como la de la clave: letra grande y teclado de números.
     * Jorge escribe el número y toca Buscar (o Enter, o lo lee con la pistola NETUM); la app abre el egreso
     * en OneView y muestra sola la pregunta "¿Importar este egreso a JAT?".
     */
    private fun ventanaBuscar() {
        val caja = LinearLayout(this)
        caja.orientation = LinearLayout.VERTICAL
        caja.setPadding(dp(22), dp(10), dp(22), dp(4))
        val ayuda = TextView(this).apply {
            text = "Escribe el número del egreso y toca BUSCAR. La app lo abre en OneView y te pregunta si lo importas."
            setTextColor(Color.BLACK); setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f); typeface = Typeface.DEFAULT_BOLD
        }
        caja.addView(ayuda)
        val numero = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f); setTextColor(Color.BLACK); typeface = Typeface.DEFAULT_BOLD
            isSingleLine = true; hint = "Ej.: 1234"; gravity = Gravity.CENTER
            imeOptions = EditorInfo.IME_ACTION_SEARCH
        }
        caja.addView(numero, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        val ultimo = getSharedPreferences("oneview", MODE_PRIVATE).getString("ultimoEgreso", null)
        if (ultimo != null) caja.addView(TextView(this).apply {
            text = "Último buscado: $ultimo"; setTextColor(Color.parseColor("#0A1F44")); setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(6), 0, 0)
        })
        val d = dialogo().setTitle("Buscar egreso").setView(caja)
            .setPositiveButton("BUSCAR", null)
            .setNeutralButton("Ver lista") { _, _ -> irPorMenu { } }
            .setNegativeButton("Cerrar", null)
            .create()
        fun buscar() {
            val n = numero.text.toString().trim()
            if (n.isEmpty()) { numero.error = "Escribe el número"; return }
            d.dismiss()
            empezarBusqueda(n)
        }
        numero.setOnEditorActionListener { _, accion, ev ->
            if (accion == EditorInfo.IME_ACTION_SEARCH || accion == EditorInfo.IME_ACTION_DONE ||
                (ev != null && ev.keyCode == KeyEvent.KEYCODE_ENTER && ev.action == KeyEvent.ACTION_DOWN)) { buscar(); true } else false
        }
        d.setOnShowListener { d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { buscar() } }
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        d.mostrar()
        numero.requestFocus()
    }

    private fun empezarBusqueda(n: String) {
        getSharedPreferences("oneview", MODE_PRIVATE).edit().putString("ultimoEgreso", n).apply()
        buscando = n
        faseBusqueda = ""
        elegido = -1
        vueltaBusqueda++
        limiteBusqueda = System.currentTimeMillis() + 30000
        titulo.text = "Buscando egreso $n…"
        val v = vueltaBusqueda
        // la lista desde cero (sin filtros de una búsqueda anterior), por el menú
        irPorMenu(progreso = { titulo.text = "Buscando egreso $n…" }) { buscarEnLista(v, n, segunda = false) }
    }

    /**
     * Busca el número en la columna Secuencial de la lista (hasta 3 páginas) y lee sus Detalles con los datos
     * de la fila (secuencial, origen, destino). Si no está, lo escribe en la casilla de búsqueda de OneView.
     * Si la pantalla no es la lista conocida, usa el buscador general (pasoBusqueda).
     */
    private fun buscarEnLista(v: Int, n: String, segunda: Boolean) {
        if (v != vueltaBusqueda || buscando == null) return
        lote = LoteOneView(web, impresora, JSONObject().put("numero", n), if (segunda) 1 else 3,
            abrirLista = { sig -> irPorMenu(progreso = { titulo.text = "Buscando egreso $n…" }, siguiente = sig) },
            progreso = { titulo.text = "Buscando egreso $n…" },
            fin = fin@{ r ->
                lote = null
                if (v != vueltaBusqueda || buscando == null) return@fin
                val buenos = r.leidos.filter { it.bueno }
                when {
                    buenos.size == 1 -> terminarBusqueda(buenos[0])
                    buenos.size > 1 -> {
                        val textos = Array<CharSequence>(buenos.size) { i ->
                            val f = buenos[i].fila
                            f.optString("sec") + "\n" + f.optString("origen") + " → " + f.optString("destino")
                        }
                        dialogo().setTitle("Hay ${buenos.size} egresos con el $n. ¿Cuál?")
                            .setItems(textos) { _, i -> terminarBusqueda(buenos[i]) }
                            .setNegativeButton("Cancelar") { _, _ -> buscando = null }
                            .setOnCancelListener { buscando = null }.mostrar()
                    }
                    r.leidos.isNotEmpty() -> noEncontrado("Encontré el egreso $n, pero: ${r.leidos[0].error}.")
                    r.hallado && !segunda -> web.evaluateJavascript(OneViewBuscar.script(n, "casilla")) { crudo ->
                        val t = try { JSONObject(JSONArray("[$crudo]").getString(0)).optString("r") } catch (e: Exception) { "" }
                        if (t == "buscando") web.postDelayed({ buscarEnLista(v, n, segunda = true) }, 2500)
                        else noEncontrado("No encontré el egreso $n en los últimos ${LoteOneView.DIAS_ATRAS} días de OneView.\n\nRevisa el número.")
                    }
                    r.hallado -> noEncontrado("No encontré el egreso $n en los últimos ${LoteOneView.DIAS_ATRAS} días de OneView.\n\nRevisa el número.")
                    r.error?.contains("sesión") == true -> noEncontrado(r.error ?: "")
                    else -> { // otra pantalla: buscador general de antes
                        faseBusqueda = ""
                        limiteBusqueda = System.currentTimeMillis() + 20000
                        pasoBusqueda(v)
                    }
                }
            }, filtrarFechas = !segunda) // la 2.ª vuelta no borra el número escrito en "Buscar"
        lote?.empezar()
    }

    private fun terminarBusqueda(l: LoteOneView.Leido) {
        buscando = null
        titulo.text = web.title?.takeIf { it.isNotBlank() } ?: "OneView"
        val d = l.datos
        if (d != null) confirmar(d, null) else importarLote(listOf(l)) // llegó el PDF: entra directo
    }

    private fun noEncontrado(texto: String) {
        buscando = null
        titulo.text = web.title?.takeIf { it.isNotBlank() } ?: "OneView"
        dialogo().setMessage(texto)
            .setPositiveButton("OTRO NÚMERO") { _, _ -> ventanaBuscar() }
            .setNegativeButton("Cerrar", null).mostrar()
    }

    /** Se repite cada segundo hasta abrir el egreso (también espera si OneView pide la clave). */
    private fun pasoBusqueda(v: Int) {
        val n = buscando ?: return
        if (v != vueltaBusqueda || isFinishing) return
        fun otraVez(ms: Long = 1000) = web.postDelayed({ pasoBusqueda(v) }, ms)
        val vencido = System.currentTimeMillis() > limiteBusqueda
        if (faseBusqueda == "abrir") {
            extraer { datos, _ ->
                if (v != vueltaBusqueda || buscando == null) return@extraer
                if (datos != null) {
                    buscando = null
                    titulo.text = web.title?.takeIf { it.isNotBlank() } ?: "OneView"
                    val sec = datos.optJSONObject("meta")?.optString("secuencial") ?: ""
                    confirmar(datos, if (sec.isNotEmpty() && !OneViewBuscar.mismoNumero(sec, n)) n else null)
                } else if (!vencido) otraVez()
                else noEncontrado("Abrí el egreso $n, pero no encontré su lista de productos. Revisa la pantalla y toca IMPORTAR.")
            }
            return
        }
        web.evaluateJavascript(OneViewBuscar.script(n, faseBusqueda, elegido)) { crudo ->
            if (v != vueltaBusqueda || buscando == null) return@evaluateJavascript
            val r = try { JSONObject(JSONArray("[$crudo]").getString(0)) } catch (e: Exception) { JSONObject() }
            when (r.optString("r")) {
                "abrir" -> { faseBusqueda = "abrir"; limiteBusqueda = System.currentTimeMillis() + 25000; otraVez(1500) }
                "buscando" -> { faseBusqueda = "buscado"; otraVez(1800) }
                "varios" -> {
                    val filas = r.optJSONArray("filas") ?: JSONArray()
                    val lista = Array<CharSequence>(filas.length()) { filas.optString(it) }
                    dialogo().setTitle("Hay ${lista.size} egresos con el $n. ¿Cuál?")
                        .setItems(lista) { _, i -> elegido = i; limiteBusqueda = System.currentTimeMillis() + 20000; otraVez(0) }
                        .setNegativeButton("Cancelar") { _, _ -> buscando = null }
                        .setOnCancelListener { buscando = null }
                        .mostrar()
                }
                "sin-enlace" -> noEncontrado("Encontré el egreso $n en la lista, pero no sé cuál botón lo abre. Tócalo tú en la lista y luego IMPORTAR.")
                else -> if (!vencido) otraVez()
                    else noEncontrado("No encontré el egreso $n en la lista de OneView.\n\nRevisa el número. Si es de otro mes, búscalo a mano en la lista.")
            }
        }
    }

    /**
     * 📦 Traer todos los LISTO (13 dic 2026): recorre la lista de egresos (hasta 6 páginas, para cuando una página
     * ya no trae ninguno LISTO), abre Detalles de cada uno y al final muestra la lista con casillas para importar.
     */
    private fun traerListos(filtro: JSONObject = JSONObject().put("evento", "LISTO").put("origen", "RICAURTE"),
                            alTerminar: ((LoteOneView.Resultado) -> Unit)? = null) {
        if (lote != null) return
        buscando = null
        vueltaBusqueda++
        pedirNumero = false
        val texto = TextView(this).apply {
            text = "Buscando los egresos LISTO que salen de RICAURTE…"; setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f); typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(22), dp(18), dp(22), dp(6))
        }
        val espera = dialogo().setTitle("📦 LISTO de RICAURTE").setView(texto)
            .setCancelable(false)
            .setNegativeButton("DETENER") { _, _ -> menu?.detener(); menu = null; lote?.detener() }
            .mostrar()
        lote = LoteOneView(web, impresora, filtro, MAX_PAGINAS_LISTOS,
            abrirLista = { sig -> irPorMenu(progreso = { texto.text = it }, siguiente = sig) },
            progreso = { texto.text = it },
            fin = { r ->
                lote = null
                menu?.detener(); menu = null
                try { espera.dismiss() } catch (e: Exception) { }
                when {
                    alTerminar != null -> alTerminar(r)
                    r.leidos.isNotEmpty() -> resumenLote(r)
                    r.error != null -> aviso(r.error + "\n\n(JAT Control Suite v${versionApp()})")
                    !r.detenido -> aviso("No hay egresos LISTO que salgan de RICAURTE en los últimos ${LoteOneView.DIAS_ATRAS} días de OneView.")
                }
            })
        // siempre desde la página 1, llegando por el menú (receta de Jorge)
        irPorMenu(progreso = { texto.text = it }) { lote?.empezar() }
    }

    /**
     * Resumen del paquete (13 dic 2026, simplificado): lista en letra grande y dos botones, sin casillas.
     * IMPORTAR TODOS trae los que se leyeron bien; REINTENTAR vuelve a leer solo los que fallaron.
     */
    private fun resumenLote(r: LoteOneView.Resultado) {
        val buenos = r.leidos.filter { it.bueno }
        val malos = r.leidos.filter { !it.bueno }
        val rojo = Color.parseColor("#B00020")
        val caja = LinearLayout(this)
        caja.orientation = LinearLayout.VERTICAL
        caja.setPadding(dp(20), dp(8), dp(20), dp(8))
        fun linea(t: String, color: Int, tam: Float = 18f) = caja.addView(TextView(this).apply {
            text = t; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, tam); typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(8))
        })
        if (r.detenido) linea("Lo detuviste: estos son los que alcancé a leer.", rojo)
        buenos.forEach { l ->
            val d = l.datos
            if (d == null) { // llegó el PDF: JAT cuenta los artículos al importarlo
                linea("${l.fila.optString("sec")}\n${l.fila.optString("origen")} → ${l.fila.optString("destino")}\n✔ PDF guardado en OneDrive", Color.BLACK)
                return@forEach
            }
            val meta = d.optJSONObject("meta") ?: JSONObject()
            val leido = d.optDouble("totalLeido", 0.0)
            val cuadra = !meta.has("totalDocumento") || Math.abs(meta.optDouble("totalDocumento") - leido) < 0.001
            val nota = if (cuadra) "✔ ${numeroCorto(leido)} artículos" else "⚠ Dice ${numeroCorto(meta.optDouble("totalDocumento"))} y se leyeron ${numeroCorto(leido)}"
            linea("${l.fila.optString("sec")}\n${l.fila.optString("origen")} → ${l.fila.optString("destino")}\n$nota", if (cuadra) Color.BLACK else rojo)
        }
        if (malos.isNotEmpty()) linea("No se pudieron leer (${malos.size}):", rojo, 19f)
        malos.forEach { l -> linea("${l.fila.optString("sec")}\n${l.fila.optString("origen")} → ${l.fila.optString("destino")}\n✖ ${l.error}", rojo) }
        val scroll = ScrollView(this)
        scroll.addView(caja)
        val b = dialogo().setTitle("Leídos ${buenos.size} de ${r.leidos.size}").setView(scroll)
        if (buenos.isNotEmpty()) b.setPositiveButton("IMPORTAR TODOS (${buenos.size})") { _, _ -> importarLote(buenos) }
        if (malos.isNotEmpty()) b.setNeutralButton("REINTENTAR (${malos.size})") { _, _ -> reintentar(r) }
        b.setNegativeButton("Cancelar", null).mostrar()
    }

    /** Manda a JAT los egresos leídos: los de página como datos y los PDF como archivos (JAT los lee como siempre). */
    private fun importarLote(lista: List<LoteOneView.Leido>) {
        val egresos = JSONArray()
        val pdfs = JSONArray()
        lista.forEachIndexed { i, l ->
            l.datos?.let { egresos.put(it) }
            l.pdf?.let {
                val sec = l.fila.optString("sec")
                pdfs.put(Compartidos.dejar(this, "lote$i", it, "$sec.pdf", "application/pdf").put("sec", sec))
            }
        }
        OneView.guardar(JSONObject().put("jatOneViewLote", 1).put("egresos", egresos).put("pdfs", pdfs).toString())
        setResult(RESULT_OK)
        finish()
    }

    /** Vuelve a leer solo los que fallaron y junta el resultado con los que ya estaban bien. */
    private fun reintentar(anterior: LoteOneView.Resultado) {
        val secs = JSONArray()
        anterior.leidos.filter { !it.bueno }.forEach { secs.put(it.fila.optString("sec")) }
        traerListos(JSONObject().put("secs", secs)) { nuevo ->
            val juntos = LinkedHashMap<String, LoteOneView.Leido>()
            (anterior.leidos + nuevo.leidos).forEach { l ->
                val sec = l.fila.optString("sec")
                if (l.bueno || juntos[sec]?.bueno != true) juntos[sec] = l
            }
            resumenLote(LoteOneView.Resultado(juntos.values.toList(), true, null, nuevo.detenido))
        }
    }

    private fun versionApp(): String = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "?" } catch (e: Exception) { "?" }

    private fun numeroCorto(n: Double) = if (n % 1.0 == 0.0) n.toLong().toString() else n.toString()

    private fun confirmar(datos: JSONObject, otroNumero: String? = null) {
        val meta = datos.optJSONObject("meta") ?: JSONObject()
        val productos = datos.optJSONArray("productos")?.length() ?: 0
        val leido = datos.optDouble("totalLeido", 0.0)
        val sec = meta.optString("secuencial").ifEmpty { "Egreso sin número" }
        val ruta = meta.optString("bodegaOrigen", "¿?") + " → " + meta.optString("bodegaDestino", "¿?")
        val fmt = { n: Double -> if (n % 1.0 == 0.0) n.toLong().toString() else n.toString() }
        val cuadra = !meta.has("totalDocumento") || Math.abs(meta.optDouble("totalDocumento") - leido) < 0.001
        val linea = if (cuadra) "✔ Cuadra con \"No. artículos\" del egreso"
        else "⚠ El egreso dice " + fmt(meta.optDouble("totalDocumento")) + " artículos y se leyeron " + fmt(leido) + ". Revisa antes de verificar."

        val t = TextView(this)
        val distinto = (if (otroNumero != null) "\n\n⚠ Buscaste el $otroNumero y este egreso es otro. Revisa antes de importar." else "") +
            (meta.optString("aviso").takeIf { it.isNotEmpty() }?.let { "\n\n⚠ $it" } ?: "")
        t.text = "$sec\n$ruta\n$productos productos · ${fmt(leido)} artículos\n\n$linea$distinto"
        t.setTextColor(if (cuadra && distinto.isEmpty()) Color.BLACK else Color.parseColor("#B00020"))
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        t.typeface = Typeface.DEFAULT_BOLD
        t.setPadding(dp(22), dp(18), dp(22), dp(6))
        dialogo()
            .setTitle("¿Importar este egreso a JAT?")
            .setView(t)
            .setPositiveButton("IMPORTAR") { _, _ ->
                OneView.guardar(datos.toString())
                setResult(RESULT_OK)
                finish()
            }
            .setNegativeButton("Cancelar", null)
            .mostrar()
    }

    companion object {
        const val MAX_PAGINAS_LISTOS = 6
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (impresora.hijaAbierta) { impresora.cerrarHija(); return }
        if (web.canGoBack()) web.goBack() else finish()
    }

    /** La ventana de Imprimir, encima de todo (Atrás la cierra). */
    private fun mostrarImprimir(h: WebView) {
        addContentView(h, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun quitarImprimir(h: WebView) {
        (h.parent as? ViewGroup)?.removeView(h)
    }

    override fun onPause() {
        CookieManager.getInstance().flush()
        web.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
    }

    override fun onDestroy() {
        menu?.detener()
        lote?.detener()
        impresora.cancelar("Cerrado")
        try {
            web.destroy()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }
}
