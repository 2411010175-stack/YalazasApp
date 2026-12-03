package com.yalazas.app.ui.dialogos

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.yalazas.app.R

/** El significado se comunica con texto e icono, además del color de la marca. */
enum class TipoAviso(@ColorRes val color: Int, @DrawableRes val icono: Int, val titulo: String) {
    EXITO(R.color.aviso_lima, R.drawable.ic_check_circle, "Operación completada"),
    INFORMACION(R.color.aviso_rosa, R.drawable.ic_aviso_informacion, "Información"),
    ADVERTENCIA(R.color.aviso_oro, R.drawable.ic_aviso_advertencia, "Revisa esta información"),
    ERROR(R.color.aviso_error, R.drawable.ic_aviso_error, "No se pudo completar")
}
