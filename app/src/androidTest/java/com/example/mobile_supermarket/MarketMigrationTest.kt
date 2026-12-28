package com.example.mobile_supermarket

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.data.RoomShoppingRepository
import com.example.mobile_supermarket.data.accountMigration
import com.example.mobile_supermarket.data.orderTimeMigration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class MarketMigrationTest {
    @Test fun upgradesV1ThroughV3DiscardAnonymousDataAndPreserveProducts() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        for (version in 1..3) {
            val name = "migration-$version-${UUID.randomUUID()}.db"
            val schema = instrumentation.context.assets.open("${MarketDatabase::class.java.name}/$version.json")
                .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
            try {
                context.openOrCreateDatabase(name, 0, null).use { old ->
                    createTables(old, schema)
                    old.execSQL("INSERT INTO addresses (id, name, phone, address) VALUES (1, 'Test buyer', '00000000001', 'Old test address')")
                    old.execSQL("INSERT INTO cart_items (productId, quantity) VALUES (1, 2)")
                    if (version >= 2) {
                        old.execSQL("INSERT INTO products (id, name, note, cents, category, basePoints, stock, listed, imageUrl) VALUES (1, 'Existing product', '', 1500, 'Test', 30, 7, 1, '')")
                        old.execSQL("INSERT INTO orders (id, requestId, cashCents, pointsSpent, pointsEarned, name, phone, address, shipped) VALUES (1, 'migration-test', 1290, 0, 12, 'Test buyer', '00000000001', 'Old test address', 0)")
                        old.execSQL("INSERT INTO order_items (orderId, productId, name, quantity, unitCents, unitPoints) VALUES (1, 1, 'Test product', 1, 1290, 0)")
                        old.execSQL("INSERT INTO points_ledger (orderId, delta) VALUES (1, 12)")
                    }
                    old.version = version
                }
                val upgraded = Room.databaseBuilder(context, MarketDatabase::class.java, name)
                    .addMigrations(accountMigration, orderTimeMigration).build()
                try {
                    val state = RoomShoppingRepository(upgraded, testBuyer).shopping.first()
                    assertTrue(state.addresses.isEmpty())
                    assertTrue(state.cart.isEmpty())
                    assertEquals(0L, state.points)
                    assertTrue(RoomShoppingRepository(upgraded, testAdmin).shopping.first().orders.isEmpty())
                    if (version >= 2) {
                        assertEquals("Existing product", state.products.single().name)
                        assertEquals(7, state.products.single().stock)
                    } else assertEquals(4, state.products.size)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        for (table in listOf("addresses", "cart_items", "orders", "order_items", "points_ledger")) {
                            upgraded.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use {
                                assertTrue(it.moveToFirst())
                                assertEquals(table, 0, it.getInt(0))
                            }
                        }
                    }
                } finally {
                    upgraded.close()
                }
            } finally {
                context.deleteDatabase(name)
            }
        }
    }

    @Test fun upgradesV4ToV5BackfillsOrderCreatedAtAndKeepsOrders() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val name = "migration-4-${UUID.randomUUID()}.db"
        val schema = instrumentation.context.assets.open("${MarketDatabase::class.java.name}/4.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        try {
            context.openOrCreateDatabase(name, 0, null).use { old ->
                createTables(old, schema)
                old.execSQL("INSERT INTO accounts (id, username, salt, verifier, admin, sha256, nickname, name, phone) VALUES (1, 'buyer', X'00', X'00', 0, 1, 'Buyer', '', '')")
                old.execSQL("INSERT INTO products (id, name, note, cents, category, basePoints, stock, listed, imageUrl) VALUES (1, 'Existing product', '', 1500, 'Test', 30, 7, 1, '')")
                old.execSQL("INSERT INTO orders (id, requestId, ownerId, cashCents, pointsSpent, pointsEarned, name, phone, address, shipped, shippedAt, reminded, reminderRead) VALUES (1, 'v4-order', 1, 1290, 0, 12, 'Buyer', '00000000001', 'Old address', 0, NULL, 1, 1)")
                old.execSQL("INSERT INTO order_items (orderId, productId, name, quantity, unitCents, unitPoints) VALUES (1, 1, 'Existing product', 1, 1290, 0)")
                old.execSQL("INSERT INTO points_ledger (orderId, delta) VALUES (1, 12)")
                old.version = 4
            }
            val beforeOpen = System.currentTimeMillis()
            val upgraded = Room.databaseBuilder(context, MarketDatabase::class.java, name)
                .addMigrations(accountMigration, orderTimeMigration).build()
            try {
                val state = RoomShoppingRepository(upgraded, testBuyer).shopping.first()
                assertEquals(12L, state.points)
                val order = state.orders.single()
                assertEquals("Existing product", order.lines.single().name)
                assertEquals(1290L, order.cashCents)
                assertTrue(order.reminded && order.reminderRead && !order.shipped)
                assertTrue(order.createdAt in beforeOpen..System.currentTimeMillis())
                assertNull(order.shippedAt)
            } finally {
                upgraded.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private fun createTables(database: SQLiteDatabase, schema: JSONObject) {
        val entities = schema.getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val table = entity.getString("tableName")
            database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (indexPosition in 0 until indices.length()) {
                database.execSQL(indices.getJSONObject(indexPosition).getString("createSql").replace("\${TABLE_NAME}", table))
            }
        }
        val setup = schema.getJSONArray("setupQueries")
        for (index in 0 until setup.length()) database.execSQL(setup.getString(index))
    }
}
