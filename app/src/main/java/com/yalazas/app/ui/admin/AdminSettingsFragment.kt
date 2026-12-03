package com.yalazas.app.ui.admin

import com.yalazas.app.ui.dialogos.AvisosYalazas
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ImageButton
import android.widget.TextView
import com.google.firebase.firestore.ListenerRegistration
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.yalazas.app.ui.dialogos.ConstructorDialogoYalazas
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.yalazas.app.R
import com.yalazas.app.repositorio.RepositorioAutenticacion
import com.yalazas.app.repositorio.RepositorioTarifasEntrega
import com.yalazas.app.repositorio.RepositorioSucursales
import com.yalazas.app.repositorio.Sucursal
import com.yalazas.app.ui.dialogos.DialogoCerrarSesion
import com.yalazas.app.utilidades.ConfiguracionTarifaEntrega
import java.math.BigDecimal
import java.util.Locale

/** Presenta los ajustes disponibles para administración. */
class AdminSettingsFragment : Fragment(R.layout.fragment_admin_settings) {
    private var escuchaTarifa: ListenerRegistration? = null
    private var escuchaSucursales: ListenerRegistration? = null
    private var sucursales = RepositorioSucursales.inicial
    private var tarifaActual = ConfiguracionTarifaEntrega()
    private var tarifaConfirmada = false
    private var guardandoTarifa = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Botón Volver
        view.findViewById<ImageButton>(R.id.btnBackSettings).setOnClickListener {
            findNavController().popBackStack()
        }

        // Email del Administrador
        val adminEmail = RepositorioAutenticacion.currentUser?.email ?: RepositorioAutenticacion.currentProfile?.email ?: "admin@yalaza.com"
        view.findViewById<TextView>(R.id.tvAdminEmail).text = adminEmail

        view.findViewById<View>(R.id.btnGestionarMesas).setOnClickListener {
            findNavController().navigate(R.id.nav_admin_mesas)
        }

        configurarSucursales(view)
        configurarTarifa(view)

        // Cerrar sesión
        view.findViewById<MaterialButton>(R.id.btnAdminLogout).setOnClickListener {
            DialogoCerrarSesion.crear("¿Deseas salir del panel de administración?")
                .definirAccionConfirmacion {
                    RepositorioAutenticacion.cerrarSesion()
                    AvisosYalazas.mostrar(this@AdminSettingsFragment, "Sesión de administrador cerrada", AvisosYalazas.CORTO)
                    findNavController().navigate(
                        R.id.nav_login,
                        null,
                        androidx.navigation.NavOptions.Builder()
                            .setPopUpTo(R.id.nav_graph, true)
                            .build()
                    )
                }
                .show(parentFragmentManager, DialogoCerrarSesion.TAG)
        }
    }

    private fun configurarSucursales(view: View) {
        val nombre = view.findViewById<TextView>(R.id.tvSucursalActivaAdmin)
        val direccion = view.findViewById<TextView>(R.id.tvDireccionSucursalAdmin)
        view.findViewById<MaterialButton>(R.id.btnGestionarSucursalesAdmin).setOnClickListener {
            mostrarSucursales()
        }
        escuchaSucursales = RepositorioSucursales.escuchar(
            alCambiar = { valor ->
                if (this.view == null) return@escuchar
                sucursales = valor
                nombre.text = valor.activa.name
                direccion.text = valor.activa.address.ifBlank { "Dirección pendiente de registrar" }
            },
            alError = { error ->
                if (isAdded) AvisosYalazas.mostrar(this@AdminSettingsFragment, error.localizedMessage, AvisosYalazas.LARGO)
            }
        )
    }

    private fun mostrarSucursales() {
        val opciones = sucursales.branches.map { it.name + if (it.id == sucursales.activeId) " · Activa" else "" } + "+ Añadir sucursal"
        ConstructorDialogoYalazas(requireContext())
            .setTitle("Sucursales")
            .conSubtitulo("Selecciona una sede para administrarla o registra una nueva.")
            .setItems(opciones.toTypedArray()) { _, indice ->
                if (indice == sucursales.branches.size) editarSucursal(null)
                else mostrarAccionesSucursal(sucursales.branches[indice])
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    private fun mostrarAccionesSucursal(sucursal: Sucursal) {
        val opciones = if (sucursal.id == sucursales.activeId) arrayOf("Editar nombre y dirección")
            else arrayOf("Establecer como activa", "Editar nombre y dirección")
        ConstructorDialogoYalazas(requireContext())
            .setTitle(sucursal.name)
            .conSubtitulo(sucursal.address.ifBlank { "Sin dirección registrada" })
            .setItems(opciones) { _, indice ->
                if (opciones[indice].startsWith("Editar")) editarSucursal(sucursal)
                else RepositorioSucursales.activar(sucursal.id) { resultado ->
                    if (isAdded) resultado.onSuccess {
                        AvisosYalazas.mostrar(this@AdminSettingsFragment, "Sucursal activa actualizada", AvisosYalazas.CORTO)
                    }.onFailure {
                        AvisosYalazas.mostrar(this@AdminSettingsFragment, it.localizedMessage, AvisosYalazas.LARGO)
                    }
                }
            }
            .setNegativeButton("Volver", null)
            .show()
    }

    private fun editarSucursal(sucursal: Sucursal?) {
        val contenedor = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val margen = (24 * resources.displayMetrics.density).toInt()
            setPadding(margen, 8, margen, 0)
        }
        val campoNombre = TextInputEditText(requireContext()).apply { setText(sucursal?.name.orEmpty()) }
        val campoDireccion = TextInputEditText(requireContext()).apply { setText(sucursal?.address.orEmpty()) }
        contenedor.addView(TextInputLayout(requireContext()).apply {
            hint = "Nombre de la sucursal"
            addView(campoNombre)
        })
        contenedor.addView(TextInputLayout(requireContext()).apply {
            hint = "Dirección"
            addView(campoDireccion)
        })
        ConstructorDialogoYalazas(requireContext())
            .setTitle(if (sucursal == null) "Nueva sucursal" else "Editar sucursal")
            .setView(contenedor)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar") { _, _ ->
                RepositorioSucursales.guardar(sucursal?.id, campoNombre.text.toString(), campoDireccion.text.toString()) { resultado ->
                    if (isAdded) resultado.onSuccess {
                        AvisosYalazas.mostrar(this@AdminSettingsFragment, "Sucursal guardada", AvisosYalazas.CORTO)
                    }.onFailure {
                        AvisosYalazas.mostrar(this@AdminSettingsFragment, it.localizedMessage, AvisosYalazas.LARGO)
                    }
                }
            }
            .show()
    }

    private fun configurarTarifa(view: View) {
        val version = view.findViewById<TextView>(R.id.tvVersionTarifaAdmin)
        val base = view.findViewById<TextInputEditText>(R.id.etTarifaBaseAdmin)
        val distancia = view.findViewById<TextInputEditText>(R.id.etDistanciaIncluidaAdmin)
        val extra = view.findViewById<TextInputEditText>(R.id.etKmExtraAdmin)
        val guardar = view.findViewById<MaterialButton>(R.id.btnGuardarTarifaAdmin)
        var versionMostrada = -1

        escuchaTarifa?.remove()
        escuchaTarifa = RepositorioTarifasEntrega.escuchar(
            alCambiar = { nueva, confirmada ->
                if (this.view == null) return@escuchar
                tarifaActual = nueva
                tarifaConfirmada = confirmada
                if (versionMostrada != nueva.version) {
                    base.setText(String.format(Locale.US, "%.2f", nueva.baseCents / 100.0))
                    distancia.setText(String.format(Locale.US, "%.3f", nueva.includedMeters / 1000.0))
                    extra.setText(String.format(Locale.US, "%.2f", nueva.extraKmCents / 100.0))
                    versionMostrada = nueva.version
                }
                version.text = if (confirmada) "Versión ${nueva.version} · vigente"
                    else "Versión ${nueva.version} · verificando conexión"
                guardar.isEnabled = confirmada && !guardandoTarifa
            },
            alError = { error ->
                if (this.view == null) return@escuchar
                tarifaConfirmada = false
                guardar.isEnabled = false
                version.text = "No se pudo consultar la tarifa"
                AvisosYalazas.mostrar(this@AdminSettingsFragment, error.localizedMessage ?: "Revisa tu conexión.", AvisosYalazas.LARGO)
            }
        )

        guardar.setOnClickListener {
            if (!tarifaConfirmada) return@setOnClickListener
            val nueva = ConfiguracionTarifaEntrega(
                version = tarifaActual.version,
                baseCents = convertir(base.text?.toString(), 100) ?: -1,
                includedMeters = convertir(distancia.text?.toString(), 1000) ?: -1,
                extraKmCents = convertir(extra.text?.toString(), 100) ?: -1
            )
            if (!nueva.valida()) {
                AvisosYalazas.mostrar(this@AdminSettingsFragment, "Revisa importes (S/ 0–100) y distancia (0,001–50 km).", AvisosYalazas.LARGO)
                return@setOnClickListener
            }
            guardandoTarifa = true
            guardar.isEnabled = false
            RepositorioTarifasEntrega.guardar(nueva) { resultado ->
                if (this.view == null) return@guardar
                guardandoTarifa = false
                guardar.isEnabled = tarifaConfirmada
                resultado.onSuccess {
                    AvisosYalazas.mostrar(this@AdminSettingsFragment, "Tarifa v${it.version} publicada.", AvisosYalazas.CORTO)
                }.onFailure {
                    AvisosYalazas.mostrar(this@AdminSettingsFragment, it.localizedMessage ?: "No se pudo guardar la tarifa.", AvisosYalazas.LARGO)
                }
            }
        }
    }

    private fun convertir(valor: String?, factor: Int): Int? = try {
        BigDecimal(valor?.trim()?.replace(',', '.') ?: "").multiply(BigDecimal(factor)).intValueExact()
    } catch (_: Exception) { null }

    override fun onDestroyView() {
        escuchaTarifa?.remove()
        escuchaTarifa = null
        escuchaSucursales?.remove()
        escuchaSucursales = null
        super.onDestroyView()
    }
}
