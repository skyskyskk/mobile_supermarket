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
import androidx.compose.ui.platform.LocalLifecycleOwner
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

private data class Snack(val name: String, val note: String, val cents: Int, val category: String, val points: Int, val art: SnackArt) {
    val price: String get() = formatMoney(cents)
}

private fun formatMoney(cents: Int) = String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100)
private fun cartTotal(quantities: IntArray) = quantities.indices.sumOf { snacks[it].cents * quantities[it] }
private const val MAX_QUANTITY = 99

private val snacks = listOf(
    Snack("海盐厚切薯片", "咔嚓脆 · 75g", 1290, "膨化食品", 300, SnackArt.Chips),
    Snack("青柠气泡水", "清爽低糖 · 330mL", 690, "饮料", 120, SnackArt.Soda),
    Snack("每日混合坚果", "独立小袋 · 25g", 990, "坚果", 200, SnackArt.Nuts),
    Snack("草莓果汁软糖", "果香软糯 · 60g", 890, "糖果", 160, SnackArt.Candy)
)

private enum class Page(val title: String, val icon: MarketIcon) {
    Home("首页", MarketIcon.Home), Categories("分类", MarketIcon.Grid), Cart("购物车", MarketIcon.Cart),
    Profile("我的", MarketIcon.Person), Dashboard("看板", MarketIcon.Chart), Products("商品", MarketIcon.Box),
    AdminOrders("订单", MarketIcon.Orders), Redeem("积分兑换", MarketIcon.Coin),
    MyOrders("我的订单", MarketIcon.Orders), OrderDetail("订单详情", MarketIcon.Orders),
    Checkout("确认订单", MarketIcon.Cart), Addresses("管理地址簿", MarketIcon.Person),
    PickAddress("选择收货地址", MarketIcon.Person), Edit("商品编辑", MarketIcon.Box)
}

private data class Delivery(val name: String, val phone: String, val address: String)
private data class SavedAddress(val id: Int, val delivery: Delivery)

private data class DemoOrder(val id: Int, val lines: List<Pair<Int, Int>>, val delivery: Delivery, val points: Int = 0) {
    constructor(id: Int, snackIndex: Int, phone: String, address: String) :
        this(id, listOf(snackIndex to 1), Delivery("演示用户", phone, address))

    val cashCents: Int get() = if (points > 0) 0 else lines.sumOf { (index, quantity) -> snacks[index].cents * quantity }
}

// Fictional delivery details: never use real customer data in the prototype fixtures.
private val demoOrders = listOf(
    DemoOrder(1024, 0, "000-0000-0101", "示例市演示区零食路 1 号 101 室"),
    DemoOrder(1023, 1, "000-0000-0102", "示例市演示区气泡路 2 号 202 室"),
    DemoOrder(1022, 2, "000-0000-0103", "示例市演示区坚果路 3 号 303 室"),
    DemoOrder(1021, 3, "000-0000-0104", "示例市演示区果糖路 4 号 404 室")
)

private val customerTabs = listOf(Page.Home, Page.Categories, Page.Cart, Page.Profile)
private val adminTabs = listOf(Page.Dashboard, Page.Products, Page.AdminOrders, Page.Profile)

@Composable
fun MarketPrototype() = PrototypeFrame()

@Composable
private fun PrototypeFrame(initialAdmin: Boolean? = null) {
    var admin by rememberSaveable { mutableStateOf(initialAdmin) }
    var tab by rememberSaveable { mutableStateOf(if (initialAdmin == true) Page.Dashboard.name else Page.Home.name) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var demoItem by rememberSaveable { mutableIntStateOf(0) }
    var demoRedeem by rememberSaveable { mutableStateOf(true) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var quantities by rememberSaveable { mutableStateOf(IntArray(snacks.size)) }
    val itemCount = quantities.sum()
    fun notify(message: String) = scope.launch { snackbar.showSnackbar(message) }
    fun setQuantity(index: Int, count: Int) {
        quantities = quantities.copyOf().apply { this[index] = count.coerceIn(0, MAX_QUANTITY) }
    }
    fun addToCart(index: Int) {
        setQuantity(index, quantities[index] + 1)
    }
    val role = admin
    var selectedOrderId by rememberSaveable { mutableIntStateOf(0) }
    // Prototype data lives in memory; do not put real contact details in this demo.
    val addresses = remember { mutableStateListOf<SavedAddress>() }
    var nextAddressId by remember { mutableIntStateOf(1) }
    var activeAddressId by remember { mutableIntStateOf(0) }
    val createdOrders = remember { mutableStateListOf<DemoOrder>() }
    val reminders = remember { mutableStateListOf<Int>() }
    val shownReminders = remember { mutableStateListOf<Int>() }
    var shippedIds by remember { mutableStateOf(intArrayOf(1021)) }
    val orders = createdOrders + demoOrders
    val reminderId = if (role == true) reminders.firstOrNull { it !in shippedIds && it !in shownReminders } else null
    fun markShipped(id: Int) {
        if (role == true && id !in shippedIds && orders.any { it.id == id }) {
            shippedIds = shippedIds + id
            reminders.remove(id)
        }
    }
    val tabs = if (role == true) adminTabs else customerTabs
    val page = Page.valueOf(detail ?: tab)
    fun goBack() {
        detail = when {
            page == Page.PickAddress -> Page.Checkout.name
            page == Page.Checkout && demoRedeem -> Page.Redeem.name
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
                        shownReminders.add(reminderId)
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
                            selected = selected, onClick = { tab = item.name },
                            icon = { OutlineIcon(item.icon, if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(24.dp)) },
                            label = { Text(item.title, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            key(role, page) {
                Column(
                    Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight()
                        .imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (role == null) {
                        Login { selected ->
                            tab = if (selected) Page.Dashboard.name else Page.Home.name
                            admin = selected
                        }
                    } else {
                        if (detail != null) {
                            TextButton(onClick = ::goBack, modifier = Modifier.heightIn(min = 48.dp)) {
                                OutlineIcon(MarketIcon.Back, MaterialTheme.colorScheme.primary, Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp)); Text("返回")
                            }
                        }
                        when (page) {
                            Page.Home -> Home(onRedeem = { detail = Page.Redeem.name }, onAdd = ::addToCart)
                            Page.Categories -> Categories(::addToCart)
                            Page.Cart -> Cart(quantities, ::setQuantity, onBrowse = { tab = Page.Home.name }) {
                                demoRedeem = false; detail = Page.Checkout.name
                            }
                            Page.Profile -> Profile(role, { detail = Page.Redeem.name }, { detail = Page.MyOrders.name },
                                { detail = Page.Addresses.name }, { admin = null; detail = null })
                            Page.Addresses, Page.PickAddress -> if (!role) {
                                AddressBook(addresses, page == Page.PickAddress, activeAddressId,
                                    onSave = { id, delivery ->
                                        val index = addresses.indexOfFirst { it.id == id }
                                        if (index >= 0) addresses[index] = SavedAddress(id, delivery)
                                        else addresses.add(SavedAddress(nextAddressId++, delivery))
                                    },
                                    onDelete = { id ->
                                        addresses.removeAll { it.id == id }
                                        if (activeAddressId == id) activeAddressId = 0
                                    },
                                    onPick = { id -> activeAddressId = id; detail = Page.Checkout.name }
                                )
                            }
                            Page.Redeem -> Redeem { demoItem = it; demoRedeem = true; detail = Page.Checkout.name }
                            Page.Checkout -> {
                                val delivery = addresses.firstOrNull { it.id == activeAddressId }?.delivery
                                val redeemedItem = if (demoRedeem) snacks.getOrNull(demoItem) else null
                                Checkout(redeemedItem, quantities, delivery, { detail = Page.PickAddress.name }) pay@{
                                    if (detail != Page.Checkout.name || delivery == null) return@pay
                                    val lines = if (redeemedItem != null) listOf(demoItem to 1) else
                                        quantities.indices.filter { quantities[it] > 0 }.map { it to quantities[it] }
                                    if (lines.isEmpty()) return@pay
                                    val id = (createdOrders.firstOrNull()?.id ?: 1024) + 1
                                    createdOrders.add(0, DemoOrder(id, lines, delivery, redeemedItem?.points ?: 0))
                                    if (redeemedItem == null) quantities = IntArray(snacks.size)
                                    tab = Page.Profile.name
                                    detail = Page.MyOrders.name
                                    notify("演示订单已生成，不会实际扣款或扣积分")
                                }
                            }
                            Page.Dashboard -> Dashboard(orders.count { it.id !in shippedIds }) { tab = Page.AdminOrders.name }
                            Page.Products -> Products { demoItem = it; detail = Page.Edit.name }
                            Page.Edit -> EditProduct(snacks.getOrNull(demoItem)) { notify("原型不会保存商品") }
                            Page.AdminOrders, Page.MyOrders -> OrderExamples(role,
                                if (role) orders else createdOrders + demoOrders.take(2), shippedIds, reminders,
                                onRemind = { id ->
                                    if (!role && id !in shippedIds && id !in reminders) {
                                        reminders.add(id)
                                        notify("已催发货，管理员进入后可查看提醒")
                                    }
                                },
                                onDetails = { id ->
                                    if (role) { selectedOrderId = id; detail = Page.OrderDetail.name }
                                },
                                onShip = ::markShipped
                            )
                            Page.OrderDetail -> if (role) {
                                orders.firstOrNull { it.id == selectedOrderId }?.let { order ->
                                    OrderDetail(order, order.id in shippedIds) { markShipped(order.id) }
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

@Composable
private fun Login(onEnter: (Boolean) -> Unit) {
    var adminTab by rememberSaveable { mutableStateOf(false) }
    var account by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Heading("自选超市", "把喜欢的零食，装进今天的购物篮。", "SNACK MARKET / 界面原型")
    Hero("好吃的\n现在逛", "打开零食柜，挑点喜欢的。", "零食补给站", SnackArt.Chips, true)
    Panel {
        Section("选择预览入口")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !adminTab, onClick = { adminTab = false }, label = { Text("普通用户") }, modifier = Modifier.heightIn(min = 48.dp))
            FilterChip(selected = adminTab, onClick = { adminTab = true }, label = { Text("管理员") }, modifier = Modifier.heightIn(min = 48.dp))
        }
        OutlinedTextField(account, { account = it }, Modifier.fillMaxWidth(), label = { Text("账号（演示可留空）") }, singleLine = true)
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("密码（演示可留空）") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
        Primary(if (adminTab) "预览管理员端" else "预览用户端") { onEnter(adminTab) }
        Text("当前仅预览界面，不校验账号或密码。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Home(onRedeem: () -> Unit, onAdd: (Int) -> Unit) {
    Heading("今天吃点什么？", "精选零食 · 随心挑选")
    HomeCarousel()
    OutlinedButton(onClick = onRedeem, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        OutlineIcon(MarketIcon.Coin, MaterialTheme.colorScheme.primary, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("去积分兑换专区")
    }
    Section("人气零食", "4 件精选")
    SnackGrid(snacks.indices.toList(), onAdd)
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
private fun SnackGrid(indices: List<Int>, onAdd: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        indices.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { index ->
                    val item = snacks[index]
                    Card(Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        SnackIllustration(item.art, Modifier.fillMaxWidth().height(104.dp).background(item.art.background))
                        Column(Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 2.dp)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(item.note, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("¥${item.price}", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onAdd(index) }, modifier = Modifier.size(48.dp).semantics { contentDescription = "加入购物车：${item.name}" }) {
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
private fun Categories(onAdd: (Int) -> Unit) {
    var category by rememberSaveable { mutableStateOf("全部") }
    var grid by rememberSaveable { mutableStateOf(true) }
    Heading("商品分类", "按口味挑选，也可以切换展示方式。")
    for (row in listOf(listOf("全部", "膨化食品", "饮料"), listOf("坚果", "糖果"))) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { FilterChip(category == it, { category = it }, { Text(it) }, modifier = Modifier.heightIn(min = 48.dp)) }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(category, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { grid = !grid }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (grid) "切换列表" else "切换网格") }
    }
    val selected = snacks.indices.filter { category == "全部" || snacks[it].category == category }
    if (grid) SnackGrid(selected, onAdd) else selected.forEach { index ->
        SnackRow(snacks[index], "¥${snacks[index].price}", "加入") { onAdd(index) }
    }
}

@Composable
private fun SnackRow(item: Snack, meta: String, action: String? = null, onClick: () -> Unit = {}) {
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SnackIllustration(item.art, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(item.art.background))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (action != null) TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(action) }
        }
    }
}

@Composable
private fun Cart(quantities: IntArray, onQuantity: (Int, Int) -> Unit, onBrowse: () -> Unit, onCheckout: () -> Unit) {
    val itemCount = quantities.sum()
    Heading("购物车", "已选 $itemCount 件商品")
    if (itemCount == 0) {
        Panel {
            Section("购物车还是空的")
            Text("去首页挑几件喜欢的零食吧。", style = MaterialTheme.typography.bodyMedium)
            Primary("去逛逛", onBrowse)
        }
        return
    }
    quantities.forEachIndexed { index, count ->
        if (count == 0) return@forEachIndexed
        val item = snacks[index]
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SnackIllustration(item.art, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(item.art.background))
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("¥${item.price} / 件", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onQuantity(index, count - 1) }, enabled = count > 1, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "减少${item.name}的数量" }) { Text("−") }
                Text("$count", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { onQuantity(index, count + 1) }, enabled = count < MAX_QUANTITY, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "增加${item.name}的数量" }) { Text("+") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onQuantity(index, 0) }, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "删除${item.name}" }) { Text("删除") }
            }
        }
    }
    Panel {
        Section("结算预览")
        val total = cartTotal(quantities)
        Line("现金合计", "¥${formatMoney(total)}")
        Line("预计获得", "+${total / 100} 积分")
        Primary("去支付", onCheckout)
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
private fun Profile(admin: Boolean, onRedeem: () -> Unit, onOrders: () -> Unit, onAddresses: () -> Unit, onSwitch: () -> Unit) {
    Heading("我的", if (admin) "管理员 · 界面预览" else "你的订单和积分都在这里。", if (admin) "自选超市" else null)
    if (!admin) {
        Panel {
            Section("积分余额", "演示账户")
            Text("328 积分", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Primary("查看兑换商品", onRedeem)
        }
        OutlinedButton(onClick = onOrders, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("我的订单") }
        OutlinedButton(onClick = onAddresses, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("管理地址簿") }
    }
    OutlinedButton(onClick = onSwitch, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("返回入口 · 切换角色") }
}

@Composable
private fun Redeem(onSelect: (Int) -> Unit) {
    Heading("积分兑换", "兑换区显示的是实际要扣的积分。", "零食福利")
    Panel { Line("当前余额（示例）", "328 积分") }
    snacks.forEachIndexed { index, item -> SnackRow(item, "${item.points} 积分 / 件", "查看") { onSelect(index) } }
}

@Composable
private fun AddressBook(addresses: List<SavedAddress>, picking: Boolean, selected: Int,
    onSave: (Int, Delivery) -> Unit, onDelete: (Int) -> Unit, onPick: (Int) -> Unit
) {
    var editing by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    Heading(if (picking) "选择收货地址" else "管理地址簿", "仅用于界面演示，请填写测试信息。")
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
private fun Checkout(redeemedItem: Snack?, quantities: IntArray, delivery: Delivery?, onPick: () -> Unit, onPay: () -> Unit) {
    Heading("确认订单", "仅用于预览，不会实际扣款或扣积分。", "结算预览")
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
        SnackRow(redeemedItem, "${redeemedItem.points} 积分 × 1")
    } else {
        quantities.forEachIndexed { index, count ->
            if (count > 0) SnackRow(snacks[index], "¥${snacks[index].price} × $count")
        }
    }
    Panel {
        val total = if (redeemedItem == null) cartTotal(quantities) else 0
        Line("现金实付", "¥${formatMoney(total)}")
        Line("实际所需积分", "${redeemedItem?.points ?: 0} 积分")
        Line("预计获得", "${total / 100} 积分")
        Button(onClick = onPay, enabled = delivery != null && (redeemedItem != null || total > 0),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (redeemedItem != null) "确认兑换（演示）" else "模拟支付")
        }
    }
}

@Composable
private fun Dashboard(pendingCount: Int, onOrders: () -> Unit) {
    Heading("店铺看板", "在这里查看订单与商品概况。", "管理员端 / 运营概览")
    Panel {
        LabelTag("演示数据", green = true)
        Text("待发货订单", style = MaterialTheme.typography.titleMedium)
        Text(pendingCount.toString().padStart(2, '0'), fontSize = 44.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Primary("查看待发货", onOrders)
    }
    Section("店铺概况")
    for ((label, value) in listOf("上架商品" to "4 件", "已支付订单" to "18 笔", "模拟实收" to "¥328.80")) {
        Panel { Line(label, value) }
    }
}

@Composable
private fun Products(onEdit: (Int) -> Unit) {
    Heading("商品管理", "预览商品维护与库存信息。", "管理员端")
    Primary("新增商品") { onEdit(-1) }
    snacks.forEachIndexed { index, item -> SnackRow(item, "¥${item.price} · 库存 ${12 + index * 3} · 已上架", "编辑") { onEdit(index) } }
}

@Composable
private fun EditProduct(item: Snack?, onSave: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(item?.name.orEmpty()) }
    var price by rememberSaveable { mutableStateOf(item?.price.orEmpty()) }
    var stock by rememberSaveable { mutableStateOf(if (item == null) "" else "${12 + snacks.indexOf(item) * 3}") }
    var category by rememberSaveable { mutableStateOf(item?.category.orEmpty()) }
    var imageUrl by rememberSaveable { mutableStateOf("") }
    var base by rememberSaveable { mutableStateOf(item?.let { "${it.points / 10}" }.orEmpty()) }
    var listed by rememberSaveable { mutableStateOf(item != null) }
    Heading(if (item == null) "新增商品" else "编辑商品", "这里修改的内容不会写入数据库。", "管理员端")
    Panel {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("商品名称") }, singleLine = true)
        OutlinedTextField(price, { price = it }, Modifier.fillMaxWidth(), label = { Text("现金售价（元）") }, singleLine = true)
        OutlinedTextField(stock, { stock = it }, Modifier.fillMaxWidth(), label = { Text("库存数量") }, singleLine = true)
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("商品分类") }, singleLine = true)
        OutlinedTextField(imageUrl, { imageUrl = it }, Modifier.fillMaxWidth(), label = { Text("图片 URL") }, singleLine = true)
        OutlinedTextField(base, { base = it }, Modifier.fillMaxWidth(), label = { Text("兑换基准积分") }, supportingText = { Text("例如基准 30，用户兑换一件实际扣 300 积分。") }, singleLine = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (listed) "已上架" else "已下架")
            Switch(checked = listed, onCheckedChange = { listed = it }, modifier = Modifier.semantics { contentDescription = "商品上架状态" })
        }
        Primary("保存（演示）", onSave)
    }
}

@Composable
private fun OrderExamples(admin: Boolean, orders: List<DemoOrder>, shippedIds: IntArray, remindedIds: List<Int>,
    onRemind: (Int) -> Unit, onDetails: (Int) -> Unit, onShip: (Int) -> Unit
) {
    Heading(if (admin) "订单管理" else "我的订单", "当前为演示订单，不会产生真实发货。", if (admin) "管理员端" else null)
    orders.forEach { order ->
        val shipped = order.id in shippedIds
        Panel {
            LabelTag(if (shipped) "已发货" else "待发货", green = shipped)
            Section("订单 #${order.id}")
            OrderItemSummary(order)
            if (admin) {
                OutlinedButton(onClick = { onDetails(order.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("查看详情") }
                if (!shipped) Primary("标记发货") { onShip(order.id) }
            } else if (!shipped) {
                val reminded = order.id in remindedIds
                OutlinedButton(onClick = { onRemind(order.id) }, enabled = !reminded,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (reminded) "已催发货" else "催发货")
                }
            }
        }
    }
}

@Composable
private fun OrderItemSummary(order: DemoOrder) {
    order.lines.forEach { (index, count) -> Line("购买商品", "${snacks[index].name} × $count") }
    Line("模拟实付", "¥${formatMoney(order.cashCents)}")
    if (order.points > 0) Line("兑换积分（演示）", "${order.points} 积分")
}

@Composable
private fun OrderDetail(order: DemoOrder, shipped: Boolean, onShip: () -> Unit) {
    Heading("订单详情", "订单 #${order.id}", "管理员端")
    Panel {
        LabelTag(if (shipped) "已发货" else "待发货", green = shipped)
        OrderItemSummary(order)
    }
    Panel {
        Section("收货信息", "演示数据")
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
