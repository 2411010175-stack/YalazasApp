package com.yalazas.app.ui.mesero

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yalazas.app.model.ArticuloCarrito
import com.yalazas.app.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AlmacenBorradorMeseroTest {
    @Test
    fun recuperaComandaYConservaIdentificadorSinMezclarMeseros() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val uid = "test-${UUID.randomUUID()}"
        val otroUid = "test-${UUID.randomUUID()}"
        val id = UUID.randomUUID().toString().replace("-", "")
        try {
            val borrador = BorradorMeseroGuardado(
                mesa = 3, paso = 3, cliente = "Cliente de prueba", nota = "Sin picante",
                articulos = listOf(ArticuloCarrito(
                    product = Product(id = "alitas", name = "Alitas", price = 15.0,
                        allowsSauces = true, maxSauces = 1,
                        availableSauces = listOf("BBQ Clásica")),
                    quantity = 2, notes = "Extra crujiente", selectedSauces = listOf("BBQ Clásica")
                )),
                solicitudId = id
            )
            assertTrue(AlmacenBorradorMesero.guardar(contexto, uid, borrador))
            val recuperado = AlmacenBorradorMesero.leer(contexto, uid)!!
            assertEquals(3, recuperado.mesa)
            assertEquals(3, recuperado.paso)
            assertEquals("Cliente de prueba", recuperado.cliente)
            assertEquals("Sin picante", recuperado.nota)
            assertEquals(id, recuperado.solicitudId)
            assertEquals(2, recuperado.articulos.single().quantity)
            assertEquals(listOf("BBQ Clásica"), recuperado.articulos.single().selectedSauces)
            assertEquals("Extra crujiente", recuperado.articulos.single().notes)
            assertEquals(15.0, recuperado.articulos.single().product.price, 0.001)
            assertNull(AlmacenBorradorMesero.leer(contexto, otroUid))
            assertTrue(AlmacenBorradorMesero.borrar(contexto, uid))
            assertNull(AlmacenBorradorMesero.leer(contexto, uid))
        } finally {
            AlmacenBorradorMesero.borrar(contexto, uid)
            AlmacenBorradorMesero.borrar(contexto, otroUid)
        }
    }
}
