package com.example.mobile_supermarket

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.data.RoomShoppingRepository
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CheckoutDatabaseTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val dbName = "checkout-test-${UUID.randomUUID()}.db"
    private lateinit var db: MarketDatabase
    private lateinit var repo: RoomShoppingRepository
    private val delivery = Delivery("Test buyer", "00000000001", "Old test address")
    private var addressId = 0

    private fun open() {
        db = Room.databaseBuilder(context, MarketDatabase::class.java, dbName).build()
        repo = RoomShoppingRepository(db, testBuyer)
    }

    @Before fun prepare() = runBlocking {
        open()
        repo.saveAddress(0, delivery)
        addressId = repo.shopping.first().addresses.single().id
    }

    @After fun cleanup() {
        db.close()
        context.deleteDatabase(dbName)
    }

    private fun request(cash: Map<Int, Int> = emptyMap(), redeemed: Map<Int, Int> = emptyMap(),
        prices: Map<Int, Int> = mapOf(1 to 1290, 2 to 690)) =
        CheckoutRequest(UUID.randomUUID().toString(), addressId, cash, redeemed, prices, mapOf(1 to 300))

    @Test fun cashOrderIsAtomicAndIdempotentAndPreservesSnapshots() = runBlocking {
        repo.changeCart(1, 1)
        repo.changeCart(2, 1)
        val request = request(cash = mapOf(1 to 1, 2 to 1))
        val started = System.currentTimeMillis()
        val a = async { repo.submitCheckout(request) }
        val b = async { repo.submitCheckout(request) }
        assertEquals(a.await(), b.await())
        val finished = System.currentTimeMillis()
        val product = repo.shopping.first().products.first()
        RoomShoppingRepository(db, testAdmin).saveProduct(product.copy(name = "Renamed", cents = 2000))
        repo.deleteAddress(addressId)
        db.close()
        open()
        val state = repo.shopping.first()
        val order = state.orders.single()
        assertEquals(1980L, order.cashCents)
        assertEquals(19L, order.pointsEarned)
        assertEquals(19L, state.points)
        assertEquals(delivery, order.delivery)
        assertEquals("海盐厚切薯片", order.lines.first().name)
        assertEquals(1290, order.lines.first().unitCents)
        assertEquals(11, state.products.first().stock)
        assertEquals(14, state.products[1].stock)
        assertTrue(state.cart.isEmpty())
        assertTrue(order.createdAt in started..finished)
        assertNull(order.shippedAt)
    }

    private suspend fun earn(points: Int) {
        val product = repo.shopping.first().products[1]
        RoomShoppingRepository(db, testAdmin).saveProduct(product.copy(cents = points * 100))
        repo.changeCart(2, 1)
        assertTrue(repo.submitCheckout(request(cash = mapOf(2 to 1), prices = mapOf(2 to points * 100))) is CheckoutResult.Success)
    }

    @Test fun insufficientPriorPointsRejectEvenWhenCashWouldEarnEnough() = runBlocking {
        earn(299)
        repo.changeCart(1, 1)
        val before = repo.shopping.first()
        assertEquals(CheckoutResult.Rejected(CheckoutError.POINTS),
            repo.submitCheckout(request(cash = mapOf(1 to 1), redeemed = mapOf(1 to 1))))
        assertEquals(before, repo.shopping.first())
    }

    @Test fun redemptionAt300WithCashEarns12AndUsesSharedStock() = runBlocking {
        earn(300)
        repo.changeCart(1, 1)
        assertTrue(repo.submitCheckout(request(cash = mapOf(1 to 1), redeemed = mapOf(1 to 1))) is CheckoutResult.Success)
        val after = repo.shopping.first()
        assertEquals(12L, after.points)
        assertEquals(300L, after.orders.first().pointsSpent)
        assertEquals(12L, after.orders.first().pointsEarned)
        assertEquals(10, after.products.first().stock)
    }

    @Test fun twoRedemptionsCost600AndDoNotEarnPointsOrRemoveCashCart() = runBlocking {
        earn(600)
        repo.changeCart(2, 1)
        assertTrue(repo.submitCheckout(request(redeemed = mapOf(1 to 2))) is CheckoutResult.Success)
        val after = repo.shopping.first()
        assertEquals(0L, after.points)
        assertEquals(600L, after.orders.first().pointsSpent)
        assertEquals(0L, after.orders.first().pointsEarned)
        assertEquals(0L, after.orders.first().cashCents)
        assertEquals(mapOf(2 to 1), after.cart)
    }

    @Test fun invalidStockPriceAddressAndListingLeaveAllStateUnchanged() = runBlocking {
        val product = repo.shopping.first().products.first()
        RoomShoppingRepository(db, testAdmin).saveProduct(product.copy(stock = 1))
        repo.changeCart(1, 1)
        suspend fun expect(error: CheckoutError, request: CheckoutRequest) {
            val before = repo.shopping.first()
            assertEquals(CheckoutResult.Rejected(error), repo.submitCheckout(request))
            assertEquals(before, repo.shopping.first())
        }
        expect(CheckoutError.STOCK, request(cash = mapOf(1 to 1), redeemed = mapOf(1 to 1)))
        expect(CheckoutError.CHANGED, request(cash = mapOf(1 to 1), prices = mapOf(1 to 100)))
        expect(CheckoutError.ADDRESS, request(cash = mapOf(1 to 1)).copy(addressId = 900))
        RoomShoppingRepository(db, testAdmin).saveProduct(product.copy(listed = false))
        expect(CheckoutError.UNAVAILABLE, request(cash = mapOf(1 to 1)))
    }

    @Test fun databaseWriteFailureRollsBackEarlierStockAndOrderWrites() = runBlocking {
        repo.changeCart(1, 1)
        val before = repo.shopping.first()
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_order_lines BEFORE INSERT ON order_items BEGIN SELECT RAISE(ABORT, 'test failure'); END")
        }
        val failure = runCatching { repo.submitCheckout(request(cash = mapOf(1 to 1))) }.exceptionOrNull()
        assertTrue(failure is android.database.sqlite.SQLiteConstraintException)
        assertEquals(before, repo.shopping.first())
    }
}
