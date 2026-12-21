package com.doomendsells.app.data

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.firstOrNull

class StoreRepository(private val dao: StoreDao) {
    val products = dao.observeProducts()
    val cart = combine(dao.observeCart(), dao.observeProducts()) { cartItems, products ->
        cartItems.mapNotNull { item ->
            products.firstOrNull { it.id == item.productId }?.let { it to item.quantity }
        }
    }

    suspend fun seedIfEmpty() {
        if (dao.productCount() == 0) dao.insertProducts(starterProducts)
    }

    suspend fun addToCart(productId: Int) {
        val current = dao.observeCartSnapshot().firstOrNull { it.productId == productId }
        dao.putCartItem(CartItemEntity(productId, (current?.quantity ?: 0) + 1))
    }

    suspend fun removeFromCart(productId: Int) = dao.removeCartItem(productId)

    suspend fun checkout(): Long {
        val items = dao.observeCartSnapshot()
        val total = items.sumOf { item ->
            (dao.getProduct(item.productId)?.price ?: 0L) * item.quantity
        }
        val orderId = dao.insertOrder(OrderEntity(createdAt = System.currentTimeMillis(), total = total))
        dao.clearCart()
        return orderId
    }
}
