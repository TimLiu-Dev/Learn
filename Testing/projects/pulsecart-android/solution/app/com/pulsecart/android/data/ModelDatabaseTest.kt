package com.pulsecart.android.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.pulsecart.android.HONEY
import com.pulsecart.android.TEA
import com.pulsecart.domain.CartLine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelDatabaseTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), CartDatabase::class.java)

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        CartDatabase::class.java,
    ).build()
    private val cart = RoomCartRepository(database.cartDao())

    @After
    fun close() = database.close()

    @Test
    fun `adding a product twice counts two`() = runTest {
        cart.add(TEA)
        cart.add(HONEY)
        cart.add(TEA)
        assertThat(cart.lines().first()).containsExactly(CartLine(TEA, 2), CartLine(HONEY, 1)).inOrder()
    }

    @Test
    fun `quantity zero removes only that line`() = runTest {
        cart.add(TEA)
        cart.add(HONEY)
        cart.setQuantity(TEA.sku, 5)
        cart.setQuantity(HONEY.sku, 0)
        assertThat(cart.lines().first()).containsExactly(CartLine(TEA, 5))
    }

    @Test
    fun `the flow sends a new list after each change`() = runTest {
        cart.lines().test {
            assertThat(awaitItem()).isEmpty()
            cart.add(TEA)
            assertThat(awaitItem()).containsExactly(CartLine(TEA, 1))
            cart.clear()
            assertThat(awaitItem()).isEmpty()
        }
    }

    @Test
    fun `the migration keeps every cent`() {
        val dollars = listOf(0.29, 1.15, 4.50, 19.99, 1_099.99)
        helper.createDatabase("model.db", 1).use { v1 ->
            dollars.forEachIndexed { i, price ->
                v1.execSQL("INSERT INTO cart_items (sku, name, price, quantity) VALUES ('S$i', 'n', $price, 1)")
            }
        }
        val v2 = helper.runMigrationsAndValidate("model.db", 2, true, MIGRATION_1_2)
        val cents = buildList {
            v2.query("SELECT priceCents FROM cart_items ORDER BY sku").use { while (it.moveToNext()) add(it.getLong(0)) }
        }
        assertThat(cents).containsExactly(29L, 115L, 450L, 1_999L, 109_999L).inOrder()
    }
}
