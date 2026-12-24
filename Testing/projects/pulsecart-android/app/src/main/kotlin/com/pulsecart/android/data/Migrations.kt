package com.pulsecart.android.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** SQLite cannot change the type of a column, so the table is built again and the rows are copied. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE cart_items_new (sku TEXT NOT NULL, name TEXT NOT NULL, " +
                "priceCents INTEGER NOT NULL, quantity INTEGER NOT NULL, PRIMARY KEY(sku))",
        )
        db.execSQL(
            "INSERT INTO cart_items_new (sku, name, priceCents, quantity) " +
                "SELECT sku, name, CAST(ROUND(price * 100) AS INTEGER), quantity FROM cart_items",
        )
        db.execSQL("DROP TABLE cart_items")
        db.execSQL("ALTER TABLE cart_items_new RENAME TO cart_items")
    }
}
