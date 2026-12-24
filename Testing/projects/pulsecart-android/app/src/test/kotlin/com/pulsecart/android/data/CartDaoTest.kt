package com.pulsecart.android.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

/** Worked example: real SQL in a real SQLite database. Robolectric makes it run without an emulator. */
@RunWith(AndroidJUnit4::class)
class CartDaoTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        CartDatabase::class.java,
    ).build()
    private val dao = database.cartDao()

    @After
    fun close() = database.close()

    @Test
    fun `a product that was added can be read back`() = runTest {
        dao.addOne("TEA-1", "Green tea", 450)

        assertThat(dao.observeAll().first()).containsExactly(CartItemEntity("TEA-1", "Green tea", 450, quantity = 1))
    }
}
