package com.yalazas.app.ui.admin

import com.yalazas.app.ui.dialogos.AvisosYalazas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import coil.load
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.yalazas.app.ui.dialogos.ConstructorDialogoYalazas
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.yalazas.app.R
import com.yalazas.app.model.Product
import com.yalazas.app.model.TarjetaCatalogo
import com.yalazas.app.repositorio.RepositorioPromociones
import com.yalazas.app.repositorio.RepositorioImagenes
import com.yalazas.app.repositorio.ServiciosFirebase
import java.util.Locale

/** Gestiona productos y ofertas; cada imagen se guarda como URL pública. */
class AdminPanelFragment : Fragment(R.layout.fragment_admin_panel) {

    private val db = ServiciosFirebase.firestore
    private val productsCollection = db.collection("products")

    private var editingProduct: Product? = null
    private var isOfferModeArg: Boolean = false

    // Vistas principales
    private lateinit var tvPanelTitle: TextView
    private lateinit var tvPanelSubtitle: TextView
    private lateinit var tvModeBadge: TextView
    private lateinit var etProductName: TextInputEditText
    private lateinit var etProductTagline: TextInputEditText
    private lateinit var etProductDescription: TextInputEditText
    private lateinit var etProductPrice: TextInputEditText
    private lateinit var etProductCategory: TextInputEditText
    private lateinit var etProductImageUrl: TextInputEditText
    private lateinit var chipGroupCategory: ChipGroup
    private lateinit var switchAvailable: SwitchMaterial
    private lateinit var tvStockStatusText: TextView
    private lateinit var ivProductImage: ImageView
    private lateinit var tvImagePlaceholderBadge: TextView
    private lateinit var tvImageStatus: TextView
    private lateinit var progresoGuardado: ProgressBar
    private lateinit var btnSave: MaterialButton
    private lateinit var btnDelete: MaterialButton
    private lateinit var btnUploadProductImage: MaterialButton
    private var subiendoImagen = false
    private val seleccionarImagen = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && isAdded) subirImagenProducto(uri)
    }

    // Vistas de Oferta
    private lateinit var switchProductOffer: SwitchMaterial
    private lateinit var tvOfferStatusText: TextView
    private lateinit var layoutOfferFields: LinearLayout
    private lateinit var etProductOriginalPrice: TextInputEditText
    private lateinit var tvDiscountCalculated: TextView
    private lateinit var chipGroupOfferTags: ChipGroup
    private lateinit var etProductOfferTag: TextInputEditText

    // Vistas de Salsas y Combos
    private lateinit var switchAllowsSauces: SwitchMaterial
    private lateinit var tvSaucesStatusText: TextView
    private lateinit var layoutSaucesFields: LinearLayout
    private lateinit var chipGroupMaxSauces: ChipGroup
    private lateinit var etMaxSauces: TextInputEditText
    private lateinit var chipGroupAvailableSauces: ChipGroup

    // Imágenes predeterminadas de alta calidad por categoría para Yalazas
    private val categoryDefaultImages = mapOf(
        "Alitas" to "https://images.unsplash.com/photo-1567620832903-9fc6debc209f?auto=format&fit=crop&w=800&q=80",
        "Hamburguesas" to "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?auto=format&fit=crop&w=800&q=80",
        "Salchipapas" to "https://images.unsplash.com/photo-1585109649139-366815a0d713?auto=format&fit=crop&w=800&q=80",
        "Combos" to "https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=800&q=80",
        "Bebidas" to "https://images.unsplash.com/photo-1551024709-8f23befc6f87?auto=format&fit=crop&w=800&q=80",
        "Porciones" to "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?auto=format&fit=crop&w=800&q=80"
    )

    private val fallbackDefaultImage = "https://images.unsplash.com/photo-1567620832903-9fc6debc209f?auto=format&fit=crop&w=800&q=80"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vincularVistas(view)

        // Botón Volver
        view.findViewById<ImageButton>(R.id.btnBackPanel).setOnClickListener {
            findNavController().popBackStack()
        }

        // Obtener argumentos
        isOfferModeArg = arguments?.getBoolean("isOfferMode", false) ?: false
        editingProduct = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelable("product", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            arguments?.getParcelable("product")
        }

        configurarCategorias()
        configurarDisponibilidad()
        configurarOfertas()
        configurarSalsas()
        configurarUrlManual()
        btnUploadProductImage.setOnClickListener { seleccionarImagen.launch("image/*") }
        configurarImagenPredeterminada(view)
        configurarModoFormulario()

        // Guardar / Actualizar Producto
        btnSave.setOnClickListener {
            guardarProducto()
        }

        // Eliminar Producto
        btnDelete.setOnClickListener {
            mostrarConfirmacionEliminacion()
        }
    }

    private fun vincularVistas(view: View) {
        tvPanelTitle = view.findViewById(R.id.tvPanelTitle)
        tvPanelSubtitle = view.findViewById(R.id.tvPanelSubtitle)
        tvModeBadge = view.findViewById(R.id.tvModeBadge)
        etProductName = view.findViewById(R.id.etProductName)
        etProductTagline = view.findViewById(R.id.etProductTagline)
        etProductDescription = view.findViewById(R.id.etProductDescription)
        etProductPrice = view.findViewById(R.id.etProductPrice)
        etProductCategory = view.findViewById(R.id.etProductCategory)
        etProductImageUrl = view.findViewById(R.id.etProductImageUrl)
        chipGroupCategory = view.findViewById(R.id.chipGroupCategory)
        switchAvailable = view.findViewById(R.id.switchProductAvailable)
        tvStockStatusText = view.findViewById(R.id.tvStockStatusText)
        ivProductImage = view.findViewById(R.id.ivProductImage)
        tvImagePlaceholderBadge = view.findViewById(R.id.tvImagePlaceholderBadge)
        tvImageStatus = view.findViewById(R.id.tvImageStatus)
        progresoGuardado = view.findViewById(R.id.progressGuardadoProducto)
        btnSave = view.findViewById(R.id.btnSaveProduct)
        btnDelete = view.findViewById(R.id.btnDeleteProduct)
        btnUploadProductImage = view.findViewById(R.id.btnUploadProductImage)

        // Vistas de Ofertas
        switchProductOffer = view.findViewById(R.id.switchProductOffer)
        tvOfferStatusText = view.findViewById(R.id.tvOfferStatusText)
        layoutOfferFields = view.findViewById(R.id.layoutOfferFields)
        etProductOriginalPrice = view.findViewById(R.id.etProductOriginalPrice)
        tvDiscountCalculated = view.findViewById(R.id.tvDiscountCalculated)
        chipGroupOfferTags = view.findViewById(R.id.chipGroupOfferTags)
        etProductOfferTag = view.findViewById(R.id.etProductOfferTag)

        // Vistas de Salsas y Combos
        switchAllowsSauces = view.findViewById(R.id.switchAllowsSauces)
        tvSaucesStatusText = view.findViewById(R.id.tvSaucesStatusText)
        layoutSaucesFields = view.findViewById(R.id.layoutSaucesFields)
        chipGroupMaxSauces = view.findViewById(R.id.chipGroupMaxSauces)
        etMaxSauces = view.findViewById(R.id.etMaxSauces)
        chipGroupAvailableSauces = view.findViewById(R.id.chipGroupAvailableSauces)
    }

    /** Deja la URL de Cloudinary en el formulario para guardar el producto con la lógica existente. */
    private fun subirImagenProducto(uri: Uri) {
        if (subiendoImagen) return
        subiendoImagen = true
        btnUploadProductImage.isEnabled = false
        btnSave.isEnabled = false
        tvImageStatus.text = "Subiendo foto de producto..."
        RepositorioImagenes.subirProducto(requireContext().contentResolver, uri) { resultado ->
            if (!isAdded || view == null) return@subirProducto
            subiendoImagen = false
            btnUploadProductImage.isEnabled = true
            btnSave.isEnabled = true
            resultado.onSuccess { url ->
                etProductImageUrl.setText(url)
                tvImageStatus.text = "Foto subida. Guarda el producto para publicarla."
            }.onFailure { error ->
                tvImageStatus.text = "No se pudo subir la foto."
                AvisosYalazas.mostrar(this@AdminPanelFragment, error.localizedMessage ?: "Error de subida", AvisosYalazas.LARGO)
            }
        }
    }

    private fun configurarCategorias() {
        val chipMap = mapOf(
            R.id.chipAlitas to "Alitas",
            R.id.chipHamburguesas to "Hamburguesas",
            R.id.chipSalchipapas to "Salchipapas",
            R.id.chipCombos to "Combos",
            R.id.chipBebidas to "Bebidas",
            R.id.chipPapas to "Porciones"
        )

        chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val categoryName = chipMap[checkedIds.first()] ?: return@setOnCheckedStateChangeListener
                etProductCategory.setText(categoryName)

                // Sin URL escrita, la vista previa usa la imagen pública de la categoría.
                if (etProductImageUrl.text.isNullOrBlank()) {
                    cargarImagenPredeterminada(categoryName)
                }
            }
        }

        etProductCategory.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val text = s?.toString()?.trim() ?: ""
                if (etProductImageUrl.text.isNullOrBlank() && text.isNotEmpty()) {
                    cargarImagenPredeterminada(text)
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun configurarOfertas() {
        switchProductOffer.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                layoutOfferFields.visibility = View.VISIBLE
                tvOfferStatusText.text = "🟢 Oferta activa"
                tvOfferStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
                if (etProductOfferTag.text.isNullOrBlank()) {
                    etProductOfferTag.setText("🔥 OFERTA")
                }
            } else {
                layoutOfferFields.visibility = View.GONE
                tvOfferStatusText.text = "⚪ Precio regular (Sin oferta)"
                tvOfferStatusText.setTextColor(Color.parseColor("#9EADA4"))
            }
            recalcularVistaPreviaDescuento()
        }

        val tagMap = mapOf(
            R.id.chipTagOferta to "🔥 OFERTA",
            R.id.chipTagFlash to "⚡ FLASH",
            R.id.chipTag2x1 to "🍗 2x1",
            R.id.chipTagCombo to "✨ COMBO PROMO",
            R.id.chipTagPromoDia to "⭐ PROMO DEL DÍA"
        )

        chipGroupOfferTags.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val tag = tagMap[checkedIds.first()] ?: return@setOnCheckedStateChangeListener
                etProductOfferTag.setText(tag)
            }
        }

        val discountWatcher = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                recalcularVistaPreviaDescuento()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }

        etProductOriginalPrice.addTextChangedListener(discountWatcher)
        etProductPrice.addTextChangedListener(discountWatcher)
    }

    private fun configurarSalsas() {
        switchAllowsSauces.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                layoutSaucesFields.visibility = View.VISIBLE
                val max = etMaxSauces.text.toString().trim().toIntOrNull() ?: 2
                tvSaucesStatusText.text = "🟢 Permite elegir hasta $max salsa${if (max != 1) "s" else ""}"
                tvSaucesStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
            } else {
                layoutSaucesFields.visibility = View.GONE
                tvSaucesStatusText.text = "⚪ Sin selección de salsas"
                tvSaucesStatusText.setTextColor(Color.parseColor("#9EADA4"))
            }
        }

        val qtyChipMap = mapOf(
            R.id.chipSauceQty1 to 1,
            R.id.chipSauceQty2 to 2,
            R.id.chipSauceQty3 to 3,
            R.id.chipSauceQty4 to 4
        )

        chipGroupMaxSauces.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val qty = qtyChipMap[checkedIds.first()] ?: 2
                etMaxSauces.setText(qty.toString())
            }
        }

        etMaxSauces.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val qty = s?.toString()?.trim()?.toIntOrNull() ?: 0
                if (switchAllowsSauces.isChecked) {
                    tvSaucesStatusText.text = if (qty > 0) {
                        "🟢 Permite elegir hasta $qty salsa${if (qty != 1) "s" else ""}"
                    } else {
                        "🟡 Ingresa la cantidad máxima de salsas"
                    }
                    tvSaucesStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun obtenerSalsasSeleccionadas(): List<String> {
        val chipMap = mapOf(
            R.id.chipSauceAcevichada to "Acevichada",
            R.id.chipSauceBbq to "BBQ Clásica",
            R.id.chipSauceBufalo to "Búfalo Picante",
            R.id.chipSauceMaracuya to "Maracuyá Dulce",
            R.id.chipSauceHoney to "Honey Mustard",
            R.id.chipSauceMango to "Mango Habanero",
            R.id.chipSauceAjo to "Ajo Parmesano",
            R.id.chipSauceTartara to "Tártara Especial"
        )
        val checkedIds = chipGroupAvailableSauces.checkedChipIds
        return checkedIds.mapNotNull { chipMap[it] }
    }

    private fun marcarSalsasSeleccionadas(sauces: List<String>) {
        val chipMap = mapOf(
            "Acevichada" to R.id.chipSauceAcevichada,
            "BBQ Clásica" to R.id.chipSauceBbq,
            "Búfalo Picante" to R.id.chipSauceBufalo,
            "Maracuyá Dulce" to R.id.chipSauceMaracuya,
            "Honey Mustard" to R.id.chipSauceHoney,
            "Mango Habanero" to R.id.chipSauceMango,
            "Ajo Parmesano" to R.id.chipSauceAjo,
            "Tártara Especial" to R.id.chipSauceTartara
        )

        if (sauces.isEmpty()) {
            chipMap.values.forEach { view?.findViewById<Chip>(it)?.isChecked = true }
        } else {
            chipMap.values.forEach { view?.findViewById<Chip>(it)?.isChecked = false }
            sauces.forEach { sauceName ->
                chipMap.entries.find { it.key.contains(sauceName, ignoreCase = true) || sauceName.contains(it.key, ignoreCase = true) }?.let {
                    view?.findViewById<Chip>(it.value)?.isChecked = true
                }
            }
        }
    }

    private fun recalcularVistaPreviaDescuento() {
        if (!switchProductOffer.isChecked) return

        val originalPrice = etProductOriginalPrice.text.toString().trim().toDoubleOrNull() ?: 0.0
        val finalPrice = etProductPrice.text.toString().trim().toDoubleOrNull() ?: 0.0

        if (originalPrice > 0.0 && finalPrice > 0.0) {
            if (originalPrice > finalPrice) {
                val savings = originalPrice - finalPrice
                val percent = (((originalPrice - finalPrice) / originalPrice) * 100).toInt()
                tvDiscountCalculated.text = "🎉 ¡Ahorro para el cliente: S/ ${String.format(Locale.US, "%.2f", savings)} ($percent% OFF)!"
                tvDiscountCalculated.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
            } else {
                tvDiscountCalculated.text = "⚠️ El precio regular (S/ $originalPrice) debe ser mayor al precio de oferta (S/ $finalPrice)"
                tvDiscountCalculated.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_yellow))
            }
        } else if (originalPrice <= 0.0) {
            tvDiscountCalculated.text = "💡 Ingresa el precio regular para calcular el ahorro del cliente"
            tvDiscountCalculated.setTextColor(Color.parseColor("#9EADA4"))
        } else {
            tvDiscountCalculated.text = "💡 Ingresa el precio final rebajado de oferta"
            tvDiscountCalculated.setTextColor(Color.parseColor("#9EADA4"))
        }
    }

    private fun configurarDisponibilidad() {
        switchAvailable.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                tvStockStatusText.text = "🟢 Activo para pedidos"
                tvStockStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
            } else {
                tvStockStatusText.text = "🔴 No disponible / Pausado"
                tvStockStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.yalaza_pink))
            }
        }
    }

    /** Coil obtiene la imagen de la URL para la vista previa; no se sube a Storage. */
    private fun configurarUrlManual() {
        etProductImageUrl.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val url = s?.toString()?.trim() ?: ""
                etProductImageUrl.error = null
                if (url.isBlank()) {
                    cargarImagenPredeterminada(etProductCategory.text.toString().trim())
                    return
                }
                tvImagePlaceholderBadge.visibility = View.GONE
                if (!esUrlImagenValida(url)) {
                    ivProductImage.setImageResource(android.R.drawable.ic_menu_report_image)
                    tvImageStatus.text = "Escribe una URL pública que comience con https://"
                    tvImageStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.yalaza_pink))
                    return
                }
                tvImageStatus.text = "Cargando vista previa desde la URL..."
                tvImageStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_yellow))
                ivProductImage.load(url) {
                    crossfade(true)
                    placeholder(android.R.color.darker_gray)
                    error(android.R.drawable.ic_menu_report_image)
                    listener(
                        onSuccess = { _, _ ->
                            if (isAdded && this@AdminPanelFragment.view != null &&
                                etProductImageUrl.text.toString().trim() == url
                            ) {
                                tvImageStatus.text = "Imagen disponible desde la URL"
                                tvImageStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
                            }
                        },
                        onError = { _, _ ->
                            if (isAdded && this@AdminPanelFragment.view != null &&
                                etProductImageUrl.text.toString().trim() == url
                            ) {
                                tvImageStatus.text = "No se pudo mostrar la imagen. Revisa que la URL sea pública y directa."
                                tvImageStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.yalaza_pink))
                            }
                        }
                    )
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    /** Coloca en el campo la URL predeterminada de la categoría elegida. */
    private fun configurarImagenPredeterminada(view: View) {
        view.findViewById<MaterialButton>(R.id.btnDefaultImage).setOnClickListener {
            val category = etProductCategory.text.toString().trim()
            etProductImageUrl.setText(categoryDefaultImages[category] ?: fallbackDefaultImage)
            AvisosYalazas.mostrar(this@AdminPanelFragment, "URL predeterminada aplicada", AvisosYalazas.CORTO)
        }
    }

    /** Vista previa usada cuando el administrador deja la URL en blanco. */
    private fun cargarImagenPredeterminada(category: String) {
        val imageUrl = categoryDefaultImages[category] ?: fallbackDefaultImage
        ivProductImage.load(imageUrl) {
            crossfade(true)
            placeholder(android.R.color.darker_gray)
            error(android.R.drawable.ic_menu_report_image)
        }
        tvImagePlaceholderBadge.visibility = View.VISIBLE
        tvImageStatus.text = "Usando foto automática de Yalazas ($category)"
        tvImageStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_nav_orange))
    }

    /** Acepta enlaces HTTPS públicos; la vista previa comprueba si el servidor entrega una imagen. */
    private fun esUrlImagenValida(url: String): Boolean {
        if (url.any(Char::isWhitespace)) return false
        val parsed = Uri.parse(url)
        return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    }

    /** Ajusta el formulario para crear un producto o editar uno existente. */
    private fun configurarModoFormulario() {
        val product = editingProduct
        if (product != null) {
            // Modo EDICIÓN
            tvPanelTitle.text = if (product.isOffer) "Editar Oferta" else "Editar Producto"
            tvPanelSubtitle.text = "Modifica los precios, detalles o disponibilidad"
            tvModeBadge.text = if (product.isOffer) "OFERTA" else "EDICIÓN"
            tvModeBadge.setBackgroundResource(if (product.isOffer) R.drawable.bg_admin_chip_category else R.drawable.bg_admin_gear_btn)
            btnSave.text = "Guardar Cambios"
            btnDelete.visibility = View.VISIBLE

            etProductName.setText(product.name)
            etProductTagline.setText(product.tagline)
            etProductDescription.setText(product.description)
            etProductPrice.setText(String.format(Locale.US, "%.2f", product.price))
            etProductCategory.setText(product.category)
            switchAvailable.isChecked = product.isAvailable

            // Configurar oferta
            if (product.isOffer || isOfferModeArg) {
                switchProductOffer.isChecked = true
                layoutOfferFields.visibility = View.VISIBLE
                tvOfferStatusText.text = "🟢 Oferta activa"
                tvOfferStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
                if (product.originalPrice > 0.0) {
                    etProductOriginalPrice.setText(String.format(Locale.US, "%.2f", product.originalPrice))
                } else {
                    // Si se está convirtiendo a oferta, poner el precio actual como precio regular
                    etProductOriginalPrice.setText(String.format(Locale.US, "%.2f", product.price))
                }
                etProductOfferTag.setText(if (product.offerTag.isNotBlank()) product.offerTag else "🔥 OFERTA")
            } else {
                switchProductOffer.isChecked = false
                // Las ofertas sobre productos existentes se gestionan en una colección aparte.
                switchProductOffer.isEnabled = false
                layoutOfferFields.visibility = View.GONE
                tvOfferStatusText.text = "Las ofertas se aplican desde Inventario > Nueva Oferta"
                tvOfferStatusText.setTextColor(Color.parseColor("#9EADA4"))
            }

            // Configurar salsas
            if (product.allowsSauces) {
                switchAllowsSauces.isChecked = true
                layoutSaucesFields.visibility = View.VISIBLE
                val max = if (product.maxSauces > 0) product.maxSauces else 2
                etMaxSauces.setText(max.toString())
                when (max) {
                    1 -> view?.findViewById<Chip>(R.id.chipSauceQty1)?.isChecked = true
                    2 -> view?.findViewById<Chip>(R.id.chipSauceQty2)?.isChecked = true
                    3 -> view?.findViewById<Chip>(R.id.chipSauceQty3)?.isChecked = true
                    4 -> view?.findViewById<Chip>(R.id.chipSauceQty4)?.isChecked = true
                }
                tvSaucesStatusText.text = "🟢 Permite elegir hasta $max salsa${if (max != 1) "s" else ""}"
                tvSaucesStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
                marcarSalsasSeleccionadas(product.availableSauces)
            } else {
                switchAllowsSauces.isChecked = false
                layoutSaucesFields.visibility = View.GONE
                tvSaucesStatusText.text = "⚪ Sin selección de salsas"
                tvSaucesStatusText.setTextColor(Color.parseColor("#9EADA4"))
                marcarSalsasSeleccionadas(emptyList())
            }

            // Seleccionar chip si coincide
            seleccionarChipCategoria(product.category)

            // setText activa la vista previa por URL o la imagen predeterminada.
            etProductImageUrl.setText(product.imageUrl)
        } else if (isOfferModeArg) {
            // Modo CREACIÓN DE OFERTA
            tvPanelTitle.text = "Crear Nueva Oferta"
            tvPanelSubtitle.text = "Configura un nuevo plato o combo promocional"
            tvModeBadge.text = "OFERTA"
            tvModeBadge.setBackgroundResource(R.drawable.bg_admin_chip_category)
            btnSave.text = "Guardar Oferta"
            btnDelete.visibility = View.GONE
            switchAvailable.isChecked = true
            switchProductOffer.isChecked = true
            layoutOfferFields.visibility = View.VISIBLE
            tvOfferStatusText.text = "🟢 Oferta activa"
            tvOfferStatusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.admin_kpi_green))
            etProductOfferTag.setText("🔥 OFERTA")

            // Salsas por defecto desactivado
            switchAllowsSauces.isChecked = false
            layoutSaucesFields.visibility = View.GONE
            tvSaucesStatusText.text = "⚪ Sin selección de salsas"
            tvSaucesStatusText.setTextColor(Color.parseColor("#9EADA4"))
            marcarSalsasSeleccionadas(emptyList())

            // Por defecto categoría Combos o Alitas
            view?.findViewById<Chip>(R.id.chipCombos)?.isChecked = true
            etProductCategory.setText("Combos")
            cargarImagenPredeterminada("Combos")
        } else {
            // Modo CREACIÓN REGULAR
            tvPanelTitle.text = "Agregar Nuevo Producto"
            tvPanelSubtitle.text = "Configura los detalles de tu nuevo plato o combo"
            tvModeBadge.text = "NUEVO"
            tvModeBadge.setBackgroundResource(R.drawable.bg_admin_ver_todas)
            btnSave.text = "Guardar Producto"
            btnDelete.visibility = View.GONE
            switchAvailable.isChecked = true
            switchProductOffer.isChecked = false
            layoutOfferFields.visibility = View.GONE

            // Salsas por defecto desactivado
            switchAllowsSauces.isChecked = false
            layoutSaucesFields.visibility = View.GONE
            tvSaucesStatusText.text = "⚪ Sin selección de salsas"
            tvSaucesStatusText.setTextColor(Color.parseColor("#9EADA4"))
            marcarSalsasSeleccionadas(emptyList())

            // Por defecto categoría Alitas
            view?.findViewById<Chip>(R.id.chipAlitas)?.isChecked = true
            etProductCategory.setText("Alitas")
            cargarImagenPredeterminada("Alitas")
        }

        recalcularVistaPreviaDescuento()
    }

    private fun seleccionarChipCategoria(category: String) {
        val categoryLower = category.lowercase().trim()
        when {
            categoryLower.contains("alita") -> view?.findViewById<Chip>(R.id.chipAlitas)?.isChecked = true
            categoryLower.contains("hamburguesa") -> view?.findViewById<Chip>(R.id.chipHamburguesas)?.isChecked = true
            categoryLower.contains("salchipapa") -> view?.findViewById<Chip>(R.id.chipSalchipapas)?.isChecked = true
            categoryLower.contains("combo") -> view?.findViewById<Chip>(R.id.chipCombos)?.isChecked = true
            categoryLower.contains("bebida") -> view?.findViewById<Chip>(R.id.chipBebidas)?.isChecked = true
            categoryLower.contains("papa") || categoryLower.contains("porcion") -> view?.findViewById<Chip>(R.id.chipPapas)?.isChecked = true
        }
    }

    /** Valida el formulario y guarda únicamente la URL de la imagen en Firestore. */
    private fun guardarProducto() {
        val name = etProductName.text.toString().trim()
        val tagline = etProductTagline.text.toString().trim()
        val description = etProductDescription.text.toString().trim()
        val priceStr = etProductPrice.text.toString().trim()
        val category = etProductCategory.text.toString().trim().ifEmpty { "Alitas" }
        val manualUrl = etProductImageUrl.text.toString().trim()
        val isAvailable = switchAvailable.isChecked
        val isOffer = switchProductOffer.isChecked
        val originalPriceStr = etProductOriginalPrice.text.toString().trim()
        var offerTag = etProductOfferTag.text.toString().trim()

        val allowsSauces = switchAllowsSauces.isChecked
        val maxSaucesStr = etMaxSauces.text.toString().trim()
        val maxSauces = if (allowsSauces) (maxSaucesStr.toIntOrNull() ?: 1).coerceAtLeast(1) else 0
        val availableSauces = if (allowsSauces) obtenerSalsasSeleccionadas() else emptyList()

        if (name.isBlank() || priceStr.isBlank()) {
            AvisosYalazas.mostrar(this@AdminPanelFragment, "Ingresa el nombre y el precio del producto", AvisosYalazas.CORTO)
            return
        }

        val price = priceStr.toDoubleOrNull() ?: 0.0
        if (price <= 0.0) {
            AvisosYalazas.mostrar(this@AdminPanelFragment, "El precio final debe ser mayor a 0", AvisosYalazas.CORTO)
            return
        }

        if (manualUrl.isNotBlank() && !esUrlImagenValida(manualUrl)) {
            etProductImageUrl.error = "Usa una URL pública HTTPS"
            etProductImageUrl.requestFocus()
            return
        }

        if (allowsSauces && availableSauces.isEmpty()) {
            AvisosYalazas.mostrar(this@AdminPanelFragment, "Selecciona al menos una salsa disponible para este producto o combo", AvisosYalazas.CORTO)
            return
        }

        val originalPrice: Double
        if (isOffer) {
            originalPrice = originalPriceStr.toDoubleOrNull() ?: 0.0
            if (originalPrice > 0.0 && originalPrice <= price) {
                AvisosYalazas.mostrar(
                    this@AdminPanelFragment,
                    "El precio regular (S/ $originalPrice) debe ser mayor que el precio de oferta (S/ $price)",
                    AvisosYalazas.LARGO
                )
                return
            }

            if (offerTag.isBlank()) {
                offerTag = if (originalPrice > price) {
                    val percent = (((originalPrice - price) / originalPrice) * 100).toInt()
                    "🔥 $percent% OFF"
                } else {
                    "🔥 OFERTA"
                }
            }
        } else {
            originalPrice = 0.0
            offerTag = ""
        }

        // Sin URL manual se conserva una URL pública predeterminada de la categoría.
        val finalImageUrl = manualUrl.ifBlank {
            categoryDefaultImages[category] ?: fallbackDefaultImage
        }
        guardarEnFirestore(name, tagline, description, price, originalPrice, isOffer, offerTag, category, isAvailable, finalImageUrl, allowsSauces, maxSauces, availableSauces)
    }

    /** Escribe el producto con las claves esperadas por la colección `products`. */
    private fun guardarEnFirestore(
        name: String,
        tagline: String,
        description: String,
        price: Double,
        originalPrice: Double,
        isOffer: Boolean,
        offerTag: String,
        category: String,
        isAvailable: Boolean,
        imageUrl: String,
        allowsSauces: Boolean,
        maxSauces: Int,
        availableSauces: List<String>
    ) {
        btnSave.isEnabled = false
        btnDelete.isEnabled = false
        progresoGuardado.visibility = View.VISIBLE

        val isEdit = editingProduct != null
        val docRef = if (isEdit) {
            productsCollection.document(editingProduct!!.id)
        } else {
            productsCollection.document()
        }

        val product = Product(
            id = docRef.id,
            name = name,
            tagline = tagline,
            description = description,
            price = price,
            originalPrice = originalPrice,
            isOffer = isOffer,
            offerTag = offerTag,
            category = category,
            imageUrl = imageUrl,
            isAvailable = isAvailable,
            allowsSauces = allowsSauces,
            maxSauces = maxSauces,
            availableSauces = availableSauces
        )

        val lote = db.batch()
        lote.set(docRef, product.mapaFirestore())
        lote.set(db.collection("catalog_cards").document(docRef.id), TarjetaCatalogo.desde(product).mapaFirestore())
        lote.commit()
            .addOnSuccessListener {
                val msg = if (!isEdit) {
                    "Producto guardado. Configura su receta en Insumos para mostrarlo en la carta."
                } else if (isOffer) {
                    "¡Oferta actualizada con éxito!"
                } else {
                    "¡Producto actualizado con éxito!"
                }
                AvisosYalazas.mostrar(this@AdminPanelFragment, msg, AvisosYalazas.LARGO)
                findNavController().popBackStack()
            }
            .addOnFailureListener { e ->
                AvisosYalazas.mostrar(this@AdminPanelFragment, "Error al guardar en Firestore: ${e.message}", AvisosYalazas.LARGO)
                btnSave.isEnabled = true
                btnDelete.isEnabled = true
                progresoGuardado.visibility = View.GONE
            }
    }

    private fun mostrarConfirmacionEliminacion() {
        val product = editingProduct ?: return
        ConstructorDialogoYalazas(requireContext())
            .setTitle("Eliminar Producto")
            .setMessage("¿Estás seguro de que deseas eliminar \"${product.name}\" de la carta de Yalazas?")
            .setPositiveButton("Eliminar") { _, _ ->
                eliminarProductoDeFirestore(product.id)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /** Elimina el documento seleccionado después de la confirmación del administrador. */
    private fun eliminarProductoDeFirestore(productId: String) {
        btnSave.isEnabled = false
        btnDelete.isEnabled = false
        progresoGuardado.visibility = View.VISIBLE

        val lote = db.batch()
        lote.delete(productsCollection.document(productId))
        lote.delete(db.collection("catalog_cards").document(productId))
        lote.commit()
            .addOnSuccessListener {
                // La promoción huérfana no se muestra; se intenta retirarla de Firestore.
                RepositorioPromociones.quitar(productId) { resultado ->
                    resultado.onFailure { Log.w("AdminPanelFragment", "No se pudo retirar la promoción", it) }
                }
                AvisosYalazas.mostrar(this@AdminPanelFragment, "Producto eliminado de la carta", AvisosYalazas.CORTO)
                findNavController().popBackStack()
            }
            .addOnFailureListener { e ->
                AvisosYalazas.mostrar(this@AdminPanelFragment, "Error al eliminar: ${e.message}", AvisosYalazas.LARGO)
                btnSave.isEnabled = true
                btnDelete.isEnabled = true
                progresoGuardado.visibility = View.GONE
            }
    }
}

