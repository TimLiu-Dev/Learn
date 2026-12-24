package com.pulsecart.android.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Worked example: open an old database, run the migration and check table and data.
 * The helper builds version 1 from app/schemas/.../1.json, the file Room exported when version 1 was current.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), CartDatabase::class.java)

    @Test
    fun `version 1 rows survive the move to version 2`() {
        helper.createDatabase(DB, 1).use { v1 ->
            v1.execSQL("INSERT INTO cart_items (sku, name, price, quantity) VALUES ('TEA-1', 'Green tea', 4.50, 2)")
        }

        // Also fails when the new table does not match what Room expects of version 2.
        val v2 = helper.runMigrationsAndValidate(DB, 2, true, MIGRATION_1_2)

        v2.query("SELECT sku, name, priceCents, quantity FROM cart_items").use { row ->
            assertThat(row.count).isEqualTo(1)
            row.moveToFirst()
            assertThat(row.getString(0)).isEqualTo("TEA-1")
            assertThat(row.getString(1)).isEqualTo("Green tea")
            assertThat(row.getLong(2)).isEqualTo(450)
            assertThat(row.getInt(3)).isEqualTo(2)
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
