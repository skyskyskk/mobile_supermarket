package com.example.mobile_supermarket.domain

internal const val REDEMPTION_MULTIPLIER = 10
internal const val MAX_UNIT_CENTS = 1_000_000
internal const val MAX_BASE_POINTS = 100_000

internal data class Product(
    val id: Int = 0,
    val name: String,
    val note: String,
    val cents: Int,
    val category: String,
    val basePoints: Int,
    val stock: Int,
    val listed: Boolean = true,
    val imageUrl: String = ""
) {
    val points: Int get() = basePoints * REDEMPTION_MULTIPLIER
}

internal val starterProducts = listOf(
    Product(1, "海盐厚切薯片", "咔嚓脆 · 75g", 1290, "膨化食品", 30, 12),
    Product(2, "青柠气泡水", "清爽低糖 · 330mL", 690, "饮料", 12, 15),
    Product(3, "每日混合坚果", "独立小袋 · 25g", 990, "坚果", 20, 18),
    Product(4, "草莓果汁软糖", "果香软糯 · 60g", 890, "糖果", 16, 21)
)

internal data class OrderLine(val productId: Int, val name: String, val quantity: Int, val unitCents: Int, val unitPoints: Int)
internal data class MarketOrder(
    val id: Int,
    val lines: List<OrderLine>,
    val delivery: Delivery,
    val cashCents: Long,
    val pointsSpent: Long,
    val pointsEarned: Long,
    val shipped: Boolean,
    val reminded: Boolean = false,
    val reminderRead: Boolean = false,
    val createdAt: Long = 0L,
    val shippedAt: Long? = null
)

internal data class CheckoutRequest(
    val requestId: String,
    val addressId: Int,
    val cash: Map<Int, Int>,
    val redeemed: Map<Int, Int>,
    val confirmedPrices: Map<Int, Int>,
    val confirmedPoints: Map<Int, Int>
)

internal enum class CheckoutError { EMPTY, ADDRESS, CHANGED, UNAVAILABLE, STOCK, POINTS }
internal sealed interface CheckoutResult {
    data class Success(val orderId: Int) : CheckoutResult
    data class Rejected(val reason: CheckoutError) : CheckoutResult
}

internal data class Settlement(val lines: List<OrderLine>, val cashCents: Long, val spent: Long, val earned: Long)

internal fun calculateSettlement(lines: List<OrderLine>): Settlement {
    val cents = lines.sumOf { it.unitCents.toLong() * it.quantity }
    return Settlement(lines, cents, lines.sumOf { it.unitPoints.toLong() * it.quantity }, cents / 100)
}
