package com.example.mobile_supermarket

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.LocalAccounts
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class LocalAccountsTest {
    @Test fun credentialsPersistAndAdminCannotBeRegistered() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "accounts-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, MarketDatabase::class.java, name).build()
        var db = open()
        try {
            var accounts = LocalAccounts(db)
            assertEquals(SignInResult.Invalid, accounts.register("a", "test1234"))
            assertEquals(SignInResult.Taken, accounts.register("Admin", "test1234"))
            val user = (accounts.register("First_user", "test1234") as SignInResult.Success).account
            assertFalse(user.admin)
            assertEquals(SignInResult.Taken, accounts.register("FIRST_USER", "password123"))
            val admin = (accounts.login("admin", "admin123") as SignInResult.Success).account
            assertTrue(admin.admin)
            val profile = ProfileInfo("New admin", "Test name", "00000000001")
            accounts.update(admin, profile)
            db.close()
            db = open()
            accounts = LocalAccounts(db)
            assertEquals(SignInResult.Denied, accounts.login("first_user", "wrong123"))
            assertEquals(user, (accounts.login("first_user", "test1234") as SignInResult.Success).account)
            assertEquals(profile, (accounts.login("admin", "admin123") as SignInResult.Success).account.profile)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun accountsCannotCrossReadOrModifyShoppingData() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MarketDatabase::class.java).build()
        try {
            val accounts = LocalAccounts(db)
            suspend fun buyer(name: String) = accounts.shoppingFor((accounts.register(name, "test1234") as SignInResult.Success).account)
            val first = buyer("first")
            val second = buyer("second")
            val admin = accounts.shoppingFor((accounts.login("admin", "admin123") as SignInResult.Success).account)
            val delivery = Delivery("Test buyer", "00000000001", "Test address")
            first.saveAddress(0, delivery)
            first.changeCart(1, 1)
            second.changeCart(1, 1)
            val id = first.shopping.first().addresses.single().id
            val request = CheckoutRequest(UUID.randomUUID().toString(), id, mapOf(1 to 1), emptyMap(), mapOf(1 to 1290), emptyMap())
            assertEquals(CheckoutResult.Rejected(CheckoutError.ADDRESS), second.submitCheckout(request))
            second.deleteAddress(id)
            assertTrue(runCatching { second.saveAddress(id, delivery.copy(name = "Other")) }.isFailure)
            assertEquals(delivery, first.shopping.first().addresses.single().delivery)
            val orderId = (first.submitCheckout(request) as CheckoutResult.Success).orderId
            val state = second.shopping.first()
            assertTrue(state.addresses.isEmpty())
            assertTrue(state.orders.isEmpty())
            assertEquals(0L, state.points)
            assertEquals(mapOf(1 to 1), state.cart)
            assertEquals(12L, first.shopping.first().points)
            assertFalse(second.remindShipment(orderId))
            assertFalse(first.shipOrder(orderId))
            assertTrue(runCatching { first.saveProduct(state.products.first()) }.isFailure)
            assertEquals(orderId, admin.shopping.first().orders.single().id)
            assertTrue(admin.shipOrder(orderId))
            assertTrue(first.shopping.first().orders.single().shipped)
        } finally { db.close() }
    }
}
