package com.example.mobile_supermarket

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.data.RoomShoppingRepository
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class ShipmentDatabaseTest {
    @Test fun reminderAndShipmentPersistAndRejectDuplicates() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "shipment-test-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, MarketDatabase::class.java, file).build()
        var database = open()
        try {
            var repo = RoomShoppingRepository(database, testBuyer)
            repo.saveAddress(0, Delivery("Test buyer", "00000000001", "Test address"))
            val address = repo.shopping.first().addresses.single().id
            suspend fun order(): Int {
                repo.changeCart(1, 1)
                val request = CheckoutRequest(UUID.randomUUID().toString(), address,
                    mapOf(1 to 1), emptyMap(), mapOf(1 to 1290), emptyMap())
                return (repo.submitCheckout(request) as CheckoutResult.Success).orderId
            }
            val beforeCreate = System.currentTimeMillis()
            val first = order()
            val second = order()
            val afterCreate = System.currentTimeMillis()
            val created = repo.shopping.first().orders.associateBy { it.id }
            assertTrue(created.getValue(first).createdAt in beforeCreate..afterCreate)
            assertTrue(created.getValue(second).createdAt in beforeCreate..afterCreate)
            assertNull(created.getValue(first).shippedAt)
            assertNull(created.getValue(second).shippedAt)
            val a = async { repo.remindShipment(first) }
            val b = async { repo.remindShipment(first) }
            assertEquals(1, listOf(a.await(), b.await()).count { it })
            assertTrue(repo.remindShipment(second))
            database.close()
            database = open()
            repo = RoomShoppingRepository(database, testBuyer)
            assertEquals(2, repo.shopping.first().orders.count { it.reminded && !it.reminderRead && !it.shipped })
            val admin = RoomShoppingRepository(database, testAdmin)
            admin.markReminderRead(first)
            assertFalse(repo.remindShipment(first))
            assertFalse(repo.shipOrder(second))
            val beforeShip = System.currentTimeMillis()
            assertTrue(admin.shipOrder(second))
            val afterShip = System.currentTimeMillis()
            assertFalse(admin.shipOrder(second))
            assertFalse(repo.remindShipment(second))
            assertFalse(admin.shipOrder(Int.MAX_VALUE))
            database.close()
            database = open()
            repo = RoomShoppingRepository(database, testBuyer)
            val orders = repo.shopping.first().orders.associateBy { it.id }
            assertFalse(orders.getValue(first).shipped)
            assertTrue(orders.getValue(first).reminderRead)
            assertTrue(orders.getValue(second).shipped)
            assertTrue(orders.getValue(second).reminderRead)
            assertEquals(1, orders.values.count { !it.shipped })
            assertNull(orders.getValue(first).shippedAt)
            val shippedAt = orders.getValue(second).shippedAt
            assertNotNull(shippedAt)
            assertTrue(shippedAt!! in beforeShip..afterShip)
            assertTrue(shippedAt >= orders.getValue(second).createdAt)
        } finally {
            database.close()
            context.deleteDatabase(file)
        }
    }
}
