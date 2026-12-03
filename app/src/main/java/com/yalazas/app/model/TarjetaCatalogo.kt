package com.yalazas.app.model

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.PropertyName

/** Datos mínimos para dibujar la carta; la descripción completa permanece en `products`. */
data class TarjetaCatalogo(
    val name: String = "",
    val tagline: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    @get:PropertyName("isOffer")
    @set:PropertyName("isOffer")
    var isOffer: Boolean = false,
    val offerTag: String = "",
    val imageUrl: String = "",
    val category: String = "",
    @get:PropertyName("isAvailable")
    @set:PropertyName("isAvailable")
    var isAvailable: Boolean = true,
    val allowsSauces: Boolean = false,
    val maxSauces: Int = 0,
    val availableSauces: List<String> = emptyList()
) {
    fun mapaFirestore(): Map<String, Any> = mapOf(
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

    fun aProducto(id: String) = Product(
        id = id, name = name, tagline = tagline, description = description, price = price,
        originalPrice = originalPrice, isOffer = isOffer, offerTag = offerTag,
        imageUrl = imageUrl, category = category, isAvailable = isAvailable,
        allowsSauces = allowsSauces, maxSauces = maxSauces,
        availableSauces = availableSauces
    )

    companion object {
        fun desdeSnapshot(documento: DocumentSnapshot): Product? {
            val tarjeta = documento.toObject(TarjetaCatalogo::class.java) ?: return null
            return tarjeta.copy(
                isAvailable = Product.disponibleSegunBanderas(
                    documento.getBoolean("isAvailable"), documento.getBoolean("available")
                ),
                isOffer = Product.leerBandera(documento, "isOffer", "offer", false)
            ).aProducto(documento.id)
        }

        fun desde(producto: Product) = TarjetaCatalogo(
            name = producto.name, tagline = producto.tagline,
            description = producto.description.take(120), price = producto.price,
            originalPrice = producto.originalPrice, isOffer = producto.isOffer,
            offerTag = producto.offerTag, imageUrl = producto.imageUrl,
            category = producto.category, isAvailable = producto.isAvailable,
            allowsSauces = producto.allowsSauces, maxSauces = producto.maxSauces,
            availableSauces = producto.availableSauces
        )
    }
}
