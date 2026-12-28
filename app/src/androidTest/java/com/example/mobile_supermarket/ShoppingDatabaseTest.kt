package com.example.mobile_supermarket

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.data.RoomShoppingRepository
import com.example.mobile_supermarket.domain.Delivery
import com.example.mobile_supermarket.domain.MAX_CART_QUANTITY
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ShoppingDatabaseTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "shopping-test-${UUID.randomUUID()}.db"
    private lateinit var database: MarketDatabase
    private lateinit var repository: RoomShoppingRepository

    private fun open() {
        database = Room.databaseBuilder(context, MarketDatabase::class.java, name).build()
        repository = RoomShoppingRepository(database, testBuyer)
    }

    @Before fun setUp() = open()

    @After fun tearDown() {
        database.close()
        context.deleteDatabase(name)
    }

    @Test fun addressesAndCartSurviveDatabaseReopen() = runBlocking {
        withTimeout(20_000) {
            val first = Delivery("测试甲", "00000000001", "测试路一号")
            val second = Delivery("测试乙", "00000000002", "测试路二号")
            repository.saveAddress(0, first)
            repository.saveAddress(0, second)
            val id = repository.shopping.first().addresses.first().id
            val updated = first.copy(address = "测试路三号")
            repository.saveAddress(id, updated)
            val deleteId = repository.shopping.first().addresses.last().id
            repository.deleteAddress(deleteId)
            repository.changeCart(1, 1)
            repository.changeCart(1, 1)
            repository.changeCart(1, 1)
            repository.changeCart(1, -1)
            repository.changeCart(2, 1)
            repository.removeFromCart(2)

            database.close()
            open()
            val state = repository.shopping.first()
            assertEquals(listOf(updated), state.addresses.map { it.delivery })
            assertEquals(id, state.addresses.single().id)
            assertEquals(mapOf(1 to 2), state.cart)
        }
    }

    @Test fun concurrentCartUpdatesAreNotLostAndClampAtLimits() = runBlocking {
        withTimeout(20_000) {
            coroutineScope { repeat(12) { launch { repository.changeCart(1, 1) } } }
            assertEquals(mapOf(1 to 12), repository.shopping.first().cart)
            repeat(MAX_CART_QUANTITY) { repository.changeCart(1, 1) }
            assertEquals(mapOf(1 to MAX_CART_QUANTITY), repository.shopping.first().cart)
            repository.changeCart(2, -1)
            assertEquals(mapOf(1 to MAX_CART_QUANTITY), repository.shopping.first().cart)
            repository.removeFromCart(1)
            assertTrue(repository.shopping.first().cart.isEmpty())
        }
    }

    @Test fun emptyAddressIsRejectedWithoutLeavingARecord() = runBlocking {
        withTimeout(20_000) {
            assertTrue(runCatching { repository.saveAddress(0, Delivery("  ", "000", "测试路")) }.exceptionOrNull() is IllegalArgumentException)
            assertTrue(repository.shopping.first().addresses.isEmpty())
        }
    }
}
