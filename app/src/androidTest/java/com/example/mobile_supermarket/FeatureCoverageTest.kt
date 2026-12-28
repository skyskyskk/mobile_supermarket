package com.example.mobile_supermarket

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.LocalAccounts
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.ui.MarketPrototype
import com.example.mobile_supermarket.ui.ShoppingViewModel
import com.example.mobile_supermarket.ui.theme.Mobile_supermarketTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test

class FeatureCoverageTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = ViewModelStore()
    private lateinit var database: MarketDatabase

    @After fun release() {
        compose.runOnIdle { store.clear() }
        database.close()
    }

    private fun input(label: String, value: String) {
        compose.onNode(hasText(label) and hasSetTextAction()).performScrollTo().performTextReplacement(value)
    }

    @OptIn(ExperimentalTestApi::class)
    private fun openEntry() {
        compose.waitUntilAtLeastOneExists(hasText("注册"), 10_000)
    }

    @OptIn(ExperimentalTestApi::class)
    private fun signIn(username: String, password: String) {
        openEntry()
        compose.onNodeWithText("登录").performClick()
        input("账号", username)
        input("密码", password)
        compose.onNodeWithText("登录账号").performScrollTo().performClick()
    }

    @OptIn(ExperimentalTestApi::class)
    private fun signOut() {
        compose.onNodeWithTag("nav-Profile").performClick()
        compose.onNodeWithText("退出登录").performScrollTo().performClick()
        openEntry()
    }

    @Test fun entryButtonsOpenSeparateLoginAndRegisterScreens() {
        database = Room.inMemoryDatabaseBuilder(context, MarketDatabase::class.java).build()
        val vm = ShoppingViewModel(LocalAccounts(database))
        store.put("test-login-modes", vm)
        compose.setContent { Mobile_supermarketTheme { MarketPrototype(vm) } }

        // Entry page only shows the two entry buttons, not the forms.
        compose.onNodeWithText("登录").assertIsDisplayed()
        compose.onNodeWithText("注册").assertIsDisplayed()
        compose.onNodeWithText("账号").assertDoesNotExist()
        compose.onNodeWithText("密码").assertDoesNotExist()

        // Register button opens the register screen.
        compose.onNodeWithText("注册").performClick()
        compose.onNodeWithText("确认密码").assertExists()
        compose.onNodeWithText("注册并登录").assertExists()
        compose.onNodeWithText("登录账号").assertDoesNotExist()

        // Back returns to the entry page.
        compose.onNodeWithText("返回").performClick()
        compose.onNodeWithText("登录").assertIsDisplayed()
        compose.onNodeWithText("注册").assertIsDisplayed()

        // Login button opens the login screen.
        compose.onNodeWithText("登录").performClick()
        compose.onNodeWithText("登录账号").assertExists()
        compose.onNodeWithText("确认密码").assertDoesNotExist()

        // The cross link switches between the two screens.
        compose.onNodeWithText("没有账号？去注册").performScrollTo().performClick()
        compose.onNodeWithText("确认密码").assertExists()
        compose.onNodeWithText("注册并登录").assertExists()
        compose.onNodeWithText("已有账号？去登录").performScrollTo().performClick()
        compose.onNodeWithText("登录账号").assertExists()
        compose.onNodeWithText("确认密码").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun adminProductChangesReachShopperAndDelistedCartItemsAreFlagged() {
        database = Room.inMemoryDatabaseBuilder(context, MarketDatabase::class.java).build()
        val vm = ShoppingViewModel(LocalAccounts(database))
        store.put("test-product-flow", vm)
        compose.setContent { Mobile_supermarketTheme { MarketPrototype(vm) } }

        // Shopper registers and adds a bag of chips to the cart.
        compose.onNodeWithText("注册").performClick()
        input("账号", "buyer")
        input("密码", "buyer1234")
        input("确认密码", "buyer1234")
        compose.onNodeWithText("注册并登录").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("nav-Home"), 10_000)
        compose.onNodeWithContentDescription("加入购物车：海盐厚切薯片").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("打开购物车，共 1 件商品"), 10_000)
        signOut()

        // Admin adds a new product.
        signIn("admin", "admin123")
        compose.waitUntilAtLeastOneExists(hasText("看板"), 10_000)
        compose.onNodeWithTag("nav-Products").performClick()
        compose.onNodeWithText("新增商品").performScrollTo().performClick()
        input("商品名称", "测试新品")
        input("现金售价（元）", "5.00")
        input("库存数量", "2")
        input("商品分类", "测试分类")
        input("兑换基准积分", "10")
        compose.onNodeWithText("保存").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("测试新品"), 10_000)
        compose.onNodeWithText("¥5.00 · 库存 2 · 已上架").assertExists()

        // Admin delists the chips.
        compose.onNodeWithContentDescription("编辑：海盐厚切薯片").performScrollTo().performClick()
        compose.onNodeWithContentDescription("商品上架状态").performScrollTo().performClick()
        compose.onNodeWithText("保存").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("¥12.90 · 库存 12 · 已下架"), 10_000)

        signOut()

        // Shopper sees the new product, not the delisted one; cart flags the delisted line.
        signIn("buyer", "buyer1234")
        compose.waitUntilAtLeastOneExists(hasTestTag("nav-Home"), 10_000)
        compose.onNodeWithText("测试新品").performScrollTo().assertExists()
        compose.onNodeWithText("海盐厚切薯片").assertDoesNotExist()
        compose.onNodeWithContentDescription("打开购物车，共 1 件商品").performClick()
        compose.onNodeWithText("商品已下架，请删除后再结算").performScrollTo().assertExists()
        compose.onNodeWithText("购物车中有已下架商品，请先删除再结算。").performScrollTo().assertExists()
        compose.onNodeWithText("去支付").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("删除海盐厚切薯片").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("购物车还是空的"), 10_000)

        // Back home, the newly added product can be added and checked out.
        compose.onNodeWithText("去逛逛").performScrollTo().performClick()
        compose.onNodeWithContentDescription("加入购物车：测试新品").performScrollTo()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        compose.waitUntilAtLeastOneExists(hasContentDescription("打开购物车，共 1 件商品"), 10_000)
        compose.onNodeWithContentDescription("打开购物车，共 1 件商品").performClick()
        compose.onNodeWithText("去支付").performScrollTo().assertIsEnabled()
    }
}
