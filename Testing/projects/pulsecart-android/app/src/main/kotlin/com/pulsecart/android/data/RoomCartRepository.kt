package com.pulsecart.android.data

import com.pulsecart.domain.CartLine
import com.pulsecart.domain.CartRepository
import com.pulsecart.domain.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomCartRepository(private val dao: CartDao) : CartRepository {
    override fun lines(): Flow<List<CartLine>> = dao.observeAll().map { items ->
        items.map { CartLine(Product(it.sku, it.name, it.priceCents), it.quantity) }
    }

    override suspend fun add(product: Product) = dao.addOne(product.sku, product.name, product.priceCents)

    override suspend fun setQuantity(sku: String, quantity: Int) =
        if (quantity > 0) dao.updateQuantity(sku, quantity) else dao.delete(sku)

    override suspend fun clear() = dao.clear()
}
