package com.example.mobile_supermarket.data

import androidx.room.*
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "products")
internal data class ProductRow(
    @PrimaryKey(autoGenerate = true) val id: Int,
    val name: String, val note: String, val cents: Int, val category: String,
    val basePoints: Int, val stock: Int, val listed: Boolean, val imageUrl: String
) {
    fun model() = Product(id, name, note, cents, category, basePoints, stock, listed, imageUrl)
}

internal fun Product.row() = ProductRow(id, name, note, cents, category, basePoints, stock, listed, imageUrl)

@Entity(tableName = "orders", indices = [Index(value = ["requestId"], unique = true), Index("ownerId")])
internal data class OrderRow(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val requestId: String,
    @ColumnInfo(defaultValue = "0") val ownerId: Int,
    val cashCents: Long, val pointsSpent: Long, val pointsEarned: Long,
    val name: String, val phone: String, val address: String,
    val shipped: Boolean = false,
    @ColumnInfo(defaultValue = "NULL") val shippedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val reminded: Boolean = false,
    @ColumnInfo(defaultValue = "0") val reminderRead: Boolean = false,
    @ColumnInfo(defaultValue = "0") val createdAt: Long = 0L
)

@Entity(tableName = "order_items", foreignKeys = [ForeignKey(
    entity = OrderRow::class, parentColumns = ["id"], childColumns = ["orderId"], onDelete = ForeignKey.CASCADE
)], indices = [Index("orderId")])
internal data class OrderLineRow(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int, val productId: Int, val name: String, val quantity: Int, val unitCents: Int, val unitPoints: Int
)

@Entity(tableName = "points_ledger", foreignKeys = [ForeignKey(
    entity = OrderRow::class, parentColumns = ["id"], childColumns = ["orderId"]
)], indices = [Index("orderId")])
internal data class PointsRow(@PrimaryKey(autoGenerate = true) val id: Int = 0, val orderId: Int, val delta: Long)

internal data class OrderRecord(
    @Embedded val row: OrderRow,
    @Relation(parentColumn = "id", entityColumn = "orderId") val items: List<OrderLineRow>
) {
    fun model() = MarketOrder(
        id = row.id,
        lines = items.sortedBy { it.id }.map {
            OrderLine(it.productId, it.name, it.quantity, it.unitCents, it.unitPoints)
        },
        delivery = Delivery(row.name, row.phone, row.address),
        cashCents = row.cashCents,
        pointsSpent = row.pointsSpent,
        pointsEarned = row.pointsEarned,
        shipped = row.shipped,
        reminded = row.reminded,
        reminderRead = row.reminderRead,
        createdAt = row.createdAt,
        shippedAt = row.shippedAt
    )
}

@Dao
internal interface CommerceDao {
    @Query("SELECT * FROM products ORDER BY id") fun observeProducts(): Flow<List<ProductRow>>
    @Query("SELECT COUNT(*) FROM products") suspend fun productCount(): Int
    @Query("SELECT * FROM products WHERE id IN (:ids)") suspend fun getProducts(ids: Set<Int>): List<ProductRow>
    @Insert suspend fun insertProducts(products: List<ProductRow>)
    @Insert suspend fun insertProduct(product: ProductRow)
    @Update suspend fun updateProduct(product: ProductRow): Int
    @Query("UPDATE products SET stock = stock - :quantity WHERE id = :id AND stock >= :quantity AND listed = 1")
    suspend fun deductStock(id: Int, quantity: Int): Int
    @Transaction @Query("SELECT * FROM orders WHERE :admin OR ownerId = :owner ORDER BY id DESC")
    fun observeOrders(owner: Int, admin: Boolean): Flow<List<OrderRecord>>
    @Query("SELECT id FROM orders WHERE requestId = :requestId AND ownerId = :owner")
    suspend fun existingOrder(requestId: String, owner: Int): Int?
    @Insert suspend fun insertOrder(order: OrderRow): Long
    @Insert suspend fun insertLines(lines: List<OrderLineRow>)
    @Insert suspend fun insertPoints(entries: List<PointsRow>)
    @Query("SELECT COALESCE(SUM(delta), 0) FROM points_ledger JOIN orders ON orders.id = orderId WHERE ownerId = :owner")
    fun observePoints(owner: Int): Flow<Long>
    @Query("SELECT COALESCE(SUM(delta), 0) FROM points_ledger JOIN orders ON orders.id = orderId WHERE ownerId = :owner")
    suspend fun availablePoints(owner: Int): Long

    @Query("UPDATE orders SET reminded = 1 WHERE id = :id AND ownerId = :owner AND shipped = 0 AND reminded = 0")
    suspend fun remindShipment(id: Int, owner: Int): Int

    @Query("UPDATE orders SET reminderRead = 1 WHERE id = :id AND shipped = 0 AND reminded = 1")
    suspend fun markReminderRead(id: Int)

    @Query("UPDATE orders SET shipped = 1, shippedAt = :time, reminderRead = CASE WHEN reminded = 1 THEN 1 ELSE 0 END WHERE id = :id AND shipped = 0")
    suspend fun shipOrder(id: Int, time: Long): Int
}
