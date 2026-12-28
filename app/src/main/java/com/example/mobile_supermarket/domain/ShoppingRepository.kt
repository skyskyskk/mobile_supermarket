package com.example.mobile_supermarket.domain

import kotlinx.coroutines.flow.Flow

internal const val MAX_CART_QUANTITY = 99

internal data class Delivery(val name: String, val phone: String, val address: String)
internal data class SavedAddress(val id: Int, val delivery: Delivery)

internal data class ShoppingState(
    val addresses: List<SavedAddress> = emptyList(),
    val cart: Map<Int, Int> = emptyMap(),
    val products: List<Product> = starterProducts,
    val orders: List<MarketOrder> = emptyList(),
    val points: Long = 0
)

internal interface ShoppingRepository {
    val shopping: Flow<ShoppingState>
    suspend fun saveAddress(id: Int, delivery: Delivery)
    suspend fun deleteAddress(id: Int)
    suspend fun changeCart(productId: Int, delta: Int)
    suspend fun removeFromCart(productId: Int)
    suspend fun saveProduct(product: Product)
    suspend fun submitCheckout(request: CheckoutRequest): CheckoutResult
    suspend fun remindShipment(orderId: Int): Boolean
    suspend fun markReminderRead(orderId: Int)
    suspend fun shipOrder(orderId: Int): Boolean
}
