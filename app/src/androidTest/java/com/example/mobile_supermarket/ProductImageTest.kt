package com.example.mobile_supermarket

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobile_supermarket.data.LocalAccounts
import com.example.mobile_supermarket.data.MarketDatabase
import com.example.mobile_supermarket.ui.MarketPrototype
import com.example.mobile_supermarket.ui.ProductImage
import com.example.mobile_supermarket.ui.ShoppingViewModel
import com.example.mobile_supermarket.ui.theme.Mobile_supermarketTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File

class ProductImageTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = ViewModelStore()
    private var database: MarketDatabase? = null

    @After fun release() {
        compose.runOnIdle { store.clear() }
        database?.close()
        database = null
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun storedProductImageIsDecodedAndDisplayed() {
        val dir = File(context.filesDir, "product_images").apply { mkdirs() }
        val file = File(dir, "ui_test_image.png")
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.GREEN)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        try {
            compose.setContent {
                Mobile_supermarketTheme {
                    ProductImage("local:ui_test_image.png", "商品测试图片", Modifier)
                }
            }
            compose.waitUntilAtLeastOneExists(hasContentDescription("商品测试图片"), 10_000)
        } finally {
            file.delete()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun missingProductImageFallsBackToDefaultContent() {
        compose.setContent {
            Mobile_supermarketTheme {
                ProductImage("local:missing_image.png", "缺失的商品图片", Modifier) {
                    Text("默认插画")
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("默认插画"), 10_000)
        compose.onNodeWithContentDescription("缺失的商品图片").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test fun adminNewProductCanOpenAlbumPicker() {
        val db = Room.inMemoryDatabaseBuilder(context, MarketDatabase::class.java).build()
        database = db
        val vm = ShoppingViewModel(LocalAccounts(db))
        store.put("test-product-picker", vm)
        compose.setContent { Mobile_supermarketTheme { MarketPrototype(vm) } }
        compose.onNodeWithText("登录").performClick()
        compose.onNode(hasText("账号") and hasSetTextAction()).performTextReplacement("admin")
        compose.onNode(hasText("密码") and hasSetTextAction()).performTextReplacement("admin123")
        compose.onNodeWithText("登录账号").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText("看板"), 30_000)
        compose.onNodeWithTag("nav-Products").performClick()
        compose.onNodeWithText("新增商品").performScrollTo().performClick()
        compose.onNodeWithText("从相册选择图片").performScrollTo().assertIsDisplayed()
    }
}
