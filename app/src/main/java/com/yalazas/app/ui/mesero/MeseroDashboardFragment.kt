package com.yalazas.app.ui.mesero

import android.app.Dialog
import android.content.DialogInterface
import android.content.res.ColorStateList
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.activity.addCallback
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.yalazas.app.ui.dialogos.ConstructorDialogoYalazas
import com.yalazas.app.ui.dialogos.AvisosYalazas
import com.yalazas.app.ui.dialogos.TipoAviso
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.yalazas.app.R
import com.yalazas.app.databinding.DialogoCobroMesaBinding
import com.yalazas.app.databinding.DialogoProductoMesaBinding
import com.yalazas.app.databinding.FragmentMeseroBinding
import com.yalazas.app.databinding.ItemBorradorMesaBinding
import com.yalazas.app.model.ArticuloCarrito
import com.yalazas.app.model.Order
import com.yalazas.app.model.OrderStatus
import com.yalazas.app.model.Product
import com.yalazas.app.model.Role
import com.yalazas.app.ui.dialogos.DialogoCerrarSesion
import com.yalazas.app.repositorio.ConstructorPedido
import com.yalazas.app.repositorio.RepositorioAutenticacion
import com.yalazas.app.repositorio.RepositorioPedidos
import com.yalazas.app.repositorio.RepositorioMesas
import com.yalazas.app.repositorio.RepositorioProductos
import com.yalazas.app.repositorio.ServiciosFirebase
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/** Salón: toma pedidos sin usar el carrito del cliente y sigue las mesas en tiempo real. */
class MeseroDashboardFragment : Fragment(R.layout.fragment_mesero) {
    private var _binding: FragmentMeseroBinding? = null
    private val binding get() = _binding!!
    private val repositorioProductos = RepositorioProductos()
    private val modeloVista: ModeloVistaMesero by viewModels()
    private var escuchaPedidos: ListenerRegistration? = null
    private var escuchaMesas: ListenerRegistration? = null
    private var monitorRed: ConnectivityManager.NetworkCallback? = null
    private val manejador = Handler(Looper.getMainLooper())
    private var esperaEnvio: Runnable? = null
    private var intentoEnvio = 0
    private var intentosEnVuelo = 0
    private val borrador get() = modeloVista.borrador
    private var envioEnCurso = false
    private var ausenciaConfirmada = false
    private var conciliacionEnCurso = false
    private var comandaFinalizada = false
    private var catalogo = emptyList<Product>()
    private var pedidos = emptyList<Order>()
    private var mesasActivas = emptyList<Int>()
    private enum class Seccion { MESAS, POR_SERVIR, HISTORIAL }
    private enum class FiltroMesas { TODAS, LIBRES, OCUPADAS }
    private var seccion = Seccion.MESAS
    private var filtroMesas = FiltroMesas.TODAS
    private var mostrarNuevaComanda = false
    private lateinit var adaptadorCatalogo: AdaptadorProductosMesa
    private lateinit var adaptadorPedidos: AdaptadorPedidosMesa
    private lateinit var adaptadorMesas: AdaptadorMesasSalon
    private lateinit var adaptadorSelectorMesas: AdaptadorMesasSalon

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMeseroBinding.bind(view)
        val perfil = RepositorioAutenticacion.currentProfile
        if (perfil == null || Role.desdeTexto(perfil.role) != Role.MESERO || !perfil.active) {
            findNavController().navigate(R.id.nav_login)
            return
        }
        seccion = savedInstanceState?.getString(CLAVE_SECCION)?.let { runCatching { Seccion.valueOf(it) }.getOrNull() }
            ?: Seccion.MESAS
        filtroMesas = savedInstanceState?.getString(CLAVE_FILTRO)?.let { runCatching { FiltroMesas.valueOf(it) }.getOrNull() }
            ?: FiltroMesas.TODAS
        mostrarNuevaComanda = arguments?.getBoolean(CLAVE_NUEVA_COMANDA) == true
        mesaSeleccionada = savedInstanceState?.getInt(CLAVE_MESA_SELECCIONADA)
            ?: arguments?.getInt(CLAVE_MESA_SELECCIONADA) ?: 0
        pasoNuevaComanda = savedInstanceState?.getInt(CLAVE_PASO_COMANDA) ?: 1
        if (mostrarNuevaComanda) restaurarBorrador()
        if (mostrarNuevaComanda && pasoNuevaComanda == 3 && borrador.isEmpty()) pasoNuevaComanda = 2
        binding.tvSaludoMesero.text = "Hola, ${perfil.name.ifBlank { "mesero" }} · Comandas del local en tiempo real"
        adaptadorCatalogo = AdaptadorProductosMesa(::configurarProducto)
        adaptadorPedidos = AdaptadorPedidosMesa(::confirmarCobro)
        adaptadorMesas = AdaptadorMesasSalon()
        adaptadorSelectorMesas = AdaptadorMesasSalon { numero ->
            if (permitirEditarBorrador()) {
                mesaSeleccionada = numero
                persistirBorrador()
                actualizarEstadoVisualMesas()
            }
        }
        binding.listaMesasSalon.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.listaMesasSalon.adapter = adaptadorMesas
        binding.listaSelectorMesas.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.listaSelectorMesas.adapter = adaptadorSelectorMesas
        binding.listaProductosMesa.layoutManager = LinearLayoutManager(requireContext())
        binding.listaProductosMesa.adapter = adaptadorCatalogo
        binding.listaPedidosMesa.layoutManager = LinearLayoutManager(requireContext())
        binding.listaPedidosMesa.adapter = adaptadorPedidos

        binding.btnNuevaComandaMesero.setOnClickListener {
            findNavController().navigate(R.id.nav_mesero_nueva_comanda, bundleOf(CLAVE_NUEVA_COMANDA to true))
        }
        binding.btnCerrarNuevaComandaMesero.setOnClickListener { volverAMesas() }
        binding.navMesasMesero.setOnClickListener { cambiarSeccion(Seccion.MESAS) }
        binding.navServirMesero.setOnClickListener { cambiarSeccion(Seccion.POR_SERVIR) }
        binding.navHistorialMesero.setOnClickListener { cambiarSeccion(Seccion.HISTORIAL) }
        binding.btnTodasMesero.setOnClickListener { cambiarFiltro(FiltroMesas.TODAS) }
        binding.btnLibresMesero.setOnClickListener { cambiarFiltro(FiltroMesas.LIBRES) }
        binding.btnOcupadasMesero.setOnClickListener { cambiarFiltro(FiltroMesas.OCUPADAS) }
        binding.inputBuscarProductoMesa.addTextChangedListener { filtrarCatalogo() }
        if (mostrarNuevaComanda) {
            binding.inputClienteMesa.addTextChangedListener { persistirBorrador() }
            binding.inputNotaMesa.addTextChangedListener { persistirBorrador() }
        }
        binding.btnGuardarComandaMesero.setOnClickListener { confirmarComanda() }
        binding.btnSalirMesero.setOnClickListener {
            DialogoCerrarSesion.crear("¿Deseas salir del panel de mesero?")
                .definirAccionConfirmacion {
                    RepositorioAutenticacion.cerrarSesion()
                    findNavController().navigate(
                        R.id.nav_login, null,
                        NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build()
                    )
                }
                .show(parentFragmentManager, DialogoCerrarSesion.TAG)
        }
        configurarSelectorMesas()
        configurarNavegacionPasos()
        mostrarPanel(mostrarNuevaComanda)
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, mostrarNuevaComanda) {
            if (pasoNuevaComanda > 1) irAPaso(pasoNuevaComanda - 1) else volverAMesas()
        }
        if (!mostrarNuevaComanda) {
            val resultado = findNavController().currentBackStackEntry?.savedStateHandle
            resultado?.getLiveData<String>(CLAVE_MENSAJE_COMANDA)?.observe(viewLifecycleOwner) { mensaje ->
                aviso(mensaje)
                resultado.remove<String>(CLAVE_MENSAJE_COMANDA)
            }
        }
        mostrarBorrador()
        actualizarBloqueoBorrador()
        escucharMesas()
        escucharPedidos()
        if (mostrarNuevaComanda) observarCarta()
        if (mostrarNuevaComanda) observarRecuperacionRed()
        if (mostrarNuevaComanda && modeloVista.solicitudPendienteId.isNotBlank()) reconciliarComanda()
    }

    private fun gestorRed(): ConnectivityManager =
        requireContext().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private fun hayConexion(): Boolean {
        val gestor = gestorRed()
        val capacidades = gestor.getNetworkCapabilities(gestor.activeNetwork) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /** Al volver la red se comprueba el ID guardado, sin enviar automáticamente otra comanda. */
    private fun observarRecuperacionRed() {
        val gestor = gestorRed()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capacidades: NetworkCapabilities) {
                if (!capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return
                manejador.post {
                    if (_binding != null && mostrarNuevaComanda &&
                        modeloVista.solicitudPendienteId.isNotBlank() && hayConexion()) reconciliarComanda()
                }
            }
        }
        gestor.registerNetworkCallback(
            NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), callback
        )
        monitorRed = callback
    }

    private var mesaSeleccionada: Int = 0
    private var pasoNuevaComanda: Int = 1

    private fun configurarNavegacionPasos() {
        binding.btnIrACartaPaso2.setOnClickListener {
            if (mesaSeleccionada !in mesasActivas) {
                aviso("Selecciona una mesa antes de continuar.", true)
                return@setOnClickListener
            }
            irAPaso(2)
        }
        binding.btnCambiarMesaPaso2.setOnClickListener {
            irAPaso(1)
        }
        binding.btnRevisarComandaPaso2.setOnClickListener {
            if (borrador.isEmpty()) {
                aviso("Agrega al menos un plato de la carta antes de continuar.", true)
                return@setOnClickListener
            }
            irAPaso(3)
        }
        binding.btnVolverACartaPaso3.setOnClickListener {
            if (permitirEditarBorrador()) irAPaso(2)
        }
    }

    private fun irAPaso(paso: Int) {
        pasoNuevaComanda = paso
        if (mostrarNuevaComanda) persistirBorrador()
        binding.subpanelPaso1Mesa.visibility = if (paso == 1) View.VISIBLE else View.GONE
        binding.subpanelPaso2Carta.visibility = if (paso == 2) View.VISIBLE else View.GONE
        binding.subpanelPaso3Resumen.visibility = if (paso == 3) View.VISIBLE else View.GONE

        if (paso == 2) {
            binding.tvPaso2MesaActual.text = "Atendiendo Mesa $mesaSeleccionada"
        } else if (paso == 3) {
            val nombre = binding.inputClienteMesa.text?.toString()?.trim().orEmpty()
            binding.tvPaso3ResumenHeader.text = "Mesa $mesaSeleccionada" + if (nombre.isNotBlank()) " · Cliente: $nombre" else ""
            actualizarAvisoMesaOcupada()
        }
        if (paso == 1) binding.subpanelPaso1Mesa.post { binding.subpanelPaso1Mesa.scrollTo(0, 0) }
        if (paso == 3) binding.subpanelPaso3Resumen.post { binding.subpanelPaso3Resumen.scrollTo(0, 0) }
    }

    private fun actualizarAvisoMesaOcupada() {
        val mesaOcupada = pedidos.any {
            it.tableNumber == mesaSeleccionada && it.status !in listOf("ENTREGADO", "CANCELADO")
        }
        binding.tvAvisoMesaOcupada.visibility = if (mesaOcupada) View.VISIBLE else View.GONE
        if (mesaOcupada) binding.tvAvisoMesaOcupada.text =
            "La mesa $mesaSeleccionada ya tiene una comanda activa. Este pedido se enviará por separado."
    }

    private fun volverAMesas() {
        if (borrador.isEmpty()) {
            findNavController().navigateUp()
            return
        }
        ConstructorDialogoYalazas(requireContext())
            .setTitle("Salir del nuevo pedido")
            .setMessage("La comanda quedará guardada en este dispositivo para retomarla después.")
            .setNegativeButton("Continuar pedido", null)
            .setPositiveButton("Guardar y salir") { _, _ -> findNavController().navigateUp() }
            .show()
    }

    private fun configurarSelectorMesas() {
        actualizarEstadoVisualMesas()
    }

    private fun actualizarEstadoVisualMesas() {
        if (_binding == null) return
        adaptadorSelectorMesas.mostrar(mesasActivas.map(::estadoMesa), mesaSeleccionada)
        binding.tvMesaSeleccionadaMensaje.text = if (mesaSeleccionada == 0)
            if (mesasActivas.isEmpty()) "No hay mesas configuradas. Solicita ayuda a administración."
            else "Selecciona la mesa donde tomarás el pedido" else
            "Mesa $mesaSeleccionada seleccionada para este pedido"
    }

    /** La carta y el selector del mesero cambian cuando administración agrega o retira mesas. */
    private fun escucharMesas() {
        escuchaMesas?.remove()
        escuchaMesas = RepositorioMesas.escuchar({ numeros ->
            if (_binding == null) return@escuchar
            val seleccionAnterior = mesaSeleccionada
            mesasActivas = numeros
            if (mesaSeleccionada != 0 && mesaSeleccionada !in mesasActivas &&
                modeloVista.solicitudPendienteId.isBlank()) {
                mesaSeleccionada = 0
                if (mostrarNuevaComanda) irAPaso(1)
                aviso("La mesa $seleccionAnterior fue retirada. Selecciona otra.", true)
            }
            actualizarEstadoVisualMesas()
            mostrarPedidos()
        }, {
            if (_binding == null) return@escuchar
            mesasActivas = emptyList()
            if (modeloVista.solicitudPendienteId.isBlank()) mesaSeleccionada = 0
            actualizarEstadoVisualMesas()
            mostrarPedidos()
            aviso("No se pudo cargar la lista de mesas. Revisa la conexión.", true)
        })
    }

    private fun mostrarPanel(nuevaComanda: Boolean) {
        mostrarNuevaComanda = nuevaComanda
        binding.contenedorDashboardMesero.visibility = if (nuevaComanda) View.GONE else View.VISIBLE
        binding.panelNuevaComandaMesero.visibility = if (nuevaComanda) View.VISIBLE else View.GONE
        if (nuevaComanda) {
            irAPaso(pasoNuevaComanda)
        }
    }

    /** La carta y sus promociones se actualizan sin volver a entrar a la pantalla. */
    private fun observarCarta() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repositorioProductos.observarProductos().collect { resultado ->
                    if (_binding == null) return@collect
                    resultado.onSuccess { catalogo = it; filtrarCatalogo() }
                        .onFailure {
                            catalogo = emptyList()
                            filtrarCatalogo()
                            binding.tvSinProductosMesa.text = "No se pudo verificar el inventario. Revisa tu conexión."
                        }
                }
            }
        }
    }

    private fun filtrarCatalogo() {
        val consulta = binding.inputBuscarProductoMesa.text?.toString()?.trim().orEmpty()
        val visibles = catalogo.filter {
            it.isAvailable && it.price > 0.0 &&
                (consulta.isBlank() || it.name.contains(consulta, ignoreCase = true) ||
                    it.category.contains(consulta, ignoreCase = true))
        }.sortedBy { it.name.lowercase(Locale.getDefault()) }
        adaptadorCatalogo.mostrar(visibles)
        binding.tvSinProductosMesa.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
        if (visibles.isEmpty()) binding.tvSinProductosMesa.text =
            if (consulta.isBlank()) "No hay productos disponibles." else "No hay platos que coincidan."
    }

    /** El mesero configura cantidad, notas y salsas sin alterar el producto de la carta. */
    private fun configurarProducto(producto: Product) {
        if (!permitirEditarBorrador()) return
        val vista = DialogoProductoMesaBinding.inflate(layoutInflater)
        vista.tvTituloProductoMesa.text = producto.name
        vista.tvPrecioUnitarioMesa.text = "Precio base ${dinero(producto.price)}"
        var cantidad = 1
        val salsas = mutableListOf<String>()
        val requiereSalsas = producto.allowsSauces && producto.maxSauces > 0
        if (requiereSalsas) {
            vista.tvAyudaSalsasMesa.visibility = View.VISIBLE
            vista.tvAyudaSalsasMesa.text =
                "${producto.maxSauces} salsa(s) incluida(s); S/ 1 por cada salsa adicional."
            val disponibles = producto.availableSauces.ifEmpty { Product.DEFAULT_YALAZA_SAUCES }
            disponibles.forEach { salsa ->
                val chip = Chip(requireContext()).apply {
                    text = salsa
                    isCheckable = true
                    setOnCheckedChangeListener { _, seleccionado ->
                        if (seleccionado) salsas.add(salsa) else salsas.remove(salsa)
                        actualizarTotalProducto(vista, producto, cantidad, salsas)
                    }
                }
                vista.grupoSalsasMesa.addView(chip)
            }
        }
        vista.btnMenosProductoMesa.setOnClickListener {
            cantidad = (cantidad - 1).coerceAtLeast(1)
            vista.tvCantidadProductoMesa.text = cantidad.toString()
            actualizarTotalProducto(vista, producto, cantidad, salsas)
        }
        vista.btnMasProductoMesa.setOnClickListener {
            cantidad = (cantidad + 1).coerceAtMost(50)
            vista.tvCantidadProductoMesa.text = cantidad.toString()
            actualizarTotalProducto(vista, producto, cantidad, salsas)
        }
        actualizarTotalProducto(vista, producto, cantidad, salsas)
        val dialogo = Dialog(requireContext())
        dialogo.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialogo.setContentView(vista.root)
        dialogo.show()
        dialogo.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundDrawableResource(R.color.yalaza_bg)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        vista.btnCancelarProductoMesa.setOnClickListener { dialogo.dismiss() }
        vista.btnAgregarProductoConfiguradoMesa.setOnClickListener {
            if (requiereSalsas && salsas.isEmpty()) {
                vista.tvAyudaSalsasMesa.text = "Elige al menos una salsa para este plato."
                vista.tvAyudaSalsasMesa.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.admin_status_cancelled)
                )
                return@setOnClickListener
            }
            val articulo = ArticuloCarrito(
                producto, cantidad, vista.inputNotaProductoMesa.text?.toString()?.trim().orEmpty(), salsas.toList()
            )
            val existente = borrador.find {
                it.product.id == articulo.product.id && it.notes == articulo.notes &&
                    it.selectedSauces == articulo.selectedSauces
            }
            if (existente == null) borrador.add(articulo) else existente.quantity += cantidad
            mostrarBorrador()
            dialogo.dismiss()
        }
    }

    private fun actualizarTotalProducto(
        vista: DialogoProductoMesaBinding, producto: Product, cantidad: Int, salsas: List<String>
    ) {
        vista.tvTotalProductoMesa.text = "Subtotal  ${dinero(ArticuloCarrito(producto, cantidad, selectedSauces = salsas).subtotal)}"
    }

    private fun mostrarBorrador() {
        binding.contenedorBorradorMesero.removeAllViews()
        borrador.forEach { articulo ->
            val fila = ItemBorradorMesaBinding.inflate(LayoutInflater.from(requireContext()), binding.contenedorBorradorMesero, false)
            fila.tvDetalleBorradorMesa.text = "${articulo.quantity} × ${articulo.descripcionFinal}" +
                if (articulo.notes.isBlank()) "" else "\nNota: ${articulo.notes}"
            fila.tvSubtotalBorradorMesa.text = dinero(articulo.subtotal)
            fila.btnQuitarBorradorMesa.setOnClickListener {
                if (permitirEditarBorrador()) {
                    borrador.remove(articulo)
                    mostrarBorrador()
                }
            }
            fila.btnQuitarBorradorMesa.isEnabled = modeloVista.solicitudPendienteId.isBlank()
            binding.contenedorBorradorMesero.addView(fila.root)
        }
        val total = borrador.sumOf { it.subtotal }
        val cantidadTotal = borrador.sumOf { it.quantity }
        binding.tvBorradorVacioMesero.visibility = if (borrador.isEmpty()) View.VISIBLE else View.GONE
        binding.tvTotalMesero.text = "Total  ${dinero(total)}"
        binding.tvTotalPaso2.text = dinero(total)
        binding.tvCantidadPlatosBorrador.text = "$cantidadTotal plato(s) en comanda"
        if (mostrarNuevaComanda && !comandaFinalizada) persistirBorrador()
    }

    private fun confirmarComanda() {
        val mesa = mesaSeleccionada
        if (mesa !in mesasActivas && modeloVista.solicitudPendienteId.isBlank()) {
            aviso("Esta mesa ya no está disponible. Selecciona otra.", true)
            irAPaso(1)
            return
        }
        if (borrador.isEmpty()) {
            aviso("Agrega al menos un plato a la comanda.", true)
            return
        }
        // El resumen de pantalla completa es la confirmación final de la comanda.
        guardarComanda(mesa)
    }

    private fun guardarComanda(mesa: Int) {
        if (envioEnCurso) return
        val perfil = RepositorioAutenticacion.currentProfile ?: return
        val nuevaId = modeloVista.solicitudPendienteId.isBlank()
        if (nuevaId) modeloVista.solicitudPendienteId = UUID.randomUUID().toString().replace("-", "")
        val id = modeloVista.solicitudPendienteId
        if (!persistirBorrador()) {
            if (nuevaId) modeloVista.solicitudPendienteId = ""
            aviso("No se pudo guardar la comanda en el teléfono. Inténtalo de nuevo.", true)
            return
        }
        // Sin red, la comanda permanece en el teléfono con el mismo ID y el botón sigue habilitado.
        if (!hayConexion()) {
            actualizarBloqueoBorrador()
            aviso("Comanda guardada en este teléfono. Reconecta Internet y pulsa Reintentar confirmación.")
            return
        }
        ausenciaConfirmada = false
        actualizarBloqueoBorrador()
        val solicitud = try {
            ConstructorPedido.paraMesa(
                perfil, mesa, binding.inputClienteMesa.text?.toString().orEmpty()
            ).agregarArticulos(borrador)
                .agregarComentario(binding.inputNotaMesa.text?.toString().orEmpty())
                .construir().copy(requestId = id)
        } catch (error: Exception) {
            if (nuevaId) {
                modeloVista.solicitudPendienteId = ""
                persistirBorrador()
                actualizarBloqueoBorrador()
            }
            aviso(error.message ?: "La comanda no es válida.", true)
            return
        }
        envioEnCurso = true
        intentosEnVuelo++
        val intento = ++intentoEnvio
        esperaEnvio?.let(manejador::removeCallbacks)
        esperaEnvio = Runnable {
            if (_binding != null && intento == intentoEnvio && envioEnCurso) {
                envioEnCurso = false
                actualizarBloqueoBorrador()
                aviso("La confirmación tarda demasiado. Conservamos la comanda para reintentar.", true)
                if (hayConexion()) reconciliarComanda()
            }
        }.also { manejador.postDelayed(it, 20_000) }
        actualizarBloqueoBorrador()
        RepositorioPedidos.registrarPedido(solicitud) { resultado ->
            intentosEnVuelo = (intentosEnVuelo - 1).coerceAtLeast(0)
            if (_binding == null) return@registrarPedido
            if (intento == intentoEnvio) {
                esperaEnvio?.let(manejador::removeCallbacks)
                esperaEnvio = null
            }
            if (intento != intentoEnvio && resultado.isFailure) return@registrarPedido
            envioEnCurso = false
            actualizarBloqueoBorrador()
            resultado.onSuccess {
                finalizarComandaConfirmada(id, mesa)
            }.onFailure {
                AvisosYalazas.errorPedido(this@MeseroDashboardFragment, it)
                reconciliarComanda()
            }
        }
    }

    private fun restaurarBorrador() {
        if (modeloVista.restauradoDesdeDisco) return
        val uid = RepositorioAutenticacion.currentProfile?.uid ?: return
        val guardado = runCatching { AlmacenBorradorMesero.leer(requireContext(), uid) }
            .onFailure { aviso("No se pudo recuperar la comanda guardada en este dispositivo.", true) }
            .getOrNull()
        if (guardado != null) {
            borrador.clear()
            borrador.addAll(guardado.articulos)
            mesaSeleccionada = guardado.mesa
            pasoNuevaComanda = guardado.paso
            modeloVista.solicitudPendienteId = guardado.solicitudId
            binding.inputClienteMesa.setText(guardado.cliente)
            binding.inputNotaMesa.setText(guardado.nota)
        }
        modeloVista.restauradoDesdeDisco = true
    }

    private fun persistirBorrador(): Boolean {
        if (!mostrarNuevaComanda || comandaFinalizada || _binding == null) return true
        val uid = RepositorioAutenticacion.currentProfile?.uid ?: return false
        return AlmacenBorradorMesero.guardar(requireContext(), uid, BorradorMeseroGuardado(
            mesa = mesaSeleccionada,
            paso = pasoNuevaComanda,
            cliente = binding.inputClienteMesa.text?.toString().orEmpty(),
            nota = binding.inputNotaMesa.text?.toString().orEmpty(),
            articulos = borrador.toList(),
            solicitudId = modeloVista.solicitudPendienteId
        ))
    }

    /** Si una confirmación fue incierta, evita cambiarla hasta consultar el servidor. */
    private fun permitirEditarBorrador(): Boolean {
        if (modeloVista.solicitudPendienteId.isBlank()) return true
        if (envioEnCurso || intentosEnVuelo > 0 || !ausenciaConfirmada) {
            aviso("Primero comprobaremos si la comanda ya llegó a cocina.", true)
            return false
        }
        modeloVista.solicitudPendienteId = ""
        ausenciaConfirmada = false
        persistirBorrador()
        actualizarBloqueoBorrador()
        mostrarBorrador()
        return true
    }

    private fun actualizarBloqueoBorrador() {
        if (!mostrarNuevaComanda || _binding == null) return
        val pendiente = modeloVista.solicitudPendienteId.isNotBlank()
        binding.inputClienteMesa.isEnabled = !pendiente
        binding.inputNotaMesa.isEnabled = !pendiente
        binding.btnGuardarComandaMesero.isEnabled = !envioEnCurso
        binding.btnGuardarComandaMesero.text = when {
            envioEnCurso -> "Confirmando comanda..."
            pendiente -> "Reintentar confirmación"
            else -> "Enviar comanda a cocina"
        }
    }

    private fun reconciliarComanda() {
        // Después de un corte se consulta el servidor con el ID guardado. Una
        // respuesta de caché no demuestra si la comanda llegó o no a Firestore.
        val id = modeloVista.solicitudPendienteId
        val uid = RepositorioAutenticacion.currentProfile?.uid ?: return
        if (id.isBlank() || conciliacionEnCurso || envioEnCurso || !hayConexion()) return
        conciliacionEnCurso = true
        RepositorioPedidos.consultarComandaMesa(id, uid) { resultado ->
            conciliacionEnCurso = false
            if (_binding == null || modeloVista.solicitudPendienteId != id) return@consultarComandaMesa
            resultado.onSuccess { existe ->
                if (existe) finalizarComandaConfirmada(id, mesaSeleccionada)
                else {
                    ausenciaConfirmada = true
                    aviso("La comanda no se registró. Puedes reintentar o corregirla.")
                }
            }.onFailure {
                ausenciaConfirmada = false
                aviso("No se pudo comprobar la comanda: ${it.localizedMessage ?: "revisa la conexión"}", true)
            }
        }
    }

    private fun finalizarComandaConfirmada(id: String, mesa: Int) {
        if (_binding == null || comandaFinalizada || modeloVista.solicitudPendienteId != id) return
        comandaFinalizada = true
        val uid = RepositorioAutenticacion.currentProfile?.uid
        if (uid != null) AlmacenBorradorMesero.borrar(requireContext(), uid)
        modeloVista.solicitudPendienteId = ""
        borrador.clear()
        findNavController().previousBackStackEntry?.savedStateHandle?.set(
            CLAVE_MENSAJE_COMANDA, "Comanda enviada a cocina para mesa $mesa"
        )
        findNavController().navigateUp()
    }

    /** Una consulta de mesa permite ver las comandas de todos los meseros activos. */
    private fun escucharPedidos() {
        escuchaPedidos?.remove()
        escuchaPedidos = ServiciosFirebase.firestore.collection("orders")
            .whereEqualTo("serviceType", "MESA")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (_binding == null) return@addSnapshotListener
                binding.progresoMesero.visibility = View.GONE
                if (error != null) {
                    binding.tvVacioMesero.text = "No se pudieron cargar las mesas. Revisa la conexión y los permisos."
                    binding.tvVacioMesero.visibility = View.VISIBLE
                    return@addSnapshotListener
                }
                pedidos = snapshot?.documents?.mapNotNull { documento ->
                    documento.toObject(Order::class.java)?.copy(id = documento.id)
                }.orEmpty()
                val pendiente = modeloVista.solicitudPendienteId
                if (mostrarNuevaComanda && pendiente.isNotBlank() && snapshot?.metadata?.isFromCache == false) {
                    if (pedidos.any { it.id == pendiente && it.waiterId == RepositorioAutenticacion.currentProfile?.uid }) {
                        finalizarComandaConfirmada(pendiente, mesaSeleccionada)
                        return@addSnapshotListener
                    }
                    if (!envioEnCurso) ausenciaConfirmada = true
                }
                mostrarPedidos()
                actualizarEstadoVisualMesas()
                if (mostrarNuevaComanda && pasoNuevaComanda == 3) actualizarAvisoMesaOcupada()
            }
    }

    private fun cambiarSeccion(nueva: Seccion) {
        seccion = nueva
        binding.panelMesasMesero.scrollTo(0, 0)
        binding.barraSalonMesero.setExpanded(true, false)
        mostrarPedidos()
    }

    private fun cambiarFiltro(nuevo: FiltroMesas) {
        filtroMesas = nuevo
        mostrarPedidos()
    }

    private fun estadoMesa(numero: Int): EstadoMesaSalon {
        val deMesa = pedidos.filter { it.tableNumber == numero &&
            it.status in listOf("PENDIENTE", "EN_PROCESO", "LISTO_PARA_ENTREGA") }
        val listos = deMesa.count { it.status == OrderStatus.LISTO_PARA_ENTREGA.key }
        val cocina = deMesa.count { it.status == OrderStatus.EN_PROCESO.key }
        return when {
            listos > 0 -> EstadoMesaSalon(numero, "lista para servir", "¡Listo para servir!", R.color.yalaza_pink)
            cocina > 0 -> EstadoMesaSalon(numero, "en cocina", "$cocina en cocina", R.color.yalaza_yellow)
            deMesa.isNotEmpty() -> EstadoMesaSalon(numero, "comanda nueva", "${deMesa.size} comanda nueva", R.color.yalaza_orange)
            else -> EstadoMesaSalon(numero, "libre", "Libre", R.color.yalaza_lime_dark)
        }
    }

    private fun actualizarNavegacion() {
        val rosa = ContextCompat.getColor(requireContext(), R.color.yalaza_pink)
        val gris = ContextCompat.getColor(requireContext(), R.color.cocina_text_secondary)
        listOf(
            Triple(seccion == Seccion.MESAS, binding.textoNavMesasMesero, binding.iconoNavMesasMesero),
            Triple(seccion == Seccion.POR_SERVIR, binding.textoNavServirMesero, binding.iconoNavServirMesero),
            Triple(seccion == Seccion.HISTORIAL, binding.textoNavHistorialMesero, binding.iconoNavHistorialMesero)
        ).forEach { (activo, texto, icono) ->
            val color = if (activo) rosa else gris
            texto.setTextColor(color)
            icono.setColorFilter(color)
        }
    }

    private fun mostrarPedidos() {
        val activos = pedidos.filter { it.status in listOf("PENDIENTE", "EN_PROCESO", "LISTO_PARA_ENTREGA") }
        binding.tvMesasMesero.text = mesasActivas.size.toString()
        val listos = activos.filter { it.status == OrderStatus.LISTO_PARA_ENTREGA.key }
        binding.tvListosMesero.text = listos.size.toString()
        val hoy = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val entregadosHoy = pedidos.filter {
            it.status == OrderStatus.ENTREGADO.key &&
                (it.paymentVerifiedAt ?: it.timestamp)?.toDate()?.time?.let { tiempo -> tiempo >= hoy } == true
        }
        val visibles = when (seccion) {
            Seccion.MESAS -> activos.sortedBy { it.timestamp?.toDate()?.time ?: Long.MAX_VALUE }
            Seccion.POR_SERVIR -> listos.sortedBy { it.timestamp?.toDate()?.time ?: Long.MAX_VALUE }
            Seccion.HISTORIAL -> entregadosHoy.sortedByDescending {
                (it.paymentVerifiedAt ?: it.timestamp)?.toDate()?.time ?: 0L
            }
        }
        val mesasVisibles = mesasActivas.map(::estadoMesa).filter {
            when (filtroMesas) {
                FiltroMesas.TODAS -> true
                FiltroMesas.LIBRES -> it.estado == "libre"
                FiltroMesas.OCUPADAS -> it.estado != "libre"
            }
        }
        adaptadorMesas.mostrar(mesasVisibles)
        binding.tvVacioFiltroMesas.visibility = if (seccion == Seccion.MESAS && mesasVisibles.isEmpty())
            View.VISIBLE else View.GONE
        binding.tvVacioFiltroMesas.text = if (mesasActivas.isEmpty())
            "No hay mesas configuradas. Solicita al administrador que agregue mesas."
        else if (filtroMesas == FiltroMesas.LIBRES)
            "Todas las mesas están ocupadas." else "No hay mesas ocupadas."
        binding.contenedorEstadisticasMesero.visibility = if (seccion == Seccion.MESAS) View.VISIBLE else View.GONE
        binding.btnNuevaComandaMesero.visibility = if (seccion == Seccion.MESAS) View.VISIBLE else View.GONE
        binding.contenedorFiltrosMesa.visibility = if (seccion == Seccion.MESAS) View.VISIBLE else View.GONE
        binding.listaMesasSalon.visibility = if (seccion == Seccion.MESAS) View.VISIBLE else View.GONE
        binding.tvTituloSeccionMesero.text = when (seccion) {
            Seccion.MESAS -> "Salón y Mesas"
            Seccion.POR_SERVIR -> "Por servir"
            Seccion.HISTORIAL -> "Historial de hoy"
        }
        binding.tvSaludoMesero.text = when (seccion) {
            Seccion.MESAS -> "Hola, ${RepositorioAutenticacion.currentProfile?.name?.ifBlank { "mesero" } ?: "mesero"}"
            Seccion.POR_SERVIR -> "${listos.size} ${if (listos.size == 1) "pedido listo" else "pedidos listos"}"
            Seccion.HISTORIAL -> "${entregadosHoy.size} ${if (entregadosHoy.size == 1) "entrega" else "entregas"} confirmadas hoy"
        }
        binding.tvEncabezadoPedidosMesero.text = when (seccion) {
            Seccion.MESAS -> "Comandas en curso"
            Seccion.POR_SERVIR -> "Listos para entregar"
            Seccion.HISTORIAL -> "Entregas de hoy"
        }
        val uid = ServiciosFirebase.auth.currentUser?.uid.orEmpty()
        val nombre = RepositorioAutenticacion.currentProfile?.name?.ifBlank { "este mesero" } ?: "este mesero"
        adaptadorPedidos.mostrar(visibles, seccion == Seccion.HISTORIAL, uid, nombre)
        binding.tvVacioMesero.text = when (seccion) {
            Seccion.MESAS -> "No hay comandas activas. Crea un nuevo pedido."
            Seccion.POR_SERVIR -> "Aún no hay pedidos listos para servir."
            Seccion.HISTORIAL -> "Aún no hay pedidos entregados hoy."
        }
        binding.tvVacioMesero.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
        listOf(
            binding.btnTodasMesero to (filtroMesas == FiltroMesas.TODAS),
            binding.btnLibresMesero to (filtroMesas == FiltroMesas.LIBRES),
            binding.btnOcupadasMesero to (filtroMesas == FiltroMesas.OCUPADAS)
        ).forEach { (boton, elegido) ->
            boton.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                if (elegido) R.color.yalaza_pink else R.color.cocina_surface))
            boton.setTextColor(ContextCompat.getColor(requireContext(),
                if (elegido) R.color.white else R.color.cocina_text_secondary))
        }
        actualizarNavegacion()
    }

    /** La confirmación manual queda registrada con UID y hora en la misma operación de entrega. */
    private fun confirmarCobro(pedido: Order) {
        val vista = DialogoCobroMesaBinding.inflate(layoutInflater)
        vista.tvTituloCobroMesa.text = "Cobrar y servir · Mesa ${pedido.tableNumber}"
        vista.tvResumenCobroMesa.text = "Total a comprobar: ${dinero(pedido.total)}"
        vista.inputMontoCobroMesa.setText(String.format(Locale.US, "%.2f", pedido.total))
        fun actualizarMetodo() {
            val efectivo = vista.grupoMetodoMesa.checkedRadioButtonId == R.id.opcionEfectivoMesa
            vista.layoutMontoCobroMesa.visibility = if (efectivo) View.VISIBLE else View.GONE
            vista.tvVueltoCobroMesa.visibility = if (efectivo) View.VISIBLE else View.GONE
            val recibido = vista.inputMontoCobroMesa.text?.toString()?.replace(',', '.')?.toDoubleOrNull()
            vista.tvVueltoCobroMesa.text = if (efectivo && recibido != null && recibido >= pedido.total)
                "Vuelto: ${dinero(recibido - pedido.total)}" else ""
        }
        vista.grupoMetodoMesa.setOnCheckedChangeListener { _, _ ->
            vista.tvResumenCobroMesa.text = "Total a comprobar: ${dinero(pedido.total)}"
            vista.tvResumenCobroMesa.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.cocina_text_secondary))
            actualizarMetodo()
        }
        vista.inputMontoCobroMesa.addTextChangedListener { actualizarMetodo() }
        actualizarMetodo()
        val dialogo = ConstructorDialogoYalazas(requireContext())
            .setView(vista.root)
            .setNegativeButton("Volver", null)
            .setPositiveButton("Confirmar entrega", null)
            .show()
        dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(
            ContextCompat.getColor(requireContext(), R.color.yalaza_lime_dark)
        )
        dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener { boton ->
            val metodo = when (vista.grupoMetodoMesa.checkedRadioButtonId) {
                R.id.opcionEfectivoMesa -> "EFECTIVO"
                R.id.opcionYapeMesa -> "YAPE"
                R.id.opcionPlinMesa -> "PLIN"
                R.id.opcionTransferenciaMesa -> "TRANSFERENCIA"
                R.id.opcionTarjetaMesa -> "TARJETA"
                else -> ""
            }
            val recibido = if (metodo == "EFECTIVO")
                vista.inputMontoCobroMesa.text?.toString()?.replace(',', '.')?.toDoubleOrNull() else pedido.total
            if (metodo.isBlank()) {
                vista.tvResumenCobroMesa.text = "Selecciona cómo pagó el cliente antes de confirmar."
                vista.tvResumenCobroMesa.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.admin_status_cancelled))
                return@setOnClickListener
            }
            if (recibido == null || !recibido.isFinite() || recibido < pedido.total) {
                vista.layoutMontoCobroMesa.error = "El monto recibido debe cubrir el total."
                return@setOnClickListener
            }
            vista.layoutMontoCobroMesa.error = null
            if (!vista.checkConfirmarCobroMesa.isChecked) {
                vista.checkConfirmarCobroMesa.error = "Confirma el pago y la entrega."
                return@setOnClickListener
            }
            vista.checkConfirmarCobroMesa.error = null
            boton.isEnabled = false
            RepositorioPedidos.entregarPedidoMesa(pedido.id, metodo, recibido) { resultado ->
                if (_binding == null) return@entregarPedidoMesa
                resultado.onSuccess {
                    dialogo.dismiss()
                    aviso("Mesa ${pedido.tableNumber}: pago comprobado y pedido entregado")
                }.onFailure {
                    boton.isEnabled = true
                    vista.tvResumenCobroMesa.text = it.message ?: "No se pudo completar la entrega. Revisa la comanda."
                    vista.tvResumenCobroMesa.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.admin_status_cancelled)
                    )
                }
            }
        }
    }

    private fun aviso(texto: String, error: Boolean = false) {
        if (_binding == null) return
        AvisosYalazas.mostrar(this, texto, tipo = if (error) TipoAviso.ERROR else null)
    }

    private fun dinero(monto: Double) = String.format(Locale.getDefault(), "S/ %.2f", monto)

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(CLAVE_SECCION, seccion.name)
        outState.putString(CLAVE_FILTRO, filtroMesas.name)
        outState.putInt(CLAVE_MESA_SELECCIONADA, mesaSeleccionada)
        outState.putInt(CLAVE_PASO_COMANDA, pasoNuevaComanda)
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        persistirBorrador()
        super.onStop()
    }

    override fun onDestroyView() {
        monitorRed?.let { gestorRed().unregisterNetworkCallback(it) }
        monitorRed = null
        esperaEnvio?.let(manejador::removeCallbacks)
        esperaEnvio = null
        envioEnCurso = false
        conciliacionEnCurso = false
        escuchaPedidos?.remove()
        escuchaMesas?.remove()
        escuchaPedidos = null
        escuchaMesas = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val CLAVE_SECCION = "seccion_mesero"
        private const val CLAVE_FILTRO = "filtro_mesas_mesero"
        private const val CLAVE_NUEVA_COMANDA = "nueva_comanda_mesero"
        private const val CLAVE_MESA_SELECCIONADA = "mesa_seleccionada_mesero"
        private const val CLAVE_PASO_COMANDA = "paso_comanda_mesero"
        private const val CLAVE_MENSAJE_COMANDA = "mensaje_comanda_mesero"
    }
}
