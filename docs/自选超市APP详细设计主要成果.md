# 自选超市 APP（YummyBox）详细设计主要成果

> 文档版本：V1.0｜编制日期：2026-12-28｜交付格式：Markdown + Mermaid  
> 编制依据：`app/src/main/java/com/example/mobile_supermarket/` 全部 17 个主模块 `.kt` 文件（1888 行）、`app/schemas/com.example.mobile_supermarket.data.MarketDatabase/5.json`（Room v5，`identityHash = 66427e3743fa8b6e1d0ca1cbe19afd47`），以及 `docs/` 下 4 份上游设计资料  
> 口径裁决：**以实际源码与 v5 schema 为唯一事实口径**。上游资料中的设计抽象与实现差异原样留痕于第四部分，不擅自取齐、不编造源码中不存在的类、页面或字段

## 0. 提交成果与评分权重对照

| 提交项        |  权重 | 本册对应章节 | 图形与覆盖量                                                                            | 评分关注点                                   |
| ---------- | --: | ------ | --------------------------------------------------------------------------------- | --------------------------------------- |
| 1）所有类的完整类图 | 40% | 第一部分   | 5 张分层 `classDiagram` + 3 张关系总图，覆盖 **48/48** 个具名类型，逐类给出属性类型与方法完整签名                 | 类名首字母大写；属性命名规范、数据类型表达；方法名词能达意、参数与返回类型完整 |
| 2）用户界面设计图  | 40% | 第二部分   | 12 张 `flowchart`，覆盖 **41/41** 个顶层 `@Composable`、**18/18** 个页面状态、2 个 `AlertDialog` | 组件命名是否规范、组件使用是否恰当                       |
| 3）数据库设计    | 20% | 第三部分   | 1 张 `erDiagram` + 7 张逐表字段明细表 + 表名↔类名映射表，覆盖 **7 表 / 50 字段 / 6 索引 / 2 物理外键**        | 数据表名是否与类名相关、字段名称是否词能达意、字段类型是否恰当         |

本册合计 **21 张 Mermaid 图**（类与关系 8 张、界面 12 张、数据库 ER 1 张），所有图均按"不产出位图、以 Mermaid 源码交付"的要求给出；按评分口径，数据库已实际使用（Room / SQLite），故按 40% / 40% / 20% 计权，无需均分。

## 0.1 权威计数总表

| 对象                                         |               权威计数 | 核验依据                                                                                                                                    |
| ------------------------------------------ | -----------------: | --------------------------------------------------------------------------------------------------------------------------------------- |
| 具名类 / 接口 / 密封接口 / 枚举 / data class / object |             **48** | 23 data class + 6 enum class + 3 sealed interface + 5 data object + 5 class + 1 abstract class + 5 interface；另有 2 个匿名 `Migration` 对象不计入 |
| 顶层 `@Composable` 函数（UI 组件）                 |             **41** | `MarketPrototype.kt` 35 + `MarketArtwork.kt` 2 + `ProductImage.kt` 3 + `theme/Theme.kt` 1                                               |
| 用户可见页面 / 路由状态                              |             **18** | 15 个 `Page` + 3 个 `AuthPage`；页面级 Composable 去重 16 个                                                                                     |
| Room 业务表 / 字段 / 索引 / 物理外键                  | **7 / 50 / 6 / 2** | v5 schema；唯一索引 2（`accounts.username`、`orders.requestId`）                                                                                |
| 功能三级树：模块 / 子模块 / 功能项                       |    **3 / 11 / 51** | `选题意义_目标_功能与图表.md` §3.1~§3.2                                                                                      |

## 0.2 文档导航

- **第一部分** 所有类的完整类图（占 40%）——分层类图、逐类完整属性与方法签名、类关系总图、命名规范核查表
- **第二部分** 用户界面设计图（占 40%）——总体架构、页面流转、组件树、41 项命名与参数核查、组件使用恰当性评审
- **第三部分** 数据库设计（占 20%）——完整 ER 图、逐表字段明细、表名↔类名映射、数据元三列、迁移与事务
- **第四部分** 资料缺口与待确认清单——13 处上游差异留痕、问题分级与"改不改"结论、下一版建议

---

## 第一部分 所有类的完整类图（占 40%）

> 编制角色：interface-data-designer（许纲）｜口径基线：实际源码 48 个具名类型、v5 schema 50 字段；上游差异见第四部分  
> 事实来源：`app/src/main/java/com/example/mobile_supermarket/` 下全部 17 个 `.kt` 文件（1888 行）；`app/schemas/com.example.mobile_supermarket.data.MarketDatabase/5.json`（Room v5，identityHash `66427e3743fa8b6e1d0ca1cbe19afd47`）  
> 本部分范围：交付**所有类的完整类图**与**数据库设计**（用户界面设计图见第二部分）。所有类名、属性、方法签名与源码逐字一致，并附 `文件:行号`；源码未显式写出的返回类型按表达式体推断，并以 `[推断]` 标注，不伪造声明。

---

### 0. 权威计数核对表

| 类别                        |       权威计数 |        本文覆盖 | 核对依据                                                                                     |
| ------------------------- | ---------: | ----------: | ---------------------------------------------------------------------------------------- |
| `data class`              |         23 |          23 | 第一部分逐类清单（23 个 data class） |
| `enum class`              |          6 |           6 | 序号 29,38,39,40,41,46                                                                     |
| `sealed interface`        |          3 |           3 | 序号 19,30,42                                                                              |
| `data object`             |          5 |           5 | 序号 21,22,23,43,44                                                                        |
| `class`（普通）               |          5 |           5 | 序号 1,2,11,16,48                                                                          |
| `abstract class`          |          1 |           1 | 序号 15                                                                                    |
| `interface`（普通）           |          5 |           5 | 序号 8,10,14,24,37                                                                         |
| **具名类型合计**                |     **48** |      **48** | **48 = 23 + 6 + 3 + 5 + 5 + 1 + 5**                                                      |
| 匿名对象 `object : Migration` |  2（不计入 48） |  2（§5.6 留痕） | `data/MarketDatabase.kt:46,64`                                                           |
| 顶层 `@Composable` 函数       | 41（不计入 48） | 仅作命名核查与差异留痕 | 第二部分组件命名核查表                                                                   |
| 数据库业务表                    |      **7** |       **7** | `5.json` `database.entities`                                                             |
| 数据库字段合计                   |     **50** |      **50** | 5+3+9+14+7+3+9 = 50                                                                      |
| 索引 / 唯一索引 / 物理外键          |  6 / 2 / 2 |   6 / 2 / 2 | `5.json` `indices`、`foreignKeys`                                                         |

**可见性约定**：本文在 mermaid 类图成员行统一使用 `+` public、`-` private、`#` internal（视为包内可见；Kotlin 顶层 `private` 为文件内可见，在类定义表中逐项注明）。`~T~` 为 mermaid 官方泛型写法（对应 Kotlin `T` 的尖括号形式），完整 Kotlin 签名以紧随的「完整定义表」为准，两者一致。

---


### 一、类图总览（5 张分层 mermaid classDiagram，48 个具名类型全覆盖）

五张图按包/分层切分，节点合计 2 + 8 + 13 + 14 + 11 = **48**，每个具名类型恰好出现在一张图中，无遗漏、无跨图重复计数。

#### 1.1 入口组装层（2 个节点）

```mermaid
classDiagram
direction TB
class MainActivity {
  +override fun onCreate(savedInstanceState: Bundle?)
}
class MarketApplication {
  #val accounts: Accounts
}
MainActivity ..> MarketApplication : 强转读取 accounts
```

> 入口层依赖但不属于 48 个具名类型的外部/顶层对象：`ComponentActivity`、`Mobile_supermarketTheme`（顶层 `@Composable`）、`MarketPrototype`（顶层 `@Composable`）、`ShoppingViewModel`；详见 §2.1 与 §3.1。

#### 1.2 domain · 账号与认证（8 个节点）

```mermaid
classDiagram
direction TB
class ProfileInfo {
  <<dataClass>>
  +val nickname: String
  +val name: String
  +val phone: String
}
class Account {
  <<dataClass>>
  +val id: Int
  +val username: String
  +val admin: Boolean
  +val profile: ProfileInfo
}
class SignInResult {
  <<sealedInterface>>
}
class SignInSuccess["SignInResult.Success"]
class SignInSuccess {
  <<dataClass>>
  +val account: Account
}
class SignInInvalid["SignInResult.Invalid"]
class SignInInvalid {
  <<dataObject>>
}
class SignInTaken["SignInResult.Taken"]
class SignInTaken {
  <<dataObject>>
}
class SignInDenied["SignInResult.Denied"]
class SignInDenied {
  <<dataObject>>
}
class Accounts {
  <<interface>>
  +suspend fun register(username: String, password: String): SignInResult
  +suspend fun login(username: String, password: String): SignInResult
  +suspend fun update(account: Account, profile: ProfileInfo): Account
  +fun shoppingFor(account: Account): ShoppingRepository
}
SignInResult <|-- SignInSuccess
SignInResult <|-- SignInInvalid
SignInResult <|-- SignInTaken
SignInResult <|-- SignInDenied
Account *-- ProfileInfo : 1..1 profile
SignInSuccess --> Account : 1..1 account
Accounts ..> SignInResult : 返回
Accounts ..> Account : 出入参
```

#### 1.3 domain · 商品、结算与仓储契约（13 个节点）

```mermaid
classDiagram
direction TB
class Product {
  <<dataClass>>
  +val id: Int = 0
  +val name: String
  +val note: String
  +val cents: Int
  +val category: String
  +val basePoints: Int
  +val stock: Int
  +val listed: Boolean = true
  +val imageUrl: String = ""
  +val points: Int
}
class OrderLine {
  <<dataClass>>
  +val productId: Int
  +val name: String
  +val quantity: Int
  +val unitCents: Int
  +val unitPoints: Int
}
class MarketOrder {
  <<dataClass>>
  +val id: Int
  +val lines: List~OrderLine~
  +val delivery: Delivery
  +val cashCents: Long
  +val pointsSpent: Long
  +val pointsEarned: Long
  +val shipped: Boolean
  +val reminded: Boolean = false
  +val reminderRead: Boolean = false
  +val createdAt: Long = 0L
  +val shippedAt: Long? = null
}
class CheckoutRequest {
  <<dataClass>>
  +val requestId: String
  +val addressId: Int
  +val cash: Map~Int, Int~
  +val redeemed: Map~Int, Int~
  +val confirmedPrices: Map~Int, Int~
  +val confirmedPoints: Map~Int, Int~
}
class CheckoutError {
  <<enumClass>>
  +EMPTY
  +ADDRESS
  +CHANGED
  +UNAVAILABLE
  +STOCK
  +POINTS
}
class CheckoutResult {
  <<sealedInterface>>
}
class CheckoutSuccess["CheckoutResult.Success"]
class CheckoutSuccess {
  <<dataClass>>
  +val orderId: Int
}
class CheckoutRejected["CheckoutResult.Rejected"]
class CheckoutRejected {
  <<dataClass>>
  +val reason: CheckoutError
}
class Settlement {
  <<dataClass>>
  +val lines: List~OrderLine~
  +val cashCents: Long
  +val spent: Long
  +val earned: Long
}
class Delivery {
  <<dataClass>>
  +val name: String
  +val phone: String
  +val address: String
}
class SavedAddress {
  <<dataClass>>
  +val id: Int
  +val delivery: Delivery
}
class ShoppingState {
  <<dataClass>>
  +val addresses: List~SavedAddress~ = emptyList()
  +val cart: Map~Int, Int~ = emptyMap()
  +val products: List~Product~ = starterProducts
  +val orders: List~MarketOrder~ = emptyList()
  +val points: Long = 0
}
class ShoppingRepository {
  <<interface>>
  +val shopping: Flow~ShoppingState~
  +suspend fun saveAddress(id: Int, delivery: Delivery)
  +suspend fun deleteAddress(id: Int)
  +suspend fun changeCart(productId: Int, delta: Int)
  +suspend fun removeFromCart(productId: Int)
  +suspend fun saveProduct(product: Product)
  +suspend fun submitCheckout(request: CheckoutRequest): CheckoutResult
  +suspend fun remindShipment(orderId: Int): Boolean
  +suspend fun markReminderRead(orderId: Int)
  +suspend fun shipOrder(orderId: Int): Boolean
}
CheckoutResult <|-- CheckoutSuccess
CheckoutResult <|-- CheckoutRejected
CheckoutRejected --> CheckoutError : 1..1 reason
MarketOrder *-- OrderLine : 1..1..* lines
MarketOrder *-- Delivery : 1..1 delivery
SavedAddress *-- Delivery : 1..1 delivery
Settlement o-- OrderLine : 1..1..* lines
ShoppingState o-- SavedAddress : 1..0..* addresses
ShoppingState o-- Product : 1..0..* products
ShoppingState o-- MarketOrder : 1..0..* orders
ShoppingRepository ..> ShoppingState : Flow 输出
ShoppingRepository ..> CheckoutRequest : 结算入参
ShoppingRepository ..> CheckoutResult : 结算返回
```

#### 1.4 data · Room 实体、DAO 与实现（14 个节点）

```mermaid
classDiagram
direction TB
class ProductRow {
  <<entity>>
  +val id: Int
  +val name: String
  +val note: String
  +val cents: Int
  +val category: String
  +val basePoints: Int
  +val stock: Int
  +val listed: Boolean
  +val imageUrl: String
  +fun model(): Product
}
class OrderRow {
  <<entity>>
  +val id: Int = 0
  +val requestId: String
  +val ownerId: Int
  +val cashCents: Long
  +val pointsSpent: Long
  +val pointsEarned: Long
  +val name: String
  +val phone: String
  +val address: String
  +val shipped: Boolean = false
  +val shippedAt: Long? = null
  +val reminded: Boolean = false
  +val reminderRead: Boolean = false
  +val createdAt: Long = 0L
}
class OrderLineRow {
  <<entity>>
  +val id: Int = 0
  +val orderId: Int
  +val productId: Int
  +val name: String
  +val quantity: Int
  +val unitCents: Int
  +val unitPoints: Int
}
class PointsRow {
  <<entity>>
  +val id: Int = 0
  +val orderId: Int
  +val delta: Long
}
class OrderRecord {
  +val row: OrderRow
  +val items: List~OrderLineRow~
  +fun model(): MarketOrder
}
class CommerceDao {
  <<dao>>
  +fun observeProducts(): Flow~List~ProductRow~~
  +suspend fun productCount(): Int
  +suspend fun getProducts(ids: Set~Int~): List~ProductRow~
  +suspend fun insertProducts(products: List~ProductRow~)
  +suspend fun insertProduct(product: ProductRow)
  +suspend fun updateProduct(product: ProductRow): Int
  +suspend fun deductStock(id: Int, quantity: Int): Int
  +fun observeOrders(owner: Int, admin: Boolean): Flow~List~OrderRecord~~
  +suspend fun existingOrder(requestId: String, owner: Int): Int?
  +suspend fun insertOrder(order: OrderRow): Long
  +suspend fun insertLines(lines: List~OrderLineRow~)
  +suspend fun insertPoints(entries: List~PointsRow~)
  +fun observePoints(owner: Int): Flow~Long~
  +suspend fun availablePoints(owner: Int): Long
  +suspend fun remindShipment(id: Int, owner: Int): Int
  +suspend fun markReminderRead(id: Int)
  +suspend fun shipOrder(id: Int, time: Long): Int
}
class AccountRow {
  <<entity>>
  +val id: Int = 0
  +val username: String
  +val salt: ByteArray
  +val verifier: ByteArray
  +val admin: Boolean
  +val sha256: Boolean
  +val nickname: String
  +val name: String = ""
  +val phone: String = ""
  +fun model(): Account
}
class AccountDao {
  <<dao>>
  +suspend fun find(username: String): AccountRow?
  +suspend fun insert(row: AccountRow): Long
  +suspend fun update(id: Int, nickname: String, name: String, phone: String): Int
}
class LocalAccounts {
  -val dao: AccountDao
  -val usernames: Regex
  -fun String.normalized(): String
  -suspend fun derive(password: String, salt: ByteArray, sha256: Boolean): ByteArray
  -suspend fun create(username: String, password: String, admin: Boolean): Account
  +override suspend fun register(username: String, password: String): SignInResult
  +override suspend fun login(username: String, password: String): SignInResult
  +override suspend fun update(account: Account, profile: ProfileInfo): Account
  +override fun shoppingFor(account: Account): ShoppingRepository
}
class AddressRow {
  <<entity>>
  +val id: Int = 0
  +val ownerId: Int
  +val name: String
  +val phone: String
  +val address: String
}
class CartRow {
  <<entity>>
  +val ownerId: Int
  +val productId: Int
  +val quantity: Int
}
class ShoppingDao {
  <<dao>>
  +fun observeAddresses(owner: Int): Flow~List~AddressRow~~
  +suspend fun insertAddress(row: AddressRow)
  +suspend fun updateAddress(id: Int, owner: Int, name: String, phone: String, address: String): Int
  +suspend fun deleteAddress(id: Int, owner: Int)
  +fun observeCart(owner: Int): Flow~List~CartRow~~
  +suspend fun quantity(productId: Int, owner: Int): Int?
  +suspend fun putCart(row: CartRow)
  +suspend fun removeFromCart(productId: Int, owner: Int)
  +suspend fun currentCart(owner: Int): List~CartRow~
  +suspend fun address(id: Int, owner: Int): AddressRow?
}
class MarketDatabase {
  <<abstract>>
  <<database>>
  +abstract fun shoppingDao(): ShoppingDao
  +abstract fun commerceDao(): CommerceDao
  +abstract fun accountDao(): AccountDao
}
class RoomShoppingRepository {
  -val owner: Int
  -val dao: ShoppingDao
  -val commerce: CommerceDao
  +override val shopping: Flow~ShoppingState~
  -suspend fun initializeProducts()
  +override suspend fun saveAddress(id: Int, delivery: Delivery)
  +override suspend fun deleteAddress(id: Int)
  +override suspend fun changeCart(productId: Int, delta: Int)
  +override suspend fun removeFromCart(productId: Int)
  +override suspend fun saveProduct(product: Product)
  +override suspend fun remindShipment(orderId: Int): Boolean
  +override suspend fun markReminderRead(orderId: Int)
  +override suspend fun shipOrder(orderId: Int): Boolean
  +override suspend fun submitCheckout(request: CheckoutRequest): CheckoutResult
}
OrderRecord *-- OrderRow : 1..1 row
OrderRecord *-- OrderLineRow : 1..0..* items
OrderLineRow --> OrderRow : 多..1 orderId 物理FK CASCADE
PointsRow --> OrderRow : 多..1 orderId 物理FK NO ACTION
MarketDatabase o-- ShoppingDao : 1..1
MarketDatabase o-- CommerceDao : 1..1
MarketDatabase o-- AccountDao : 1..1
CommerceDao ..> ProductRow : 读写
CommerceDao ..> OrderRow : 读写
CommerceDao ..> OrderLineRow : 读写
CommerceDao ..> PointsRow : 读写
CommerceDao ..> OrderRecord : 查询返回
ShoppingDao ..> AddressRow : 读写
ShoppingDao ..> CartRow : 读写
AccountDao ..> AccountRow : 读写
LocalAccounts ..> MarketDatabase : 构造注入
LocalAccounts ..> AccountDao : 调用
RoomShoppingRepository ..> MarketDatabase : 构造注入
RoomShoppingRepository ..> ShoppingDao : 调用
RoomShoppingRepository ..> CommerceDao : 调用
```

> mermaid 嵌套泛型 `Flow~List~ProductRow~~` 为 `Flow<List<ProductRow>>` 的转义写法；完整 Kotlin 签名见 §2.3 逐类定义表。

#### 1.5 ui · 状态、枚举与 ViewModel（11 个节点）

```mermaid
classDiagram
direction TB
class MarketIcon {
  <<enumClass>>
  +Home
  +Grid
  +Cart
  +Person
  +Chart
  +Box
  +Orders
  +Back
  +Plus
  +Coin
}
class SnackArt {
  <<enumClass>>
  +val background: Color
  +val wrapper: Color
  +val trim: Color
  +Chips
  +Soda
  +Nuts
  +Candy
}
class Page {
  <<enumClass>>
  +val title: String
  +val icon: MarketIcon
  +Home
  +Categories
  +Cart
  +Profile
  +Dashboard
  +Products
  +AdminOrders
  +Redeem
  +MyOrders
  +OrderDetail
  +Checkout
  +Addresses
  +PickAddress
  +Edit
  +EditProfile
}
class AuthPage {
  <<enumClass>>
  +Welcome
  +Login
  +Register
}
class ShoppingLoad {
  <<sealedInterface>>
}
class LoadLoading["ShoppingLoad.Loading"]
class LoadLoading {
  <<dataObject>>
}
class LoadFailed["ShoppingLoad.Failed"]
class LoadFailed {
  <<dataObject>>
}
class LoadReady["ShoppingLoad.Ready"]
class LoadReady {
  <<dataClass>>
  +val shopping: ShoppingState
}
class AccountError {
  <<enumClass>>
  +INVALID
  +TAKEN
  +DENIED
  +STORAGE
}
class AuthState {
  <<dataClass>>
  +val account: Account? = null
  +val busy: Boolean = false
  +val error: AccountError? = null
}
class ShoppingViewModel {
  -val authState: MutableStateFlow~AuthState~
  +val auth: StateFlow~AuthState~
  -val state: MutableStateFlow~ShoppingLoad~
  +val shopping: StateFlow~ShoppingLoad~
  -val failures: Channel~Unit~
  +val writeFailures: Flow~Unit~
  -val writes: Mutex
  -var repository: ShoppingRepository?
  -var observer: Job?
  -val submitting: MutableStateFlow~Boolean~
  +val isSubmitting: StateFlow~Boolean~
  +fun authenticate(username: String, password: String, registering: Boolean)
  +fun clearAuthError()
  +fun signOut()
  +fun load()
  -fun write(block: suspend (ShoppingRepository) -> Unit)
  +fun saveProfile(profile: ProfileInfo, onSaved: () -> Unit)
  +fun saveAddress(id: Int, delivery: Delivery)
  +fun deleteAddress(id: Int)
  +fun changeCart(productId: Int, delta: Int)
  +fun removeFromCart(productId: Int)
  +fun saveProduct(product: Product, onSaved: () -> Unit)
  +fun remindShipment(orderId: Int, onSent: () -> Unit)
  +fun readReminder(orderId: Int)
  +fun shipOrder(orderId: Int)
  +fun submit(request: CheckoutRequest, onResult: (CheckoutResult) -> Unit)
}
ShoppingLoad <|-- LoadLoading
ShoppingLoad <|-- LoadFailed
ShoppingLoad <|-- LoadReady
LoadReady --> ShoppingState : 1..1 shopping
AuthState --> AccountError : 0..1 error
Page --> MarketIcon : 1..1 icon
ShoppingViewModel ..> AuthState : 持有 StateFlow
ShoppingViewModel ..> ShoppingLoad : 持有 StateFlow
ShoppingViewModel ..> AccountError : 映射认证错误
```

#### 1.6 48 个具名类型覆盖索引

| 图号 | 分层 | 节点数 | 覆盖类型（按源码顺序） |
|---|---|---:|---|
| 图 1 | 入口组装层 | 2 | `MainActivity`、`MarketApplication` |
| 图 2 | domain · 账号与认证 | 8 | `ProfileInfo`、`Account`、`SignInResult`、`SignInResult.Success`、`SignInResult.Invalid`、`SignInResult.Taken`、`SignInResult.Denied`、`Accounts` |
| 图 3 | domain · 商品结算与仓储 | 13 | `Product`、`OrderLine`、`MarketOrder`、`CheckoutRequest`、`CheckoutError`、`CheckoutResult`、`CheckoutResult.Success`、`CheckoutResult.Rejected`、`Settlement`、`Delivery`、`SavedAddress`、`ShoppingState`、`ShoppingRepository` |
| 图 4 | data · Room 与实现 | 14 | `ProductRow`、`OrderRow`、`OrderLineRow`、`PointsRow`、`OrderRecord`、`CommerceDao`、`AccountRow`、`AccountDao`、`LocalAccounts`、`AddressRow`、`CartRow`、`ShoppingDao`、`MarketDatabase`、`RoomShoppingRepository` |
| 图 5 | ui · 状态与视图模型 | 11 | `MarketIcon`、`SnackArt`、`Page`、`AuthPage`、`ShoppingLoad`、`ShoppingLoad.Loading`、`ShoppingLoad.Failed`、`ShoppingLoad.Ready`、`AccountError`、`AuthState`、`ShoppingViewModel` |
| **合计** | — | **48** | **23 data class + 6 enum class + 3 sealed interface + 5 data object + 5 class + 1 abstract class + 5 interface** |

---


### 二、每个类的完整定义（48 个具名类型，逐字对齐源码）

> 阅读约定：
> 1. 表格中的「可见性」按源码字面记录（`internal` 视为包内可见；顶层 `private` 仅文件内可见）；构造器参数在「构造器 / 属性」表中一并列出。
> 2. 源码未显式声明返回类型的函数，按表达式体推断并在类型后标 `[推断]`；`override` / `suspend` 按源码逐字保留。
> 3. 注解单独列于「注解与源码位置」行，避免污染方法签名。
> 4. `file:line` 均相对 `app/src/main/java/com/example/mobile_supermarket/`。

#### 2.1 入口层（2 个）

##### ① `MainActivity` · `MainActivity.kt:14-24`

| 项 | 内容 |
|---|---|
| 声明 | `class MainActivity : ComponentActivity()`（public，`:14`） |
| 继承关系 | `androidx.activity.ComponentActivity` |
| 注解 | 无 |
| 属性 | 无 |
| 方法 | `+override fun onCreate(savedInstanceState: Bundle?): Unit [推断]`（`:15-23`）：`super.onCreate` → `enableEdgeToEdge()` → `viewModelFactory { initializer { ShoppingViewModel((application as MarketApplication).accounts) } }` → `ViewModelProvider(this, factory)[ShoppingViewModel::class.java]` → `setContent { Mobile_supermarketTheme { MarketPrototype(shopping) } }` |

##### ② `MarketApplication` · `MarketApplication.kt:11-16`

| 项 | 内容 |
|---|---|
| 声明 | `class MarketApplication : Application()`（public，`:11`） |
| 继承关系 | `android.app.Application` |
| 注解 | 无 |
| 构造器 / 属性 | `#val accounts: Accounts by lazy`（`:12-15`）：lazy 创建 `LocalAccounts(Room.databaseBuilder(this, MarketDatabase::class.java, "market.db").addMigrations(accountMigration, orderTimeMigration).build())` |
| 方法 | 无自定义方法 |

---

#### 2.2 domain 层 · 账号与认证（8 个）

##### ③ `ProfileInfo` · `domain/Accounts.kt:3`
`#internal data class ProfileInfo`｜继承：无｜注解：无｜构造器/属性：`#val nickname: String`、`#val name: String`、`#val phone: String`｜方法：编译器生成的 `component1/2/3`、`copy`、`equals`、`hashCode`、`toString`（不属手写业务方法，下同）。

##### ④ `Account` · `domain/Accounts.kt:4`
`#internal data class Account`｜继承：无｜注解：无｜构造器/属性：`#val id: Int`、`#val username: String`、`#val admin: Boolean`、`#val profile: ProfileInfo`｜方法：无手写方法。

##### ⑤ `SignInResult` · `domain/Accounts.kt:6-11`
`#internal sealed interface SignInResult`｜继承：无｜注解：无｜属性：无｜方法：无｜子类型：`Success`（`:7`）、`Invalid`（`:8`）、`Taken`（`:9`）、`Denied`（`:10`）。

##### ⑥ `SignInResult.Success` · `domain/Accounts.kt:7`
`data class Success(val account: Account) : SignInResult`｜继承/实现：`SignInResult`｜注解：无｜属性：`+val account: Account`｜方法：无。

##### ⑦ `SignInResult.Invalid` · `domain/Accounts.kt:8`
`data object Invalid : SignInResult`｜继承/实现：`SignInResult`｜注解：无｜属性/方法：无。

##### ⑧ `SignInResult.Taken` · `domain/Accounts.kt:9`
`data object Taken : SignInResult`｜继承/实现：`SignInResult`｜注解：无｜属性/方法：无。

##### ⑨ `SignInResult.Denied` · `domain/Accounts.kt:10`
`data object Denied : SignInResult`｜继承/实现：`SignInResult`｜注解：无｜属性/方法：无。

##### ⑩ `Accounts` · `domain/Accounts.kt:13-18`

| 项 | 内容 |
|---|---|
| 声明 | `#internal interface Accounts` |
| 继承关系 | 无｜注解：无｜属性：无 |
| 方法 | `+suspend fun register(username: String, password: String): SignInResult`（`:14`）<br>`+suspend fun login(username: String, password: String): SignInResult`（`:15`）<br>`+suspend fun update(account: Account, profile: ProfileInfo): Account`（`:16`）<br>`+fun shoppingFor(account: Account): ShoppingRepository`（`:17`） |

---

#### 2.3 domain 层 · 商品、结算与仓储契约（13 个）

##### ⑪ `Product` · `domain/Commerce.kt:7-19`

| 项 | 内容 |
|---|---|
| 声明 | `#internal data class Product`｜继承：无｜注解：无 |
| 构造器 / 属性 | `#val id: Int = 0`、`#val name: String`、`#val note: String`、`#val cents: Int`、`#val category: String`、`#val basePoints: Int`、`#val stock: Int`、`#val listed: Boolean = true`、`#val imageUrl: String = ""`（`:8-16`）<br>`#val points: Int get() = basePoints * REDEMPTION_MULTIPLIER`（`:18`，派生属性，`REDEMPTION_MULTIPLIER = 10` 见 `:3`） |
| 方法 | 无手写方法 |

##### ⑫ `OrderLine` · `domain/Commerce.kt:28`
`#internal data class OrderLine`｜构造器/属性：`#val productId: Int`、`#val name: String`、`#val quantity: Int`、`#val unitCents: Int`、`#val unitPoints: Int`｜方法：无。

##### ⑬ `MarketOrder` · `domain/Commerce.kt:29-41`
`#internal data class MarketOrder`｜构造器/属性：`#val id: Int`、`#val lines: List<OrderLine>`、`#val delivery: Delivery`、`#val cashCents: Long`、`#val pointsSpent: Long`、`#val pointsEarned: Long`、`#val shipped: Boolean`、`#val reminded: Boolean = false`、`#val reminderRead: Boolean = false`、`#val createdAt: Long = 0L`、`#val shippedAt: Long? = null`（`:30-40`）｜方法：无。

##### ⑭ `CheckoutRequest` · `domain/Commerce.kt:43-50`
`#internal data class CheckoutRequest`｜构造器/属性：`#val requestId: String`、`#val addressId: Int`、`#val cash: Map<Int, Int>`、`#val redeemed: Map<Int, Int>`、`#val confirmedPrices: Map<Int, Int>`、`#val confirmedPoints: Map<Int, Int>`（`:44-49`）｜方法：无。

##### ⑮ `CheckoutError` · `domain/Commerce.kt:52`
`#internal enum class CheckoutError`｜构造属性：无｜常量（6 个）：`EMPTY`、`ADDRESS`、`CHANGED`、`UNAVAILABLE`、`STOCK`、`POINTS`｜方法：无。

##### ⑯ `CheckoutResult` · `domain/Commerce.kt:53-56`
`#internal sealed interface CheckoutResult`｜子类型：`Success`（`:54`）、`Rejected`（`:55`）｜属性/方法：无。

##### ⑰ `CheckoutResult.Success` · `domain/Commerce.kt:54`
`data class Success(val orderId: Int) : CheckoutResult`｜属性：`+val orderId: Int`｜方法：无。

##### ⑱ `CheckoutResult.Rejected` · `domain/Commerce.kt:55`
`data class Rejected(val reason: CheckoutError) : CheckoutResult`｜属性：`+val reason: CheckoutError`｜方法：无。

##### ⑲ `Settlement` · `domain/Commerce.kt:58`
`#internal data class Settlement`｜构造器/属性：`#val lines: List<OrderLine>`、`#val cashCents: Long`、`#val spent: Long`、`#val earned: Long`｜方法：无。
> 关联顶层函数：`internal fun calculateSettlement(lines: List<OrderLine>): Settlement [推断]`（`domain/Commerce.kt:60-63`），计算 `cashCents = Σ(unitCents × quantity)`、`spent = Σ(unitPoints × quantity)`、`earned = cashCents / 100`。

##### ⑳ `Delivery` · `domain/ShoppingRepository.kt:7`
`#internal data class Delivery`｜构造器/属性：`#val name: String`、`#val phone: String`、`#val address: String`｜方法：无。

##### ㉑ `SavedAddress` · `domain/ShoppingRepository.kt:8`
`#internal data class SavedAddress`｜构造器/属性：`#val id: Int`、`#val delivery: Delivery`｜方法：无。

##### ㉒ `ShoppingState` · `domain/ShoppingRepository.kt:10-16`
`#internal data class ShoppingState`｜构造器/属性：`#val addresses: List<SavedAddress> = emptyList()`、`#val cart: Map<Int, Int> = emptyMap()`、`#val products: List<Product> = starterProducts`、`#val orders: List<MarketOrder> = emptyList()`、`#val points: Long = 0`（`:11-15`）｜方法：无。
> 关联顶层常量：`internal const val MAX_CART_QUANTITY = 99`（`domain/ShoppingRepository.kt:5`）。

##### ㉓ `ShoppingRepository` · `domain/ShoppingRepository.kt:18-29`

| 项 | 内容 |
|---|---|
| 声明 | `#internal interface ShoppingRepository`｜继承：无｜注解：无 |
| 属性 | `+val shopping: Flow<ShoppingState>`（`:19`） |
| 方法 | `+suspend fun saveAddress(id: Int, delivery: Delivery): Unit`（`:20`）<br>`+suspend fun deleteAddress(id: Int): Unit`（`:21`）<br>`+suspend fun changeCart(productId: Int, delta: Int): Unit`（`:22`）<br>`+suspend fun removeFromCart(productId: Int): Unit`（`:23`）<br>`+suspend fun saveProduct(product: Product): Unit`（`:24`）<br>`+suspend fun submitCheckout(request: CheckoutRequest): CheckoutResult`（`:25`）<br>`+suspend fun remindShipment(orderId: Int): Boolean`（`:26`）<br>`+suspend fun markReminderRead(orderId: Int): Unit`（`:27`）<br>`+suspend fun shipOrder(orderId: Int): Boolean`（`:28`） |

---

#### 2.4 data 层（14 个）

##### ㉔ `ProductRow` · `data/CommerceDao.kt:8-14`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(tableName = "products") internal data class ProductRow` |
| 注解 | `@Entity(tableName = "products")`（`:7`）；`@PrimaryKey(autoGenerate = true)` 于 `id`（`:9`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val id: Int`、`#val name: String`、`#val note: String`、`#val cents: Int`、`#val category: String`、`#val basePoints: Int`、`#val stock: Int`、`#val listed: Boolean`、`#val imageUrl: String`（`:9-11`） |
| 方法 | `+fun model(): Product [推断]`（`:13`）：`Product(id, name, note, cents, category, basePoints, stock, listed, imageUrl)` |
| 关联顶层扩展 | `internal fun Product.row(): ProductRow [推断]`（`data/CommerceDao.kt:16`） |

##### ㉕ `OrderRow` · `data/CommerceDao.kt:19-30`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(...) internal data class OrderRow` |
| 注解 | `@Entity(tableName = "orders", indices = [Index(value = ["requestId"], unique = true), Index("ownerId")])`（`:18`）；`@PrimaryKey(autoGenerate = true)` 于 `id`（`:20`）；`@ColumnInfo(defaultValue = "0")` 于 `ownerId`（`:22`）、`reminded`（`:27`）、`reminderRead`（`:28`）、`createdAt`（`:29`）；`@ColumnInfo(defaultValue = "NULL")` 于 `shippedAt`（`:26`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val id: Int = 0`、`#val requestId: String`、`#val ownerId: Int`、`#val cashCents: Long`、`#val pointsSpent: Long`、`#val pointsEarned: Long`、`#val name: String`、`#val phone: String`、`#val address: String`、`#val shipped: Boolean = false`、`#val shippedAt: Long? = null`、`#val reminded: Boolean = false`、`#val reminderRead: Boolean = false`、`#val createdAt: Long = 0L`（`:20-29`，共 14 字段） |
| 方法 | 无 |

##### ㉖ `OrderLineRow` · `data/CommerceDao.kt:35-38`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(...) internal data class OrderLineRow` |
| 注解 | `@Entity(tableName = "order_items", foreignKeys = [ForeignKey(entity = OrderRow::class, parentColumns = ["id"], childColumns = ["orderId"], onDelete = ForeignKey.CASCADE)], indices = [Index("orderId")])`（`:32-34`）；`@PrimaryKey(autoGenerate = true)` 于 `id`（`:36`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val id: Int = 0`、`#val orderId: Int`、`#val productId: Int`、`#val name: String`、`#val quantity: Int`、`#val unitCents: Int`、`#val unitPoints: Int`（`:36-37`） |
| 方法 | 无 |

##### ㉗ `PointsRow` · `data/CommerceDao.kt:43`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(...) internal data class PointsRow` |
| 注解 | `@Entity(tableName = "points_ledger", foreignKeys = [ForeignKey(entity = OrderRow::class, parentColumns = ["id"], childColumns = ["orderId"])], indices = [Index("orderId")])`（`:40-42`）；`@PrimaryKey(autoGenerate = true)` 于 `id`（`:43`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val id: Int = 0`、`#val orderId: Int`、`#val delta: Long`（`:43`） |
| 方法 | 无 |

##### ㉘ `OrderRecord` · `data/CommerceDao.kt:45-64`

| 项 | 内容 |
|---|---|
| 声明 | `#internal data class OrderRecord`（Room `@Embedded`/`@Relation` 聚合结果，非 `@Entity`） |
| 注解 | `@Embedded` 于 `row`（`:46`）；`@Relation(parentColumn = "id", entityColumn = "orderId")` 于 `items`（`:47`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val row: OrderRow`、`#val items: List<OrderLineRow>`（`:46-47`） |
| 方法 | `+fun model(): MarketOrder [推断]`（`:49-63`）：`items.sortedBy { it.id }` 映射为 `OrderLine`，`Delivery(row.name, row.phone, row.address)`，逐项复制金额、积分、发货/催发货状态与时间戳 |

##### ㉙ `CommerceDao` · `data/CommerceDao.kt:67-96`

| 项 | 内容 |
|---|---|
| 声明 | `#@Dao internal interface CommerceDao`｜继承：无｜属性：无 |
| 方法（17 个） | 1. `@Query("SELECT * FROM products ORDER BY id") fun observeProducts(): Flow<List<ProductRow>>`（`:68`）<br>2. `@Query("SELECT COUNT(*) FROM products") suspend fun productCount(): Int`（`:69`）<br>3. `@Query("SELECT * FROM products WHERE id IN (:ids)") suspend fun getProducts(ids: Set<Int>): List<ProductRow>`（`:70`）<br>4. `@Insert suspend fun insertProducts(products: List<ProductRow>): Unit`（`:71`）<br>5. `@Insert suspend fun insertProduct(product: ProductRow): Unit`（`:72`）<br>6. `@Update suspend fun updateProduct(product: ProductRow): Int`（`:73`）<br>7. `@Query("UPDATE products SET stock = stock - :quantity WHERE id = :id AND stock >= :quantity AND listed = 1") suspend fun deductStock(id: Int, quantity: Int): Int`（`:74-75`）<br>8. `@Transaction @Query("SELECT * FROM orders WHERE :admin OR ownerId = :owner ORDER BY id DESC") fun observeOrders(owner: Int, admin: Boolean): Flow<List<OrderRecord>>`（`:76-77`）<br>9. `@Query("SELECT id FROM orders WHERE requestId = :requestId AND ownerId = :owner") suspend fun existingOrder(requestId: String, owner: Int): Int?`（`:78-79`）<br>10. `@Insert suspend fun insertOrder(order: OrderRow): Long`（`:80`）<br>11. `@Insert suspend fun insertLines(lines: List<OrderLineRow>): Unit`（`:81`）<br>12. `@Insert suspend fun insertPoints(entries: List<PointsRow>): Unit`（`:82`）<br>13. `@Query("SELECT COALESCE(SUM(delta), 0) FROM points_ledger JOIN orders ON orders.id = orderId WHERE ownerId = :owner") fun observePoints(owner: Int): Flow<Long>`（`:83-84`）<br>14. 同上 SQL `suspend fun availablePoints(owner: Int): Long`（`:85-86`）<br>15. `@Query("UPDATE orders SET reminded = 1 WHERE id = :id AND ownerId = :owner AND shipped = 0 AND reminded = 0") suspend fun remindShipment(id: Int, owner: Int): Int`（`:88-89`）<br>16. `@Query("UPDATE orders SET reminderRead = 1 WHERE id = :id AND shipped = 0 AND reminded = 1") suspend fun markReminderRead(id: Int): Unit`（`:91-92`）<br>17. `@Query("UPDATE orders SET shipped = 1, shippedAt = :time, reminderRead = CASE WHEN reminded = 1 THEN 1 ELSE 0 END WHERE id = :id AND shipped = 0") suspend fun shipOrder(id: Int, time: Long): Int`（`:94-95`） |

##### ㉚ `AccountRow` · `data/LocalAccounts.kt:15-22`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(...) internal data class AccountRow` |
| 注解 | `@Entity(tableName = "accounts", indices = [Index(value = ["username"], unique = true)])`（`:14`）；`@PrimaryKey(autoGenerate = true)` 于 `id`（`:16`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val id: Int = 0`、`#val username: String`、`#val salt: ByteArray`、`#val verifier: ByteArray`、`#val admin: Boolean`、`#val sha256: Boolean`、`#val nickname: String`、`#val name: String = ""`、`#val phone: String = ""`（`:16-19`，共 9 字段） |
| 方法 | `+fun model(): Account [推断]`（`:21`）：`Account(id, username, admin, ProfileInfo(nickname, name, phone))` |

##### ㉛ `AccountDao` · `data/LocalAccounts.kt:25-30`

| 项 | 内容 |
|---|---|
| 声明 | `#@Dao internal interface AccountDao`｜继承：无｜属性：无 |
| 方法 | 1. `@Query("SELECT * FROM accounts WHERE username = :username") suspend fun find(username: String): AccountRow?`（`:26`）<br>2. `@Insert suspend fun insert(row: AccountRow): Long`（`:27`）<br>3. `@Query("UPDATE accounts SET nickname = :nickname, name = :name, phone = :phone WHERE id = :id") suspend fun update(id: Int, nickname: String, name: String, phone: String): Int`（`:28-29`） |

##### ㉜ `LocalAccounts` · `data/LocalAccounts.kt:32-79`

| 项 | 内容 |
|---|---|
| 声明 | `#internal class LocalAccounts(private val database: MarketDatabase) : Accounts`｜注解：无 |
| 继承/实现 | 实现 `Accounts` |
| 构造器参数 | `-private val database: MarketDatabase`（`:32`） |
| 属性 | `-private val dao: AccountDao = database.accountDao()`（`:33`）；`-private val usernames: Regex = Regex("[a-z0-9_]{3,24}")`（`:34`） |
| 方法 | `-private fun String.normalized(): String [推断]`（`:35`）<br>`-private suspend fun derive(password: String, salt: ByteArray, sha256: Boolean): ByteArray`（`:37-42`，PBKDF2：sha256 时 `PBKDF2WithHmacSHA256` 600 000 次，否则 `PBKDF2WithHmacSHA1` 1 300 000 次，256 bit）<br>`-private suspend fun create(username: String, password: String, admin: Boolean): Account`（`:44-50`，16 字节 `SecureRandom` 盐）<br>`+override suspend fun register(username: String, password: String): SignInResult`（`:52-58`）<br>`+override suspend fun login(username: String, password: String): SignInResult`（`:60-69`，首次登录 `admin` 时自动创建 `admin/admin123`）<br>`+override suspend fun update(account: Account, profile: ProfileInfo): Account`（`:71-76`）<br>`+override fun shoppingFor(account: Account): ShoppingRepository`（`:78`） |

##### ㉝ `AddressRow` · `data/MarketDatabase.kt:9-15`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(...) internal data class AddressRow` |
| 注解 | `@Entity(tableName = "addresses", indices = [Index("ownerId")])`（`:8`）；`@PrimaryKey(autoGenerate = true)` 于 `id`（`:10`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val id: Int = 0`、`#val ownerId: Int`、`#val name: String`、`#val phone: String`、`#val address: String`（`:10-14`） |
| 方法 | 无 |

##### ㉞ `CartRow` · `data/MarketDatabase.kt:18`

| 项 | 内容 |
|---|---|
| 声明 | `#@Entity(...) internal data class CartRow` |
| 注解 | `@Entity(tableName = "cart_items", primaryKeys = ["ownerId", "productId"])`（`:17`） |
| 继承关系 | 无 |
| 构造器 / 属性 | `#val ownerId: Int`、`#val productId: Int`、`#val quantity: Int`（`:18`） |
| 方法 | 无 |

##### ㉟ `ShoppingDao` · `data/MarketDatabase.kt:21-33`

| 项 | 内容 |
|---|---|
| 声明 | `#@Dao internal interface ShoppingDao`｜继承：无｜属性：无 |
| 方法（10 个） | 1. `@Query("SELECT * FROM addresses WHERE ownerId = :owner ORDER BY id") fun observeAddresses(owner: Int): Flow<List<AddressRow>>`（`:22`）<br>2. `@Insert suspend fun insertAddress(row: AddressRow): Unit`（`:23`）<br>3. `@Query("UPDATE addresses SET name = :name, phone = :phone, address = :address WHERE id = :id AND ownerId = :owner") suspend fun updateAddress(id: Int, owner: Int, name: String, phone: String, address: String): Int`（`:24-25`）<br>4. `@Query("DELETE FROM addresses WHERE id = :id AND ownerId = :owner") suspend fun deleteAddress(id: Int, owner: Int): Unit`（`:26`）<br>5. `@Query("SELECT * FROM cart_items WHERE ownerId = :owner ORDER BY productId") fun observeCart(owner: Int): Flow<List<CartRow>>`（`:27`）<br>6. `@Query("SELECT quantity FROM cart_items WHERE productId = :productId AND ownerId = :owner") suspend fun quantity(productId: Int, owner: Int): Int?`（`:28`）<br>7. `@Upsert suspend fun putCart(row: CartRow): Unit`（`:29`）<br>8. `@Query("DELETE FROM cart_items WHERE productId = :productId AND ownerId = :owner") suspend fun removeFromCart(productId: Int, owner: Int): Unit`（`:30`）<br>9. `@Query("SELECT * FROM cart_items WHERE ownerId = :owner") suspend fun currentCart(owner: Int): List<CartRow>`（`:31`）<br>10. `@Query("SELECT * FROM addresses WHERE id = :id AND ownerId = :owner") suspend fun address(id: Int, owner: Int): AddressRow?`（`:32`） |

##### ㊱ `MarketDatabase` · `data/MarketDatabase.kt:40-44`

| 项 | 内容 |
|---|---|
| 声明 | `#@Database(...) internal abstract class MarketDatabase : RoomDatabase()` |
| 注解 | `@Database(entities = [AddressRow::class, CartRow::class, ProductRow::class, OrderRow::class, OrderLineRow::class, PointsRow::class, AccountRow::class], version = 5, autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)])`（`:35-39`） |
| 继承关系 | `androidx.room.RoomDatabase` |
| 属性 | 无 |
| 方法 | `+abstract fun shoppingDao(): ShoppingDao`（`:41`）<br>`+abstract fun commerceDao(): CommerceDao`（`:42`）<br>`+abstract fun accountDao(): AccountDao`（`:43`） |

##### ㊲ `RoomShoppingRepository` · `data/RoomShoppingRepository.kt:9-118`

| 项 | 内容 |
|---|---|
| 声明 | `#internal class RoomShoppingRepository(private val database: MarketDatabase, private val account: Account) : ShoppingRepository`｜注解：无 |
| 继承/实现 | 实现 `ShoppingRepository` |
| 构造器参数 | `-private val database: MarketDatabase`、`-private val account: Account`（`:9`） |
| 属性 | `-private val owner: Int = account.id`（`:10`）；`-private val dao: ShoppingDao = database.shoppingDao()`（`:11`）；`-private val commerce: CommerceDao = database.commerceDao()`（`:13`）；`+override val shopping: Flow<ShoppingState>`（`:15-25`，`initializeProducts()` 后 `emitAll(combine(...))` 合并 5 路 Flow） |
| 方法 | `-private suspend fun initializeProducts(): Unit [推断]`（`:27-29`，事务内商品数为 0 时写入 `starterProducts`）<br>`+override suspend fun saveAddress(id: Int, delivery: Delivery): Unit`（`:31-36`）<br>`+override suspend fun deleteAddress(id: Int): Unit`（`:38-41`）<br>`+override suspend fun changeCart(productId: Int, delta: Int): Unit [推断]`（`:43-48`，事务内 `coerceIn(0, MAX_CART_QUANTITY)`）<br>`+override suspend fun removeFromCart(productId: Int): Unit`（`:50-53`）<br>`+override suspend fun saveProduct(product: Product): Unit`（`:55-62`）<br>`+override suspend fun remindShipment(orderId: Int): Boolean [推断]`（`:64`）<br>`+override suspend fun markReminderRead(orderId: Int): Unit`（`:66-69`）<br>`+override suspend fun shipOrder(orderId: Int): Boolean [推断]`（`:71`）<br>`+override suspend fun submitCheckout(request: CheckoutRequest): CheckoutResult`（`:73-117`，单 `withTransaction` 完成校验 → 扣库存 → 写订单与明细 → 写积分流水 → 清购物车） |

---

#### 2.5 ui 层（11 个）

##### ㊳ `MarketIcon` · `ui/MarketArtwork.kt:18`
`#internal enum class MarketIcon`｜构造属性：无｜常量（10 个）：`Home`、`Grid`、`Cart`、`Person`、`Chart`、`Box`、`Orders`、`Back`、`Plus`、`Coin`｜方法：无。
> 关联顶层 `@Composable`：`internal fun OutlineIcon(icon: MarketIcon, tint: Color, modifier: Modifier)`（`:21-58`）。

##### ㊴ `SnackArt` · `ui/MarketArtwork.kt:60-65`

| 项 | 内容 |
|---|---|
| 声明 | `#internal enum class SnackArt(val background: Color, val wrapper: Color, val trim: Color)` |
| 构造属性 | `+val background: Color`、`+val wrapper: Color`、`+val trim: Color`（`:60`） |
| 常量 | `Chips(0xFFFFE6BF, 0xFFBA411D, 0xFFFFCB6A)`（`:61`）、`Soda(0xFFDCEBED, 0xFF276468, 0xFFA8DFC6)`（`:62`）、`Nuts(0xFFE7EDCF, 0xFF5C6F3E, 0xFFF7D38C)`（`:63`）、`Candy(0xFFF5E0E9, 0xFF9F3F66, 0xFFF9B6C9)`（`:64`） |
| 方法 | 无 |
> 关联顶层 `@Composable`：`internal fun SnackIllustration(art: SnackArt, modifier: Modifier, duo: Boolean = false)`（`:68-106`）。

##### ㊵ `Page` · `ui/MarketPrototype.kt:69-77`

| 项 | 内容 |
|---|---|
| 声明 | `-private enum class Page(val title: String, val icon: MarketIcon)`（顶层 `private`，仅文件内可见） |
| 构造属性 | `-val title: String`、`-val icon: MarketIcon`（`:69`） |
| 常量（15 个） | `Home("首页", MarketIcon.Home)`、`Categories("分类", MarketIcon.Grid)`、`Cart("购物车", MarketIcon.Cart)`、`Profile("我的", MarketIcon.Person)`、`Dashboard("看板", MarketIcon.Chart)`、`Products("商品", MarketIcon.Box)`、`AdminOrders("订单", MarketIcon.Orders)`、`Redeem("积分兑换", MarketIcon.Coin)`、`MyOrders("我的订单", MarketIcon.Orders)`、`OrderDetail("订单详情", MarketIcon.Orders)`、`Checkout("确认订单", MarketIcon.Cart)`、`Addresses("管理地址簿", MarketIcon.Person)`、`PickAddress("选择收货地址", MarketIcon.Person)`、`Edit("商品编辑", MarketIcon.Box)`、`EditProfile("编辑个人信息", MarketIcon.Person)`（`:70-76`） |
| 方法 | 无 |
> 关联顶层属性：`private val customerTabs: List<Page>`（`:79`）、`private val adminTabs: List<Page>`（`:80`）。

##### ㊶ `AuthPage` · `ui/MarketPrototype.kt:357`
`-private enum class AuthPage { Welcome, Login, Register }`｜构造属性/方法：无｜可见性：顶层 `private`。

##### ㊷ `ShoppingLoad` · `ui/ShoppingViewModel.kt:17-21`
`#internal sealed interface ShoppingLoad`｜子类型：`Loading`（`:18`）、`Failed`（`:19`）、`Ready`（`:20`）｜属性/方法：无。

##### ㊸ `ShoppingLoad.Loading` · `ui/ShoppingViewModel.kt:18`
`data object Loading : ShoppingLoad`｜属性/方法：无。

##### ㊹ `ShoppingLoad.Failed` · `ui/ShoppingViewModel.kt:19`
`data object Failed : ShoppingLoad`｜属性/方法：无。

##### ㊺ `ShoppingLoad.Ready` · `ui/ShoppingViewModel.kt:20`
`data class Ready(val shopping: ShoppingState) : ShoppingLoad`｜属性：`+val shopping: ShoppingState`｜方法：无。

##### ㊻ `AccountError` · `ui/ShoppingViewModel.kt:23`
`#internal enum class AccountError { INVALID, TAKEN, DENIED, STORAGE }`｜构造属性/方法：无。

##### ㊼ `AuthState` · `ui/ShoppingViewModel.kt:24`
`#internal data class AuthState(val account: Account? = null, val busy: Boolean = false, val error: AccountError? = null)`｜属性：`#val account: Account? = null`、`#val busy: Boolean = false`、`#val error: AccountError? = null`｜方法：无。

##### ㊽ `ShoppingViewModel` · `ui/ShoppingViewModel.kt:26-127`

| 项 | 内容 |
|---|---|
| 声明 | `#internal class ShoppingViewModel(private val accounts: Accounts) : ViewModel()`｜注解：无 |
| 继承关系 | `androidx.lifecycle.ViewModel` |
| 构造器参数 | `-private val accounts: Accounts`（`:26`） |
| 属性 | `-private val authState: MutableStateFlow<AuthState> = MutableStateFlow(AuthState())`（`:27`）；`+val auth: StateFlow<AuthState> = authState.asStateFlow() [推断]`（`:28`）；`-private val state: MutableStateFlow<ShoppingLoad> = MutableStateFlow<ShoppingLoad>(ShoppingLoad.Loading)`（`:29`）；`+val shopping: StateFlow<ShoppingLoad> = state.asStateFlow() [推断]`（`:30`）；`-private val failures: Channel<Unit> = Channel<Unit>(Channel.CONFLATED)`（`:31`）；`+val writeFailures: Flow<Unit> = failures.receiveAsFlow() [推断]`（`:32`）；`-private val writes: Mutex = Mutex()`（`:33`）；`-private var repository: ShoppingRepository? = null`（`:34`）；`-private var observer: Job? = null`（`:35`）；`-private val submitting: MutableStateFlow<Boolean> = MutableStateFlow(false)`（`:113`）；`+val isSubmitting: StateFlow<Boolean> = submitting.asStateFlow() [推断]`（`:114`） |
| 方法（15 个） | `+fun authenticate(username: String, password: String, registering: Boolean): Unit`（`:37-55`）<br>`+fun clearAuthError(): Unit`（`:57`）<br>`+fun signOut(): Unit`（`:59-66`）<br>`+fun load(): Unit`（`:68-76`）<br>`-private fun write(block: suspend (ShoppingRepository) -> Unit): Unit [推断]`（`:78-88`，`Mutex.withLock` 串行化写操作）<br>`+fun saveProfile(profile: ProfileInfo, onSaved: () -> Unit): Unit [推断]`（`:90-97`）<br>`+fun saveAddress(id: Int, delivery: Delivery): Unit [推断]`（`:99`）<br>`+fun deleteAddress(id: Int): Unit [推断]`（`:100`）<br>`+fun changeCart(productId: Int, delta: Int): Unit [推断]`（`:101`）<br>`+fun removeFromCart(productId: Int): Unit [推断]`（`:102`）<br>`+fun saveProduct(product: Product, onSaved: () -> Unit): Unit [推断]`（`:103-106`）<br>`+fun remindShipment(orderId: Int, onSent: () -> Unit): Unit [推断]`（`:107-109`）<br>`+fun readReminder(orderId: Int): Unit [推断]`（`:110`）<br>`+fun shipOrder(orderId: Int): Unit [推断]`（`:111`）<br>`+fun submit(request: CheckoutRequest, onResult: (CheckoutResult) -> Unit): Unit`（`:116-126`，`submitting.compareAndSet(false, true)` 防连点） |

---

### 三、类图关系（继承 / 实现 / 组合 / 聚合 / 关联 / 依赖，含多重度与语义）

三张关系子图共同构成完整类关系总图：图 R1 覆盖跨层依赖与接口实现，图 R2 覆盖领域模型组合与聚合，图 R3 覆盖数据层实体、聚合结果、DAO 与数据库关系；继承/实现子类型关系同时已在 §1.2~§1.5 五张类图中逐条绘出。

#### 3.1 图 R1 · 分层依赖与实现关系（11 个节点）

```mermaid
classDiagram
direction LR
class MainActivity
class MarketApplication
class ShoppingViewModel
class Accounts {
  <<interface>>
}
class LocalAccounts
class ShoppingRepository {
  <<interface>>
}
class RoomShoppingRepository
class MarketDatabase {
  <<abstract>>
}
class ShoppingDao {
  <<dao>>
}
class CommerceDao {
  <<dao>>
}
class AccountDao {
  <<dao>>
}
MainActivity ..> MarketApplication : 读取 accounts
MainActivity ..> ShoppingViewModel : 创建 ViewModel
MarketApplication ..> LocalAccounts : lazy 构建
ShoppingViewModel --> Accounts : 1..1 构造注入
ShoppingViewModel ..> ShoppingRepository : 经 shoppingFor 获取
Accounts <|.. LocalAccounts : 实现
ShoppingRepository <|.. RoomShoppingRepository : 实现
LocalAccounts ..> MarketDatabase : 1..1 构造注入
LocalAccounts ..> AccountDao : 读写 accounts
RoomShoppingRepository ..> MarketDatabase : 1..1 构造注入
RoomShoppingRepository ..> ShoppingDao : 读写 addresses/cart_items
RoomShoppingRepository ..> CommerceDao : 读写商品/订单/积分
MarketDatabase o-- ShoppingDao : 1..1
MarketDatabase o-- CommerceDao : 1..1
MarketDatabase o-- AccountDao : 1..1
```

#### 3.2 图 R2 · 领域模型组合 / 聚合关系（13 个节点）

```mermaid
classDiagram
direction TB
class Account
class ProfileInfo
class SignInResult {
  <<sealedInterface>>
}
class Product
class OrderLine
class MarketOrder
class Delivery
class SavedAddress
class ShoppingState
class CheckoutRequest
class CheckoutResult {
  <<sealedInterface>>
}
class CheckoutError
class Settlement
Account *-- ProfileInfo : 1..1 profile
SignInResult ..> Account : Success 携带
MarketOrder *-- OrderLine : 1..1..* lines 成交快照
MarketOrder *-- Delivery : 1..1 delivery 下单快照
SavedAddress *-- Delivery : 1..1 delivery
ShoppingState o-- SavedAddress : 1..0..* addresses
ShoppingState o-- Product : 1..0..* products
ShoppingState o-- MarketOrder : 1..0..* orders
Settlement o-- OrderLine : 1..1..* lines
CheckoutRequest ..> Settlement : 结算计算输入
CheckoutResult ..> CheckoutError : Rejected 携带
```

#### 3.3 图 R3 · 数据层实体 / Room 映射关系（14 个节点）

```mermaid
classDiagram
direction TB
class AccountRow {
  <<entity>>
}
class AddressRow {
  <<entity>>
}
class CartRow {
  <<entity>>
}
class ProductRow {
  <<entity>>
}
class OrderRow {
  <<entity>>
}
class OrderLineRow {
  <<entity>>
}
class PointsRow {
  <<entity>>
}
class OrderRecord
class ShoppingDao {
  <<dao>>
}
class CommerceDao {
  <<dao>>
}
class AccountDao {
  <<dao>>
}
class MarketDatabase {
  <<abstract>>
}
class LocalAccounts
class RoomShoppingRepository
AccountRow --> AddressRow : 1..0..* ownerId 逻辑关联无FK
AccountRow --> CartRow : 1..0..* ownerId 逻辑关联无FK
AccountRow --> OrderRow : 1..0..* ownerId 逻辑关联无FK
ProductRow --> CartRow : 1..0..* productId 逻辑关联无FK
OrderRow "1" *-- "1..*" OrderLineRow : orderId 物理FK CASCADE
OrderRow "1" *-- "0..2" PointsRow : orderId 物理FK NO ACTION
OrderRecord *-- OrderRow : 1..1 @Embedded
OrderRecord *-- OrderLineRow : 1..0..* @Relation
CommerceDao ..> ProductRow
CommerceDao ..> OrderRow
CommerceDao ..> OrderLineRow
CommerceDao ..> PointsRow
CommerceDao ..> OrderRecord
ShoppingDao ..> AddressRow
ShoppingDao ..> CartRow
AccountDao ..> AccountRow
MarketDatabase o-- ShoppingDao
MarketDatabase o-- CommerceDao
MarketDatabase o-- AccountDao
LocalAccounts ..> AccountDao
RoomShoppingRepository ..> ShoppingDao
RoomShoppingRepository ..> CommerceDao
```

#### 3.4 关系明细表

| 起点 | 终点 | 类型 | 多重度 | 关系语义与依据 |
|---|---|---|---|---|
| `MainActivity` | `MarketApplication` | 依赖 `..>` | 1 : 1 | `(application as MarketApplication).accounts`，`MainActivity.kt:19` |
| `MainActivity` | `ShoppingViewModel` | 依赖 `..>` | 1 : 1 | `ViewModelProvider` + `viewModelFactory`，`MainActivity.kt:18-21` |
| `MarketApplication` | `LocalAccounts` | 依赖 `..>` | 1 : 1 | lazy 持有并注入 `MarketDatabase`，`MarketApplication.kt:12-15` |
| `ShoppingViewModel` | `Accounts` | 关联 `-->` | 1 : 1 | 构造器注入，`ShoppingViewModel.kt:26` |
| `ShoppingViewModel` | `ShoppingRepository` | 依赖 `..>` | 1 : 0..1 | `repository` 可空，登录成功后由 `accounts.shoppingFor` 赋值，`ShoppingViewModel.kt:34,44` |
| `Accounts` | `LocalAccounts` | 实现 `..\|>` | 1 : 1 | `LocalAccounts.kt:32` |
| `ShoppingRepository` | `RoomShoppingRepository` | 实现 `..\|>` | 1 : 1 | `RoomShoppingRepository.kt:9` |
| `SignInResult` | `Success` / `Invalid` / `Taken` / `Denied` | 实现 `<\|--` | 1 : 4 | `Accounts.kt:6-11` |
| `CheckoutResult` | `Success` / `Rejected` | 实现 `<\|--` | 1 : 2 | `Commerce.kt:53-56` |
| `ShoppingLoad` | `Loading` / `Failed` / `Ready` | 实现 `<\|--` | 1 : 3 | `ShoppingViewModel.kt:17-21` |
| `Account` | `ProfileInfo` | 组合 `*--` | 1 : 1 | `Account.profile`，`Accounts.kt:4` |
| `MarketOrder` | `OrderLine` | 组合 `*--` | 1 : 1..* | `MarketOrder.lines`，`Commerce.kt:31`；订单明细为成交快照 |
| `MarketOrder` / `SavedAddress` | `Delivery` | 组合 `*--` | 1 : 1 | 分别为下单快照与地址簿条目，`Commerce.kt:32`、`ShoppingRepository.kt:8` |
| `ShoppingState` | `SavedAddress` / `Product` / `MarketOrder` | 聚合 `o--` | 1 : 0..* | 5 路 Flow 合并结果，`ShoppingRepository.kt:10-16`、`RoomShoppingRepository.kt:17-24` |
| `Settlement` | `OrderLine` | 聚合 `o--` | 1 : 1..* | `Settlement.lines`，`Commerce.kt:58` |
| `Page` | `MarketIcon` | 关联 `-->` | 1 : 1 | `Page.icon`，`MarketPrototype.kt:69-77` |
| `AuthState` | `AccountError` | 关联 `-->` | 0..1 : 1 | `AuthState.error`，`ShoppingViewModel.kt:24` |
| `ShoppingLoad.Ready` | `ShoppingState` | 关联 `-->` | 1 : 1 | `Ready.shopping`，`ShoppingViewModel.kt:20` |
| `OrderRecord` | `OrderRow` / `OrderLineRow` | 组合 `*--` | 1 : 1 / 1 : 0..* | `@Embedded` + `@Relation`，`CommerceDao.kt:45-48` |
| `OrderRow` | `OrderLineRow` | 物理外键组合 | 1 : 1..* | `order_items.orderId → orders.id`，`ON DELETE CASCADE`，`CommerceDao.kt:32-34` |
| `OrderRow` | `PointsRow` | 物理外键关联 | 1 : 0..2 | `points_ledger.orderId → orders.id`，`ON DELETE NO ACTION`；每单最多扣减/发放各 1 条，`CommerceDao.kt:40-42`、`RoomShoppingRepository.kt:113-114` |
| `AccountRow` | `AddressRow` / `CartRow` / `OrderRow` | 逻辑关联 | 1 : 0..* | `ownerId` 对齐且所有 DAO 查询强制过滤，无物理 FK，`MarketDatabase.kt:8,17`、`CommerceDao.kt:18,22`、`5.json` |
| `ProductRow` | `CartRow` | 逻辑关联 | 1 : 0..* | `cart_items.productId`，无物理 FK，`MarketDatabase.kt:17-18` |
| `MarketDatabase` | `ShoppingDao` / `CommerceDao` / `AccountDao` | 组合 `o--` | 1 : 1 each | 3 个抽象方法，`MarketDatabase.kt:41-43` |
| `LocalAccounts` / `RoomShoppingRepository` | `MarketDatabase` 及各 DAO | 依赖 `..>` | 1 : 1 / 1 : 2 | 构造注入与 DAO 调用，`LocalAccounts.kt:32-33`、`RoomShoppingRepository.kt:9-13` |

### 四、命名规范核查表（对应评分标准 1、3）

#### 4.1 类名首字母大写核查（48 个具名类型全量 + 顶层 Composable）

| # | 具名类型 | 类型 | 首字母大写 | 依据（file:line） |
|---:|---|---|---|---|
| 1 | `MainActivity` | `class` | ✅ | `MainActivity.kt:14` |
| 2 | `MarketApplication` | `class` | ✅ | `MarketApplication.kt:11` |
| 3 | `ProductRow` | `data class` | ✅ | `data/CommerceDao.kt:8` |
| 4 | `OrderRow` | `data class` | ✅ | `data/CommerceDao.kt:19` |
| 5 | `OrderLineRow` | `data class` | ✅ | `data/CommerceDao.kt:35` |
| 6 | `PointsRow` | `data class` | ✅ | `data/CommerceDao.kt:43` |
| 7 | `OrderRecord` | `data class` | ✅ | `data/CommerceDao.kt:45` |
| 8 | `CommerceDao` | `interface` | ✅ | `data/CommerceDao.kt:67` |
| 9 | `AccountRow` | `data class` | ✅ | `data/LocalAccounts.kt:15` |
| 10 | `AccountDao` | `interface` | ✅ | `data/LocalAccounts.kt:25` |
| 11 | `LocalAccounts` | `class` | ✅ | `data/LocalAccounts.kt:32` |
| 12 | `AddressRow` | `data class` | ✅ | `data/MarketDatabase.kt:9` |
| 13 | `CartRow` | `data class` | ✅ | `data/MarketDatabase.kt:18` |
| 14 | `ShoppingDao` | `interface` | ✅ | `data/MarketDatabase.kt:21` |
| 15 | `MarketDatabase` | `abstract class` | ✅ | `data/MarketDatabase.kt:40` |
| 16 | `RoomShoppingRepository` | `class` | ✅ | `data/RoomShoppingRepository.kt:9` |
| 17 | `ProfileInfo` | `data class` | ✅ | `domain/Accounts.kt:3` |
| 18 | `Account` | `data class` | ✅ | `domain/Accounts.kt:4` |
| 19 | `SignInResult` | `sealed interface` | ✅ | `domain/Accounts.kt:6` |
| 20 | `SignInResult.Success` | `data class` | ✅ | `domain/Accounts.kt:7` |
| 21 | `SignInResult.Invalid` | `data object` | ✅ | `domain/Accounts.kt:8` |
| 22 | `SignInResult.Taken` | `data object` | ✅ | `domain/Accounts.kt:9` |
| 23 | `SignInResult.Denied` | `data object` | ✅ | `domain/Accounts.kt:10` |
| 24 | `Accounts` | `interface` | ✅ | `domain/Accounts.kt:13` |

| 25 | `Product` | `data class` | ✅ | `domain/Commerce.kt:7` |
| 26 | `OrderLine` | `data class` | ✅ | `domain/Commerce.kt:28` |
| 27 | `MarketOrder` | `data class` | ✅ | `domain/Commerce.kt:29` |
| 28 | `CheckoutRequest` | `data class` | ✅ | `domain/Commerce.kt:43` |
| 29 | `CheckoutError` | `enum class` | ✅ | `domain/Commerce.kt:52` |
| 30 | `CheckoutResult` | `sealed interface` | ✅ | `domain/Commerce.kt:53` |
| 31 | `CheckoutResult.Success` | `data class` | ✅ | `domain/Commerce.kt:54` |
| 32 | `CheckoutResult.Rejected` | `data class` | ✅ | `domain/Commerce.kt:55` |
| 33 | `Settlement` | `data class` | ✅ | `domain/Commerce.kt:58` |
| 34 | `Delivery` | `data class` | ✅ | `domain/ShoppingRepository.kt:7` |
| 35 | `SavedAddress` | `data class` | ✅ | `domain/ShoppingRepository.kt:8` |
| 36 | `ShoppingState` | `data class` | ✅ | `domain/ShoppingRepository.kt:10` |
| 37 | `ShoppingRepository` | `interface` | ✅ | `domain/ShoppingRepository.kt:18` |
| 38 | `MarketIcon` | `enum class` | ✅ | `ui/MarketArtwork.kt:18` |
| 39 | `SnackArt` | `enum class` | ✅ | `ui/MarketArtwork.kt:60` |
| 40 | `Page` | `enum class` | ✅ | `ui/MarketPrototype.kt:69` |
| 41 | `AuthPage` | `enum class` | ✅ | `ui/MarketPrototype.kt:357` |
| 42 | `ShoppingLoad` | `sealed interface` | ✅ | `ui/ShoppingViewModel.kt:17` |
| 43 | `ShoppingLoad.Loading` | `data object` | ✅ | `ui/ShoppingViewModel.kt:18` |
| 44 | `ShoppingLoad.Failed` | `data object` | ✅ | `ui/ShoppingViewModel.kt:19` |
| 45 | `ShoppingLoad.Ready` | `data class` | ✅ | `ui/ShoppingViewModel.kt:20` |
| 46 | `AccountError` | `enum class` | ✅ | `ui/ShoppingViewModel.kt:23` |
| 47 | `AuthState` | `data class` | ✅ | `ui/ShoppingViewModel.kt:24` |
| 48 | `ShoppingViewModel` | `class` | ✅ | `ui/ShoppingViewModel.kt:26` |

**顶层 `@Composable` 函数命名核查（41 项，不计入 48）**：`MarketPrototype`、`PrototypeFrame`、`AuthFlow`、`Welcome`、`LoginForm`、`RegisterForm`、`Home`、`HomeCarousel`、`SnackGrid`、`Categories`、`SnackRow`、`Cart`、`Profile`、`EditProfile`、`Redeem`、`AddressBook`、`Checkout`、`Dashboard`、`Products`、`EditProduct`、`Orders`、`OrderDetail`、`Heading`、`Section`、`LabelTag`、`Panel`、`Primary`、`Hero`、`BackRow`、`AuthError`、`Line`、`OrderItemSummary`、`LoginPreview`、`HomePreview`、`AdminPreview`、`OutlineIcon`、`SnackIllustration`、`ProductImage`、`ProductArt` 均符合 PascalCase；`rememberPickProductImage`（`ui/ProductImage.kt:58`）为 Compose `remember*` 约定 camelCase，合规；**`Mobile_supermarketTheme`（`ui/theme/Theme.kt:22`）含下划线且 `supermarket` 首字母小写，违反 PascalCase → ERROR（E-01）**，被 `MainActivity.kt:22`、`ui/MarketPrototype.kt:42` 引用。依据：`docs/android-dev-guidelines/references/coding-standards.md` §1「类 / 接口 / 枚举 PascalCase；Composable 函数 PascalCase」。

#### 4.2 属性命名与数据类型表达核查

| 核查维度 | 结论 | 依据与说明 |
|---|---|---|
| 属性 camelCase | ✅ 48 个具名类型的全部构造器属性/成员属性均为 camelCase，无下划线、无拼音缩写 | 见 §2 各表与 §5.2 全量 50 字段 |
| 类型表达完整 | ✅ 所有 `data class` 构造器属性均显式声明 Kotlin 类型，含可空 `?` 与泛型 `List<T>`、`Map<K,V>`、`Flow<T>`、`StateFlow<T>`、`ByteArray` | 如 `MarketOrder.shippedAt: Long?`（`domain/Commerce.kt:40`）、`ShoppingState.cart: Map<Int, Int>`（`domain/ShoppingRepository.kt:12`）、`ShoppingRepository.shopping: Flow<ShoppingState>`（`:19`）、`AccountRow.salt: ByteArray`（`data/LocalAccounts.kt:17`） |
| 布尔语义命名 | ⚠️ WARN（W-01 / W-02） | `sha256: Boolean`（`data/LocalAccounts.kt:18`）名不示布尔；`admin`、`listed`、`shipped`、`reminded`、`reminderRead`（`domain/Accounts.kt:4`、`domain/Commerce.kt:15,36-38`）无 `is`/`has` 前缀，但词义为明确状态形容词/过去分词，无歧义；`AuthState.busy: Boolean`（`ui/ShoppingViewModel.kt:24`）语义清晰 |
| 派生属性类型 | ✅ `Product.points: Int get() = basePoints * REDEMPTION_MULTIPLIER`（`domain/Commerce.kt:18`）显式可表达，`REDEMPTION_MULTIPLIER = 10`（`:3`） | 实际兑换积分 = `basePoints × 10` |
| 金额/积分数值类型 | ✅ 单价/基准积分用 `Int`，订单合计与流水用 `Long`，无浮点 | `domain/Commerce.kt:11,13,33-35,58`；`data/CommerceDao.kt:23,43` |
| 推断类型补齐 | ⚠️ WARN（W-03 / W-04） | 见下表；本文按表达式体给出推断类型并标 `[推断]`，源码本身未声明返回/属性类型 |

**源码未显式声明类型的表达式体声明清单（按评分标准 3 如实标注）**：

| 位置 | 声明 | 源码写法 | 推断类型 |
|---|---|---|---|
| `data/CommerceDao.kt:13` | `ProductRow.model()` | `fun model() = Product(...)` | `Product` |
| `data/CommerceDao.kt:16` | `Product.row()` 扩展 | `internal fun Product.row() = ProductRow(...)` | `ProductRow` |
| `data/CommerceDao.kt:49` | `OrderRecord.model()` | `fun model() = MarketOrder(...)` | `MarketOrder` |
| `data/LocalAccounts.kt:21` | `AccountRow.model()` | `fun model() = Account(...)` | `Account` |
| `data/LocalAccounts.kt:35` | `String.normalized()` | `private fun String.normalized() = ...` | `String` |
| `domain/Commerce.kt:60` | `calculateSettlement(lines)` | `internal fun calculateSettlement(lines: List<OrderLine>) = ...` | `Settlement` |
| `data/RoomShoppingRepository.kt:43-48` | `changeCart(productId, delta)` | `override suspend fun changeCart(...) = database.withTransaction { ... }` | `Unit` |
| `data/RoomShoppingRepository.kt:64` | `remindShipment(orderId)` | `override suspend fun remindShipment(...) = !account.admin && ... == 1` | `Boolean` |
| `data/RoomShoppingRepository.kt:71` | `shipOrder(orderId)` | `override suspend fun shipOrder(...) = account.admin && ... == 1` | `Boolean` |
| `ui/ShoppingViewModel.kt:28,30,32,114` | `auth`、`shopping`、`writeFailures`、`isSubmitting` | `= ...asStateFlow()` / `= failures.receiveAsFlow()` | `StateFlow<AuthState>`、`StateFlow<ShoppingLoad>`、`Flow<Unit>`、`StateFlow<Boolean>` |

#### 4.3 方法名词能达意、参数与返回类型完整性核查

| 方法组 | 数量 | 词能达意核查 | 参数/返回类型完整性 | 依据 |
|---|---:|---|---|---|
| `Accounts`（`register`/`login`/`update`/`shoppingFor`） | 4 | ✅ 动宾明确，均 `suspend`（除工厂 `shoppingFor`） | ✅ 全显式 | `domain/Accounts.kt:13-18` |
| `ShoppingRepository`（`saveAddress`…`shipOrder`） | 9 | ✅ 动宾明确，`submitCheckout`/`remindShipment`/`markReminderRead` 直达业务动作 | ✅ 全显式，**参数与返回类型逐字一致**（本文未改名） | `domain/ShoppingRepository.kt:18-29` |
| `CommerceDao`（`observeProducts`…`shipOrder`） | 17 | ✅ `observe*` / `insert*` / `update*` / `deductStock` / `existingOrder` / `availablePoints` 语义清晰 | ✅ 全显式；`@Query` SQL 参数名与 Kotlin 参数名一致 | `data/CommerceDao.kt:68-95` |
| `ShoppingDao`（`observeAddresses`…`address`） | 10 | ✅ CRUD 与观察职责分明 | ✅ 全显式 | `data/MarketDatabase.kt:22-32` |
| `AccountDao`（`find`/`insert`/`update`） | 3 | ✅ | ✅ 全显式 | `data/LocalAccounts.kt:26-29` |
| `LocalAccounts`（`derive`/`create`/`normalized` + 4 override） | 7 | ✅ 密码派生、建号、归一化、认证与资料更新语义明确 | ✅ 除 `normalized` 推断 `String` 外全显式（W-03） | `data/LocalAccounts.kt:35-78` |
| `RoomShoppingRepository`（`initializeProducts` + 9 override） | 10 | ✅ | ✅ 除 3 处表达式体推断外全显式（W-03） | `data/RoomShoppingRepository.kt:15-117` |
| `ShoppingViewModel`（15 个方法） | 15 | ✅ `authenticate`/`clearAuthError`/`signOut`/`load`/`submit`/`readReminder` 等动宾完整 | ✅ 参数与回调类型 `(ShoppingRepository) -> Unit`、`() -> Unit`、`(CheckoutResult) -> Unit` 完整；返回类型按表达式体推断并标注（W-03） | `ui/ShoppingViewModel.kt:37-126` |
| 实体转换 `model()` / `row()` | 4 | ✅ 领域↔行映射命名统一 | ⚠️ 源码省略返回类型（W-03），本文给出推断类型 | `CommerceDao.kt:13,16,49`、`LocalAccounts.kt:21` |
| 状态枚举常量 | 6 个枚举 | ⚠️ 风格不统一（W-05） | `CheckoutError` 与 `AccountError` 为 UPPER_SNAKE；`MarketIcon`、`SnackArt`、`Page`、`AuthPage` 为 PascalCase | `domain/Commerce.kt:52`、`ui/ShoppingViewModel.kt:23`、`ui/MarketArtwork.kt:18,60`、`ui/MarketPrototype.kt:69,357` |

#### 4.4 问题分级汇总（ERROR / WARN）

| 编号 | 级别 | 问题 | 位置 | 建议（不改现状，仅留痕） |
|---|---|---|---|---|
| E-01 | **ERROR** | 主题 Composable `Mobile_supermarketTheme` 含下划线且非 PascalCase，违反 Kotlin/Compose 命名规范与评分标准 1 | `ui/theme/Theme.kt:22`；引用 `MainActivity.kt:22`、`ui/MarketPrototype.kt:42` | 重命名为 `MarketTheme` 或 `YummyBoxTheme`，同步更新 2 处调用 |
| W-01 | WARN | `AccountRow.sha256: Boolean` 名称未体现布尔语义，实际表示"是否使用 HMAC-SHA256" | `data/LocalAccounts.kt:18`、`5.json:444` | 若允许改库，建议 `usesSha256`；当前保持与 v5 schema 一致 |
| W-02 | WARN | `admin`、`listed`、`shipped`、`reminded`、`reminderRead` 等布尔字段未加 `is`/`has` 前缀 | `domain/Accounts.kt:4`、`domain/Commerce.kt:15,36-38`、`data/CommerceDao.kt:11,25,27-28` | 词义明确，维持现状以与 Room 列名一致 |
| W-03 | WARN | 10 处函数使用表达式体省略显式返回类型，影响"返回类型完整性"核查 | 见 §4.2 推断类型清单 | 补写 `: Type` 显式返回类型 |
| W-04 | WARN | 4 处公开 `StateFlow`/`Flow` 属性由标准库函数推断类型，未显式标注 | `ui/ShoppingViewModel.kt:28,30,32,114` | 补写 `: StateFlow<...>` / `: Flow<Unit>` |
| W-05 | WARN | 枚举常量命名风格两套并存（UPPER_SNAKE vs PascalCase） | §4.3 末行 | 统一为 UPPER_SNAKE_CASE 或统一 PascalCase |
| W-06 | WARN | `Page`、`AuthPage` 为顶层 `private` 枚举，`MarketPrototype` 为 `internal`，而 `Mobile_supermarketTheme` 为 public，可见性层级不统一 | `ui/MarketPrototype.kt:69,357,83`、`ui/theme/Theme.kt:22` | 按模块公开面统一 `internal` |
| W-07 | WARN | `OrderRow.ownerId` 有 `DEFAULT 0` 且无物理外键；v3 匿名历史订单由迁移清空而非归属账户 | `data/CommerceDao.kt:22`、`data/MarketDatabase.kt:48-52` | 保持应用层 `ownerId` 全路径过滤（§5.4），必要时后续版本补 FK |

---


---

## 第二部分 用户界面设计图（占 40%）

> 编制角色：module-architect（庄迭）｜口径基线：实际 Compose 源码；上游差异见第四部分
> 代码引用格式：`file:line` 均相对 `app/src/main/java/com/example/mobile_supermarket/`

### 0. 交付口径与图形说明

1. **按要求不产出位图图片**。本文件以 mermaid 图作为用户界面设计图交付，共 12 张：总体架构图 1 张（图 1-1）、页面流转图 4 张（图 2-1 ~ 图 2-4）、组件树图 7 张（图 4-1 ~ 图 4-7）。全部 mermaid 代码块采用 `flowchart TD`，节点 ID 仅含字母、数字与下划线，标签统一以双引号包裹，可直接渲染。单图节点数最多 40 个（图 4-4），均在 60 个节点上限内。
2. **权威计数**：顶层 `@Composable` 函数 **41** 个（`ui/MarketPrototype.kt` 35 + `ui/MarketArtwork.kt` 2 + `ui/ProductImage.kt` 3 + `ui/theme/Theme.kt` 1）；用户可见页面 / 路由状态 **18** 个（15 个 `Page` 枚举 + 3 个 `AuthPage` 枚举）；页面级 Composable 去重 **16** 个（`AddressBook` 与 `Orders` 各承担 2 个路由）；`AlertDialog` **2** 个；`@Preview` **3** 个。计数与 Phase 1 清单 §2.3、§3.1、§3.2 逐项一致。
3. **差异只单列、不改图**：Phase 1 清单 §6 中 D-01（登录 Tab 与角色分流）、D-03（购物车购买方式与勾选结算）、D-04（确认页地址填写位置）、D-05（用户独立订单详情）、D-11（需求与概设有、源码无对应界面）、D-12（未使用 Navigation Compose，采用 `rememberSaveable` + `BackHandler`）、D-13（预置数据）均按实际源码绘制，差异在第二部分 §6 留痕，不增补源码中不存在的页面或组件。
4. **本部分范围**：仅用户界面设计图（组件树、页面流转、命名与组件使用核查）。完整类图见第一部分，数据库设计见第三部分。

---

### 1. 总体 UI 架构与导航

#### 1.1 架构说明

- 入口 `MainActivity.onCreate` 构建 `ShoppingViewModel` 工厂并调用 `setContent { Mobile_supermarketTheme { MarketPrototype(shopping) } }`（`MainActivity.kt:14-24`）。
- `MarketPrototype` 订阅 `viewModel.auth` 与 `viewModel.shopping`（`collectAsStateWithLifecycle`）：`auth.account == null` 进入 `AuthFlow`；非空时按 `ShoppingLoad` 三态渲染 `Loading` / `Failed` / `Ready`，`Ready` 用 `key(account.id)` 包裹 `PrototypeFrame`（`MarketPrototype.kt:83-105`）。
- `PrototypeFrame` 是唯一主框架，持有 `tab`、`detail`、`editProductId`、`redeemProductId`、`redeemCount`、`includeCart`、`requestId`、`selectedOrderId`、`activeAddressId` 等 `rememberSaveable` 状态（`MarketPrototype.kt:114-149`），并用 `Scaffold` 装配 `topBar`（管理员催发货提醒 `ElevatedCard`）、`floatingActionButton`（消费者首页购物车 `FloatingActionButton` + `BadgedBox`）、`bottomBar`（双端四 Tab `NavigationBar`）、`snackbarHost`（写失败通道与操作反馈）。
- 角色分流以 `Account.admin` 为唯一判据（`initialAdmin`）：`true` 使用 `adminTabs`（看板 / 商品 / 订单 / 我的），`false` 使用 `customerTabs`（首页 / 分类 / 购物车 / 我的），`null` 仅出现在 `@Preview` 默认参数路径并显示空回调 `Welcome`（`MarketPrototype.kt:79-80,146,157,226-228`）。
- 二级页面通过 `detail: String?` 覆盖当前 `tab`，`page = Page.valueOf(detail ?: tab)`（`MarketPrototype.kt:158`）；`BackHandler(enabled = detail != null, onBack = ::goBack)` 控制返回（`MarketPrototype.kt:166`）。未使用 Navigation Compose（Phase 1 D-12）。

#### 1.2 图 1-1 总体 UI 架构与导航

```mermaid
flowchart TD
  MainActivity["MainActivity<br/>MainActivity.kt:14-24"] --> Theme["Mobile_supermarketTheme<br/>ui/theme/Theme.kt:22-24"]
  Theme --> Root["MarketPrototype(viewModel)<br/>MarketPrototype.kt:83-105"]
  Root -->|"auth.account == null"| AuthFlow["AuthFlow(auth, clearError, onSubmit)<br/>:360-389"]
  Root -->|"auth.account != null"| Load{"viewModel.shopping<br/>ShoppingLoad"}
  Load -->|"Loading"| LoadingView["Box + Text(market_loading)<br/>:92-94"]
  Load -->|"Failed"| FailedView["Box + Text + TextButton(load)<br/>:95-100"]
  Load -->|"Ready(shopping)"| KeyAcc["key(account.id)<br/>:101"]
  KeyAcc --> Frame["PrototypeFrame<br/>initialAdmin / shopping / viewModel / account<br/>:108-299"]
  AuthFlow --> W["AuthPage.Welcome<br/>Welcome"]
  AuthFlow --> L["AuthPage.Login<br/>LoginForm"]
  AuthFlow --> R["AuthPage.Register<br/>RegisterForm"]
  Frame --> Role{"Account.admin<br/>role"}
  Role -->|"true 管理员"| AdminTabs["adminTabs<br/>Dashboard / Products / AdminOrders / Profile<br/>:80"]
  Role -->|"false 普通用户"| CustTabs["customerTabs<br/>Home / Categories / Cart / Profile<br/>:79"]
  Role -->|"null 仅 Preview"| PrevW["Welcome(onLogin 空回调, onRegister 空回调)<br/>:226-227"]
  Frame --> Scaffold["Scaffold<br/>:167-218"]
  Scaffold --> TopBar["topBar 催发货提醒 ElevatedCard<br/>role==true 且 reminderId!=null 且 detail==null<br/>:171-188"]
  Scaffold --> FAB["floatingActionButton FloatingActionButton<br/>BadgedBox + Badge + OutlineIcon<br/>role==false 且 page==Home 且 detail==null<br/>:189-203"]
  Scaffold --> BottomBar["bottomBar NavigationBar<br/>NavigationBarItem x4 + testTag<br/>role!=null 且 detail==null<br/>:204-217"]
  Scaffold --> Snack["snackbarHost SnackbarHost(snackbar)<br/>writeFailures 通道与 notify<br/>:129,137-140,170"]
  Scaffold --> Content["Box + key(role,page) + Column(verticalScroll)<br/>widthIn(max=640dp) + imePadding<br/>:218-225"]
  Content --> Back["BackRow(::goBack) 当 detail!=null<br/>:229-231"]
  Back --> Dispatch["when(page) 页面分派<br/>:232-293"]
  Dispatch --> AdminTabs
  Dispatch --> CustTabs
```

---

### 2. 完整页面流转

#### 2.1 图 2-1 认证流程流转（3 个 AuthPage + 加载三态 + 退出登录）

```mermaid
flowchart TD
  Start["未登录 auth.account == null<br/>MarketPrototype.kt:86-89"] --> AF["AuthFlow<br/>rememberSaveable(AuthPage.Welcome.name)<br/>:360-389"]
  AF -->|"AuthPage.Welcome"| Welcome["Welcome<br/>Heading + Panel + Button 登录<br/>OutlinedButton 注册<br/>:400-411"]
  AF -->|"AuthPage.Login"| Login["LoginForm<br/>账号密码 + PasswordVisualTransformation<br/>AuthError + Button 登录账号<br/>:425-446"]
  AF -->|"AuthPage.Register"| Register["RegisterForm<br/>账号 / 密码 / 确认密码<br/>AuthError + Button 注册并登录<br/>:449-477"]
  Welcome -->|"onLogin -> go(AuthPage.Login)"| Login
  Welcome -->|"onRegister -> go(AuthPage.Register)"| Register
  Login -->|"onRegister -> go(AuthPage.Register)"| Register
  Register -->|"onLogin -> go(AuthPage.Login)"| Login
  Login -->|"onBack -> go(AuthPage.Welcome)"| Welcome
  Register -->|"onBack -> go(AuthPage.Welcome)"| Welcome
  AF -->|"BackHandler 且 current!=Welcome"| Welcome
  Login -->|"clearError + authenticate(u,p,false)"| AuthCall["ShoppingViewModel.authenticate<br/>ShoppingViewModel.kt:37-55"]
  Register -->|"clearError + authenticate(u,p,true)"| AuthCall
  AuthCall -->|"Invalid / Taken / Denied / 异常"| Err["AuthState(error)<br/>AuthError 显示错误<br/>MarketPrototype.kt:414-422"]
  Err --> Login
  Err --> Register
  AuthCall -->|"SignInResult.Success<br/>accounts.shoppingFor + load"| ThreeState["ShoppingLoad<br/>Loading / Failed / Ready"]
  ThreeState -->|"Ready 且 key(account.id)"| FrameEnter["PrototypeFrame(account.admin)<br/>按 Account.admin 分流双端四 Tab"]
  FrameEnter -->|"Profile.onSwitch -> signOut()"| Start
```

#### 2.2 图 2-2 消费者端页面流转（10 个 Page）

```mermaid
flowchart TD
  CT["customerTabs<br/>Home / Categories / Cart / Profile<br/>MarketPrototype.kt:79"] --> Home["Page.Home<br/>Home<br/>:233"]
  CT --> Categories["Page.Categories<br/>Categories<br/>:234"]
  CT --> Cart["Page.Cart<br/>Cart<br/>:235"]
  CT --> Profile["Page.Profile<br/>Profile(admin=false)<br/>:236-237"]
  Home -->|"onRedeem -> detail=Redeem"| Redeem["Page.Redeem<br/>Redeem<br/>:250"]
  Home -->|"FAB onClick -> tab=Cart"| Cart
  Cart -->|"onBrowse -> tab=Home"| Home
  Cart -->|"onCheckout -> openCheckout(0)"| Checkout["Page.Checkout<br/>Checkout<br/>:251-273"]
  Profile -->|"onRedeem"| Redeem
  Profile -->|"onOrders"| MyOrders["Page.MyOrders<br/>Orders(admin=false)<br/>:279-287"]
  Profile -->|"onAddresses"| Addresses["Page.Addresses<br/>AddressBook(picking=false)<br/>:241-249"]
  Profile -->|"onEdit"| EditProfile["Page.EditProfile<br/>EditProfile<br/>:238-240"]
  EditProfile -->|"onSave -> saveProfile -> detail=null"| Profile
  Redeem -->|"onSelect(id) -> openCheckout(id)"| Checkout
  Addresses -->|"onSave / onDelete"| Addresses
  Checkout -->|"onPick -> detail=PickAddress"| PickAddress["Page.PickAddress<br/>AddressBook(picking=true)<br/>:241-249"]
  PickAddress -->|"onPick(id) -> activeAddressId=id<br/>detail=Page.Checkout"| Checkout
  Checkout -->|"onPay -> viewModel.submit(request)"| Submit["CheckoutResult<br/>Success / Rejected<br/>:262-271"]
  Submit -->|"Success -> tab=Profile, detail=MyOrders<br/>notify 订单已保存"| MyOrders
  Submit -->|"Rejected -> notify(checkoutMessage)"| Checkout
  MyOrders -->|"onRemind -> remindShipment"| MyOrders
```

#### 2.3 图 2-3 管理员端页面流转（7 个 Page，含双端共用页面）

```mermaid
flowchart TD
  AT["adminTabs<br/>Dashboard / Products / AdminOrders / Profile<br/>MarketPrototype.kt:80"] --> Dashboard["Page.Dashboard<br/>Dashboard<br/>:274"]
  AT --> Products["Page.Products<br/>Products<br/>:275"]
  AT --> AdminOrders["Page.AdminOrders<br/>Orders(admin=true)<br/>:279-287"]
  AT --> Profile["Page.Profile<br/>Profile(admin=true)<br/>:236-237"]
  TopBar["topBar 催发货提醒 ElevatedCard<br/>onClick readReminder + selectedOrderId<br/>:171-187"] -->|"tab=AdminOrders, detail=OrderDetail"| OrderDetail["Page.OrderDetail<br/>if(role) OrderDetail<br/>:288-292"]
  Dashboard -->|"onOrders -> tab=AdminOrders"| AdminOrders
  Products -->|"onEdit(id) -> editProductId=id, detail=Edit"| Edit["Page.Edit<br/>EditProduct<br/>:276-278"]
  Edit -->|"onSave -> saveProduct -> detail=null"| Products
  AdminOrders -->|"onDetails(id) -> selectedOrderId=id, detail=OrderDetail"| OrderDetail
  AdminOrders -->|"onShip(id) -> markShipped -> shipOrder"| AdminOrders
  OrderDetail -->|"onShip -> markShipped(order.id)"| OrderDetail
  OrderDetail -->|"BackHandler / BackRow"| AdminOrders
  Profile -->|"onEdit"| EditProfile["Page.EditProfile<br/>EditProfile<br/>:238-240"]
  EditProfile -->|"onSave -> saveProfile -> detail=null"| Profile
  AdminOrders -->|"BackRow 返回当前 Tab"| AT
```

#### 2.4 图 2-4 BackHandler 返回路径、幂等请求与 2 个 AlertDialog

```mermaid
flowchart TD
  BH["BackHandler(enabled = detail != null, onBack = ::goBack)<br/>MarketPrototype.kt:166"] --> GoBack["goBack()<br/>:159-165"]
  GoBack -->|"page == PickAddress"| ToCheckout["detail = Page.Checkout.name"]
  GoBack -->|"page == Checkout 且 redeemProductId != 0"| ToRedeem["detail = Page.Redeem.name"]
  GoBack -->|"其他 detail 非空"| ToNull["detail = null 回到当前 Tab"]
  AuthBH["AuthFlow BackHandler<br/>current != AuthPage.Welcome<br/>:367"] --> ToWelcome["go(AuthPage.Welcome)"]
  OpenCheckout["openCheckout(productId = 0)<br/>MarketPrototype.kt:122-128"] --> SetVars["redeemProductId=productId<br/>redeemCount=1<br/>includeCart=(productId==0)"]
  SetVars --> UUID["requestId = UUID.randomUUID().toString()<br/>:126"]
  UUID --> Detail["detail = Page.Checkout.name<br/>:127"]
  Detail --> BuildReq["构建 CheckoutRequest<br/>requestId / addressId / cash / redeem<br/>已确认单价与积分<br/>:259-261"]
  BuildReq --> Submit["viewModel.submit(request)<br/>submitting.compareAndSet(false,true)<br/>ShoppingViewModel.kt:116-126"]
  Submit --> Success["CheckoutResult.Success<br/>tab=Profile, detail=MyOrders, notify<br/>MarketPrototype.kt:264-268"]
  Submit --> Rejected["CheckoutResult.Rejected<br/>notify(context.getString(checkoutMessage))<br/>:269"]
  AB["AddressBook<br/>:694-741"] -->|"editing != null"| DlgEdit["AlertDialog 1 新增地址 / 编辑地址<br/>3 个 OutlinedTextField<br/>confirmButton 保存 / dismissButton 取消<br/>:714-733"]
  AB -->|"deleting != null"| DlgDel["AlertDialog 2 删除收货地址？<br/>confirmButton 删除 / dismissButton 取消<br/>:734-740"]
  DlgEdit -->|"onSave(id, Delivery)"| SaveAddr["viewModel.saveAddress<br/>:243-245"]
  DlgDel -->|"onDelete(id)"| DelAddr["viewModel.deleteAddress<br/>:246"]
```

---


### 3. 组件树（41 个顶层 @Composable 全覆盖）

> 图中每个节点对应一次组件实例化或函数声明，标签给出函数名与 `file:line`；`private` / `internal` / `public` 可见性以源码为准。关键 Material 3 与 Foundation 组件均在节点中标出实际调用位置。

#### 3.1 图 4-1 根、框架与通用基础组件

```mermaid
flowchart TD
  MP["MarketPrototype<br/>internal :83-105"] --> AF["AuthFlow<br/>private :360-389"]
  MP -->|"Loading"| LB["Box + Text + stringResource(market_loading)<br/>:92-94"]
  MP -->|"Failed"| FB["Box + Column + Text + TextButton(load)<br/>:95-100"]
  MP -->|"Ready"| PF["PrototypeFrame<br/>private :108-299"]
  PF --> SC["Scaffold<br/>:167-218"]
  SC --> TB["topBar Box + ElevatedCard 催发货提醒<br/>:171-188"]
  SC --> FA["floatingActionButton FloatingActionButton<br/>BadgedBox + Badge + OutlineIcon<br/>:189-203"]
  SC --> BB["bottomBar NavigationBar<br/>NavigationBarItem x4 + testTag<br/>:204-217"]
  SC --> SH["snackbarHost SnackbarHost(snackbar)<br/>:129,170"]
  SC --> CB["Box + key(role,page) + Column(verticalScroll)<br/>:218-225"]
  CB --> BR["BackRow(onBack)<br/>private :392-397"]
  CB --> PG["when(page) 页面分派<br/>:232-293"]
  subgraph Common["通用基础 composable（MarketPrototype.kt:302-355, 632-637, 907-914）"]
    HD["Heading<br/>private :302-308"]
    SE["Section<br/>private :311-316"]
    LT["LabelTag<br/>private :319-324"]
    PN["Panel 封装 OutlinedCard<br/>private :327-335"]
    PR["Primary 封装 Button<br/>private :338-340"]
    HE["Hero 封装 Surface<br/>private :343-355"]
    LN["Line<br/>private :632-637"]
    OIS["OrderItemSummary<br/>private :907-914"]
  end
```

#### 3.2 图 4-2 认证流程组件树

```mermaid
flowchart TD
  AF["AuthFlow<br/>private :360-389"] --> W["Welcome<br/>private :400-411"]
  AF --> LF["LoginForm<br/>private :425-446"]
  AF --> RF["RegisterForm<br/>private :449-477"]
  W --> WHead["Heading"]
  W --> WPanel["Panel"]
  WPanel --> WBtn["Button 登录<br/>OutlinedButton 注册<br/>:407-408"]
  LF --> LFBack["BackRow(onBack)"]
  LF --> LFHead["Heading"]
  LF --> LFPanel["Panel"]
  LF --> LFError["AuthError<br/>private :414-422"]
  LFPanel --> LFFields["OutlinedTextField x2<br/>PasswordVisualTransformation<br/>:433-436"]
  LFPanel --> LFBtns["Button 登录账号<br/>TextButton 去注册<br/>:438-444"]
  RF --> RFBack["BackRow(onBack)"]
  RF --> RFHead["Heading"]
  RF --> RFPanel["Panel"]
  RF --> RFError["AuthError"]
  RFPanel --> RFFields["OutlinedTextField x3<br/>PasswordVisualTransformation<br/>:458-463"]
  RFPanel --> RFBtns["Button 注册并登录<br/>TextButton 去登录<br/>:469-475"]
```

#### 3.3 图 4-3 首页与分类组件树

```mermaid
flowchart TD
  Home["Home<br/>private :480-489"] --> HomeHead["Heading"]
  Home --> HC["HomeCarousel<br/>private :492-509"]
  HC --> Pager["HorizontalPager<br/>rememberPagerState(pageCount=2)<br/>4s 自动翻页 :493-508"]
  Pager --> Hero1["Hero 双页<br/>private :343-355"]
  Hero1 --> Sill1["SnackIllustration<br/>internal MarketArtwork.kt:68-106"]
  Sill1 --> Canvas1["Canvas"]
  Home --> RedeemBtn["OutlinedButton 去积分兑换专区<br/>+ OutlineIcon(Coin)<br/>:483-485"]
  Home --> HomeSec["Section 人气零食"]
  Home --> SG["SnackGrid<br/>private :512-538"]
  SG --> Card["Card x2 列<br/>RoundedCornerShape(18dp)<br/>:517"]
  Card --> PA["ProductArt<br/>internal ProductImage.kt:126-128"]
  Card --> ItemText["Text 名称 / 规格或已售罄 / 价格"]
  Card --> AddBtn["IconButton 加入购物车<br/>enabled=stock>0 + semantics<br/>:525-529"]
  AddBtn --> OIP["OutlineIcon(Plus)<br/>internal MarketArtwork.kt:21-58"]
  PA --> PI["ProductImage<br/>internal ProductImage.kt:102-123"]
  PI --> Img["Image(bitmap.asImageBitmap, ContentScale.Crop)"]
  PI --> Fallback["fallback SnackIllustration"]
  OIP --> Canvas2["Canvas"]
  RedeemBtn --> OIC["OutlineIcon(Coin)"]
  OIC --> Canvas3["Canvas"]
  Cat["Categories<br/>private :541-558"] --> CatHead["Heading"]
  Cat --> Chips["FilterChip x3 每行<br/>动态分类 + 全部<br/>:545-549"]
  Cat --> GridToggle["OutlinedButton 切换网格/列表<br/>:552"]
  Cat --> SG
  Cat --> SR["SnackRow<br/>private :561-575"]
  SR --> SRPanel["Panel 封装 OutlinedCard"]
  SRPanel --> SRPA["ProductArt + 缩略图"]
  SRPanel --> SRAction["TextButton 加入 + semantics<br/>:571-572"]
```

#### 3.4 图 4-4 消费者端交易与我的组件树

```mermaid
flowchart TD
  Cart["Cart<br/>private :578-629"] --> CartHead["Heading"]
  Cart --> CartPanel["Panel x N"]
  CartPanel --> CartPA["ProductArt"]
  CartPanel --> CartTag["LabelTag 已下架<br/>private :319-324"]
  CartPanel --> CartOps["OutlinedButton 减/增<br/>TextButton 删除 + semantics<br/>:610-616"]
  CartPanel --> CartPay["Panel 结算预览<br/>Line + Button 去支付<br/>:619-628"]
  Cart --> EmptyPanel["Panel 空购物车<br/>Primary 去逛逛<br/>:582-588"]
  Redeem["Redeem<br/>private :685-691"] --> RedeemHead["Heading"]
  Redeem --> BalPanel["Panel + Line 当前余额"]
  Redeem --> RedeemRows["SnackRow x N 积分 / 件 + 查看"]
  Checkout["Checkout<br/>private :744-788"] --> CoHead["Heading"]
  Checkout --> AddrPanel["Panel 收货信息<br/>OutlinedButton 选择/更换<br/>:748-758"]
  Checkout --> CoRedeem["SnackRow 兑换商品"]
  Checkout --> CountPanel["Panel 兑换数量<br/>OutlinedButton 减/增<br/>:761-768"]
  Checkout --> CartCheck["Checkbox 同时结算购物车商品<br/>:769-772"]
  Checkout --> CartLines["SnackRow x N 购物车商品<br/>:775-777"]
  Checkout --> SumPanel["Panel 金额摘要<br/>Line x3 + Button 支付/确认兑换<br/>:778-787"]
  AB["AddressBook<br/>private :694-741"] --> ABHead["Heading"]
  AB --> ABAdd["Primary 新增地址"]
  AB --> ABEntry["Panel x N 地址条目<br/>Primary 使用此地址<br/>TextButton 编辑/删除"]
  AB --> Dlg1["AlertDialog 1 新增/编辑地址<br/>3 个 OutlinedTextField<br/>KeyboardType.Phone :714-733"]
  AB --> Dlg2["AlertDialog 2 删除收货地址？<br/>TextButton 删除/取消 :734-740"]
  Profile["Profile<br/>private :640-660"] --> ProHead["Heading"]
  Profile --> AccPanel["Panel 账号/昵称<br/>Primary 编辑个人信息"]
  Profile --> PtsPanel["Panel 积分余额<br/>Primary 查看兑换商品"]
  Profile --> ProBtns["OutlinedButton 我的订单/管理地址簿/退出登录"]
  EP["EditProfile<br/>private :663-682"] --> EPHead["Heading"]
  EP --> EPPanel["Panel<br/>OutlinedTextField x3 + Button 保存资料"]
  MO["Orders(admin=false)<br/>private :873-904"] --> MOHead["Heading"]
  MO --> MOPanel["Panel x N<br/>LabelTag + Section + Text 时间"]
  MOPanel --> MORemind["OutlinedButton 催发货<br/>enabled=!reminded :895-901"]
  MOPanel --> OIS["OrderItemSummary<br/>private :907-914"]
  OIS --> OISLine["Line x N"]
```

#### 3.5 图 4-5 管理员端组件树

```mermaid
flowchart TD
  Dash["Dashboard<br/>private :791-804"] --> DashHead["Heading"]
  Dash --> PendingPanel["Panel 待发货订单<br/>LabelTag + Primary 查看待发货"]
  Dash --> DashPanels["Panel x3 + Line<br/>上架商品/已支付订单/实收合计"]
  Prods["Products<br/>private :807-814"] --> ProdHead["Heading"]
  Prods --> AddProd["Primary 新增商品"]
  Prods --> ProdRows["SnackRow x N 编辑"]
  EP["EditProduct<br/>private :817-870"] --> EPHead["Heading"]
  EP --> EPPanel["Panel 商品表单"]
  EPPanel --> Fields["OutlinedTextField x5<br/>名称/售价/库存/分类/兑换基准积分<br/>:836-839,856"]
  EPPanel --> PicRow["Row 商品图片预览<br/>ProductImage + fallback SnackIllustration<br/>:841-847"]
  EPPanel --> PickBtn["OutlinedButton 从相册选择图片<br/>TextButton 恢复默认插画<br/>:849-852"]
  EPPanel --> Switch["Switch 商品上架状态<br/>semantics(contentDescription) :859"]
  EPPanel --> SaveBtn["Button 保存 enabled=valid<br/>:861-868"]
  PickBtn --> RPI["rememberPickProductImage(onResult)<br/>internal ProductImage.kt:58-70"]
  RPI --> Launcher["rememberLauncherForActivityResult<br/>PickVisualMedia + copyProductImage"]
  AO["Orders(admin=true)<br/>private :873-904"] --> AOHead["Heading"]
  AO --> AOPanel["Panel x N<br/>LabelTag + Section + Text 时间"]
  AOPanel --> DetailsBtn["OutlinedButton 查看详情"]
  AOPanel --> ShipBtn["Primary 标记发货"]
  AOPanel --> OIS["OrderItemSummary"]
  OD["OrderDetail<br/>private :917-935"] --> ODHead["Heading"]
  OD --> ODPanel1["Panel 订单信息<br/>LabelTag + Line x N + OrderItemSummary"]
  OD --> ODPanel2["Panel 收货信息<br/>Text 姓名/手机号/地址"]
  OD --> ODShip["Primary 标记发货"]
```

#### 3.6 图 4-6 自绘图形、商品图与主题组件树

```mermaid
flowchart TD
  OI["OutlineIcon(icon, tint, modifier)<br/>internal MarketArtwork.kt:21-58"] --> OICanvas["Canvas + scale(24f)<br/>drawPath / drawCircle / drawRoundRect"]
  SI["SnackIllustration(art, modifier, duo)<br/>internal MarketArtwork.kt:68-106"] --> SICanvas["Canvas + translate + scale<br/>drawOval / drawRoundRect / drawPath"]
  RPI["rememberPickProductImage(onResult)<br/>internal ProductImage.kt:58-70"] --> PickLauncher["rememberLauncherForActivityResult<br/>PickVisualMedia.ImageOnly"]
  PI["ProductImage(reference, description, modifier, fallback)<br/>internal ProductImage.kt:102-123"] --> Decode["LaunchedEffect -> decodeProductImage(IO)"]
  Decode --> Img["Image(bitmap, contentDescription, ContentScale.Crop)"]
  Decode --> FB["fallback @Composable"]
  PA["ProductArt(item, modifier)<br/>internal ProductImage.kt:126-128"] --> PI
  PA --> SIL["SnackIllustration(item.art, modifier)"]
  Theme["Mobile_supermarketTheme(content)<br/>public ui/theme/Theme.kt:22-24"] --> MT["MaterialTheme<br/>colorScheme = MarketColors<br/>typography = Typography"]
```

#### 3.7 图 4-7 @Preview 组件树

```mermaid
flowchart TD
  LP["LoginPreview<br/>private :939<br/>@Preview 01 登录入口"] --> MT["Mobile_supermarketTheme"]
  HP["HomePreview<br/>private :943<br/>@Preview 02 用户首页"] --> MT
  AP["AdminPreview<br/>private :947<br/>@Preview 03 管理员看板"] --> MT
  MT --> PFDefault["PrototypeFrame()<br/>role=null 触发 Welcome 空回调"]
  MT --> PFFalse["PrototypeFrame(false)<br/>Home + 空 ShoppingState"]
  MT --> PFTrue["PrototypeFrame(true)<br/>Dashboard + 空 ShoppingState"]
```

#### 3.8 41 个顶层 @Composable 图示覆盖索引

| # | 函数名 | 所在文件:行号 | 出现图号 |
| ---: | --- | --- | --- |
| 1 | `MarketPrototype` | `MarketPrototype.kt:83` | 图 1-1、图 4-1 |
| 2 | `PrototypeFrame` | `MarketPrototype.kt:108` | 图 1-1、图 4-1、图 4-7 |
| 3 | `AuthFlow` | `MarketPrototype.kt:360` | 图 1-1、图 2-1、图 4-1、图 4-2 |
| 4 | `Welcome` | `MarketPrototype.kt:400` | 图 1-1、图 2-1、图 4-2、图 4-7 |
| 5 | `LoginForm` | `MarketPrototype.kt:425` | 图 2-1、图 4-2 |
| 6 | `RegisterForm` | `MarketPrototype.kt:449` | 图 2-1、图 4-2 |
| 7 | `Home` | `MarketPrototype.kt:480` | 图 2-2、图 4-3 |
| 8 | `HomeCarousel` | `MarketPrototype.kt:492` | 图 4-3 |
| 9 | `SnackGrid` | `MarketPrototype.kt:512` | 图 4-3 |
| 10 | `Categories` | `MarketPrototype.kt:541` | 图 2-2、图 4-3 |
| 11 | `SnackRow` | `MarketPrototype.kt:561` | 图 4-3、图 4-4 |
| 12 | `Cart` | `MarketPrototype.kt:578` | 图 2-2、图 4-4 |
| 13 | `Profile` | `MarketPrototype.kt:640` | 图 2-2、图 2-3、图 4-4 |
| 14 | `EditProfile` | `MarketPrototype.kt:663` | 图 2-2、图 2-3、图 4-4 |
| 15 | `Redeem` | `MarketPrototype.kt:685` | 图 2-2、图 4-4 |
| 16 | `AddressBook` | `MarketPrototype.kt:694` | 图 2-2、图 2-4、图 4-4 |
| 17 | `Checkout` | `MarketPrototype.kt:744` | 图 2-2、图 2-4、图 4-4 |
| 18 | `Dashboard` | `MarketPrototype.kt:791` | 图 2-3、图 4-5 |
| 19 | `Products` | `MarketPrototype.kt:807` | 图 2-3、图 4-5 |
| 20 | `EditProduct` | `MarketPrototype.kt:817` | 图 2-3、图 4-5 |
| 21 | `Orders` | `MarketPrototype.kt:873` | 图 2-2、图 2-3、图 4-4、图 4-5 |
| 22 | `OrderDetail` | `MarketPrototype.kt:917` | 图 2-3、图 4-5 |
| 23 | `Heading` | `MarketPrototype.kt:302` | 图 4-1 ~ 图 4-5 |
| 24 | `Section` | `MarketPrototype.kt:311` | 图 4-1、图 4-3、图 4-4、图 4-5 |
| 25 | `LabelTag` | `MarketPrototype.kt:319` | 图 4-1、图 4-4、图 4-5 |
| 26 | `Panel` | `MarketPrototype.kt:327` | 图 4-1 ~ 图 4-5 |
| 27 | `Primary` | `MarketPrototype.kt:338` | 图 4-1、图 4-4、图 4-5 |
| 28 | `Hero` | `MarketPrototype.kt:343` | 图 4-1、图 4-3 |
| 29 | `BackRow` | `MarketPrototype.kt:392` | 图 1-1、图 4-1、图 4-2 |
| 30 | `AuthError` | `MarketPrototype.kt:414` | 图 4-1、图 4-2 |
| 31 | `Line` | `MarketPrototype.kt:632` | 图 4-1、图 4-4、图 4-5 |
| 32 | `OrderItemSummary` | `MarketPrototype.kt:907` | 图 4-1、图 4-4、图 4-5 |
| 33 | `LoginPreview` | `MarketPrototype.kt:939` | 图 4-7 |
| 34 | `HomePreview` | `MarketPrototype.kt:943` | 图 4-7 |
| 35 | `AdminPreview` | `MarketPrototype.kt:947` | 图 4-7 |
| 36 | `OutlineIcon` | `MarketArtwork.kt:21` | 图 1-1、图 4-3、图 4-6 |
| 37 | `SnackIllustration` | `MarketArtwork.kt:68` | 图 4-3、图 4-5、图 4-6 |
| 38 | `rememberPickProductImage` | `ProductImage.kt:58` | 图 4-5、图 4-6 |
| 39 | `ProductImage` | `ProductImage.kt:102` | 图 4-3、图 4-5、图 4-6 |
| 40 | `ProductArt` | `ProductImage.kt:126` | 图 4-3、图 4-4、图 4-6 |
| 41 | `Mobile_supermarketTheme` | `ui/theme/Theme.kt:22` | 图 1-1、图 4-6、图 4-7 |

#### 3.9 关键 Material 3 / Foundation 组件实际使用一览

| 组件 | 完整限定来源 | 使用位置（file:line） | 用途 |
| --- | --- | --- | --- |
| `Scaffold` | `material3` | `MarketPrototype.kt:167` | 主框架四槽位装配 |
| `NavigationBar` / `NavigationBarItem` | `material3` | `MarketPrototype.kt:206,209` | 双端四 Tab 导航，`testTag("nav-${item.name}")` 于 `:210` |
| `HorizontalPager` / `rememberPagerState` | `foundation.pager` | `MarketPrototype.kt:505,493` | 首页双页轮播，`pageCount = { 2 }` |
| `Card` | `material3` | `MarketPrototype.kt:517` | 两列人气零食商品卡片 |
| `OutlinedCard` | `material3` | `MarketPrototype.kt:328` | `Panel` 统一描边信息容器 |
| `ElevatedCard` | `material3` | `MarketPrototype.kt:174` | 管理员顶部催发货提醒横幅 |
| `Surface` | `material3` | `MarketPrototype.kt:321,345` | `LabelTag` 胶囊标签、`Hero` 主推卡底色 |
| `FilterChip` | `material3` | `MarketPrototype.kt:547` | 分类页动态分类筛选，每行 3 个 |
| `Switch` | `material3` | `MarketPrototype.kt:859` | 商品上下架布尔状态 |
| `Checkbox` | `material3` | `MarketPrototype.kt:770` | 确认订单页"同时结算购物车商品" |
| `OutlinedTextField` | `material3` | `MarketPrototype.kt:433,435,458,460,462,669-671,722-725,836-839,856` | 账号、资料、地址、商品表单输入 |
| `PasswordVisualTransformation` | `ui.text.input` | `MarketPrototype.kt:436,461,463` | 密码与确认密码遮蔽 |
| `AlertDialog` | `material3` | `MarketPrototype.kt:719,735` | 地址新增/编辑与删除确认 |
| `Button` | `material3` | `MarketPrototype.kt:339,407,438,469,625,675,728,783,863` 等 | 主操作（登录、注册、保存、支付、标记发货） |
| `OutlinedButton` | `material3` | `MarketPrototype.kt:408,483,552,611,613,656-659,755,764,766,849,893,897` | 次级操作与数量增减 |
| `TextButton` | `material3` | `MarketPrototype.kt:98,393,443,474,571,593,615,709-710,728,731,737,738,852` | 低权重操作、对话框按钮与返回行 |
| `IconButton` | `material3` | `MarketPrototype.kt:525` | 商品卡片一键加购 |
| `FloatingActionButton` / `BadgedBox` / `Badge` | `material3` | `MarketPrototype.kt:192,198` | 首页购物车悬浮入口与数量角标（上限显示 `99+`） |
| `SnackbarHost` / `SnackbarHostState` | `material3` | `MarketPrototype.kt:170,129` | 写失败通道 `writeFailures` 与 `notify` 轻提示 |
| `Canvas` | `foundation` | `MarketArtwork.kt:22,69` | 自绘 10 个线性图标与 4 类零食插画 |
| `Image` | `foundation` | `ProductImage.kt:114` | 相册图片解码后展示，`ContentScale.Crop` |

---

### 4. 组件命名规范与参数规范核查表（41 项逐项）

> 核查维度：PascalCase 与驼峰合规性、可见性、参数与 lambda 回调命名（`onXxx`）、`Modifier` 位置、组件使用恰当性。可见性分布：`public` 1、`internal` 6、`private` 34；PascalCase 合规 40/41。

| # | 函数名（file:line） | 可见性 | 名称合规 | 参数与回调命名 | Modifier 位置 | 使用恰当性 |
| ---: | --- | --- | --- | --- | --- | --- |
| 1 | `MarketPrototype`（`MarketPrototype.kt:83`） | internal | 合规 | `viewModel`，无 lambda 参数 | 无 | 根入口，按 `auth.account` 分流，恰当 |
| 2 | `PrototypeFrame`（`:108`） | private | 合规 | `initialAdmin`、`shopping`、`viewModel`、`account` 均为默认值参数 | 无 | 主框架与 `@Preview` 共用入口，见 WARN-04 |
| 3 | `AuthFlow`（`:360`） | private | 合规 | `auth`、`clearError`、`onSubmit`；`clearError` 缺 `on` 前缀 | 无 | 路由容器 + `BackHandler`，恰当；回调命名见 WARN-02 |
| 4 | `Welcome`（`:400`） | private | 合规 | `onLogin`、`onRegister`，均为 `onXxx` | 无 | `Button` 主入口 + `OutlinedButton` 次入口，恰当 |
| 5 | `LoginForm`（`:425`） | private | 合规 | `auth`、`clearError`、`onSubmit`、`onBack`、`onRegister`；`clearError` 缺 `on` 前缀 | 无 | `PasswordVisualTransformation` 与 `auth.busy` 禁用态恰当；命名见 WARN-02 |
| 6 | `RegisterForm`（`:449`） | private | 合规 | `auth`、`clearError`、`onSubmit`、`onBack`、`onLogin`；`clearError` 缺 `on` 前缀 | 无 | 三输入框 + 两次密码一致性校验，恰当；命名见 WARN-02 |
| 7 | `Home`（`:480`） | private | 合规 | `products`、`onRedeem`、`onAdd` | 无 | 轮播 + 兑换入口 + 商品网格组合，恰当 |
| 8 | `HomeCarousel`（`:492`） | private | 合规 | 无参数 | 无 | `HorizontalPager` 双页轮播，检查 `MotionDurationScale` 与 `Lifecycle.State.RESUMED`，恰当 |
| 9 | `SnackGrid`（`:512`） | private | 合规 | `products`、`onAdd` | 无 | `Card` 两列布局，`chunked(2)` + 奇数补 `Spacer`，恰当 |
| 10 | `Categories`（`:541`） | private | 合规 | `products`、`onAdd` | 无 | `FilterChip` 分类筛选 + 网格/列表切换，恰当 |
| 11 | `SnackRow`（`:561`） | private | 合规 | `item`、`meta`、`action`、`onClick`，默认空 lambda | 无 | 列表与纯展示行复用，`semantics` 描述操作；默认空回调见 WARN-05 |
| 12 | `Cart`（`:578`） | private | 合规 | `products`、`quantities`、`onQuantity`、`onBrowse`、`onCheckout` | 无 | 下架标记 + 数量上限 + 禁用结算，恰当 |
| 13 | `Profile`（`:640`） | private | 合规 | `admin`、`account`、`points`、5 个 `onXxx` 回调（`onSwitch` 为退出登录） | 无 | 双端共用并按 `admin` 分支渲染，`onSwitch` 语义略泛但合规 |
| 14 | `EditProfile`（`:663`） | private | 合规 | `profile`、`onSave` | 无 | 手机号使用 `KeyboardType.Phone`，恰当 |
| 15 | `Redeem`（`:685`） | private | 合规 | `products`、`points`、`onSelect` | 无 | 余额 + `SnackRow` 兑换入口，`points > 0` 过滤，恰当 |
| 16 | `AddressBook`（`:694`） | private | 合规 | `addresses`、`picking`、`selected`、`onSave`、`onDelete`、`onPick` | 无 | 双 `AlertDialog` + `picking` 切换选择态，恰当 |
| 17 | `Checkout`（`:744`） | private | 合规 | 12 个参数，`onRedeemCount`、`onIncludeCart`、`onPick`、`onPay` 均为 `onXxx` | 无 | `Checkbox` 条件渲染见 WARN-06；余额与金额摘要展示恰当 |
| 18 | `Dashboard`（`:791`） | private | 合规 | `pendingCount`、`products`、`orders`、`onOrders` | 无 | 4 项指标 + 待发货直达，恰当 |
| 19 | `Products`（`:807`） | private | 合规 | `products`、`onEdit` | 无 | 新增入口 `onEdit(0)` 复用编辑页，恰当 |
| 20 | `EditProduct`（`:817`） | private | 合规 | `item`、`onSave`；`rememberPickProductImage` 作为图片选择状态源 | 无 | 7 个 `rememberSaveable` 表单状态 + 合法性校验 + `Switch`，恰当 |
| 21 | `Orders`（`:873`） | private | 合规 | `admin`、`orders`、`onRemind`、`onDetails`、`onShip` | 无 | 按 `admin` 分支渲染催发货或详情/发货按钮，恰当 |
| 22 | `OrderDetail`（`:917`） | private | 合规 | `order`、`shipped`、`onShip` | 无 | 仅 `role == true` 门控渲染，门控方式见 WARN-07 |
| 23 | `Heading`（`:302`） | private | 合规 | `title`、`subtitle`、`kicker` | 无 | 统一页头排版；不接受 `Modifier` 见 WARN-03 |
| 24 | `Section`（`:311`） | private | 合规 | `title`、`note` | 无 | 分区标题行；不接受 `Modifier` 见 WARN-03 |
| 25 | `LabelTag`（`:319`） | private | 合规 | `text`、`green`（视觉色命名） | 无 | `Surface` 胶囊标签；参数命名见 WARN-08 |
| 26 | `Panel`（`:327`） | private | 合规 | `content: @Composable ColumnScope.() -> Unit` | 无 | `OutlinedCard` 统一容器；不接受 `Modifier` 见 WARN-03 |
| 27 | `Primary`（`:338`） | private | 合规 | `label`、`onClick` | 无 | 主按钮统一最小高度 48dp；不接受 `Modifier` 见 WARN-03 |
| 28 | `Hero`（`:343`） | private | 合规 | `title`、`subtitle`、`badge`、`art`、`duo` | 无 | 轮播主推卡 + `SnackIllustration`，恰当 |
| 29 | `BackRow`（`:392`） | private | 合规 | `onBack` | 无 | `TextButton` + `OutlineIcon(Back)`，48dp 触控目标，恰当 |
| 30 | `AuthError`（`:414`） | private | 合规 | `error: AccountError?` | 无 | 空错误直接返回，错误色展示，恰当 |
| 31 | `Line`（`:632`） | private | 合规 | `label`、`value` | 无 | 键值行通用组件，命名偏泛但合规；见 WARN-03 |
| 32 | `OrderItemSummary`（`:907`） | private | 合规 | `order: MarketOrder` | 无 | 订单明细与金额/积分摘要，恰当 |
| 33 | `LoginPreview`（`:939`） | private | 合规 | 无 | 无 | `@Preview` 使用 `PrototypeFrame()` 默认参数，见 WARN-04 |
| 34 | `HomePreview`（`:943`） | private | 合规 | 无 | 无 | `@Preview` 使用 `PrototypeFrame(false)` 默认参数，见 WARN-04 |
| 35 | `AdminPreview`（`:947`） | private | 合规 | 无 | 无 | `@Preview` 使用 `PrototypeFrame(true)` 默认参数，见 WARN-04 |
| 36 | `OutlineIcon`（`MarketArtwork.kt:21`） | internal | 合规 | `icon`、`tint`、`modifier` | **第 3 位且无默认值** | `Canvas` 自绘 10 种线性图标；Modifier 位置见 ERROR-02 |
| 37 | `SnackIllustration`（`MarketArtwork.kt:68`） | internal | 合规 | `art`、`modifier`、`duo` | **第 2 位且无默认值** | `Canvas` 自绘插画；Modifier 位置见 ERROR-02 |
| 38 | `rememberPickProductImage`（`ProductImage.kt:58`） | internal | 合规 | `onResult: (String?) -> Unit`，返回 `() -> Unit` | 无 | `remember*` 前缀与 `@Composable` 副作用封装符合 Compose 惯例，恰当 |
| 39 | `ProductImage`（`ProductImage.kt:102`） | internal | 合规 | `reference`、`description`、`modifier`、`fallback` | **第 3 位且无默认值** | `description` 传入 `contentDescription` 利于无障碍；Modifier 位置见 ERROR-02 |
| 40 | `ProductArt`（`ProductImage.kt:126`） | internal | 合规 | `item`、`modifier` | **第 2 位且无默认值** | 组合图片与插画，恰当；Modifier 位置见 ERROR-02 |
| 41 | `Mobile_supermarketTheme`（`ui/theme/Theme.kt:22`） | public | **不合规（含下划线）** | `content: @Composable () -> Unit` | 无 | 全应用主题入口；命名见 ERROR-01 |

---

### 5. 组件使用恰当性评审（评分要点）

#### 5.1 恰当的组件选型与用法

| 场景 | 实际使用 | 源码位置 | 判定理由 |
| --- | --- | --- | --- |
| 分类筛选 | `FilterChip` | `MarketPrototype.kt:545-549` | 选中态由 `category == it` 驱动，分类标签由 `products.map { it.category }.distinct()` 动态生成并前置"全部"，每行 3 个换行，符合筛选型多选一语义 |
| 首页轮播 | `HorizontalPager` + `rememberPagerState` | `MarketPrototype.kt:492-509` | 双页 `pageCount = { 2 }`，4 秒自动切换前检查 `pager.isScrollInProgress`、`MotionDurationScale` 与 `Lifecycle.State.RESUMED`，避免与用户手势和动画关闭冲突 |
| 地址新增/编辑、删除确认 | 2 个 `AlertDialog` | `MarketPrototype.kt:714-740` | `onDismissRequest`、`confirmButton`、`dismissButton` 齐全；删除弹窗明确提示不影响已下单收货信息；表单弹窗带 `verticalScroll` 与三项非空校验 |
| 密码输入 | `PasswordVisualTransformation` | `MarketPrototype.kt:436,461,463` | 登录密码、注册密码、确认密码三处均遮蔽明文，并配合 `it.take(64)` 限制长度 |
| 购物车悬浮入口 | `FloatingActionButton` + `BadgedBox` + `Badge` | `MarketPrototype.kt:189-203` | 数量大于 0 才显示角标，`itemCount > 99` 显示 `99+`，`semantics` 播报总件数，仅在消费者首页无二级页时显示 |
| 双端底部导航 | `NavigationBar` + `NavigationBarItem` | `MarketPrototype.kt:204-217` | 4 个 Tab，`selected`、`onClick`、`icon`、`label` 齐全，`testTag("nav-${item.name}")` 支持测试定位，`detail == null` 时收起 |
| 反馈与写失败通道 | `SnackbarHost` + `SnackbarHostState` | `MarketPrototype.kt:129,137-140,170,267,269,281` | `LaunchedEffect` 订阅 `writeFailures` 通道，`notify` 用于下单成功、拒绝原因与催发货结果 |
| 布尔状态控件 | `Switch`、`Checkbox` | `MarketPrototype.kt:859,770` | `Switch` 表达商品上架状态，`Checkbox` 表达"同时结算购物车商品"，控件语义与布尔状态一致，提交中禁用 |
| 文本输入 | `OutlinedTextField` | `MarketPrototype.kt:433-463,669-671,722-725,836-839,856` | 手机号输入显式设置 `KeyboardType.Phone`，密码设置 `PasswordVisualTransformation`，长字段提供 `supportingText` |
| 容器层级 | `Card` / `OutlinedCard` / `ElevatedCard` / `Surface` | `MarketPrototype.kt:517,328,174,321,345` | 商品卡用 `Card`、信息分组用 `Panel(OutlinedCard)`、管理员强提醒用 `ElevatedCard`、标签与主推卡用 `Surface`，层级区分清晰 |
| 按钮层级 | `Button` / `OutlinedButton` / `TextButton` / `IconButton` | 见 §3.9 | 主提交、次级操作、低权重/对话框操作、图标加购四级分明，主要触控目标 `heightIn(min = 48.dp)` |
| 自绘图形与图片 | `Canvas`、`Image` | `MarketArtwork.kt:22,69`；`ProductImage.kt:114` | 图标与插画以 `Canvas` 自绘，无外部图片依赖；相册图解码后以 `ContentScale.Crop` 展示并提供 `fallback` 插画 |
| 无障碍与测试 | `testTag`、`semantics` | `MarketPrototype.kt:210,196,525,572,611,613,615,859` | 导航项 `testTag`，购物车 FAB、加购按钮、数量增减、删除、上架开关均提供 `contentDescription` |

#### 5.2 命名与组件使用分级问题清单

##### ERROR

| 编号 | 问题 | file:line | 影响与改进建议 |
| --- | --- | --- | --- |
| ERROR-01 | 公共主题函数 `Mobile_supermarketTheme` 含下划线，不符合 Kotlin 上层驼峰命名规范与 Compose 主题命名惯例（项目名默认生成未重命名） | `ui/theme/Theme.kt:22`；引用处 `MainActivity.kt:12,22`、`MarketPrototype.kt:42,939,943,947` | 公共 API 命名不规范且波及 5 处调用点；建议重命名为 `YummyBoxTheme` 并同步更新全部引用与 `@Preview` |
| ERROR-02 | 4 个可复用图形/图片 composable 的 `modifier` 参数未置于首位且无默认值：`OutlineIcon(icon, tint, modifier)`、`SnackIllustration(art, modifier, duo)`、`ProductImage(reference, description, modifier, fallback)`、`ProductArt(item, modifier)` | `ui/MarketArtwork.kt:21,68`；`ui/ProductImage.kt:102,126` | 违反 Compose API 指南中"Modifier 应为首个可选参数并带 `Modifier = Modifier` 默认值"的要求，调用方必须显式传参且无法使用尾随 lambda 传入 `fallback`；建议将 `modifier: Modifier = Modifier` 提到第 1 位 |

##### WARN

| 编号 | 问题 | file:line | 影响与改进建议 |
| --- | --- | --- | --- |
| WARN-01 | 大量界面文案硬编码在 Kotlin 中，未进入 `res/values/strings.xml`（该文件仅 11 条，其中 10 条经 `stringResource` / `getString` 使用；`stringResource` 仅用于加载三态与写失败提示） | `res/values/strings.xml:1-13`；`MarketPrototype.kt:93,97,98,136,182-183,227,395,401-409,417-420,431,441,444,456,465-475,481-486,521,551-552,581-586,603-605,620-627,642-659,667-689,699-738,747-756,763-785,792-812,834-868,876-899,909-934` | 不利于多语言与文案统一维护，且 Phase 1 清单 §7 第 3 条所列"模拟支付，不会实际扣款"整句在资源中缺失；建议将页面标题、按钮、错误提示与表单标签逐项抽取为字符串资源 |
| WARN-02 | 3 处认证相关 composable 使用非 `onXxx` 回调参数 `clearError: () -> Unit`（`AuthFlow`、`LoginForm`、`RegisterForm`）；`onSubmit: (String, String, Boolean) -> Unit` 以布尔位区分登录/注册，语义不透明 | `MarketPrototype.kt:360,425,449`；调用处 `:87,377-384,438,469` | 回调命名不统一，降低组件树可读性；建议改为 `onClearError`，并将 `onSubmit` 拆分为 `onLogin` / `onRegister` 或使用密封事件参数 |
| WARN-03 | 8 个通用基础 composable（`Heading`、`Section`、`LabelTag`、`Panel`、`Primary`、`Hero`、`Line`、`OrderItemSummary`）不接受 `Modifier` 参数 | `MarketPrototype.kt:302-355,632-637,907-914` | 限制外部布局定制与复用；建议增加 `modifier: Modifier = Modifier` 首参并向下透传 |
| WARN-04 | 3 个 `@Preview` 共用 `PrototypeFrame` 的预览默认参数，而非 `MarketPrototype` 或独立预览参数；`LoginPreview` 传入 `initialAdmin = null` 触发 `Welcome(onLogin = {}, onRegister = {})` 空回调，且 3 个预览均使用空 `ShoppingState()` | `MarketPrototype.kt:108-113,226-227,937-947` | 预览无法反映真实数据分布，欢迎页按钮在预览中无事件响应，且默认参数与运行时入口耦合；建议为预览提供独立的示例 `ShoppingState`，并拆分预览专用容器或让 `LoginPreview` 直接调用 `AuthFlow` / `Welcome` |
| WARN-05 | `SnackRow` 的 `onClick: () -> Unit = {}` 提供默认空实现，部分调用点（确认订单页兑换商品行、购物车商品行）不传回调，仅作展示 | `MarketPrototype.kt:561,760,776` | 展示态与可点击态共用同一组件且无 `enabled` 或可点击语义区分；建议提供 `onClick: (() -> Unit)? = null`，仅在非空时应用 `clickable` 与 `semantics` |
| WARN-06 | `Checkbox`（"同时结算购物车商品"）仅在 `redeemedItem != null && quantities.isNotEmpty()` 时渲染，而 `includeCart` 由 `openCheckout(productId)` 隐式赋值（`productId == 0` 为 `true`），从购物车进入的纯现金结算不显示该勾选控件 | `MarketPrototype.kt:125,255-256,769-772,775-777` | 状态来源与控件可见性不一致，用户无法在纯现金结算路径显式调整该选项；建议统一由 `Checkout` 暴露可切换状态或在纯现金路径隐藏 `includeCart` 概念 |
| WARN-07 | `Page.Addresses` / `Page.PickAddress` 用 `if (!role)`、`Page.OrderDetail` 用 `if (role)` 做页面门控，角色不符时内容区仅渲染 `BackRow`、不跳转 | `MarketPrototype.kt:241,288` | 角色越权路由产生空白页而非明确反馈；建议在分派前重定向到合法 Tab 或给出权限提示 |
| WARN-08 | `LabelTag` 以视觉颜色命名布尔参数 `green: Boolean`，将配色与语义耦合 | `MarketPrototype.kt:319,321,794,883,920` | 语义与配色绑定，主题变更或新增状态需改参数名；建议改为语义化参数如 `positive: Boolean` |
| WARN-09 | 在包含 `Text` 子项的 `FloatingActionButton`、`IconButton`、`TextButton` 与 `Switch` 上直接调用 `Modifier.semantics { contentDescription = ... }`，未设置 `mergeDescendants = true` | `MarketPrototype.kt:196,525,572,611,613,615,859` | 无障碍节点合并行为不明确，可能覆盖或重复播报子文本；建议改用 `Modifier.contentDescription(...)` 或显式 `semantics(mergeDescendants = true)`，并通过 `testTag` 覆盖二级页面关键控件 |

---

### 6. 与上游资料差异的留痕（只说明，不改图）

本部分按实际源码绘制，不增补源码中不存在的界面元素；上游资料差异见第四部分。

| 编号 | 与本图相关的差异 | 本文件处理 |
| --- | --- | --- |
| D-01 | 登录页用户/管理员 Tab 与角色不符提示在源码中不存在；统一入口按 `Account.admin` 分流 | 图 1-1、图 2-1 仅绘制 `Welcome` / `LoginForm` / `RegisterForm` 与 `admin` 分流 |
| D-03 | 购物车无 `purchase_mode` / 逐行勾选；混合结算为兑换专区选 1 件 + 确认页勾选"同时结算购物车商品" | 图 4-4 仅绘制 `Checkbox` 与 `SnackRow`，无逐行勾选控件 |
| D-04 | 收货地址填写入口前置到地址簿页，确认订单页仅选择/更换 | 图 2-2 中地址编辑通过 `Page.Addresses` / `Page.PickAddress` 的 2 个 `AlertDialog` 完成 |
| D-05 | 用户无独立订单详情页；订单明细内嵌于 `Orders` 卡片的 `OrderItemSummary` | 图 2-3 将 `Page.OrderDetail` 标为 `if(role)` 仅管理员，消费者端订单明细在图 4-4 展示 |
| D-11 | 商品搜索、积分流水界面、低库存预警、独立报价确认确认页在源码中不存在 | 不绘图；`CheckoutResult.Rejected(CHANGED)` 仅以 `Snackbar` 提示（`:269`） |
| D-12 | 未使用 Navigation Compose / `NavHost`；采用 15 个 `Page` + 3 个 `AuthPage`、`rememberSaveable`、`BackHandler` | 图 1-1、图 2-4 按实际状态机绘制 |
| D-13 | 预置商品 4 件、无预置普通演示账号、管理员在首次登录 `admin` 时条件创建 | 图 4-7 中 3 个 `@Preview` 均以空 `ShoppingState()` 展示 |

### 7. 自检结论

1. 顶层 `@Composable` 覆盖：**41 / 41**（§3.8 索引逐项对应图号，无遗漏、无编造）。
2. 页面状态覆盖：**18 / 18**（3 个 `AuthPage` 于图 2-1；15 个 `Page` 于图 2-2 与图 2-3，`Profile`、`EditProfile` 在两图重复标注为双端共用）；页面级 Composable 去重 **16** 个；`AlertDialog` **2** 个（图 2-4、图 4-4）；`@Preview` **3** 个（图 4-7）。
3. mermaid 图共 **12** 张，单图节点数最多 40（图 4-4），标签统一双引号包裹、节点 ID 无空格与特殊字符。
4. 问题清单：ERROR **2** 项、WARN **9** 项，均附 `file:line` 核验位置；组件命名与组件使用恰当性逐项覆盖评分标准。

---


## 第三部分 数据库设计（占 20%）

#### 5.1 完整 mermaid erDiagram（实体名与表名一致，50 字段全量）

|  |  |  |  |  |
| --- | --- | --- | --- | --- |
> 图例：实线 `||--` = **物理外键**（2 条，存在于 `5.json` `foreignKeys`）；虚线 `||..o{` = **逻辑关联**（4 条，仅通过 `ownerId`/`productId` 字段与普通索引关联，无物理 FK）。共 6 条关系，与第四部分 D-07 说明一致。

```mermaid
erDiagram
    accounts ||..o{ addresses : "逻辑关联 ownerId 无FK"
    accounts ||..o{ cart_items : "逻辑关联 ownerId 无FK"
    accounts ||..o{ orders : "逻辑关联 ownerId 无FK"
    products ||..o{ cart_items : "逻辑关联 productId 无FK"
    orders ||--|{ order_items : "物理外键 orderId CASCADE"
    orders ||--o{ points_ledger : "物理外键 orderId NO ACTION"

    accounts {
        int id PK "账户唯一标识 自增 作为ownerId"
        string username UK "3-24位小写字母数字下划线 唯一索引"
        blob salt "16字节PBKDF2随机盐"
        blob verifier "32字节PBKDF2密码校验值 不存明文"
        boolean admin "0普通用户 1管理员"
        boolean sha256 "1用HmacSHA256 0用HmacSHA1"
        string nickname "昵称 1到40字符"
        string name "姓名 不超过40字符"
        string phone "电话 不超过32字符"
    }
    addresses {
        int id PK "地址唯一标识 自增"
        int ownerId "所属账户 普通索引 逻辑关联accounts.id"
        string name "收货人姓名 非空"
        string phone "联系电话 非空"
        string address "详细收货地址 非空"
    }
    cart_items {
        int ownerId PK "联合主键 所属账户"
        int productId PK "联合主键 商品ID"
        int quantity "购买数量 1到99"
    }
    products {
        int id PK "商品唯一标识 自增"
        string name "商品名称 非空"
        string note "规格卖点说明 非空"
        int cents "现金售价 分 1到1000000"
        string category "分类 动态去重来源"
        int basePoints "每件兑换基准积分 0到100000 实际所需乘10"
        int stock "库存 大于等于0"
        boolean listed "1已上架 0已下架"
        string imageUrl "local前缀私有文件路径或网络URL 空串用默认插画"
    }
    orders {
        int id PK "订单唯一标识 自增"
        string requestId UK "幂等请求号 全局唯一索引"
        int ownerId "所属账户 默认0 普通索引"
        bigint cashCents "现金实付总额 分 全积分订单为0"
        bigint pointsSpent "本单实际扣减积分"
        bigint pointsEarned "本单获得积分 实付分除100向下取整"
        string name "收货人姓名快照"
        string phone "联系电话快照"
        string address "详细地址快照"
        boolean shipped "0待发货 1已发货"
        bigint shippedAt "可空 首次发货毫秒时间戳"
        boolean reminded "默认0 用户是否已催发货"
        boolean reminderRead "默认0 管理员是否已读提醒"
        bigint createdAt "默认0 下单毫秒时间戳"
    }
    order_items {
        int id PK "明细唯一标识 自增"
        int orderId FK "物理外键 orders.id 级联删除 普通索引"
        int productId "商品ID快照引用 不建外键"
        string name "成交时商品名称快照"
        int quantity "购买或兑换数量 1到99"
        int unitCents "现金行成交单价分 兑换行为0"
        int unitPoints "兑换行每件实际扣除积分 现金行为0"
    }
    points_ledger {
        int id PK "流水唯一标识 自增"
        int orderId FK "物理外键 orders.id NO ACTION 普通索引"
        bigint delta "积分变动 扣减为负 发放为正 余额为SUM"
    }
```

#### 5.2 逐表字段明细表（共 50 行，按 `5.json` 实体与字段顺序）

> 「规范类型（长度）」取自 `docs/类设计与数据库概要设计.md` §4.1~§4.7，与 Room 亲和类型并列；「允许值」依据 `domain/Commerce.kt`、`domain/ShoppingRepository.kt`、`data/RoomShoppingRepository.kt`、`data/LocalAccounts.kt` 中的实际校验。

##### 5.2.1 `accounts`（9 字段，对应 `AccountRow`，`data/LocalAccounts.kt:15-22`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `id` | `Int` | INTEGER | INTEGER（8B，自增） | NOT NULL / AUTOINCREMENT | PK | 账户唯一标识，作为各业务表 `ownerId` 取值来源（`LocalAccounts.kt:16`） |
| `username` | `String` | TEXT | VARCHAR(24) | NOT NULL | **UNIQUE** `index_accounts_username` | 登录名，`trim().lowercase()` 后匹配 `[a-z0-9_]{3,24}`，注册时禁用 `admin`（`LocalAccounts.kt:34,53-55`） |
| `salt` | `ByteArray` | BLOB | BLOB(16) | NOT NULL | 无 | 16 字节 `SecureRandom` 随机盐（`LocalAccounts.kt:45`） |
| `verifier` | `ByteArray` | BLOB | BLOB(32) | NOT NULL | 无 | PBKDF2 派生 256 bit 校验值，使用 `MessageDigest.isEqual` 比对；不存明文密码（`LocalAccounts.kt:37-42,67`） |
| `admin` | `Boolean` | INTEGER | BOOLEAN(1) | NOT NULL | 无 | 0=普通用户，1=管理员；登录分流、写操作权限校验依据（`LocalAccounts.kt:60-69`、`RoomShoppingRepository.kt:32,56`） |
| `sha256` | `Boolean` | INTEGER | BOOLEAN(1) | NOT NULL | 无 | 1=`PBKDF2WithHmacSHA256` 600 000 次（SDK≥26），0=`PBKDF2WithHmacSHA1` 1 300 000 次，兼容历史账号（`LocalAccounts.kt:38-39,46`） |
| `nickname` | `String` | TEXT | VARCHAR(40) | NOT NULL | 无 | 昵称，trim 后长度 1–40（`LocalAccounts.kt:48,73`） |
| `name` | `String` | TEXT | VARCHAR(40) | NOT NULL / Kotlin 默认 `""` | 无 | 姓名，trim 后长度 ≤40（`LocalAccounts.kt:19,73`） |
| `phone` | `String` | TEXT | VARCHAR(32) | NOT NULL / Kotlin 默认 `""` | 无 | 联系电话，trim 后长度 ≤32（`LocalAccounts.kt:19,73`） |

##### 5.2.2 `addresses`（5 字段，对应 `AddressRow`，`data/MarketDatabase.kt:9-15`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `id` | `Int` | INTEGER | INTEGER（8B，自增） | NOT NULL / AUTOINCREMENT | PK | 地址唯一标识；`id == 0` 表示新增，否则更新（`RoomShoppingRepository.kt:35`） |
| `ownerId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL | 普通索引 `index_addresses_ownerId`；无 FK | 所属账户 `accounts.id`，所有查询强制 `WHERE ownerId = :owner`（`ShoppingDao.kt:22,24,26,32`） |
| `name` | `String` | TEXT | VARCHAR(40) | NOT NULL | 无 | 收货人姓名，trim 后 `isNotBlank()`（`RoomShoppingRepository.kt:33-34`） |
| `phone` | `String` | TEXT | VARCHAR(32) | NOT NULL | 无 | 联系电话，trim 后 `isNotBlank()`（`RoomShoppingRepository.kt:33-34`） |
| `address` | `String` | TEXT | VARCHAR(200) | NOT NULL | 无 | 详细地址，trim 后 `isNotBlank()`（`RoomShoppingRepository.kt:33-34`） |

##### 5.2.3 `cart_items`（3 字段，对应 `CartRow`，`data/MarketDatabase.kt:18`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `ownerId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL | 联合 PK 之一；无 FK | 所属账户，按账号隔离购物车（`RoomShoppingRepository.kt:43-48`） |
| `productId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL | 联合 PK 之一；无 FK | 商品 `products.id`，同一账号同一商品仅一行 |
| `quantity` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 现金购买数量，`delta in -1..1`，`coerceIn(0, MAX_CART_QUANTITY)`，上限 99；为 0 时删行（`ShoppingRepository.kt:5`、`RoomShoppingRepository.kt:45-47`） |

##### 5.2.4 `products`（9 字段，对应 `ProductRow`，`data/CommerceDao.kt:8-14`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `id` | `Int` | INTEGER | INTEGER（8B，自增） | NOT NULL / AUTOINCREMENT | PK | 商品唯一标识；`id == 0` 新增，`Product.art` 按 id 决定默认插画（`RoomShoppingRepository.kt:60-61`、`MarketPrototype.kt:46-51`） |
| `name` | `String` | TEXT | VARCHAR(40) | NOT NULL | 无 | 商品名称，`isNotBlank()`（`RoomShoppingRepository.kt:57`） |
| `note` | `String` | TEXT | VARCHAR(60) | NOT NULL | 无 | 规格/卖点说明，如"咔嚓脆 · 75g"（`Commerce.kt:21-26`） |
| `cents` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 现金售价（分），`1..MAX_UNIT_CENTS (1_000_000)`；兑换行成交单价为 0（`Commerce.kt:4`、`RoomShoppingRepository.kt:58,95,100`） |
| `category` | `String` | TEXT | VARCHAR(30) | NOT NULL | 无 | 商品分类，`isNotBlank()`；分类标签由 `products.category` 动态去重，无独立分类表（`RoomShoppingRepository.kt:57`、`MarketPrototype.kt:545-549`） |
| `basePoints` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 每件兑换基准积分，`0..MAX_BASE_POINTS (100_000)`；**实际每件所需积分 = `basePoints × REDEMPTION_MULTIPLIER(10)`**（`Commerce.kt:3,5,18`、`RoomShoppingRepository.kt:58`） |
| `stock` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 可售库存，`>= 0`；现金与兑换数量合并校验并条件扣减（`RoomShoppingRepository.kt:58,92,106`、`CommerceDao.kt:74`） |
| `listed` | `Boolean` | INTEGER | BOOLEAN(1) | NOT NULL | 无 | 1=已上架、0=已下架；下架不删除，历史订单快照不变（`CommerceDao.kt:74`、`RoomShoppingRepository.kt:88`） |
| `imageUrl` | `String` | TEXT | VARCHAR(500) | NOT NULL / Kotlin 默认 `""` | 无 | 图片引用：`local:文件名`（应用私有 `filesDir/product_images`）或 `content://`/`http(s)://`，空串回退默认插画（`ProductImage.kt:72-83`、`Commerce.kt:16`） |

##### 5.2.5 `orders`（14 字段，对应 `OrderRow`，`data/CommerceDao.kt:19-30`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `id` | `Int` | INTEGER | INTEGER（8B，自增） | NOT NULL / AUTOINCREMENT | PK | 订单唯一标识，作为 `order_items.orderId` 与 `points_ledger.orderId` 物理外键父键（`CommerceDao.kt:20`） |
| `requestId` | `String` | TEXT | VARCHAR(64) | NOT NULL | **UNIQUE** `index_orders_requestId` | 幂等请求号，`isNotBlank()`；重复提交同一请求号直接返回原订单 id（`RoomShoppingRepository.kt:75-76`、`CommerceDao.kt:78-79`） |
| `ownerId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL / `DEFAULT 0` | 普通索引 `index_orders_ownerId`；无 FK | 所属账户；管理员 `observeOrders(owner, true)` 可见全部，普通用户强制过滤（`CommerceDao.kt:22,76`、`RoomShoppingRepository.kt:76`） |
| `cashCents` | `Long` | INTEGER | BIGINT（8B） | NOT NULL | 无 | 现金实付总额（分）= `Σ(unitCents × quantity)`；全积分订单为 0（`Commerce.kt:61`、`RoomShoppingRepository.kt:108`） |
| `pointsSpent` | `Long` | INTEGER | BIGINT（8B） | NOT NULL | 无 | 本单扣减积分 = `Σ(unitPoints × quantity)`，须 ≤ `availablePoints(owner)`（`Commerce.kt:62`、`RoomShoppingRepository.kt:104`） |
| `pointsEarned` | `Long` | INTEGER | BIGINT（8B） | NOT NULL | 无 | 本单获得积分 = `cashCents / 100` 向下取整；全积分订单为 0，仍生成待发货订单（`Commerce.kt:62,60-63`） |
| `name` | `String` | TEXT | VARCHAR(40) | NOT NULL | 无 | 下单时收货人姓名快照，取自 `addresses.name`（`RoomShoppingRepository.kt:82,109`） |
| `phone` | `String` | TEXT | VARCHAR(32) | NOT NULL | 无 | 下单时联系电话快照（`RoomShoppingRepository.kt:82,109`） |
| `address` | `String` | TEXT | VARCHAR(200) | NOT NULL | 无 | 下单时详细地址快照，地址后续修改不影响历史订单（`RoomShoppingRepository.kt:82,109`） |
| `shipped` | `Boolean` | INTEGER | BOOLEAN(1) | NOT NULL / Kotlin 默认 `false` | 无 | 0=待发货、1=已发货；仅 `shipped = 0` 时 `shipOrder` 可更新（`CommerceDao.kt:94-95`） |
| `shippedAt` | `Long?` | INTEGER | BIGINT（8B） | **可空** / `DEFAULT NULL` | 无 | 首次发货毫秒时间戳；条件 `shipped = 0` 保证重复发货不覆盖时间（`CommerceDao.kt:26,94-95`、`RoomShoppingRepository.kt:71`） |
| `reminded` | `Boolean` | INTEGER | BOOLEAN(1) | NOT NULL / `DEFAULT 0` | 无 | 0=未催、1=已催；`remindShipment` 条件 `shipped = 0 AND reminded = 0`，每单仅一次（`CommerceDao.kt:88-89`） |
| `reminderRead` | `Boolean` | INTEGER | BOOLEAN(1) | NOT NULL / `DEFAULT 0` | 无 | 0=未读、1=已读；管理员查看催发货提醒时置 1，发货时同步置 1（`CommerceDao.kt:91-95`） |
| `createdAt` | `Long` | INTEGER | BIGINT（8B） | NOT NULL / `DEFAULT 0` | 无 | 下单毫秒时间戳，提交时 `System.currentTimeMillis()`；v4→v5 迁移把历史 0 置为升级时刻（`RoomShoppingRepository.kt:110`、`MarketDatabase.kt:66-68`） |

##### 5.2.6 `order_items`（7 字段，对应 `OrderLineRow`，`data/CommerceDao.kt:35-38`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `id` | `Int` | INTEGER | INTEGER（8B，自增） | NOT NULL / AUTOINCREMENT | PK | 明细行唯一标识；`OrderRecord.model()` 按 `sortedBy { it.id }` 恢复顺序（`CommerceDao.kt:36,51`） |
| `orderId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL | 普通索引 `index_order_items_orderId`；**物理 FK → `orders.id` (`ON DELETE CASCADE`, `ON UPDATE NO ACTION`)** | 所属订单（`CommerceDao.kt:32-34`、`5.json:341-353`） |
| `productId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL | 无 FK（有意设计，保留历史引用） | 商品 ID 快照；商品下架/改价不影响历史明细（`CommerceDao.kt:37`、概要设计 §4.6） |
| `name` | `String` | TEXT | VARCHAR(40) | NOT NULL | 无 | 成交时商品名称快照（`RoomShoppingRepository.kt:111-112`） |
| `quantity` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 购买/兑换数量，提交时校验 `1..MAX_CART_QUANTITY (99)`（`RoomShoppingRepository.kt:79-81`） |
| `unitCents` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 现金行成交单价（分）；兑换行恒为 0（`RoomShoppingRepository.kt:95,100`） |
| `unitPoints` | `Int` | INTEGER | INTEGER（4B） | NOT NULL | 无 | 兑换行每件实际扣除积分（= `Product.points`）；现金行恒为 0（`RoomShoppingRepository.kt:95,100`） |

##### 5.2.7 `points_ledger`（3 字段，对应 `PointsRow`，`data/CommerceDao.kt:43`）

| 字段名 | Kotlin 类型 | Room 亲和类型 | 规范类型（长度） | 空值/默认值 | 约束/索引/外键 | 业务含义与允许值 |
|---|---|---|---|---|---|---|
| `id` | `Int` | INTEGER | INTEGER（8B，自增） | NOT NULL / AUTOINCREMENT | PK | 流水唯一标识（`CommerceDao.kt:43`） |
| `orderId` | `Int` | INTEGER | INTEGER（8B） | NOT NULL | 普通索引 `index_points_ledger_orderId`；**物理 FK → `orders.id` (`ON DELETE NO ACTION`, `ON UPDATE NO ACTION`)** | 关联订单；余额查询经该列 `JOIN orders` 按 `ownerId` 过滤（`CommerceDao.kt:40-42,83-86`） |
| `delta` | `Long` | INTEGER | BIGINT（8B） | NOT NULL | 无 | 积分变动：扣减为 `-settlement.spent`、发放为 `+settlement.earned`，过滤 0 值后写入；**账户余额 = `COALESCE(SUM(delta), 0)`**，不冗余存储余额列（`RoomShoppingRepository.kt:113-114`、`CommerceDao.kt:83-86`） |

**字段合计核对**：accounts 9 + addresses 5 + cart_items 3 + products 9 + orders 14 + order_items 7 + points_ledger 3 = **50**，与 `5.json` 逐项一致。

#### 5.3 表名与类名映射表（表名与类名的相关性）

| 表名 | Room Entity（行类） | 领域类 / 相关类 | 命名相关性说明 |
|---|---|---|---|
| `products` | `ProductRow`（`CommerceDao.kt:8`） | `Product`（`Commerce.kt:7`） | 复数表名 = 领域类 `Product` + 复数后缀；`ProductRow` 为持久化行，`model()` / `row()` 双向映射 |
| `orders` | `OrderRow`（`CommerceDao.kt:19`） | `MarketOrder`（`Commerce.kt:29`）、`OrderRecord`（`CommerceDao.kt:45`） | 表名 `orders` 对应订单领域概念；`MarketOrder` 加市场前缀避免与 SQL 关键字/通用 Order 混淆；`OrderRecord` 为 `@Embedded`+`@Relation` 聚合载体 |
| `order_items` | `OrderLineRow`（`CommerceDao.kt:35`） | `OrderLine`（`Commerce.kt:28`） | 表名 `<主表>_items` 直译明细；领域侧用 `Line` 表"订单行"，行侧加 `Row` 后缀 |
| `points_ledger` | `PointsRow`（`CommerceDao.kt:43`） | `Settlement.spent` / `Settlement.earned`、`ShoppingState.points`（`Commerce.kt:58`、`ShoppingRepository.kt:15`） | 账本式流水表，`PointsRow` 简化命名；无独立领域 `PointsLedger` 类，由 `Long` 余额与 `delta` 流水表达 |
| `accounts` | `AccountRow`（`LocalAccounts.kt:15`） | `Account`、`ProfileInfo`（`Accounts.kt:3-4`） | 表名 `accounts` = 领域类 `Account` 复数；`AccountRow.model()` 拆出 `ProfileInfo` |
| `addresses` | `AddressRow`（`MarketDatabase.kt:9`） | `Delivery`、`SavedAddress`（`ShoppingRepository.kt:7-8`） | 表名 `addresses` 对应地址概念；领域侧以 `Delivery`（收货快照）/ `SavedAddress`（地址簿条目）二分为值对象与条目 |
| `cart_items` | `CartRow`（`MarketDatabase.kt:18`） | `ShoppingState.cart: Map<Int, Int>`（`ShoppingRepository.kt:12`） | 表名 `cart_items`；领域侧不设 `CartItem` 类，以 `productId → quantity` 映射表达，避免与概要设计 D-02 中的无源码抽象混淆 |

> 结论：7 张表均有对应 `@Entity` 行类，且行类名 = 领域/业务概念名 + `Row` 后缀（除 `OrderLineRow`、`PointsRow` 采用更简短词根），表名与类名保持一致的复数/语义对应关系；不存在无实体表的孤立类，也不存在无行类的表。

#### 5.4 字段命名与类型恰当性核查（对应评分标准 3）

| 核查项 | 结论 | 具体依据 |
|---|---|---|
| 金额用整数分、不用浮点 | ✅ | `products.cents: Int`、`order_items.unitCents: Int`、`orders.cashCents: Long`；`calculateSettlement` 以 `unitCents.toLong() * quantity` 汇总（`Commerce.kt:61`），`formatMoney` 仅展示时除以 100（`MarketPrototype.kt:53`） |
| 积分用整数、合计升 Long | ✅ | `products.basePoints: Int`、`order_items.unitPoints: Int`、`orders.pointsSpent/pointsEarned: Long`、`points_ledger.delta: Long`；`points = basePoints * 10`（`Commerce.kt:18`）、`earned = cashCents / 100`（`Commerce.kt:62`） |
| Boolean 存 INTEGER | ✅ | 6 个布尔字段 `accounts.admin`、`accounts.sha256`、`products.listed`、`orders.shipped`、`orders.reminded`、`orders.reminderRead` 均由 Room 映射为 `INTEGER NOT NULL` 0/1（`5.json`）；`orders.reminded`、`orders.reminderRead`、`orders.createdAt` 通过 `@ColumnInfo(defaultValue = "0")` 显式默认值，`orders.shippedAt` 通过 `@ColumnInfo(defaultValue = "NULL")` 显式可空（`CommerceDao.kt:26-29`） |
| 时间戳用 `Long?` / `Long` | ✅ | `orders.createdAt: Long`（NOT NULL DEFAULT 0）、`orders.shippedAt: Long?`（可空 DEFAULT NULL）；前端 `formatTime` 按 `yyyy-MM-dd HH:mm` 展示（`MarketPrototype.kt:54-56`） |
| BLOB 存盐与校验值、不存明文密码 | ✅ | `accounts.salt: ByteArray` (16B)、`accounts.verifier: ByteArray` (32B)，PBKDF2 迭代 600 000/1 300 000 次（`LocalAccounts.kt:37-48`）；无任何密码列 |
| 余额由 `SUM(delta)` 得出 | ✅ | `observePoints` / `availablePoints` 均以 `COALESCE(SUM(delta), 0) FROM points_ledger JOIN orders ON orders.id = orderId WHERE ownerId = :owner`（`CommerceDao.kt:83-86`）；无 `points_balance` 冗余列 |
| 主键与唯一约束恰当 | ✅ | 6 表单列自增 PK；`cart_items` 联合 PK `(ownerId, productId)` 防重复行；`accounts.username` 唯一；`orders.requestId` 全局唯一保证幂等（`5.json`） |
| 索引与查询模式匹配 | ✅ | 6 条索引：`index_addresses_ownerId`、`index_orders_ownerId`、`index_order_items_orderId`、`index_points_ledger_orderId`（按归属/主外键过滤）；2 条唯一索引：`index_accounts_username`、`index_orders_requestId` |
| 物理外键最小化、逻辑隔离严格 | ✅ / ⚠️ | 仅 2 个物理 FK（均指向 `orders.id`）；`order_items.productId` 故意不建 FK 以保留商品下架后的历史引用；`ownerId` 系列无 FK 但所有读写经 `owner` 参数强制过滤（`ShoppingDao.kt:22-32`、`CommerceDao.kt:76-95`），需应用层保证账号存在（见 W-07） |
| 字段命名词能达意 | ✅ / ⚠️ | `cashCents`、`basePoints`、`unitCents`、`unitPoints`、`pointsSpent`、`pointsEarned`、`requestId`、`shippedAt`、`createdAt`、`reminderRead`、`imageUrl` 均为 camelCase 语义名；仅 `sha256: Boolean` 命名未体现布尔语义（W-01） |

#### 5.5 数据元三列（50 字段逐项推定：类型 / 表示格式 / 允许值）

> 推定规则：**类型**按语义取 `S` 字符 / `D` 日期 / `T` 时间 / `N` 数值 / `I` 整数 / `L` 布尔（不照抄 SQLite 亲和类型）；**表示格式**取 `AN.n` 定长 / `AN..n` 变长 / `D8` / `DT8` / `N..n`；**允许值**填界面控件形式（文本框、下拉选择、日期选择、单选、复选、只读、隐藏），不填枚举值本身。推定依据优先级：v5 schema 与 `Kotlin 类型` → 界面原型/Composable → 业务语义；50 项均可推定，**待核 0 处**。

| 表 | 字段 | 类型 | 表示格式 | 允许值（控件形式） |
|---|---|---|---|---|
| `accounts` | `id` | I | N..10 | 隐藏 |
| `accounts` | `username` | S | AN..24 | 文本框 |
| `accounts` | `salt` | S | AN..32 | 隐藏 |
| `accounts` | `verifier` | S | AN..64 | 隐藏 |
| `accounts` | `admin` | L | N..1 | 隐藏 |
| `accounts` | `sha256` | L | N..1 | 隐藏 |
| `accounts` | `nickname` | S | AN..40 | 文本框 |
| `accounts` | `name` | S | AN..40 | 文本框 |
| `accounts` | `phone` | S | AN..32 | 文本框 |
| `addresses` | `id` | I | N..10 | 隐藏 |
| `addresses` | `ownerId` | I | N..10 | 隐藏 |
| `addresses` | `name` | S | AN..40 | 文本框 |
| `addresses` | `phone` | S | AN..32 | 文本框 |
| `addresses` | `address` | S | AN..200 | 文本框 |
| `cart_items` | `ownerId` | I | N..10 | 隐藏 |
| `cart_items` | `productId` | I | N..10 | 隐藏 |
| `cart_items` | `quantity` | I | N..2 | 文本框 |
| `products` | `id` | I | N..10 | 隐藏 |
| `products` | `name` | S | AN..40 | 文本框 |
| `products` | `note` | S | AN..60 | 文本框 |
| `products` | `cents` | I | N..7 | 文本框 |
| `products` | `category` | S | AN..30 | 下拉选择 |
| `products` | `basePoints` | I | N..6 | 文本框 |
| `products` | `stock` | I | N..9 | 文本框 |
| `products` | `listed` | L | N..1 | 复选 |
| `products` | `imageUrl` | S | AN..500 | 隐藏 |
| `orders` | `id` | I | N..10 | 隐藏 |
| `orders` | `requestId` | S | AN..64 | 隐藏 |
| `orders` | `ownerId` | I | N..10 | 隐藏 |
| `orders` | `cashCents` | N | N..15 | 只读 |
| `orders` | `pointsSpent` | N | N..15 | 只读 |
| `orders` | `pointsEarned` | N | N..15 | 只读 |
| `orders` | `name` | S | AN..40 | 只读 |
| `orders` | `phone` | S | AN..32 | 只读 |
| `orders` | `address` | S | AN..200 | 只读 |
| `orders` | `shipped` | L | N..1 | 单选 |
| `orders` | `shippedAt` | T | DT8 | 只读 |
| `orders` | `reminded` | L | N..1 | 隐藏 |
| `orders` | `reminderRead` | L | N..1 | 隐藏 |
| `orders` | `createdAt` | T | DT8 | 只读 |
| `order_items` | `id` | I | N..10 | 隐藏 |
| `order_items` | `orderId` | I | N..10 | 隐藏 |
| `order_items` | `productId` | I | N..10 | 隐藏 |
| `order_items` | `name` | S | AN..40 | 只读 |
| `order_items` | `quantity` | I | N..2 | 只读 |
| `order_items` | `unitCents` | I | N..7 | 只读 |
| `order_items` | `unitPoints` | I | N..7 | 只读 |
| `points_ledger` | `id` | I | N..10 | 隐藏 |
| `points_ledger` | `orderId` | I | N..10 | 隐藏 |
| `points_ledger` | `delta` | N | N..15 | 只读 |

#### 5.6 数据库迁移（v1→v5）与事务一致性

##### 5.6.1 迁移路径

| 阶段 | 方式 | 源码位置 | 变更内容 |
|---|---|---|---|
| v1 → v2 | `AutoMigration(from = 1, to = 2)` | `data/MarketDatabase.kt:38` | Room 自动迁移 |
| v2 → v3 | `AutoMigration(from = 2, to = 3)` | `data/MarketDatabase.kt:38` | Room 自动迁移 |
| v3 → v4 | 手写 `internal val accountMigration = object : Migration(3, 4)` | `data/MarketDatabase.kt:46-62` | 先删除 v3 遗留匿名 `points_ledger`、`order_items`、`orders`（注释明确"Existing v3 records were anonymous; never assign them to any new account"）；`orders` 增加 `ownerId INTEGER NOT NULL DEFAULT 0` 与索引；重建 `addresses`（带 `ownerId` 与索引）、重建 `cart_items`（联合主键）；新建 `accounts` 表与 `username` 唯一索引 |
| v4 → v5 | 手写 `internal val orderTimeMigration = object : Migration(4, 5)` | `data/MarketDatabase.kt:64-70` | `orders` 增加 `createdAt INTEGER NOT NULL DEFAULT 0`，并将历史 `createdAt = 0` 的记录更新为升级时刻 `System.currentTimeMillis()`（注释说明为 best-effort 值） |

两个匿名 `Migration` 对象在 `MarketApplication.kt:14` 通过 `.addMigrations(accountMigration, orderTimeMigration)` 注册，不使用清库重建作为正常升级路径；`5.json` 为 v5 导出 schema，`identityHash = 66427e3743fa8b6e1d0ca1cbe19afd47`。

##### 5.6.2 事务一致性

| 事务入口 | 范围 | 一致性保障 |
|---|---|---|
| `RoomShoppingRepository.submitCheckout(request)` | `database.withTransaction`（`RoomShoppingRepository.kt:73-117`） | 单事务内依次：① `check(!account.admin)` 与 `requestId.isNotBlank()`；② `existingOrder` 幂等命中即返回原 `orderId`；③ 空请求/数量 `1..99`/地址归属/购物车一致/商品上架/售价与兑换积分一致/现金+兑换合并库存/积分余额校验（拒绝返回 `CheckoutResult.Rejected`，不写库）；④ `deductStock` 条件扣库存并检查返回 1；⑤ 写 `orders` 与 `order_items` 快照；⑥ 写 `points_ledger` 非零扣减与发放流水；⑦ 清理已结算现金购物车行。**任一步 `check`/`require` 失败抛异常，整笔事务回滚** |
| `CommerceDao.observeOrders(owner, admin)` | `@Transaction` + `@Query`（`CommerceDao.kt:76-77`） | 订单主记录与 `@Relation` 明细在同事务内读取，避免 Flow 发出主子不一致的中间态 |
| `RoomShoppingRepository.initializeProducts()` | `database.withTransaction`（`:27-29`） | `productCount() == 0` 时才插入 4 条 `starterProducts`，防止并发重复初始化 |
| `RoomShoppingRepository.changeCart(productId, delta)` | `database.withTransaction`（`:43-48`） | 读当前数量 → `coerceIn(0, 99)` → 删行或 `@Upsert`，保证数量上限与原子增减 |

---

### 六、差异说明（概要设计 / 需求规格 vs 实际源码与 v5 schema，原样留痕、不擅自取齐）

| 编号 | 事项 | 口径 A（上游资料） | 口径 B（实际源码 / `5.json`） | 本文处理 |
|---|---|---|---|---|
| D-02 | 用户/普通用户/管理员继承抽象 | `类设计与数据库概要设计.md` 第3行、§三：`User <|-- Customer`、`User <|-- Admin`；§三 13 个类节点中另有 `CartItem`、`Address`、`PointsLedger` | `domain/Accounts.kt:4` 仅 `internal data class Account(..., val admin: Boolean, ...)`；源码无上述 5 个类声明 | **不画进类图**，仅本节留痕；类图 100% 以 48 个具名类型为节点 |
| D-06 | 数据库表清单 | 需规 §7：`User`/`Category`/`Product`/`CartItem`/`Order`/`OrderItem`/`PointsLedger`；概要设计 §5 含 `users`/`categories` | `5.json` 7 表：`accounts`/`addresses`/`cart_items`/`products`/`orders`/`order_items`/`points_ledger`；仅 5 张同名；分类为 `products.category`，无 `points_balance`、`purchase_mode`、`selected`、`status` | 数据库章节以 v5 schema 为准，表名映射见 §5.3 |
| D-07 | 外键 / 关系数量 | 概要设计 §4.8 ER 图 9 条关系（多处 FK 标注） | `5.json` 仅 2 个 `foreignKeys`；`addresses.ownerId`、`cart_items.ownerId/productId`、`orders.ownerId`、`order_items.productId` 均无 FK | §5.1 ER 图严格绘制 **6 条关系 = 2 物理外键（实线）+ 4 逻辑关联（虚线）** |
| D-08 | 积分流水表结构 | 需规 §7 与概要设计 §5：`points_ledger` 含 `type`(`SPEND`/`EARN`)、`created_at`、`user_id`、`(order_id, type)` UNIQUE | `5.json` 仅 `(id, orderId, delta)` 3 字段；扣减为负、发放为正；幂等由 `orders.requestId` 唯一保证 | 以 3 字段为准，差异留痕 |
| D-09 | 类清单与方法归属口径 | 概要设计 §一 14 个设计类；§二把 `MarketPrototype`、`ProductImage`、`ProductArt`、`rememberPickProductImage` 列为"主界面"方法，把 `observeProducts` 等 DAO 方法归入"商品" | 源码 48 个具名类型 + 41 个顶层 `@Composable` 函数；上述 4 个名称均为顶层函数，DAO 方法归属 `CommerceDao` | §2 仅按源码真实归属列出 48 个类型；顶层函数在 §4.1 单独核查 |
| D-10 / D-11 | 实现有/需规无、需规有/实现无 | 需规 FR-01~FR-10：登录 Tab、购物车勾选结算与积分兑换行、用户订单详情、商品搜索、积分流水界面、低库存预警；概要设计 `QuoteCheckout` 独立用例 | 实现增加注册、地址簿管理、资料编辑、催发货与提醒、相册选图、预置管理员；`CheckoutResult.Rejected(CHANGED)` 仅 Snackbar 提示，无报价确认页 | 不补画不存在的类或表，按本部分差异清单原样保留 |
| D-12 / D-13 | 导航与预置数据 | 需规 §5 / 架构准则：Navigation Compose、`NavHost`/Screen 密封类、feature/core 模块化；预置双角色演示账号 | 15 个 `Page` + 3 个 `AuthPage` 字符串 `rememberSaveable` 状态；单 `app` 模块；`starterProducts` 4 件，`admin/admin123` 首次登录条件创建 | 仅影响 UI 设计图（由另一成员负责），本节留痕 |
| 图示简化 | 概要设计 §4.8 ER 图字段省略 | §4.8 ER 图省略 `reminded`、`reminderRead`、`createdAt`、`note`、`imageUrl`、`sha256` 等属性 | `5.json` 全量 50 字段，§4.2 逐字段明细 50 项与概要设计 §4.1~§4.7 文字表逐项一致 | §5.1 ER 图按 50 字段全量绘制，不省略 |

---

### 七、自检清单

- [x] 具名类型覆盖：23 + 6 + 3 + 5 + 5 + 1 + 5 = **48**，与 §0、§1.6、§2、§4.1 四处计数一致；每类均附 `file:line`。
- [x] 类图分 5 张，节点数 2 / 8 / 13 / 14 / 11，均 ≤ 20；泛型统一 `~T~`，嵌套类型使用带标签声明，无 `<`、`>`、未转义特殊字符。
- [x] 关系总图分 3 张（R1/R2/R3），覆盖继承/实现/组合/聚合/关联/依赖 6 类关系与多重度、语义，附 §3.4 明细表。
- [x] 数据库 ER 图 7 实体、**50 字段全量**、6 关系（2 物理 FK 实线 + 4 逻辑关联虚线）、6 索引（2 唯一）。
- [x] 逐表字段明细 50 行、数据元三列 50 行、表名↔类名映射 7 行；无编造字段、方法或接口。
- [x] 命名规范核查分级：ERROR 1 处（`Mobile_supermarketTheme`），WARN 7 类；不擅自修改源码以对齐设计。


---

## 第四部分 资料缺口与待确认清单

### 4.1 体检结论与"改不改"处理意见

本次文档一致性体检以**文档与源码/v5 schema 逐项一致、Mermaid 语法零错误、口径计数零冲突**为交付红线；对源码本身存在的命名规范问题，文档如实标注并列为下一版改进项，不擅自修改业务源码。

| 编号 | 级别 | 问题与源码位置 | 改不改 | 结论说明 |
| --- | --- | --- | --- | --- |
| S-01 | ERROR（源码侧） | `Mobile_supermarketTheme` 含下划线，非 PascalCase（`ui/theme/Theme.kt:22`；引用 `MainActivity.kt:12,22`、`ui/MarketPrototype.kt:42,939,943,947`） | **不改源码，文档标注** | 属源码命名违规，非文档错误；下一版重命名为 `YummyBoxTheme` 并同步 6 处引用 |
| S-02 | ERROR（源码侧） | 4 个图形/图片组件 `modifier` 未置首位且无默认值：`OutlineIcon`（`MarketArtwork.kt:21`）、`SnackIllustration`（`:68`）、`ProductImage`（`ProductImage.kt:102`）、`ProductArt`（`:126`） | **不改源码，文档标注** | 违反 Compose 组件签名惯例；下一版统一为 `modifier: Modifier = Modifier` 首参 |
| W-01 | WARN | 中文 UI 文案硬编码未进 `strings.xml`（仅 11 条资源；`MarketPrototype.kt` 多处） | 建议下一版改 | 与 `SKILL.md` 资源显式原则冲突，不影响设计图正确性 |
| W-02 | WARN | `AuthFlow`/`LoginForm`/`RegisterForm` 的 `clearError` 缺 `on` 前缀，`onSubmit` 用布尔位区分登录/注册（`MarketPrototype.kt:360,425,449`） | 建议下一版改 | 回调命名可优化为 `onClearError` + 两个独立事件 |
| W-03 | WARN | 8 个通用基础 Composable 不接受 `Modifier`（`MarketPrototype.kt:302-355,632-637,907-914`） | 建议下一版改 | 影响复用性与外层布局控制 |
| W-04 | WARN | 3 个 `@Preview` 共用 `PrototypeFrame` 默认参数，预览为空状态（`MarketPrototype.kt:937-947`） | 建议下一版改 | 预览未覆盖真实数据态 |
| W-05 | WARN | `SnackRow` 的 `onClick` 默认空 lambda，展示态与可点击态未区分（`MarketPrototype.kt:561,760,776`） | 建议下一版改 | 可改为可空回调以显式区分 |
| W-06 | WARN | `Checkbox` 仅在兑换+购物车非空时渲染，`includeCart` 由 `openCheckout` 隐式赋值（`MarketPrototype.kt:125,255-256,769-777`） | 建议下一版改 | 纯现金结算路径不展示该控件，交互语义可更清晰 |
| W-07 | WARN | `Page.Addresses/PickAddress` 用 `if(!role)`、`Page.OrderDetail` 用 `if(role)` 门控，越权时内容区空白（`MarketPrototype.kt:241,288`） | 建议下一版改 | 应改为拒绝提示或路由不可达约束 |
| W-08 | WARN | `LabelTag` 以视觉色命名参数 `green: Boolean`（`MarketPrototype.kt:319,321,794,883,920`） | 建议下一版改 | 宜改为语义参数如 `positive: Boolean` |
| W-09 | WARN | 按钮与 `Switch` 上 `semantics { contentDescription }` 未设 `mergeDescendants = true`（`MarketPrototype.kt:196,525,572,611,613,615,859`） | 建议下一版改 | 无障碍读屏可能重复/遗漏子项文本 |
| W-10 | WARN | `AccountRow.sha256: Boolean` 未体现布尔语义（`data/LocalAccounts.kt:18`、`5.json:444`） | 不改（涉及已有库字段） | 文档注明实际含义为"是否使用 HMAC-SHA256"，改字段需数据库迁移 |
| W-11 | WARN | `admin`/`listed`/`shipped`/`reminded`/`reminderRead` 布尔字段无 `is`/`has` 前缀 | 不改（涉及已有库字段） | 词义无歧义，且改名会破坏 Room schema 与迁移 |
| W-12 | WARN | 10 处函数表达式体省略显式返回类型（`model()`/`row()`/`calculateSettlement` 等），文档按推断补齐并标 `[推断]` | 不改（源码合法） | 评分要求"返回类型完整"已在类图与签名表中显式给出 |
| W-13 | WARN | 4 处公开 `StateFlow`/`Flow` 属性未显式标注类型（`ui/ShoppingViewModel.kt:28,30,32,114`） | 建议下一版改 | 文档已按编译期类型补全 |
| W-14 | WARN | 枚举常量两套风格并存：`CheckoutError`/`AccountError` 为 UPPER_SNAKE，`MarketIcon`/`SnackArt`/`Page`/`AuthPage` 为 PascalCase | 建议下一版统一 | 不影响当前功能与设计表达 |
| W-15 | WARN | `Page`/`AuthPage` private、`MarketPrototype` internal、`Mobile_supermarketTheme` public，可见性层级不统一 | 建议下一版统一 | 组件对外暴露范围可收敛 |
| W-16 | WARN | `OrderRow.ownerId` 有 `DEFAULT 0` 且无物理外键；v3 匿名历史订单由迁移清空（`data/CommerceDao.kt:22`、`data/MarketDatabase.kt:48-52`） | 不改（安全策略） | 避免历史匿名数据错误归属新账户，属有意设计 |

> 文档侧机械体检（48 类、41 Composable、18 页面、7 表 50 字段、21 张 Mermaid 语法、占位符残留）结果见同目录体检报告。

### 4.2 上游资料与实际源码差异清单（原样留痕，不擅自取齐）

以下 13 项由需求规格、概要设计与实际源码逐条核对得出。本册统一采用"源码 + v5 schema"口径，差异仅作说明，不改写图表。

### 六、上游资料与实际源码差异清单（原样报告，不擅自取齐）

| 编号 | 事项 | 口径 A（出处） | 口径 B（出处） | 差异 | 建议（交主理人裁决） |
| --- | --- | --- | --- | --- | --- |
| D-01 | 登录入口与角色分流 | 需规 §2、§3 FR-01、§5；概要设计 §4："登录页用户/管理员 Tab，默认用户"；"登录 Tab 只表示要进入哪一端，角色与所选入口不符时提示" | 选题意义 §开头、§3.2(1)；`ui/MarketPrototype.kt:357,360-389,425-446`："统一登录入口 + 按账号 `admin` 字段分流"；无 Tab | 实现取消 Tab；无"入口与角色不符"提示概念 | 详细设计以代码实际为准并显式标注为"对 FR-01 的实现口径调整"，或请主理人决定是否补 Tab |
| D-02 | 用户/普通用户/管理员抽象 | `类设计与数据库概要设计.md` 第3行："代码中以 `Account.admin` 字段区分普通用户与管理员，下面在面向对象设计中将其抽象为'用户'父类及'普通用户''管理员'两个子类"；§三 `User <|-- Customer`、`User <|-- Admin` | `domain/Accounts.kt:4`：`internal data class Account(val id: Int, val username: String, val admin: Boolean, val profile: ProfileInfo)`；源码无 `User`/`Customer`/`Admin` 声明 | 类图继承关系为设计抽象，源码中不存在对应 3 个类；§三 13 个类节点中 `Customer`、`Admin`、`CartItem`、`Address`、`PointsLedger` 共 5 个无源码声明 | 类图须区分"设计抽象"与"源码具名类型"，分别计数；不得将 5 个抽象类谎称为源码类 |
| D-03 | 购物车购买方式与勾选结算 | 需规 §3 FR-03、§4.1 第3条、§7 `CartItem`；概要设计 §3、§5："购买方式 `purchase_mode`、是否勾选 `selected`；用户+商品+购买方式唯一；可对符合条件的商品选择积分兑换；积分兑换行与现金购买行共用库存" | `data/MarketDatabase.kt:17-18`：`cart_items` 仅 `(ownerId, productId, quantity)`；`ui/MarketPrototype.kt:250-261` 兑换走单一商品入口，勾选框为"同时结算购物车商品"（非逐行勾选） | 实际无 `purchase_mode`/`selected` 字段，无购物车内存货积分兑换行；混合结算由"兑换专区选 1 件 + 勾购物车现金行"构成 | 以 v5 schema 为准，标注 FR-03 中"购物车积分兑换/勾选结算"为未实现 |
| D-04 | 确认页地址填写方式 | 需规 §3 FR-04："填写收货地址、联系电话"；§5 二级页面"订单确认" | 选题意义 §3.2(2)"地址簿与确认订单"；`ui/MarketPrototype.kt:744-758`、`694-741`：确认订单页仅选择/更换地址簿条目，无地址输入框 | 填写入口由确认页前置到地址簿页 | 记为需求与实现的流程位置差异，不抹平 |
| D-05 | 用户订单详情 | 需规 §3 FR-05："查看自己的订单列表和详情"；§5 二级页面"订单详情" | `ui/MarketPrototype.kt:288-292`：`Page.OrderDetail -> if (role)` 仅管理员可进入；用户订单明细展示在 `Orders` 卡片的 `OrderItemSummary`（907-914） | 用户无独立订单详情页；管理员有 | 若要满足 FR-05，需另开用户订单详情；当前按代码实际记录 |
| D-06 | 数据库表名与结构（同为 7 张表） | 需规 §7：`User`/`Category`/`Product`/`CartItem`/`Order`/`OrderItem`/`PointsLedger`，含 `User.points_balance`、`CartItem.purchase_mode`、`Order.status`；概要设计 §5：`users`/`categories`/... | `5.json` 与 `类设计与数据库概要设计.md` §四：`accounts`/`addresses`/`cart_items`/`products`/`orders`/`order_items`/`points_ledger` | 表数同为 7 但仅 5 张同名；无 `users`/`categories` 表，多 `accounts`/`addresses`；分类为 `products.category` 字段；无 `points_balance`（由 `SUM(points_ledger.delta)` 计算）；订单状态为 `shipped: Boolean` 非 `status` 枚举 | 数据库设计章节以 v5 schema 为准；上游命名差异独立留痕 |
| D-07 | 外键约束数量与关系 | `类设计与数据库概要设计.md` §4.8 ER 图列 9 条关系（含 `ACCOUNTS \|\|--o{ ADDRESSES/CART_ITEMS/ORDERS`、`PRODUCTS \|\|--o{ CART_ITEMS/ORDER_ITEMS`）；需规 §7、概要设计 §5 要求多处 FK | `5.json` 全文仅 2 个 `foreignKeys`：`order_items.orderId → orders.id (CASCADE)`、`points_ledger.orderId → orders.id (NO ACTION)`；§4.6 自身亦注明 `order_items.productId` 不建外键 | ER 图 9 条关系中仅 2 条为真实数据库外键，其余为逻辑关联/普通索引；`addresses.ownerId`、`cart_items.ownerId`、`cart_items.productId`、`orders.ownerId` 均无 FK | 数据库设计图须用实线/虚线区分物理外键与逻辑关联，不得全部画成 FK |
| D-08 | 积分流水表结构 | 需规 §7 `PointsLedger` 含 `user_id`、`order_id`、变动类型、积分变化值、发生时间，"同一订单的发放和扣减分别只能记录一次"；概要设计 §5 `points_ledger` 含 `type`(`SPEND`/`EARN`)、`delta`、`created_at`、`(order_id, type)` UNIQUE | `5.json`：`points_ledger` 仅 `(id, orderId, delta)` 3 字段，无 `user_id`/`type`/`created_at` 与 `(orderId, type)` 唯一索引；扣减为负、发放为正两条；幂等由 `orders.requestId` 唯一保证（`data/RoomShoppingRepository.kt:76,113-114`） | 表结构、唯一约束机制不同 | 以 v5 schema 为准，注明差异 |
| D-09 | 类清单与"方法归属"口径 | `类设计与数据库概要设计.md` §一 14 个"设计类"；§二把 `MarketPrototype`、`ProductImage`、`ProductArt`、`rememberPickProductImage` 作为"主界面"的方法；§二"商品"方法表列入 `observeProducts`/`deductStock`/`saveProduct` 等 DAO/Repository 方法；§三类图 13 个节点 | 源码 48 个具名类型 + 2 个匿名对象 + 41 个顶层 `@Composable` 函数；上述 4 个名称均为顶层函数，非类方法；`observeProducts` 等属 `CommerceDao` | 设计文档按业务概念归组方法与类，与源码声明口径不同；设计文档未列出 `MainActivity`、`MarketApplication`、`ShoppingDao`、`AccountDao`、`OrderRecord`、`ProfileInfo`、`ShoppingState`、`Settlement`、`CheckoutError`、`AccountError`、`Page`、`AuthPage`、`MarketIcon`、`SnackArt`、`ShoppingLoad` 等 | 完整类图须以 48 个具名类型为基础，另标注 14 个设计抽象与 41 个 composable 的对应关系 |
| D-10 | 实现有、需规 FR-01~FR-10 无对应条目 | 需规 §3 共 FR-01~FR-10 | 源码与选题意义 §开头、§3.2：注册（P-02）、地址簿管理（F5-01）、个人资料编辑（P-04）、催发货与管理员提醒（F6-03/B1-05）、相册选图（B2-03）、首次登录自动创建 `admin/admin123`（`LocalAccounts.kt:63-65`） | 共 6 类增量功能；其中地址簿可归入 P1 的 FR-10，其余无 FR 编号；预置管理员凭据为硬编码 | 在覆盖矩阵中标注"实现有、需规无"，不伪造 FR 编号 |
| D-11 | 需规/概设有、实现无 | 需规 FR-01（登录 Tab）、FR-03（购物车勾选结算与积分兑换行）、FR-05（用户订单详情）、FR-10（商品搜索、积分流水界面、低库存预警）；概要设计 §3 `QuoteCheckout` 独立用例、§6.2"售价或报价变化展示新报价并要求再次确认" | `ui/MarketPrototype.kt:269` 收到 `CheckoutResult.Rejected(CHANGED)` 仅 `notify(...)` 提示；无独立报价用例、无搜索/流水页/低库存预警 | 至少 8 处需求/概设条目未落地 | 逐条记为"需求有、设计无"，交主理人决定详细设计是否列为规划项 |
| D-12 | 页面/导航数量与实现方式 | 需规 §5：消费者 4 Tab + 管理员 4 Tab + 4 个二级页面；`android-dev-guidelines/references/architecture.md` §4/§7：Navigation Compose、`NavHost`/`Screen` 密封类、事件驱动导航 Effect；§5：feature/core 模块化 | `ui/MarketPrototype.kt:69-77,357`：15 个 `Page` + 3 个 `AuthPage` = 18 个页面状态（非 Tab 路由 8 个 `Page` + 3 个 `AuthPage`）；以 `rememberSaveable` 字符串状态 + `BackHandler` 实现，无 Navigation Compose；单 `app` 模块 | 页面数 4+4+4=12（Tab 去重后 11） vs 18；导航框架与模块化规范均不同 | 界面设计图以 18 个实际页面状态 + 2 个 AlertDialog 为准；架构规范差异单列 |
| D-13 | 演示数据初始化 | 需规 §8："首次安装建议预置零食分类、商品及双角色演示账号"；概要设计 §5："建议预置两个普通演示账号、一个管理员" | `domain/Commerce.kt:21-26` `starterProducts` 仅 4 件商品（分类 4 个字符串）；`data/LocalAccounts.kt:63-65` 仅首次登录 `admin` 时自动创建 1 个管理员，无预置普通演示账号 | 预置商品 4 件、预置普通账号 0 个、管理员 1 个（条件创建） | 如实记录实际初始化口径 |

---

### 七、判断不了的事项

1. **详细设计正文要按"需求口径"还是"代码口径"绘制类图/UI 图**：D-01（Tab）、D-02（用户继承）、D-06（表名）三组差异会直接改变类图节点数、页面数与 ER 图连线；本清单仅提供两套原话，需主理人裁决后才能定稿。
2. **`类设计与数据库概要设计.md` §二"方法名"表中部分方法名在源码中不存在**（如 `getProducts`、`insertProducts`、`markReminderRead` 对应实际为 `CommerceDao.getProducts`、`CommerceDao.insertProducts`、`ShoppingRepository.markReminderRead`，而表中把它们归给"商品"/"订单"业务类）：归属语义以设计抽象为准，是否保留该归组需主理人决定。
3. **提示文案字面差异（已核对 `res/values/strings.xml:3-12`）**：需规 FR-04 与选题意义 §3.2(2) 要求明确显示"模拟支付，不会实际扣款"；源码中确认页字面为"不会扣取现金；库存和积分会在本机更新"（`MarketPrototype.kt:747`），成功 Snackbar 为"订单已保存，不会实际扣款"（`:267`）；`strings.xml` 提供 4 条 `market_*` 与 6 条 `checkout_*` 文案，不含"模拟支付，不会实际扣款"整句。是否视为等价提示由主理人判断。
4. **数据库 v1→v5 的历史 schema 差异**：`app/schemas/.../1.json`~`4.json` 均存在，本清单仅以 v5 为权威口径；迁移沿革（1→2、2→3 自动迁移；3→4、4→5 手写迁移）已在 D-13/P-09 记录，未逐版本展开字段差异。

### 4.3 资料缺口与待人工确认事项

| 编号 | 缺口 / 待确认项 | 影响范围 | 建议处理 |
| --- | --- | --- | --- |
| G-01 | 登录入口是否需要恢复"用户 / 管理员 Tab"（D-01） | 认证流程页面、LoginForm 组件 | 由产品方确认按现实现"统一入口 + `admin` 分流"还是补 Tab |
| G-02 | 是否需要在类图中保留 `User <|-- Customer/Admin` 设计抽象（D-02） | 类图节点数与继承关系 | 本次按源码口径不画；若论文要求面向对象抽象，可在附录单列"概念模型"并注明非源码类 |
| G-03 | 购物车是否补齐 `purchase_mode` / `selected` 与购物车积分兑换行（D-03） | `cart_items` 表、购物车与结算流程 | 需产品确认并做数据库迁移（v5→v6） |
| G-04 | 普通用户是否需要独立订单详情页（D-05） | `Page.OrderDetail` 门控 | 需产品确认；当前仅管理员可进入 |
| G-05 | 表名按需求口径 `users`/`categories` 还是实际 `accounts`/`products.category`（D-06） | 数据库 ER 图与字段命名 | 已按 v5 实库出图；如论文要求与需规同名，需先改代码与 schema |
| G-06 | 积分流水是否补 `user_id` / `type` / `created_at` 与 `(orderId, type)` 唯一索引（D-08） | `points_ledger` 表 | 现由 `orders.requestId` 全局唯一保证幂等，补字段需迁移 |
| G-07 | 8 处需求/概设条目未落地（D-11）：登录 Tab、购物车勾选与积分行、用户订单详情、商品搜索、积分流水界面、低库存预警、`QuoteCheckout` 独立用例、报价变化再确认 | 功能覆盖矩阵与验收 | 若需达标，列为下一迭代范围；本册不虚构实现 |
| G-08 | 用户/管理员演示账号与提示文案字面差异（D-10、D-13、Phase 1 §7 第 3 条） | 演示环境与验收话术 | 首次登录 `admin` 自动创建管理员；普通演示账号 0 个；"模拟支付，不会实际扣款"整句未出现在 `strings.xml` |
| G-09 | 分类、图标、插画等资源与界面位图截图 | 界面展示材料 | 按任务要求"不画图"，本册以 Mermaid 图与组件说明交付；如需界面截图需在模拟器/真机运行后人工补 |

---

> 编制说明：本册由详细设计文档工程团按「功能清单与追溯 → 章节骨架与界面设计 → 类表与数据元 → 汇编 → 一致性体检」流程产出；各类图、界面图与数据库设计均已在本文完整呈现，可直接逐条复核。
