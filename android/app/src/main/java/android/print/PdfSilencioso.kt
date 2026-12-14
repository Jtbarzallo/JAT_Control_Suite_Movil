package android.print

import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import java.io.File

/**
 * Guarda como PDF lo que la ventana de impresión imprimiría, sin mostrar la ventana (v1.0.42, paquete LISTO).
 * Está en el paquete android.print porque las "respuestas" de la impresión solo se pueden crear desde aquí.
 * Si el teléfono no lo permite, responde false y el paquete sigue con los datos leídos de la página.
 */
object PdfSilencioso {
    fun generar(adaptador: PrintDocumentAdapter, archivo: File, listo: (Boolean) -> Unit) {
        var avisado = false
        fun fin(ok: Boolean) { if (!avisado) { avisado = true; listo(ok) } }
        try {
            val hoja = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            adaptador.onStart()
            adaptador.onLayout(null, hoja, null, object : PrintDocumentAdapter.LayoutResultCallback() {
                override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                    try {
                        val fd = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_CREATE or
                            ParcelFileDescriptor.MODE_TRUNCATE or ParcelFileDescriptor.MODE_READ_WRITE)
                        adaptador.onWrite(arrayOf(PageRange.ALL_PAGES), fd, CancellationSignal(),
                            object : PrintDocumentAdapter.WriteResultCallback() {
                                override fun onWriteFinished(pages: Array<out PageRange>?) { cerrar(fd); terminar(adaptador); fin(true) }
                                override fun onWriteFailed(error: CharSequence?) { cerrar(fd); terminar(adaptador); fin(false) }
                                override fun onWriteCancelled() { cerrar(fd); terminar(adaptador); fin(false) }
                            })
                    } catch (e: Throwable) { terminar(adaptador); fin(false) }
                }
                override fun onLayoutFailed(error: CharSequence?) { terminar(adaptador); fin(false) }
                override fun onLayoutCancelled() { terminar(adaptador); fin(false) }
            }, Bundle())
        } catch (e: Throwable) { fin(false) }
    }

    private fun cerrar(fd: ParcelFileDescriptor) { try { fd.close() } catch (e: Throwable) { } }
    private fun terminar(a: PrintDocumentAdapter) { try { a.onFinish() } catch (e: Throwable) { } }
}
