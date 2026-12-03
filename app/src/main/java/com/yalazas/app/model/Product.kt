package com.yalazas.app.model

import android.os.Parcelable
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize
import kotlin.math.roundToInt

/** Producto de la colección `products`; los campos calculados se excluyen de Firestore. */
@Parcelize
data class Product(
    var id: String = "",
    var name: String = "",
    var tagline: String = "",
    var description: String = "",
    var price: Double = 0.0,
    var originalPrice: Double = 0.0,
    @get:PropertyName("isOffer")
    @set:PropertyName("isOffer")
    var isOffer: Boolean = false,
    var offerTag: String = "",
    var imageUrl: String = "",
    var category: String = "",
    @get:PropertyName("isAvailable")
    @set:PropertyName("isAvailable")
    var isAvailable: Boolean = true,
    var allowsSauces: Boolean = false,
    var maxSauces: Int = 0,
    var availableSauces: List<String> = emptyList()
) : Parcelable {

    /** Indica si el precio actual representa una oferta válida. */
    @get:Exclude
    val hasDiscount: Boolean
        get() = isOffer && originalPrice > price && originalPrice > 0.0

    @get:Exclude
    val discountPercent: Int
        get() = if (hasDiscount) {
            (((originalPrice - price) / originalPrice) * 100).roundToInt()
        } else {
            0
        }

    @get:Exclude
    val savedAmountPerUnit: Double
        get() = if (hasDiscount) originalPrice - price else 0.0

    fun mapaFirestore(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "tagline" to tagline,
        "description" to description,
        "price" to price,
        "originalPrice" to originalPrice,
        "isOffer" to isOffer,
        "offer" to isOffer,
        "offerTag" to offerTag,
        "imageUrl" to imageUrl,
        "category" to category,
        "isAvailable" to isAvailable,
        "available" to isAvailable,
        "allowsSauces" to allowsSauces,
        "maxSauces" to maxSauces,
        "availableSauces" to availableSauces
    )

    companion object {
        fun desdeSnapshot(documento: DocumentSnapshot): Product? {
            val producto = documento.toObject(Product::class.java) ?: return null
            producto.id = documento.id
            producto.isAvailable = disponibleSegunBanderas(
                documento.getBoolean("isAvailable"), documento.getBoolean("available")
            )
            producto.isOffer = leerBandera(documento, "isOffer", "offer", false)
            return producto
        }

        fun leerBandera(
            documento: DocumentSnapshot,
            canonica: String,
            alias: String,
            defecto: Boolean
        ): Boolean = when {
            documento.contains(canonica) -> documento.getBoolean(canonica) ?: defecto
            documento.contains(alias) -> documento.getBoolean(alias) ?: defecto
            else -> defecto
        }

        /** Cualquier pausa registrada por una versión anterior prevalece hasta que el admin reactive ambos campos. */
        fun disponibleSegunBanderas(canonica: Boolean?, anterior: Boolean?): Boolean =
            canonica != false && anterior != false

        val DEFAULT_YALAZA_SAUCES = listOf(
            "Acevichada",
            "BBQ Clásica",
            "Búfalo Picante",
            "Maracuyá Dulce",
            "Honey Mustard",
            "Mango Habanero",
            "Ajo Parmesano",
            "Tártara Especial"
        )
    }
}
