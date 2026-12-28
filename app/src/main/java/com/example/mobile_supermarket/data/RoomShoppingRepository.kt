package com.example.mobile_supermarket.data

import androidx.room.withTransaction
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

internal class RoomShoppingRepository(private val database: MarketDatabase, private val account: Account) : ShoppingRepository {
    private val owner = account.id
    private val dao = database.shoppingDao()

    private val commerce = database.commerceDao()

    override val shopping = flow {
        initializeProducts()
        emitAll(combine(dao.observeAddresses(owner), dao.observeCart(owner), commerce.observeProducts(),
            commerce.observeOrders(owner, account.admin), commerce.observePoints(owner)) { addresses, cart, products, orders, points ->
            ShoppingState(
                addresses = addresses.map { SavedAddress(it.id, Delivery(it.name, it.phone, it.address)) },
                cart = cart.associate { it.productId to it.quantity },
                products = products.map { it.model() }, orders = orders.map { it.model() }, points = points
            )
        })
    }

    private suspend fun initializeProducts() = database.withTransaction {
        if (commerce.productCount() == 0) commerce.insertProducts(starterProducts.map { it.row() })
    }

    override suspend fun saveAddress(id: Int, delivery: Delivery) {
        check(!account.admin)
        val row = AddressRow(id, owner, delivery.name.trim(), delivery.phone.trim(), delivery.address.trim())
        require(row.name.isNotBlank() && row.phone.isNotBlank() && row.address.isNotBlank())
        if (id == 0) dao.insertAddress(row) else check(dao.updateAddress(id, owner, row.name, row.phone, row.address) == 1)
    }

    override suspend fun deleteAddress(id: Int) {
        check(!account.admin)
        dao.deleteAddress(id, owner)
    }

    override suspend fun changeCart(productId: Int, delta: Int) = database.withTransaction {
        check(!account.admin)
        require(productId > 0 && delta in -1..1)
        val quantity = ((dao.quantity(productId, owner) ?: 0) + delta).coerceIn(0, MAX_CART_QUANTITY)
        if (quantity == 0) dao.removeFromCart(productId, owner) else dao.putCart(CartRow(owner, productId, quantity))
    }

    override suspend fun removeFromCart(productId: Int) {
        check(!account.admin)
        dao.removeFromCart(productId, owner)
    }

    override suspend fun saveProduct(product: Product) {
        check(account.admin)
        require(product.name.isNotBlank() && product.category.isNotBlank())
        require(product.cents in 1..MAX_UNIT_CENTS && product.stock >= 0 && product.basePoints in 0..MAX_BASE_POINTS)
        initializeProducts()
        if (product.id == 0) commerce.insertProduct(product.row())
        else check(commerce.updateProduct(product.row()) == 1)
    }

    override suspend fun remindShipment(orderId: Int) = !account.admin && commerce.remindShipment(orderId, owner) == 1

    override suspend fun markReminderRead(orderId: Int) {
        check(account.admin)
        commerce.markReminderRead(orderId)
    }

    override suspend fun shipOrder(orderId: Int) = account.admin && commerce.shipOrder(orderId, System.currentTimeMillis()) == 1

    override suspend fun submitCheckout(request: CheckoutRequest): CheckoutResult = database.withTransaction {
        check(!account.admin)
        require(request.requestId.isNotBlank())
        commerce.existingOrder(request.requestId, owner)?.let { return@withTransaction CheckoutResult.Success(it) }
        val ids = request.cash.keys + request.redeemed.keys
        if (ids.isEmpty()) return@withTransaction CheckoutResult.Rejected(CheckoutError.EMPTY)
        if ((request.cash.values + request.redeemed.values).any { it !in 1..MAX_CART_QUANTITY }) {
            return@withTransaction CheckoutResult.Rejected(CheckoutError.CHANGED)
        }
        val delivery = dao.address(request.addressId, owner) ?: return@withTransaction CheckoutResult.Rejected(CheckoutError.ADDRESS)
        val cart = dao.currentCart(owner).associate { it.productId to it.quantity }
        if (request.cash.isNotEmpty() && request.cash != cart) return@withTransaction CheckoutResult.Rejected(CheckoutError.CHANGED)
        val products = commerce.getProducts(ids).associateBy { it.id }
        val lines = mutableListOf<OrderLine>()
        for (id in ids) {
            val product = products[id]?.model()?.takeIf { it.listed }
                ?: return@withTransaction CheckoutResult.Rejected(CheckoutError.UNAVAILABLE)
            val cash = request.cash[id] ?: 0
            val points = request.redeemed[id] ?: 0
            if (cash + points > product.stock) return@withTransaction CheckoutResult.Rejected(CheckoutError.STOCK)
            if (cash > 0) {
                if (request.confirmedPrices[id] != product.cents) return@withTransaction CheckoutResult.Rejected(CheckoutError.CHANGED)
                lines.add(OrderLine(id, product.name, cash, product.cents, 0))
            }
            if (points > 0) {
                if (product.points == 0) return@withTransaction CheckoutResult.Rejected(CheckoutError.UNAVAILABLE)
                if (request.confirmedPoints[id] != product.points) return@withTransaction CheckoutResult.Rejected(CheckoutError.CHANGED)
                lines.add(OrderLine(id, product.name, points, 0, product.points))
            }
        }
        val settlement = calculateSettlement(lines)
        if (settlement.spent > commerce.availablePoints(owner)) return@withTransaction CheckoutResult.Rejected(CheckoutError.POINTS)
        for (id in ids) {
            check(commerce.deductStock(id, (request.cash[id] ?: 0) + (request.redeemed[id] ?: 0)) == 1)
        }
        val id = commerce.insertOrder(OrderRow(requestId = request.requestId, ownerId = owner, cashCents = settlement.cashCents,
            pointsSpent = settlement.spent, pointsEarned = settlement.earned, name = delivery.name,
            phone = delivery.phone, address = delivery.address, createdAt = System.currentTimeMillis())).toInt()
        commerce.insertLines(lines.map { OrderLineRow(orderId = id, productId = it.productId, name = it.name,
            quantity = it.quantity, unitCents = it.unitCents, unitPoints = it.unitPoints) })
        val entries = listOf(-settlement.spent, settlement.earned).filter { it != 0L }
        if (entries.isNotEmpty()) commerce.insertPoints(entries.map { PointsRow(orderId = id, delta = it) })
        request.cash.keys.forEach { dao.removeFromCart(it, owner) }
        CheckoutResult.Success(id)
    }
}
