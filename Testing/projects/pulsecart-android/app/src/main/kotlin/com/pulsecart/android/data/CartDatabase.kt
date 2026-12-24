package com.pulsecart.android.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val sku: String,
    val name: String,
    val priceCents: Long,
    val quantity: Int,
)

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY name")
    fun observeAll(): Flow<List<CartItemEntity>>

    @Query("SELECT quantity FROM cart_items WHERE sku = :sku")
    suspend fun quantityOf(sku: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(item: CartItemEntity)

    @Query("UPDATE cart_items SET quantity = :quantity WHERE sku = :sku")
    suspend fun updateQuantity(sku: String, quantity: Int)

    @Query("DELETE FROM cart_items WHERE sku = :sku")
    suspend fun delete(sku: String)

    @Query("DELETE FROM cart_items")
    suspend fun clear()

    /** Adds one piece. The read and the write are one transaction, so two quick taps count as two. */
    @Transaction
    suspend fun addOne(sku: String, name: String, priceCents: Long) {
        val quantity = quantityOf(sku) ?: 0
        save(CartItemEntity(sku, name, priceCents, quantity + 1))
    }
}

/** Version 1 kept the price in dollars as REAL. Version 2 keeps whole cents. See [MIGRATION_1_2]. */
@Database(entities = [CartItemEntity::class], version = 2, exportSchema = true)
abstract class CartDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao

    companion object {
        const val FILE_NAME = "cart.db"

        fun open(context: Context): CartDatabase =
            Room.databaseBuilder(context, CartDatabase::class.java, FILE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
