package com.yalazas.app.repositorio

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import java.util.UUID

data class Sucursal(val id: String, val name: String, val address: String)
data class ConfiguracionSucursales(val branches: List<Sucursal>, val activeId: String) {
    val activa: Sucursal get() = branches.first { it.id == activeId }
}

/** Configuración compartida por Android y web. Las operaciones del restaurante siguen siendo comunes. */
object RepositorioSucursales {
    val inicial = ConfiguracionSucursales(listOf(Sucursal("san-antonio", "San Antonio", "")), "san-antonio")
    private val referencia get() = ServiciosFirebase.firestore.collection("settings").document("branches")

    fun escuchar(alCambiar: (ConfiguracionSucursales) -> Unit, alError: (Exception) -> Unit): ListenerRegistration =
        referencia.addSnapshotListener(MetadataChanges.INCLUDE) { documento, error ->
            if (error != null) alError(error)
            else if (documento != null && !documento.metadata.isFromCache && !documento.metadata.hasPendingWrites()) {
                runCatching { leer(documento) }.onSuccess(alCambiar)
                    .onFailure { alError(it as? Exception ?: IllegalStateException(it)) }
            }
        }

    private fun leer(documento: DocumentSnapshot): ConfiguracionSucursales {
        if (!documento.exists()) return inicial
        val branches = (documento.get("branches") as? List<*>)?.map { valor ->
            val mapa = valor as? Map<*, *> ?: error("Sucursal no válida.")
            Sucursal(mapa["id"] as? String ?: error("ID no válido."),
                mapa["name"] as? String ?: error("Nombre no válido."),
                mapa["address"] as? String ?: error("Dirección no válida."))
        } ?: error("Lista de sucursales no válida.")
        val activeId = documento.getString("activeId") ?: error("Sucursal activa no válida.")
        require(branches.isNotEmpty() && branches.any { it.id == activeId }) { "La sucursal activa no existe." }
        return ConfiguracionSucursales(branches, activeId)
    }

    fun guardar(id: String?, nombre: String, direccion: String, terminado: (Result<Unit>) -> Unit) {
        val name = nombre.trim()
        val address = direccion.trim()
        if (name.isEmpty() || name.length > 60 || address.isEmpty() || address.length > 160) {
            terminado(Result.failure(IllegalArgumentException("Completa el nombre y la dirección de la sucursal.")))
            return
        }
        ServiciosFirebase.firestore.runTransaction { tx ->
            val actual = leer(tx.get(referencia))
            require(actual.branches.none { it.id != id && it.name.equals(name, ignoreCase = true) }) {
                "Ya existe una sucursal con ese nombre."
            }
            val branches = if (id == null) {
                require(actual.branches.size < 20) { "Se alcanzó el máximo de 20 sucursales." }
                actual.branches + Sucursal(UUID.randomUUID().toString(), name, address)
            } else {
                require(actual.branches.any { it.id == id }) { "La sucursal ya no existe." }
                actual.branches.map { if (it.id == id) it.copy(name = name, address = address) else it }
            }
            tx.set(referencia, campos(ConfiguracionSucursales(branches, actual.activeId)))
            Unit
        }.addOnSuccessListener { terminado(Result.success(Unit)) }
            .addOnFailureListener { terminado(Result.failure(it)) }
    }

    fun activar(id: String, terminado: (Result<Unit>) -> Unit) {
        ServiciosFirebase.firestore.runTransaction { tx ->
            val actual = leer(tx.get(referencia))
            require(actual.branches.any { it.id == id }) { "La sucursal ya no existe." }
            tx.set(referencia, campos(actual.copy(activeId = id)))
            Unit
        }.addOnSuccessListener { terminado(Result.success(Unit)) }
            .addOnFailureListener { terminado(Result.failure(it)) }
    }

    private fun campos(valor: ConfiguracionSucursales) = mapOf(
        "branches" to valor.branches.map { mapOf("id" to it.id, "name" to it.name, "address" to it.address) },
        "activeId" to valor.activeId,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
