package com.yalazas.app.ui.dialogos

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.snackbar.Snackbar
import com.yalazas.app.R
import java.text.Normalizer
import java.util.Locale

/** Avisos de todos los roles. Se muestran en la ventana correcta, incluida una hoja abierta. */
object AvisosYalazas {
    const val CORTO = 4500
    const val LARGO = 7000

    fun mostrar(origen: Fragment, mensaje: CharSequence?, duracion: Int = LARGO, tipo: TipoAviso? = null, titulo: String? = null) {
        enInterfaz {
            val ventana = (origen as? DialogFragment)?.dialog?.takeIf { it.isShowing }?.window?.decorView
            val raiz = ventana ?: origen.view ?: origen.activity?.findViewById<View>(android.R.id.content)
            if (raiz != null) mostrar(raiz, mensaje, duracion, tipo, titulo)
        }
    }

    fun mostrar(contexto: Context, mensaje: CharSequence?, duracion: Int = LARGO, tipo: TipoAviso? = null, titulo: String? = null) {
        enInterfaz {
            val actividad = actividad(contexto) ?: return@enInterfaz
            if (!actividad.isFinishing && !actividad.isDestroyed) {
                mostrar(actividad.findViewById<View>(android.R.id.content), mensaje, duracion, tipo, titulo)
            }
        }
    }

    fun mostrar(origen: View, mensaje: CharSequence?, duracion: Int = LARGO, tipo: TipoAviso? = null, titulo: String? = null) {
        enInterfaz {
            if (!origen.isAttachedToWindow) return@enInterfaz
            val texto = mensaje?.toString()?.trim().takeUnless { it.isNullOrBlank() }
                ?: "No se pudo completar la operación. Inténtalo de nuevo."
            val categoria = tipo ?: clasificar(texto)
            val color = ContextCompat.getColor(origen.context, categoria.color)
            val tituloMostrado = titulo ?: when {
                normalizar(texto).contains("subiendo") -> "Enviando comprobante"
                normalizar(texto).contains("comprobante enviado") -> "Comprobante enviado"
                else -> categoria.titulo
            }
            val contenido = SpannableStringBuilder(tituloMostrado).apply {
                setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                append('\n').append(texto)
            }
            val aviso = Snackbar.make(origen, contenido, duracion)
            val densidad = origen.resources.displayMetrics.density
            aviso.view.background = MaterialShapeDrawable().apply {
                setCornerSize(18 * densidad)
                fillColor = android.content.res.ColorStateList.valueOf(ContextCompat.getColor(origen.context, R.color.aviso_superficie))
                setStroke(densidad, color)
            }
            // Snackbar aplica además su propio tintado: debe coincidir con nuestra superficie.
            aviso.setBackgroundTint(ContextCompat.getColor(origen.context, R.color.aviso_superficie))
            aviso.setTextColor(ContextCompat.getColor(origen.context, R.color.white))
            aviso.view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text).apply {
                maxLines = 12
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setLineSpacing(3 * densidad, 1f)
                val icono = ContextCompat.getDrawable(context, categoria.icono)?.mutate()
                icono?.let {
                    DrawableCompat.setTint(it, color)
                    it.setBounds(0, 0, (28 * densidad).toInt(), (28 * densidad).toInt())
                }
                setCompoundDrawablesRelative(icono, null, null, null)
                compoundDrawablePadding = (14 * densidad).toInt()
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            (aviso.view.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
                it.marginStart = (16 * densidad).toInt()
                it.marginEnd = (16 * densidad).toInt()
                aviso.view.layoutParams = it
            }
            // No tapa la navegación; las hojas usan su propia ventana y no la del fondo.
            buscarNavegacion(origen.rootView)?.let(aviso::setAnchorView)
            aviso.show()
        }
    }

    /** El error de existencias requiere lectura explícita y no desaparece como un Toast. */
    fun errorPedido(origen: Fragment, error: Throwable) {
        enInterfaz { mostrarErrorPedido(origen, error) }
    }

    private fun mostrarErrorPedido(origen: Fragment, error: Throwable) {
        val detalle = generateSequence(error) { it.cause }.take(6).mapNotNull { it.message }.joinToString(". ")
        val texto = normalizar(detalle)
        val faltaStock = listOf("no alcanza", "insuficiente", "insumos suficientes", "insufficient_stock", "out_of_stock").any(texto::contains)
        if (faltaStock && origen.isAdded && origen.view != null && origen.activity?.isFinishing == false) {
            ConstructorDialogoYalazas(origen.requireContext())
                .conTipo(TipoAviso.ADVERTENCIA)
                .setTitle("Stock insuficiente")
                .setMessage("Disculpe, pero el stock no es suficiente para completar el pedido.\n\nReduce las cantidades o elige otro producto de la carta. Tu selección se conserva para que puedas revisarla.")
                .setPositiveButton("Entendido", null)
                .show()
        } else {
            mostrar(origen, detalle.ifBlank { "No se pudo confirmar el pedido. Revisa tu conexión e inténtalo de nuevo." }, LARGO, TipoAviso.ERROR)
        }
    }

    private fun clasificar(texto: String): TipoAviso {
        val valor = normalizar(texto)
        return when {
            listOf("error", "no se pudo", "no se pudieron", "rechazado", "invalido", "fallo").any(valor::contains) -> TipoAviso.ERROR
            listOf("no hay", "selecciona", "ingresa", "espera", "stock", "no alcanza", "insuficiente", "activa", "revisa", "debe", "no puedes", "inicia sesion", "no esta disponible", "antes de").any(valor::contains) -> TipoAviso.ADVERTENCIA
            listOf("guardad", "enviad", "actualizad", "validado", "correctamente", "creada", "creado", "tomado", "entregado", "listo", "restaurad", "retirada", "eliminado", "copiado", "descanso", "cancelado").any(valor::contains) -> TipoAviso.EXITO
            else -> TipoAviso.INFORMACION
        }
    }

    private fun normalizar(texto: String): String = Normalizer.normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{M}+".toRegex(), "")

    private fun buscarNavegacion(vista: View): BottomNavigationView? {
        if (vista is BottomNavigationView && vista.isShown) return vista
        if (vista is ViewGroup) for (i in 0 until vista.childCount) buscarNavegacion(vista.getChildAt(i))?.let { return it }
        return null
    }

    private fun actividad(contexto: Context): Activity? {
        var actual = contexto
        while (actual is ContextWrapper) {
            if (actual is Activity) return actual
            val base = actual.baseContext
            if (base === actual) break
            actual = base
        }
        return actual as? Activity
    }

    private fun enInterfaz(accion: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) accion()
        else Handler(Looper.getMainLooper()).post(accion)
    }
}
