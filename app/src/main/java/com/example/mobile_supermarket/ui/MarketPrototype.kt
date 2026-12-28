package com.example.mobile_supermarket.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.MotionDurationScale
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.mobile_supermarket.R
import com.example.mobile_supermarket.domain.*
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mobile_supermarket.ui.theme.Mobile_supermarketTheme
import kotlinx.coroutines.launch

private val Product.price get() = formatMoney(cents.toLong())
internal val Product.art get() = when (id) {
    2 -> SnackArt.Soda
    3 -> SnackArt.Nuts
    4 -> SnackArt.Candy
    else -> SnackArt.Chips
}

private fun formatMoney(cents: Long) = String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100)
private fun formatTime(millis: Long): String =
    if (millis <= 0L) "时间未知"
    else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
private fun cartTotal(products: List<Product>, quantities: Map<Int, Int>) =
    products.sumOf { it.cents.toLong() * (quantities[it.id] ?: 0) }

private fun checkoutMessage(error: CheckoutError) = when (error) {
    CheckoutError.EMPTY -> R.string.checkout_empty
    CheckoutError.ADDRESS -> R.string.checkout_address
    CheckoutError.CHANGED -> R.string.checkout_changed
    CheckoutError.UNAVAILABLE -> R.string.checkout_unavailable
    CheckoutError.STOCK -> R.string.checkout_stock
    CheckoutError.POINTS -> R.string.checkout_points
}

private enum class Page(val title: String, val icon: MarketIcon) {
    Home("首页", MarketIcon.Home), Categories("分类", MarketIcon.Grid), Cart("购物车", MarketIcon.Cart),
    Profile("我的", MarketIcon.Person), Dashboard("看板", MarketIcon.Chart), Products("商品", MarketIcon.Box),
    AdminOrders("订单", MarketIcon.Orders), Redeem("积分兑换", MarketIcon.Coin),
    MyOrders("我的订单", MarketIcon.Orders), OrderDetail("订单详情", MarketIcon.Orders),
    Checkout("确认订单", MarketIcon.Cart), Addresses("管理地址簿", MarketIcon.Person),
    PickAddress("选择收货地址", MarketIcon.Person), Edit("商品编辑", MarketIcon.Box),
    EditProfile("编辑个人信息", MarketIcon.Person)
}

private val customerTabs = listOf(Page.Home, Page.Categories, Page.Cart, Page.Profile)
private val adminTabs = listOf(Page.Dashboard, Page.Products, Page.AdminOrders, Page.Profile)

@Composable
internal fun MarketPrototype(viewModel: ShoppingViewModel) {
    val auth by viewModel.auth.collectAsStateWithLifecycle()
    val account = auth.account
    if (account == null) {
        AuthFlow(auth, viewModel::clearAuthError, viewModel::authenticate)
        return
    }
    val state by viewModel.shopping.collectAsStateWithLifecycle()
    when (val current = state) {
        ShoppingLoad.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.market_loading))
        }
        ShoppingLoad.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.market_read_failed))
                TextButton(onClick = viewModel::load) { Text(stringResource(R.string.market_retry)) }
            }
        }
        is ShoppingLoad.Ready -> key(account.id) {
            PrototypeFrame(account.admin, current.shopping, viewModel, account)
        }
    }
}

@Composable
private fun PrototypeFrame(
    initialAdmin: Boolean? = null,
    shopping: com.example.mobile_supermarket.domain.ShoppingState = com.example.mobile_supermarket.domain.ShoppingState(),
    viewModel: ShoppingViewModel? = null,
    account: Account? = null
) {
    var tab by rememberSaveable { mutableStateOf(if (initialAdmin == true) Page.Dashboard.name else Page.Home.name) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var editProductId by rememberSaveable { mutableIntStateOf(0) }
    var redeemProductId by rememberSaveable { mutableIntStateOf(0) }
    var redeemCount by rememberSaveable { mutableIntStateOf(1) }
    var includeCart by rememberSaveable { mutableStateOf(false) }
    var requestId by rememberSaveable { mutableStateOf("") }
    val submitting = viewModel?.isSubmitting?.collectAsStateWithLifecycle()?.value ?: false
    fun openCheckout(productId: Int = 0) {
        redeemProductId = productId
        redeemCount = 1
        includeCart = productId == 0
        requestId = UUID.randomUUID().toString()
        detail = Page.Checkout.name
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val quantities = shopping.cart
    val itemCount = quantities.values.sum()
    val products = shopping.products
    val available = products.filter { it.listed }
    val context = LocalContext.current
    val writeError = stringResource(R.string.market_write_failed)
    LaunchedEffect(viewModel, writeError) {
        viewModel?.writeFailures?.collect { snackbar.showSnackbar(writeError) }
    }
    fun notify(message: String) = scope.launch { snackbar.showSnackbar(message) }
    fun changeQuantity(index: Int, delta: Int) {
        if (delta == 0) viewModel?.removeFromCart(index)
        else viewModel?.changeCart(index, delta)
    }
    fun addToCart(index: Int) = changeQuantity(index, 1)
    val role = initialAdmin
    var selectedOrderId by rememberSaveable { mutableIntStateOf(0) }
    val addresses = shopping.addresses
    var activeAddressId by rememberSaveable { mutableIntStateOf(0) }
    val orders = shopping.orders
    val reminderId = if (role == true) {
        orders.lastOrNull { it.reminded && !it.reminderRead && !it.shipped }?.id
    } else null
    fun markShipped(id: Int) {
        if (role == true) viewModel?.shipOrder(id)
    }
    val tabs = if (role == true) adminTabs else customerTabs
    val page = Page.valueOf(detail ?: tab)
    fun goBack() {
        detail = when {
            page == Page.PickAddress -> Page.Checkout.name
            page == Page.Checkout && redeemProductId != 0 -> Page.Redeem.name
            else -> null
        }
    }
    BackHandler(enabled = detail != null, onBack = ::goBack)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (reminderId != null && detail == null) {
                Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    ElevatedCard(onClick = {
                        viewModel?.readReminder(reminderId)
                        selectedOrderId = reminderId
                        tab = Page.AdminOrders.name
                        detail = Page.OrderDetail.name
                    }, modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("催发货提醒", fontWeight = FontWeight.Bold)
                            Text("订单 #$reminderId · 点击查看详情", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (role == false && page == Page.Home && detail == null) {
                val colors = MaterialTheme.colorScheme
                FloatingActionButton(
                    onClick = { tab = Page.Cart.name },
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier.semantics { contentDescription = "打开购物车，共 $itemCount 件商品" }
                ) {
                    BadgedBox(badge = { if (itemCount > 0) Badge(containerColor = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) { Text(if (itemCount > 99) "99+" else "$itemCount") } }) {
                        OutlineIcon(MarketIcon.Cart, colors.onPrimary, Modifier.size(24.dp))
                    }
                }
            }
        },
        bottomBar = {
            if (role != null && detail == null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { item ->
                        val selected = page == item
                        NavigationBarItem(
                            selected = selected, onClick = { tab = item.name }, modifier = Modifier.testTag("nav-${item.name}"),
                            icon = { OutlineIcon(item.icon, if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(24.dp)) },
                            label = { Text(item.title, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets), contentAlignment = Alignment.TopCenter) {
            key(role, page) {
                Column(
                    Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight()
                        .imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (role == null) {
                        Welcome(onLogin = {}, onRegister = {})
                    } else {
                        if (detail != null) {
                            BackRow(::goBack)
                        }
                        when (page) {
                            Page.Home -> Home(available, onRedeem = { detail = Page.Redeem.name }, onAdd = ::addToCart)
                            Page.Categories -> Categories(available, ::addToCart)
                            Page.Cart -> Cart(products, quantities, ::changeQuantity, onBrowse = { tab = Page.Home.name }) { openCheckout() }
                            Page.Profile -> Profile(role, account, shopping.points, { detail = Page.Redeem.name }, { detail = Page.MyOrders.name },
                                { detail = Page.Addresses.name }, { detail = Page.EditProfile.name }, { viewModel?.signOut() })
                            Page.EditProfile -> account?.let { signedIn ->
                                EditProfile(signedIn.profile) { info -> viewModel?.saveProfile(info) { detail = null } }
                            } ?: Unit
                            Page.Addresses, Page.PickAddress -> if (!role) {
                                AddressBook(addresses, page == Page.PickAddress, activeAddressId,
                                    onSave = { id, delivery ->
                                        viewModel?.saveAddress(id, delivery)
                                    },
                                    onDelete = { id -> viewModel?.deleteAddress(id) },
                                    onPick = { id -> activeAddressId = id; detail = Page.Checkout.name }
                                )
                            }
                            Page.Redeem -> Redeem(available, shopping.points, ::openCheckout)
                            Page.Checkout -> {
                                val delivery = addresses.firstOrNull { it.id == activeAddressId }?.delivery
                                val redeemedItem = available.firstOrNull { it.id == redeemProductId }
                                val cash = if (includeCart) quantities else emptyMap()
                                Checkout(products, redeemedItem, redeemCount, { redeemCount = it }, quantities, includeCart,
                                    { includeCart = it }, delivery, submitting, { detail = Page.PickAddress.name }) pay@{
                                    if (delivery == null || (redeemProductId != 0 && redeemedItem == null)) return@pay
                                    val redeem = redeemedItem?.let { mapOf(it.id to redeemCount) }.orEmpty()
                                    val request = CheckoutRequest(requestId, activeAddressId, cash, redeem,
                                        products.filter { it.id in cash }.associate { it.id to it.cents },
                                        redeemedItem?.let { mapOf(it.id to it.points) }.orEmpty())
                                    viewModel?.submit(request) { result ->
                                        when (result) {
                                            is CheckoutResult.Success -> {
                                                tab = Page.Profile.name
                                                detail = Page.MyOrders.name
                                                notify("订单已保存，不会实际扣款")
                                            }
                                            is CheckoutResult.Rejected -> notify(context.getString(checkoutMessage(result.reason)))
                                        }
                                    }
                                }
                            }
                            Page.Dashboard -> Dashboard(orders.count { !it.shipped }, products, orders) { tab = Page.AdminOrders.name }
                            Page.Products -> Products(products) { editProductId = it; detail = Page.Edit.name }
                            Page.Edit -> EditProduct(products.firstOrNull { it.id == editProductId }) { product ->
                                viewModel?.saveProduct(product) { detail = null }
                            }
                            Page.AdminOrders, Page.MyOrders -> Orders(role, orders,
                                onRemind = { id ->
                                    if (!role) viewModel?.remindShipment(id) { notify("已催发货，管理员进入后可查看提醒") }
                                },
                                onDetails = { id ->
                                    if (role) { selectedOrderId = id; detail = Page.OrderDetail.name }
                                },
                                onShip = ::markShipped
                            )
                            Page.OrderDetail -> if (role) {
                                orders.firstOrNull { it.id == selectedOrderId }?.let { order ->
                                    OrderDetail(order, order.shipped) { markShipped(order.id) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String, kicker: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (kicker != null) Text(kicker, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Section(title: String, note: String? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (note != null) Text(note, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LabelTag(text: String, green: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(color = if (green) colors.secondaryContainer else colors.primaryContainer, contentColor = if (green) colors.onSecondaryContainer else colors.onPrimaryContainer, shape = CircleShape) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun Primary(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(label) }
}

@Composable
private fun Hero(title: String, subtitle: String, badge: String, art: SnackArt, duo: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.primaryContainer, contentColor = colors.onPrimaryContainer, shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(badge, style = MaterialTheme.typography.labelLarge, color = colors.primary, fontWeight = FontWeight.Bold)
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            SnackIllustration(art, Modifier.weight(.76f).heightIn(min = 112.dp).aspectRatio(1f, matchHeightConstraintsFirst = true), duo)
        }
    }
}

private enum class AuthPage { Welcome, Login, Register }

@Composable
private fun AuthFlow(auth: AuthState, clearError: () -> Unit, onSubmit: (String, String, Boolean) -> Unit) {
    var page by rememberSaveable { mutableStateOf(AuthPage.Welcome.name) }
    val current = AuthPage.valueOf(page)
    fun go(target: AuthPage) {
        clearError()
        page = target.name
    }
    BackHandler(enabled = current != AuthPage.Welcome) { go(AuthPage.Welcome) }
    key(current) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (current) {
                    AuthPage.Welcome -> Welcome(
                        onLogin = { go(AuthPage.Login) },
                        onRegister = { go(AuthPage.Register) }
                    )
                    AuthPage.Login -> LoginForm(
                        auth = auth, clearError = clearError, onSubmit = onSubmit,
                        onBack = { go(AuthPage.Welcome) }, onRegister = { go(AuthPage.Register) }
                    )
                    AuthPage.Register -> RegisterForm(
                        auth = auth, clearError = clearError, onSubmit = onSubmit,
                        onBack = { go(AuthPage.Welcome) }, onLogin = { go(AuthPage.Login) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BackRow(onBack: () -> Unit) {
    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
        OutlineIcon(MarketIcon.Back, MaterialTheme.colorScheme.primary, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp)); Text("返回")
    }
}

@Composable
private fun Welcome(onLogin: () -> Unit, onRegister: () -> Unit) {
    Heading("YummyBox", "你喜欢的，这里都有", "WELCOME TO YUMMYBOX")
    Panel {
        Text("今天想吃点什么？", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("登录已有账号，或注册新账号，美味零食等你带回家", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Button(onClick = onLogin, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("登录") }
        OutlinedButton(onClick = onRegister, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("注册") }
        Text("账号只保存在本机。管理员使用同一登录入口。", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AuthError(error: AccountError?) {
    if (error == null) return
    Text(when (error) {
        AccountError.INVALID -> "账号或密码格式不符合要求。"
        AccountError.TAKEN -> "该账号已存在或不可注册。"
        AccountError.DENIED -> "账号或密码不正确。"
        AccountError.STORAGE -> "无法访问本机账号，请重试。"
    }, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun LoginForm(auth: AuthState, clearError: () -> Unit, onSubmit: (String, String, Boolean) -> Unit,
    onBack: () -> Unit, onRegister: () -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    BackRow { keyboard?.hide(); onBack() }
    Heading("登录", "使用已有账号进入 YummyBox。", "欢迎回来")
    Panel {
        OutlinedTextField(username, { username = it.take(24); clearError() }, Modifier.fillMaxWidth(), enabled = !auth.busy,
            label = { Text("账号") }, singleLine = true)
        OutlinedTextField(password, { password = it.take(64); clearError() }, Modifier.fillMaxWidth(), enabled = !auth.busy,
            label = { Text("密码") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
        AuthError(auth.error)
        Button(onClick = { keyboard?.hide(); onSubmit(username, password, false) },
            enabled = !auth.busy && username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (auth.busy) "请稍候…" else "登录账号")
        }
        TextButton(onClick = { keyboard?.hide(); onRegister() }, enabled = !auth.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("没有账号？去注册") }
    }
}

@Composable
private fun RegisterForm(auth: AuthState, clearError: () -> Unit, onSubmit: (String, String, Boolean) -> Unit,
    onBack: () -> Unit, onLogin: () -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    BackRow { keyboard?.hide(); onBack() }
    Heading("注册", "加入 YummyBox，注册成功后自动登录。", "新用户")
    Panel {
        OutlinedTextField(username, { username = it.take(24); clearError() }, Modifier.fillMaxWidth(), enabled = !auth.busy,
            label = { Text("账号") }, singleLine = true)
        OutlinedTextField(password, { password = it.take(64); clearError() }, Modifier.fillMaxWidth(), enabled = !auth.busy,
            label = { Text("密码") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
        OutlinedTextField(confirmation, { confirmation = it.take(64) }, Modifier.fillMaxWidth(), enabled = !auth.busy,
            label = { Text("确认密码") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
        val mismatch = confirmation.isNotEmpty() && confirmation != password
        Text(if (mismatch) "两次输入的密码不一致。"
            else "账号由 3–24 位字母、数字或下划线组成；密码为 8–64 位。",
            color = if (mismatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        AuthError(auth.error)
        Button(onClick = { keyboard?.hide(); onSubmit(username, password, true) },
            enabled = !auth.busy && username.isNotBlank() && password.isNotBlank() && password == confirmation,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (auth.busy) "请稍候…" else "注册并登录")
        }
        TextButton(onClick = { keyboard?.hide(); onLogin() }, enabled = !auth.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("已有账号？去登录") }
    }
}

@Composable
private fun Home(products: List<Product>, onRedeem: () -> Unit, onAdd: (Int) -> Unit) {
    Heading("YummyBox", "今天想吃点什么？精选零食，随心挑选。")
    HomeCarousel()
    OutlinedButton(onClick = onRedeem, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        OutlineIcon(MarketIcon.Coin, MaterialTheme.colorScheme.primary, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("去积分兑换专区")
    }
    Section("人气零食", "${products.size} 件精选")
    SnackGrid(products, onAdd)
    Spacer(Modifier.height(72.dp))
}

@Composable
private fun HomeCarousel() {
    val pager = rememberPagerState(pageCount = { 2 })
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, pager.settledPage) {
        if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(4_000)
                    if (!pager.isScrollInProgress) pager.animateScrollToPage(1 - pager.currentPage)
                }
            }
        }
    }
    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { slide ->
        if (slide == 0) Hero("好吃的\n刚刚到", "挑两件零食，给自己放个小假。", "本周主推", SnackArt.Chips, true)
        else Hero("甜一点\n刚刚好", "果香软糖，装进下午的口袋。", "今日上新", SnackArt.Candy, false)
    }
}

@Composable
private fun SnackGrid(products: List<Product>, onAdd: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        products.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { item ->
                    Card(Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        ProductArt(item, Modifier.fillMaxWidth().height(104.dp).background(item.art.background))
                        Column(Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 2.dp)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(if (item.stock > 0) item.note else "已售罄", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                                color = if (item.stock > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("¥${item.price}", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onAdd(item.id) }, enabled = item.stock > 0, modifier = Modifier.size(48.dp).semantics { contentDescription = "加入购物车：${item.name}" }) {
                                    Box(Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                        OutlineIcon(MarketIcon.Plus, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Categories(products: List<Product>, onAdd: (Int) -> Unit) {
    var category by rememberSaveable { mutableStateOf("全部") }
    var grid by rememberSaveable { mutableStateOf(true) }
    Heading("商品分类", "按口味挑选，也可以切换展示方式。")
    for (row in (listOf("全部") + products.map { it.category }.distinct()).chunked(3)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { FilterChip(category == it, { category = it }, { Text(it) }, modifier = Modifier.heightIn(min = 48.dp)) }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(category, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { grid = !grid }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (grid) "切换列表" else "切换网格") }
    }
    val selected = products.filter { category == "全部" || it.category == category }
    if (grid) SnackGrid(selected, onAdd) else selected.forEach { item ->
        SnackRow(item, "¥${item.price}", if (item.stock > 0) "加入" else null) { onAdd(item.id) }
    }
}

@Composable
private fun SnackRow(item: Product, meta: String, action: String? = null, onClick: () -> Unit = {}) {
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProductArt(item, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(item.art.background))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val shownMeta = if (item.stock == 0 && "已售罄" !in meta) "$meta · 已售罄" else meta
                Text(shownMeta, style = MaterialTheme.typography.bodySmall,
                    color = if (item.stock == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (action != null) TextButton(onClick = onClick,
                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "${action}：${item.name}" }) { Text(action) }
        }
    }
}

@Composable
private fun Cart(products: List<Product>, quantities: Map<Int, Int>, onQuantity: (Int, Int) -> Unit, onBrowse: () -> Unit, onCheckout: () -> Unit) {
    val itemCount = quantities.values.sum()
    val hasUnavailable = quantities.keys.any { id -> products.firstOrNull { it.id == id }?.listed != true }
    Heading("购物车", "已选 $itemCount 件商品")
    if (itemCount == 0) {
        Panel {
            Section("购物车还是空的")
            Text("去首页挑几件喜欢的零食吧。", style = MaterialTheme.typography.bodyMedium)
            Primary("去逛逛", onBrowse)
        }
        return
    }
    quantities.forEach { (index, count) ->
        val item = products.firstOrNull { it.id == index }
        if (item == null) {
            Panel { Text("商品已失效"); TextButton(onClick = { onQuantity(index, 0) }) { Text("删除") } }
            return@forEach
        }
        val listed = item.listed
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProductArt(item, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(item.art.background))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (!listed) LabelTag("已下架")
                    }
                    Text(if (listed) "¥${item.price} / 件" else "商品已下架，请删除后再结算",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (listed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onQuantity(index, -1) }, enabled = listed && count > 1, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "减少${item.name}的数量" }) { Text("−") }
                Text("$count", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { onQuantity(index, 1) }, enabled = listed && count < MAX_CART_QUANTITY, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "增加${item.name}的数量" }) { Text("+") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onQuantity(index, 0) }, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "删除${item.name}" }) { Text("删除") }
            }
        }
    }
    Panel {
        Section("结算预览")
        val total = cartTotal(products, quantities)
        Line("现金合计", "¥${formatMoney(total)}")
        Line("预计获得", "+${total / 100} 积分")
        if (hasUnavailable) Text("购物车中有已下架商品，请先删除再结算。", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        Button(onClick = onCheckout, enabled = !hasUnavailable, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("去支付")
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Profile(admin: Boolean, account: Account?, points: Long, onRedeem: () -> Unit, onOrders: () -> Unit,
    onAddresses: () -> Unit, onEdit: () -> Unit, onSwitch: () -> Unit) {
    Heading("我的", if (admin) "管理员" else "你的订单和积分都在这里。", if (admin) "YummyBox" else null)
    account?.let {
        Panel {
            Line("账号", it.username)
            Line("昵称", it.profile.nickname)
            Primary("编辑个人信息", onEdit)
        }
    }
    if (!admin) {
        Panel {
            Section("积分余额", "实付每满 ¥1 得 1 积分")
            Text("$points 积分", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Primary("查看兑换商品", onRedeem)
        }
        OutlinedButton(onClick = onOrders, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("我的订单") }
        OutlinedButton(onClick = onAddresses, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("管理地址簿") }
    }
    OutlinedButton(onClick = onSwitch, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("退出登录") }
}

@Composable
private fun EditProfile(profile: ProfileInfo, onSave: (ProfileInfo) -> Unit) {
    var nickname by remember { mutableStateOf(profile.nickname) }
    var name by remember { mutableStateOf(profile.name) }
    var phone by remember { mutableStateOf(profile.phone) }
    Heading("编辑个人信息", "资料仅保存在本机，不会修改已下单的收货信息。")
    Panel {
        OutlinedTextField(nickname, { nickname = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("昵称") }, singleLine = true)
        OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("姓名") }, singleLine = true)
        OutlinedTextField(phone, { phone = it.take(32) }, Modifier.fillMaxWidth(), label = { Text("手机号") }, singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
        val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val focus = androidx.compose.ui.platform.LocalFocusManager.current
        Button(onClick = {
            focus.clearFocus()
            keyboard?.hide()
            onSave(ProfileInfo(nickname, name, phone))
        }, enabled = nickname.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("保存资料") }
    }
}

@Composable
private fun Redeem(products: List<Product>, points: Long, onSelect: (Int) -> Unit) {
    Heading("积分兑换", "兑换区显示的是实际要扣的积分。", "零食福利")
    Panel { Line("当前余额", "$points 积分") }
    products.filter { it.points > 0 }.forEach { item ->
        SnackRow(item, "${item.points} 积分 / 件", if (item.stock > 0) "查看" else null) { onSelect(item.id) }
    }
}

@Composable
private fun AddressBook(addresses: List<SavedAddress>, picking: Boolean, selected: Int,
    onSave: (Int, Delivery) -> Unit, onDelete: (Int) -> Unit, onPick: (Int) -> Unit
) {
    var editing by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    Heading(if (picking) "选择收货地址" else "管理地址簿", "填写收货信息，下单时会带入订单。")
    Primary("新增地址") { editing = 0 }
    if (addresses.isEmpty()) Panel { Text("还没有收货地址，请先新增一条。") }
    addresses.forEach { entry ->
        Panel {
            Text(entry.delivery.name, fontWeight = FontWeight.Bold)
            Text(entry.delivery.phone)
            Text(entry.delivery.address)
            if (picking) Primary(if (selected == entry.id) "使用当前地址" else "使用此地址") { onPick(entry.id) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { editing = entry.id }, modifier = Modifier.heightIn(min = 48.dp)) { Text("编辑") }
                TextButton(onClick = { deleting = entry.id }, modifier = Modifier.heightIn(min = 48.dp)) { Text("删除") }
            }
        }
    }
    editing?.let { id ->
        val old = addresses.firstOrNull { it.id == id }?.delivery
        var name by remember(id) { mutableStateOf(old?.name.orEmpty()) }
        var phone by remember(id) { mutableStateOf(old?.phone.orEmpty()) }
        var address by remember(id) { mutableStateOf(old?.address.orEmpty()) }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(if (id == 0) "新增地址" else "编辑地址") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("收货人姓名") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("手机号") }, singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
                    OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("详细地址") })
                }
            },
            confirmButton = { TextButton(enabled = name.isNotBlank() && phone.isNotBlank() && address.isNotBlank(), onClick = {
                onSave(id, Delivery(name.trim(), phone.trim(), address.trim())); editing = null
            }) { Text("保存") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } }
        )
    }
    deleting?.let { id ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("删除收货地址？") },
            text = { Text("此操作不会修改已下单的收货信息。") },
            confirmButton = { TextButton(onClick = { onDelete(id); deleting = null }) { Text("删除") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun Checkout(products: List<Product>, redeemedItem: Product?, redeemCount: Int, onRedeemCount: (Int) -> Unit,
    quantities: Map<Int, Int>, includeCart: Boolean, onIncludeCart: (Boolean) -> Unit,
    delivery: Delivery?, submitting: Boolean, onPick: () -> Unit, onPay: () -> Unit) {
    Heading("确认订单", "不会扣取现金；库存和积分会在本机更新。", "确认结算")
    Panel {
        Section("收货信息")
        if (delivery != null) {
            Text(delivery.name, fontWeight = FontWeight.SemiBold)
            Text(delivery.phone)
            Text(delivery.address)
        } else Text("请先从地址簿选择一个收货地址。")
        OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (delivery == null) "选择收货地址" else "更换收货地址")
        }
    }
    if (redeemedItem != null) {
        SnackRow(redeemedItem, "${redeemedItem.points} 积分 × $redeemCount")
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("兑换数量")
                OutlinedButton(onClick = { onRedeemCount(redeemCount - 1) }, enabled = redeemCount > 1 && !submitting) { Text("−") }
                Text("$redeemCount")
                OutlinedButton(onClick = { onRedeemCount(redeemCount + 1) },
                    enabled = redeemCount < minOf(MAX_CART_QUANTITY, redeemedItem.stock) && !submitting) { Text("+") }
            }
            if (quantities.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(includeCart, onIncludeCart, enabled = !submitting)
                Text("同时结算购物车商品")
            }
        }
    }
    if (includeCart) quantities.forEach { (id, count) ->
        products.firstOrNull { it.id == id }?.let { SnackRow(it, "¥${it.price} × $count") }
    }
    Panel {
        val total = if (includeCart) cartTotal(products, quantities) else 0L
        Line("现金实付", "¥${formatMoney(total)}")
        Line("实际所需积分", "${(redeemedItem?.points ?: 0).toLong() * redeemCount} 积分")
        Line("预计获得", "${total / 100} 积分")
        Button(onClick = onPay, enabled = !submitting && delivery != null && (redeemedItem != null || total > 0),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (redeemedItem != null && !includeCart) "确认兑换" else "支付")
        }
    }
}

@Composable
private fun Dashboard(pendingCount: Int, products: List<Product>, orders: List<MarketOrder>, onOrders: () -> Unit) {
    Heading("店铺看板", "在这里查看订单与商品概况。", "管理员端 / 运营概览")
    Panel {
        LabelTag("本机数据", green = true)
        Text("待发货订单", style = MaterialTheme.typography.titleMedium)
        Text(pendingCount.toString().padStart(2, '0'), fontSize = 44.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Primary("查看待发货", onOrders)
    }
    Section("店铺概况")
    for ((label, value) in listOf("上架商品" to "${products.count { it.listed }} 件",
        "已支付订单" to "${orders.count { it.cashCents > 0 }} 笔", "实收合计" to "¥${formatMoney(orders.sumOf { it.cashCents })}")) {
        Panel { Line(label, value) }
    }
}

@Composable
private fun Products(products: List<Product>, onEdit: (Int) -> Unit) {
    Heading("商品管理", "维护商品与库存信息。", "管理员端")
    Primary("新增商品") { onEdit(0) }
    products.forEach { item ->
        val status = if (item.listed) "已上架" else "已下架"
        SnackRow(item, "¥${item.price} · 库存 ${item.stock} · $status", "编辑") { onEdit(item.id) }
    }
}

@Composable
private fun EditProduct(item: Product?, onSave: (Product) -> Unit) {
    var name by rememberSaveable { mutableStateOf(item?.name.orEmpty()) }
    var price by rememberSaveable { mutableStateOf(item?.price.orEmpty()) }
    var stock by rememberSaveable { mutableStateOf(item?.stock?.toString().orEmpty()) }
    var category by rememberSaveable { mutableStateOf(item?.category.orEmpty()) }
    var imageUrl by rememberSaveable { mutableStateOf(item?.imageUrl.orEmpty()) }
    var base by rememberSaveable { mutableStateOf(item?.basePoints?.toString().orEmpty()) }
    var listed by rememberSaveable { mutableStateOf(item?.listed ?: true) }
    var imageError by remember { mutableStateOf(false) }
    val pickImage = rememberPickProductImage { chosen ->
        imageError = chosen == null
        if (chosen != null) imageUrl = chosen
    }
    val cents = price.trim().takeIf { it.matches(Regex("[0-9]{1,5}(\\.[0-9]{1,2})?")) }
        ?.let { BigDecimal(it).movePointRight(2).intValueExact() }
    val stockCount = stock.trim().toIntOrNull()
    val basePoints = if (base.isBlank()) 0 else base.trim().toIntOrNull()
    Heading(if (item == null) "新增商品" else "编辑商品", "修改将保存到本机。", "管理员端")
    Panel {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("商品名称") }, singleLine = true)
        OutlinedTextField(price, { price = it }, Modifier.fillMaxWidth(), label = { Text("现金售价（元）") }, singleLine = true)
        OutlinedTextField(stock, { stock = it }, Modifier.fillMaxWidth(), label = { Text("库存数量") }, singleLine = true)
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("商品分类") }, singleLine = true)
        Section("商品图片")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center) {
                ProductImage(imageUrl.trim(), "商品图片预览", Modifier.matchParentSize()) {
                    SnackIllustration(item?.art ?: SnackArt.Chips, Modifier.size(64.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = pickImage, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("从相册选择图片")
                }
                if (imageUrl.isNotBlank()) TextButton(onClick = { imageUrl = "" }) { Text("恢复默认插画") }
            }
        }
        if (imageError) Text("读取图片失败，请重新选择。", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(base, { base = it }, Modifier.fillMaxWidth(), label = { Text("兑换基准积分") }, supportingText = { Text("例如基准 30，用户兑换一件实际扣 300 积分。") }, singleLine = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (listed) "已上架" else "已下架")
            Switch(checked = listed, onCheckedChange = { listed = it }, modifier = Modifier.semantics { contentDescription = "商品上架状态" })
        }
        val valid = name.isNotBlank() && category.isNotBlank() && cents != null && cents in 1..MAX_UNIT_CENTS &&
            stockCount != null && stockCount >= 0 && basePoints != null && basePoints in 0..MAX_BASE_POINTS
        Button(enabled = valid, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), onClick = {
            if (valid) {
                onSave(Product(item?.id ?: 0, name.trim(), item?.note.orEmpty(), cents, category.trim(),
                    basePoints, stockCount, listed, imageUrl.trim()))
            }
        }) { Text("保存") }
    }
}

@Composable
private fun Orders(admin: Boolean, orders: List<MarketOrder>,
    onRemind: (Int) -> Unit, onDetails: (Int) -> Unit, onShip: (Int) -> Unit
) {
    Heading(if (admin) "订单管理" else "我的订单",
        if (admin) "查看订单与收货信息，待发货订单可标记发货。" else "查看购买明细、积分与发货状态。",
        if (admin) "管理员端" else null)
    if (orders.isEmpty()) Panel { Text("还没有订单") }
    orders.forEach { order ->
        val shipped = order.shipped
        Panel {
            LabelTag(if (shipped) "已发货" else "待发货", green = shipped)
            Section("订单 #${order.id}")
            Text("下单时间：${formatTime(order.createdAt)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            order.shippedAt?.let {
                Text("发货时间：${formatTime(it)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OrderItemSummary(order)
            if (admin) {
                OutlinedButton(onClick = { onDetails(order.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("查看详情") }
                if (!shipped) Primary("标记发货") { onShip(order.id) }
            } else if (!shipped) {
                val reminded = order.reminded
                OutlinedButton(onClick = { onRemind(order.id) }, enabled = !reminded,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (reminded) "已催发货" else "催发货")
                }
            }
        }
    }
}

@Composable
private fun OrderItemSummary(order: MarketOrder) {
    order.lines.forEach { line ->
        Line(if (line.unitPoints > 0) "兑换商品" else "购买商品", "${line.name} × ${line.quantity}")
    }
    Line("实付金额", "¥${formatMoney(order.cashCents)}")
    if (order.pointsSpent > 0) Line("兑换积分", "−${order.pointsSpent} 积分")
    if (order.pointsEarned > 0) Line("获得积分", "+${order.pointsEarned} 积分")
}

@Composable
private fun OrderDetail(order: MarketOrder, shipped: Boolean, onShip: () -> Unit) {
    Heading("订单详情", "订单 #${order.id}", "管理员端")
    Panel {
        LabelTag(if (shipped) "已发货" else "待发货", green = shipped)
        Line("下单时间", formatTime(order.createdAt))
        Line("发货时间", order.shippedAt?.let { formatTime(it) } ?: "未发货")
        OrderItemSummary(order)
    }
    Panel {
        Section("收货信息")
        Text("收货人姓名", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(order.delivery.name, style = MaterialTheme.typography.bodyLarge)
        Text("收货手机号", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(order.delivery.phone, style = MaterialTheme.typography.bodyLarge)
        Text("收货地址", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(order.delivery.address, style = MaterialTheme.typography.bodyLarge)
    }
    if (!shipped) Primary("标记发货", onShip)
}

@Preview(name = "01 登录入口", showBackground = true, widthDp = 393, heightDp = 852, locale = "zh-rCN")
@Composable
private fun LoginPreview() { Mobile_supermarketTheme { PrototypeFrame() } }

@Preview(name = "02 用户首页", showBackground = true, widthDp = 393, heightDp = 852, locale = "zh-rCN")
@Composable
private fun HomePreview() { Mobile_supermarketTheme { PrototypeFrame(false) } }

@Preview(name = "03 管理员看板", showBackground = true, widthDp = 393, heightDp = 852, locale = "zh-rCN")
@Composable
private fun AdminPreview() { Mobile_supermarketTheme { PrototypeFrame(true) } }
