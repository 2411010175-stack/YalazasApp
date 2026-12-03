package com.yalazas.app.ui.mesero

import android.content.Context
import com.yalazas.app.model.ArticuloCarrito
import com.yalazas.app.model.Product
import org.json.JSONArray
import org.json.JSONObject

/** Copia local de la comanda; sobrevive al cierre del proceso y pertenece a un solo mesero. */
data class BorradorMeseroGuardado(
    val mesa: Int,
    val paso: Int,
    val cliente: String,
    val nota: String,
    val articulos: List<ArticuloCarrito>,
    val solicitudId: String
)

object AlmacenBorradorMesero {
    // La preferencia privada usa el UID como clave para no mezclar comandas de meseros.
    private const val ARCHIVO = "borradores_mesa"

    fun leer(context: Context, uid: String): BorradorMeseroGuardado? {
        val texto = preferencias(context).getString(uid, null) ?: return null
        val datos = JSONObject(texto)
        require(datos.optInt("version") == 1) { "La versión del borrador no es compatible." }
        val lineas = datos.getJSONArray("articulos")
        val articulos = (0 until lineas.length()).map { indice ->
            val linea = lineas.getJSONObject(indice)
            val producto = linea.getJSONObject("producto")
            val salsas = linea.optJSONArray("salsas") ?: JSONArray()
            val cantidad = linea.getInt("cantidad")
            require(cantidad in 1..50 && producto.getString("id").isNotBlank()) {
                "El borrador contiene un producto inválido."
            }
            ArticuloCarrito(
                product = Product(
                    id = producto.getString("id"),
                    name = producto.optString("name"),
                    tagline = producto.optString("tagline"),
                    description = producto.optString("description"),
                    price = producto.optDouble("price"),
                    originalPrice = producto.optDouble("originalPrice"),
                    isOffer = producto.optBoolean("isOffer"),
                    offerTag = producto.optString("offerTag"),
                    imageUrl = producto.optString("imageUrl"),
                    category = producto.optString("category"),
                    isAvailable = producto.optBoolean("isAvailable", true),
                    allowsSauces = producto.optBoolean("allowsSauces"),
                    maxSauces = producto.optInt("maxSauces"),
                    availableSauces = (producto.optJSONArray("availableSauces") ?: JSONArray()).aLista()
                ),
                quantity = cantidad,
                notes = linea.optString("notas"),
                selectedSauces = salsas.aLista()
            )
        }
        return BorradorMeseroGuardado(
            mesa = datos.optInt("mesa"),
            paso = datos.optInt("paso", 1).coerceIn(1, 3),
            cliente = datos.optString("cliente"),
            nota = datos.optString("nota"),
            articulos = articulos,
            solicitudId = datos.optString("solicitudId")
        )
    }

    /** commit confirma el guardado antes de permitir una solicitud que podría quedar incierta. */
    fun guardar(context: Context, uid: String, borrador: BorradorMeseroGuardado): Boolean {
        val datos = JSONObject()
            .put("version", 1)
            .put("mesa", borrador.mesa)
            .put("paso", borrador.paso)
            .put("cliente", borrador.cliente)
            .put("nota", borrador.nota)
            .put("solicitudId", borrador.solicitudId)
            .put("articulos", JSONArray().apply {
                borrador.articulos.forEach { articulo ->
                    put(JSONObject()
                        .put("producto", JSONObject(articulo.product.mapaFirestore()))
                        .put("cantidad", articulo.quantity)
                        .put("notas", articulo.notes)
                        .put("salsas", JSONArray(articulo.selectedSauces)))
                }
            })
        return preferencias(context).edit().putString(uid, datos.toString()).commit()
    }

    fun borrar(context: Context, uid: String): Boolean =
        preferencias(context).edit().remove(uid).commit()

    private fun preferencias(context: Context) =
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    private fun JSONArray.aLista(): List<String> =
        (0 until length()).map { getString(it) }
}
