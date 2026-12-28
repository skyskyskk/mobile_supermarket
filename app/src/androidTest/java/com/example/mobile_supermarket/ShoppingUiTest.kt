package com.example.mobile_supermarket

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.data.LocalAccounts
import com.example.mobile_supermarket.ui.MarketPrototype
import com.example.mobile_supermarket.ui.ShoppingViewModel
import com.example.mobile_supermarket.ui.theme.Mobile_supermarketTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test

class ShoppingUiTest {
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

    private fun credentials(username: String, password: String) {
        input("账号", username)
        input("密码", password)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun cartAndSavedAddressAreAvailableInCheckout() {
        database = Room.inMemoryDatabaseBuilder(context, MarketDatabase::class.java).build()
        val vm = ShoppingViewModel(LocalAccounts(database))
        store.put("test-shopping", vm)
        compose.setContent { Mobile_supermarketTheme { MarketPrototype(vm) } }
        compose.onNodeWithText("注册").performClick()
        credentials("buyer", "buyer1234")
        input("确认密码", "buyer1234")
        compose.onNodeWithText("注册并登录").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("首页"), 10_000)
        compose.onNodeWithTag("nav-Profile").performClick()
        compose.onNodeWithText("编辑个人信息").performScrollTo().performClick()
        input("昵称", "Buyer nickname")
        compose.onNodeWithText("保存资料").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("nav-Home"), 10_000)
        compose.onNode(hasText("Buyer nickname") and !hasSetTextAction()).assertExists()
        compose.onNodeWithTag("nav-Home").performClick()
        compose.onNodeWithContentDescription("加入购物车：海盐厚切薯片").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("打开购物车，共 1 件商品"), 10_000)
        compose.onNodeWithContentDescription("打开购物车，共 1 件商品").performClick()
        compose.onNodeWithContentDescription("增加海盐厚切薯片的数量").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("已选 2 件商品"), 10_000)
        compose.onNodeWithText("去支付").performScrollTo().performClick()
        compose.onNodeWithText("请先从地址簿选择一个收货地址。").assertExists()
        compose.onNodeWithText("选择收货地址").performScrollTo().performClick()
        compose.onNodeWithText("新增地址").performScrollTo().performClick()
        compose.onNode(hasText("收货人姓名") and hasSetTextAction()).performTextInput("Test Buyer")
        compose.onNode(hasText("手机号") and hasSetTextAction()).performTextInput("00000000001")
        compose.onNode(hasText("详细地址") and hasSetTextAction()).performTextInput("Test address")
        compose.onNodeWithText("保存").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Test Buyer"), 10_000)
        compose.onNodeWithText("使用此地址").performScrollTo().performClick()
        compose.onNodeWithText("Test address").assertExists()
        compose.onNodeWithText("支付").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("订单 #1"), 10_000)
        compose.onNodeWithText("海盐厚切薯片 × 2").assertExists()
        compose.onNodeWithText("+25 积分").assertExists()
        compose.onNode(hasText("下单时间：", substring = true)).assertExists()
        compose.onNodeWithText("催发货").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("已催发货"), 10_000)
        compose.onNodeWithText("已催发货").assertIsNotEnabled()
        compose.onNodeWithText("返回").performScrollTo().performClick()
        compose.onNodeWithText("退出登录").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("注册"), 10_000)
        compose.onNodeWithText("登录").performClick()
        credentials("admin", "badpass123")
        compose.onNodeWithText("登录账号").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("账号或密码不正确。"), 10_000)
        credentials("admin", "admin123")
        compose.onNodeWithText("登录账号").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("催发货提醒"), 10_000)
        compose.onNode(hasText("催发货提醒") and hasClickAction()).performClick()
        compose.onNodeWithText("00000000001").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Test address").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("下单时间").performScrollTo().assertExists()
        compose.onNodeWithText("发货时间").performScrollTo().assertExists()
        compose.onNodeWithText("未发货").performScrollTo().assertExists()
        compose.onNodeWithText("标记发货").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("已发货"), 10_000)
        compose.onNodeWithText("发货时间").performScrollTo().assertExists()
        compose.onNodeWithText("未发货").assertDoesNotExist()
        compose.onNodeWithText("返回").performScrollTo().performClick()
        compose.onNodeWithText("催发货提醒").assertDoesNotExist()
        compose.onNodeWithText("看板").performClick()
        compose.onNodeWithText("00").assertIsDisplayed()
        compose.onNodeWithTag("nav-Profile").performClick()
        compose.onNodeWithText("编辑个人信息").performScrollTo().performClick()
        input("昵称", "Shop manager")
        compose.onNodeWithText("保存资料").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("退出登录"), 10_000)
        compose.onNode(hasText("Shop manager") and !hasSetTextAction()).assertExists()
        compose.onNodeWithText("退出登录").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("注册"), 10_000)
        compose.onNodeWithText("登录").performClick()
        credentials("buyer", "buyer1234")
        compose.onNodeWithText("登录账号").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("首页"), 10_000)
        compose.onNodeWithTag("nav-Profile").performClick()
        compose.onNodeWithText("Buyer nickname").assertExists()
        compose.onNodeWithText("我的订单").performScrollTo().performClick()
        compose.onNodeWithText("已发货").assertExists()
        compose.onNode(hasText("下单时间：", substring = true)).assertExists()
        compose.onNode(hasText("发货时间：", substring = true)).assertExists()
        compose.onNodeWithText("催发货").assertDoesNotExist()
    }
}
