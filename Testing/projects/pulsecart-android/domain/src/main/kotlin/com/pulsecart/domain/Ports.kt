package com.pulsecart.domain

import kotlinx.coroutines.flow.Flow

// The domain says what it needs. The app module decides how (Room, HTTP or a fake).

interface CartRepository {
    fun lines(): Flow<List<CartLine>>
    suspend fun add(product: Product)

    /** Zero or less removes the line. */
    suspend fun setQuantity(sku: String, quantity: Int)
    suspend fun clear()
}

interface CatalogSource {
    /** Throws java.io.IOException when the catalog cannot be loaded. */
    suspend fun products(): List<Product>
}

interface OrderGateway {
    /** Sending the same [idempotencyKey] twice must create only one order. */
    suspend fun place(request: OrderRequest, idempotencyKey: String): OrderResult
}
