package com.yalazas.app.ui.dialogos

import android.content.DialogInterface
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.yalazas.app.MainActivity
import com.yalazas.app.R
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/** Pruebas de interacción con eventos táctiles nativos; no escriben en Firebase. */
@RunWith(AndroidJUnit4::class)
class AvisosYalazasTest {
    private lateinit var escenario: ActivityScenario<MainActivity>
    private lateinit var fragmento: FragmentoAvisosPrueba
    private val instrumento get() = InstrumentationRegistry.getInstrumentation()

    @Before fun preparar() {
        escenario = ActivityScenario.launch(MainActivity::class.java)
        escenario.onActivity { actividad ->
            val contenedor = FrameLayout(actividad).apply {
                id = View.generateViewId()
                setBackgroundColor(Color.rgb(16, 20, 17))
            }
            actividad.setContentView(contenedor)
            fragmento = FragmentoAvisosPrueba()
            actividad.supportFragmentManager.beginTransaction().add(contenedor.id, fragmento).commitNow()
        }
    }

    @After fun cerrar() { escenario.close() }

    @Test fun cancelarNoEjecutaLaOperacionYConfirmarLaEjecutaUnaVez() {
        val confirmaciones = AtomicInteger(0)
        lateinit var dialogo: AlertDialog
        fun abrir() {
            escenario.onActivity {
                dialogo = ConstructorDialogoYalazas(it).setTitle("Rechazar comprobante")
                    .setMessage("El cliente podrá enviar una nueva imagen.")
                    .setNegativeButton("Volver", null)
                    .setPositiveButton("Rechazar") { _, _ -> confirmaciones.incrementAndGet() }.show()
            }
        }
        abrir()
        tocar { dialogo.getButton(DialogInterface.BUTTON_NEGATIVE) }
        assertEquals(0, confirmaciones.get())
        abrir()
        guardarCaptura("confirmacion_pago")
        tocar { dialogo.getButton(DialogInterface.BUTTON_POSITIVE) }
        assertEquals(1, confirmaciones.get())
    }

    @Test fun elErrorDeStockNoBorraLaSeleccionNiRecortaElAviso() {
        escenario.onActivity {
            fragmento.requireView().tag = "seleccion-conservada"
            AvisosYalazas.errorPedido(fragmento, IllegalStateException("Alitas no alcanza para este pedido. Reduce cantidades."))
        }
        esperarInterfaz()
        // Se consulta la raíz del diálogo, sin depender de APIs internas de inyección de Espresso.
        val raiz = instrumento.uiAutomation.rootInActiveWindow
        assertTrue(raiz.findAccessibilityNodeInfosByText("Stock insuficiente").isNotEmpty())
        assertTrue(raiz.findAccessibilityNodeInfosByText("Disculpe, pero el stock no es suficiente").isNotEmpty())
        guardarCaptura("stock_insuficiente")
        val entendido = raiz.findAccessibilityNodeInfosByText("Entendido").first()
        val limites = Rect().also(entendido::getBoundsInScreen)
        tocarCoordenadas(limites.exactCenterX(), limites.exactCenterY())
        escenario.onActivity { assertEquals("seleccion-conservada", fragmento.requireView().tag) }
    }

    @Test fun elComprobanteEnviadoSeVeEnLaVentanaDeLaHoja() {
        val hoja = HojaAvisosPrueba()
        escenario.onActivity { hoja.showNow(it.supportFragmentManager, "hoja-prueba") }
        esperarInterfaz()
        escenario.onActivity {
            AvisosYalazas.mostrar(hoja,
                "Administración revisará tu comprobante. Puedes consultar el resultado en el estado de tu pedido.",
                tipo = TipoAviso.EXITO, titulo = "Comprobante enviado")
        }
        esperarInterfaz()
        escenario.onActivity {
            val mensaje = hoja.requireDialog().window!!.decorView.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)
            assertNotNull(mensaje)
            assertTrue(mensaje.isShown)
            assertTrue(mensaje.text.contains("Administración revisará tu comprobante."))
            assertEquals(hoja.requireDialog().window!!.decorView.windowToken, mensaje.windowToken)
            assertTrue((0 until mensaje.layout.lineCount).all { linea -> mensaje.layout.getEllipsisCount(linea) == 0 })
        }
        guardarCaptura("comprobante_enviado_hoja")
        escenario.onActivity { hoja.dismissNow() }
    }

    @Test fun laListaDeSucursalesMantieneLasOpcionesYLaSeleccion() {
        val elegida = AtomicInteger(-1)
        lateinit var dialogo: AlertDialog
        escenario.onActivity {
            dialogo = ConstructorDialogoYalazas(it).setTitle("Sucursales")
                .conSubtitulo("Selecciona la sede que deseas administrar.")
                .setItems(arrayOf("Local Central · Activa", "Sucursal San Antonio", "+ Añadir sucursal")) { _, indice -> elegida.set(indice) }
                .setNegativeButton("Cerrar", null).show()
        }
        esperarInterfaz()
        escenario.onActivity {
            assertTrue(dialogo.findViewById<TextView>(R.id.subtituloCabeceraAviso)!!.isShown)
            assertEquals(3, dialogo.listView.adapter.count)
        }
        guardarCaptura("lista_sucursales")
        tocar { dialogo.listView.getChildAt(1) }
        assertEquals(1, elegida.get())
    }

    private fun esperarInterfaz() {
        instrumento.waitForIdleSync()
        instrumento.uiAutomation.waitForIdle(100, 3000)
    }

    private fun tocar(obtenerVista: () -> View) {
        esperarInterfaz()
        val limites = Rect()
        instrumento.runOnMainSync {
            val vista = obtenerVista()
            assertTrue(vista.isShown && vista.width > 0 && vista.height > 0)
            val posicion = IntArray(2)
            vista.getLocationOnScreen(posicion)
            limites.set(posicion[0], posicion[1], posicion[0] + vista.width, posicion[1] + vista.height)
        }
        tocarCoordenadas(limites.exactCenterX(), limites.exactCenterY())
    }

    private fun tocarCoordenadas(x: Float, y: Float) {
        val tiempo = SystemClock.uptimeMillis()
        for (accion in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val evento = MotionEvent.obtain(tiempo, SystemClock.uptimeMillis(), accion, x, y, 0)
            assertTrue(instrumento.uiAutomation.injectInputEvent(evento, true))
            evento.recycle()
        }
        esperarInterfaz()
    }

    private fun guardarCaptura(nombre: String) {
        esperarInterfaz()
        val directorio = File(instrumento.targetContext.getExternalFilesDir(null), "alertas-prueba").apply { mkdirs() }
        instrumento.uiAutomation.takeScreenshot()?.let { imagen ->
            File(directorio, "$nombre.png").outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
            imagen.recycle()
        }
    }
}

class FragmentoAvisosPrueba : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View = FrameLayout(requireContext())
}

class HojaAvisosPrueba : BottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            minimumHeight = (420 * resources.displayMetrics.density).toInt()
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.rgb(16, 20, 17))
            addView(TextView(context).apply {
                text = "Yalaza's · Seguimiento del pedido"
                textSize = 22f
                setTextColor(Color.WHITE)
            })
        }
}
