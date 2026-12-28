package com.example.mobile_supermarket.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "addresses", indices = [Index("ownerId")])
internal data class AddressRow(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ownerId: Int,
    val name: String,
    val phone: String,
    val address: String
)

@Entity(tableName = "cart_items", primaryKeys = ["ownerId", "productId"])
internal data class CartRow(val ownerId: Int, val productId: Int, val quantity: Int)

@Dao
internal interface ShoppingDao {
    @Query("SELECT * FROM addresses WHERE ownerId = :owner ORDER BY id") fun observeAddresses(owner: Int): Flow<List<AddressRow>>
    @Insert suspend fun insertAddress(row: AddressRow)
    @Query("UPDATE addresses SET name = :name, phone = :phone, address = :address WHERE id = :id AND ownerId = :owner")
    suspend fun updateAddress(id: Int, owner: Int, name: String, phone: String, address: String): Int
    @Query("DELETE FROM addresses WHERE id = :id AND ownerId = :owner") suspend fun deleteAddress(id: Int, owner: Int)
    @Query("SELECT * FROM cart_items WHERE ownerId = :owner ORDER BY productId") fun observeCart(owner: Int): Flow<List<CartRow>>
    @Query("SELECT quantity FROM cart_items WHERE productId = :productId AND ownerId = :owner") suspend fun quantity(productId: Int, owner: Int): Int?
    @Upsert suspend fun putCart(row: CartRow)
    @Query("DELETE FROM cart_items WHERE productId = :productId AND ownerId = :owner") suspend fun removeFromCart(productId: Int, owner: Int)
    @Query("SELECT * FROM cart_items WHERE ownerId = :owner") suspend fun currentCart(owner: Int): List<CartRow>
    @Query("SELECT * FROM addresses WHERE id = :id AND ownerId = :owner") suspend fun address(id: Int, owner: Int): AddressRow?
}

@Database(
    entities = [AddressRow::class, CartRow::class, ProductRow::class, OrderRow::class, OrderLineRow::class, PointsRow::class, AccountRow::class],
    version = 5,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
internal abstract class MarketDatabase : RoomDatabase() {
    abstract fun shoppingDao(): ShoppingDao
    abstract fun commerceDao(): CommerceDao
    abstract fun accountDao(): AccountDao
}

internal val accountMigration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Existing v3 records were anonymous; never assign them to any new account.
        db.execSQL("DELETE FROM points_ledger")
        db.execSQL("DELETE FROM order_items")
        db.execSQL("DELETE FROM orders")
        db.execSQL("ALTER TABLE orders ADD COLUMN ownerId INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE INDEX index_orders_ownerId ON orders (ownerId)")
        db.execSQL("DROP TABLE addresses")
        db.execSQL("CREATE TABLE addresses (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, ownerId INTEGER NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL)")
        db.execSQL("CREATE INDEX index_addresses_ownerId ON addresses (ownerId)")
        db.execSQL("DROP TABLE cart_items")
        db.execSQL("CREATE TABLE cart_items (ownerId INTEGER NOT NULL, productId INTEGER NOT NULL, quantity INTEGER NOT NULL, PRIMARY KEY(ownerId, productId))")
        db.execSQL("CREATE TABLE accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, username TEXT NOT NULL, salt BLOB NOT NULL, verifier BLOB NOT NULL, admin INTEGER NOT NULL, sha256 INTEGER NOT NULL, nickname TEXT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX index_accounts_username ON accounts (username)")
    }
}

internal val orderTimeMigration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE orders ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
        // Orders created before v5 never recorded a checkout time; use the upgrade time as a best-effort value.
        db.execSQL("UPDATE orders SET createdAt = ${System.currentTimeMillis()} WHERE createdAt = 0")
    }
}
