package com.yalazas.app.ui.dialogos

import android.content.Context
import android.content.DialogInterface
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.MaterialShapeDrawable
import com.yalazas.app.R
import java.util.Locale

/**
 * Mantiene los listeners, formularios y reglas de cada diálogo; comparte su presentación.
 * Los diálogos que ya traen una vista propia siguen usando esa vista, sin otra cabecera.
 */
class ConstructorDialogoYalazas @JvmOverloads constructor(
    context: Context,
    tema: Int = R.style.ThemeOverlay_Yalazas_Dialogo
) : MaterialAlertDialogBuilder(context, tema) {
    private val cabecera by lazy {
        LayoutInflater.from(this.context).inflate(R.layout.cabecera_dialogo_yalazas, android.widget.FrameLayout(this.context), false)
    }
    private var tipoExplicito: TipoAviso? = null
    private var tituloActual: CharSequence? = null
    private var iconoExplicito: Drawable? = null
    private var subtitulo: CharSequence? = null

    init {
        // Material conserva su manejo de insets, botones y accesibilidad.
        (background as? MaterialShapeDrawable)?.apply {
            fillColor = ColorStateList.valueOf(ContextCompat.getColor(this@ConstructorDialogoYalazas.context, R.color.aviso_superficie))
            setStroke(this@ConstructorDialogoYalazas.context.resources.displayMetrics.density,
                ContextCompat.getColor(this@ConstructorDialogoYalazas.context, R.color.aviso_borde))
        }
    }

    fun conTipo(tipo: TipoAviso): ConstructorDialogoYalazas = apply {
        tipoExplicito = tipo
        if (tituloActual != null) actualizarCabecera()
    }

    fun conSubtitulo(texto: CharSequence): ConstructorDialogoYalazas = apply {
        subtitulo = texto
        if (tituloActual != null) actualizarCabecera()
    }

    override fun create(): AlertDialog {
        return super.create().also { dialogo ->
            dialogo.setOnShowListener {
                // Las acciones destructivas conservan su callback, con una señal visual propia.
                val tipo = tipoActual()
                dialogo.getButton(DialogInterface.BUTTON_POSITIVE)?.apply {
                    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context,
                        if (tipo == TipoAviso.ERROR) R.color.yalaza_pink else R.color.aviso_lima))
                    setTextColor(ContextCompat.getColor(context,
                        if (tipo == TipoAviso.ERROR) R.color.white else R.color.aviso_fondo))
                }
                dialogo.listView?.dividerHeight = 0
            }
        }
    }

    /** Las opciones siguen siendo seleccionables por ListView y se presentan como filas legibles. */
    override fun setItems(items: Array<out CharSequence>?, listener: DialogInterface.OnClickListener?): ConstructorDialogoYalazas = apply {
        val opciones = items.orEmpty()
        super.setAdapter(object : BaseAdapter() {
            override fun getCount() = opciones.size
            override fun getItem(position: Int) = opciones[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val dp = context.resources.displayMetrics.density
                val fila = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding((18 * dp).toInt(), (16 * dp).toInt(), (18 * dp).toInt(), (16 * dp).toInt())
                    minimumHeight = (60 * dp).toInt()
                    background = GradientDrawable().apply {
                        cornerRadius = 14 * dp
                        setColor(ContextCompat.getColor(context, R.color.aviso_fondo))
                        setStroke(dp.toInt().coerceAtLeast(1), ContextCompat.getColor(context, R.color.aviso_borde))
                    }
                }
                fila.addView(TextView(context).apply {
                    text = opciones[position]
                    textSize = 15f
                    setTextColor(ContextCompat.getColor(context, R.color.white))
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                fila.addView(TextView(context).apply {
                    text = "›"
                    textSize = 26f
                    setPadding((12 * dp).toInt(), 0, 0, 0)
                    setTextColor(ContextCompat.getColor(context, R.color.aviso_lima))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                })
                return android.widget.FrameLayout(context).apply {
                    setPadding((8 * dp).toInt(), (4 * dp).toInt(), (8 * dp).toInt(), (4 * dp).toInt())
                    addView(fila)
                }
            }
        }, listener)
    }

    override fun setItems(itemsId: Int, listener: DialogInterface.OnClickListener?): ConstructorDialogoYalazas =
        setItems(context.resources.getTextArray(itemsId), listener)

    override fun setTitle(title: CharSequence?): ConstructorDialogoYalazas = apply {
        tituloActual = title
        super.setTitle(title)
        if (!title.isNullOrBlank()) {
            actualizarCabecera()
            super.setCustomTitle(cabecera)
        }
    }

    override fun setTitle(titleId: Int): ConstructorDialogoYalazas = setTitle(context.getString(titleId))

    override fun setIcon(iconId: Int): ConstructorDialogoYalazas = apply {
        iconoExplicito = ContextCompat.getDrawable(context, iconId)
        if (tituloActual != null) actualizarCabecera()
    }

    override fun setIcon(icon: Drawable?): ConstructorDialogoYalazas = apply {
        iconoExplicito = icon
        if (tituloActual != null) actualizarCabecera()
    }

    private fun actualizarCabecera() {
        val texto = tituloActual?.toString().orEmpty().lowercase(Locale.ROOT)
        val tipo = tipoActual()
        val color = ContextCompat.getColor(context, tipo.color)
        val icono = cabecera.findViewById<ImageView>(R.id.iconoCabeceraAviso)
        icono.setImageDrawable(iconoExplicito ?: ContextCompat.getDrawable(context, when {
            texto.contains("ubicación") || texto.contains("sucursal") -> R.drawable.ic_location_pin
            texto.contains("pago") || texto.contains("comprobante") -> R.drawable.ic_receipt
            else -> tipo.icono
        }))
        icono.imageTintList = ColorStateList.valueOf(color)
        icono.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor((color and 0x00FFFFFF) or 0x20000000)
        }
        cabecera.findViewById<TextView>(R.id.etiquetaCabeceraAviso).setTextColor(color)
        cabecera.findViewById<TextView>(R.id.tituloCabeceraAviso).apply {
            text = tituloActual
            ViewCompat.setAccessibilityHeading(this, true)
        }
        cabecera.findViewById<TextView>(R.id.subtituloCabeceraAviso).apply {
            text = subtitulo
            visibility = if (subtitulo.isNullOrBlank()) View.GONE else View.VISIBLE
        }
    }

    private fun tipoActual(): TipoAviso {
        val texto = tituloActual?.toString().orEmpty().lowercase(Locale.ROOT)
        return tipoExplicito ?: when {
            listOf("eliminar", "quitar", "rechazar", "cancelar", "cancelaci", "descartar").any(texto::contains) -> TipoAviso.ERROR
            listOf("stock", "no disponible", "insuficiente").any(texto::contains) -> TipoAviso.ADVERTENCIA
            else -> TipoAviso.EXITO
        }
    }
}
