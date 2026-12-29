# 自选超市 APP 详细设计说明书

## 第 1 章 详细设计概述

### 1.1 设计依据与范围

本设计依据系统需求规格、概要设计及实际实现编制。系统采用 Kotlin 语言开发，以 Jetpack Compose 与 Material 3 构建用户界面，采用 Room 持久化库管理本地 SQLite 数据库 `market.db`（版本 5）。系统为单机应用，不依赖后端服务；依据账号角色字段区分普通用户与管理员，用户私有数据按 `ownerId` 隔离。

### 1.2 系统构成

系统主模块包含 17 个 Kotlin 源文件，定义 48 个具名类型与 41 个顶层组合函数，提供 18 个页面状态；数据库包含 7 张业务表、50 个字段、6 个索引与 2 个物理外键。各类设计对象数量如表 1-1 所示。

表 1-1 详细设计对象统计

| 设计对象     | 数量 | 说明                                                                                     |
| ------------ | ---: | ---------------------------------------------------------------------------------------- |
| 具名类型     |   48 | 含 23 个数据类、6 个枚举类、3 个密封接口、5 个数据对象、5 个普通类、1 个抽象类、5 个接口 |
| 顶层组合函数 |   41 | 页面级组件 16 个、路由容器 3 个、通用与预览组件 22 个                                    |
| 页面状态     |   18 | 认证流程 3 个，主页面 15 个                                                              |
| 数据库业务表 |    7 | 共 50 个字段、6 个索引、2 个物理外键                                                     |

## 第 2 章 系统类图设计

系统按领域层、数据层、界面层与入口层组织，共包含 48 个具名类型，其中数据类 23 个、枚举类 6 个、密封接口 3 个、数据对象 5 个、普通类 5 个、抽象类 1 个、普通接口 5 个。类图中同一类型的成员以分号分隔排布，泛型以 `~T~` 表示，方法返回类型按 UML 记法置于参数表之后，与源码中的冒号声明一一对应。

### 2.1 分层类图

入口组装层由应用入口与应用对象构成，负责界面宿主创建、账户服务装配与数据库构建，如图 2-1 所示。

```mermaid
classDiagram
direction TB
class MainActivity {
  +override fun onCreate(savedInstanceState: Bundle?)
}
class MarketApplication {
  #val accounts: Accounts
}
MainActivity ..> MarketApplication : 获取账户服务
```

图 2-1 入口组装层类图

领域层账号与认证部分定义账户资料、登录结果密封类型及认证服务契约，如图 2-2 所示。

```mermaid
classDiagram
direction TB
class ProfileInfo {
  +val nickname: String; +val name: String; +val phone: String
}
class Account {
  +val id: Int; +val username: String; +val admin: Boolean; +val profile: ProfileInfo
}
class SignInResult
class SignInSuccess["SignInResult.Success"] {
  +val account: Account
}
class SignInInvalid["SignInResult.Invalid"]
class SignInTaken["SignInResult.Taken"]
class SignInDenied["SignInResult.Denied"]
class Accounts {
  +suspend fun register(username: String, password: String) SignInResult; +suspend fun login(username: String, password: String) SignInResult; +suspend fun update(account: Account, profile: ProfileInfo) Account; +fun shoppingFor(account: Account) ShoppingRepository
}
SignInResult <|-- SignInSuccess
SignInResult <|-- SignInInvalid
SignInResult <|-- SignInTaken
SignInResult <|-- SignInDenied
Account *-- ProfileInfo : 1..1 profile
SignInSuccess --> Account : 1..1 account
```

图 2-2 账号与认证类图

领域层商品、结算与仓储契约部分定义商品目录、订单与结算数据结构以及业务仓储接口，如图 2-3 所示。

```mermaid
classDiagram
direction TB
class Product {
  +val id: Int = 0; +val name: String; +val note: String; +val cents: Int; +val category: String; +val basePoints: Int; +val stock: Int; +val listed: Boolean = true; +val imageUrl: String = ""; +val points: Int
}
class OrderLine {
  +val productId: Int; +val name: String; +val quantity: Int; +val unitCents: Int; +val unitPoints: Int
}
class MarketOrder {
  +val id: Int; +val lines: List~OrderLine~; +val delivery: Delivery; +val cashCents: Long; +val pointsSpent: Long; +val pointsEarned: Long; +val shipped: Boolean; +val reminded: Boolean = false; +val reminderRead: Boolean = false; +val createdAt: Long = 0L; +val shippedAt: Long? = null
}
class CheckoutRequest {
  +val requestId: String; +val addressId: Int; +val cash: Map~Int, Int~
  +val redeemed: Map~Int, Int~
  +val confirmedPrices: Map~Int, Int~
  +val confirmedPoints: Map~Int, Int~
}
class CheckoutError {
  +EMPTY; +ADDRESS; +CHANGED; +UNAVAILABLE; +STOCK; +POINTS
}
class CheckoutResult
class CheckoutSuccess["CheckoutResult.Success"] {
  +val orderId: Int
}
class CheckoutRejected["CheckoutResult.Rejected"] {
  +val reason: CheckoutError
}
class Settlement {
  +val lines: List~OrderLine~; +val cashCents: Long; +val spent: Long; +val earned: Long
}
class Delivery {
  +val name: String; +val phone: String; +val address: String
}
class SavedAddress {
  +val id: Int; +val delivery: Delivery
}
class ShoppingState {
  +val addresses: List~SavedAddress~ = emptyList(); +val points: Long = 0
  +val cart: Map~Int, Int~ = emptyMap()
  +val products: List~Product~ = starterProducts
  +val orders: List~MarketOrder~ = emptyList()
}
class ShoppingRepository {
  +val shopping: Flow~ShoppingState~
  +suspend fun saveAddress(id: Int, delivery: Delivery); +suspend fun deleteAddress(id: Int); +suspend fun changeCart(productId: Int, delta: Int); +suspend fun removeFromCart(productId: Int); +suspend fun saveProduct(product: Product); +suspend fun submitCheckout(request: CheckoutRequest) CheckoutResult; +suspend fun remindShipment(orderId: Int) Boolean; +suspend fun markReminderRead(orderId: Int); +suspend fun shipOrder(orderId: Int) Boolean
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
```

图 2-3 商品、结算与仓储契约类图

数据层包含 Room 实体、数据访问对象、数据库载体及仓储实现，如图 2-4 所示。

```mermaid
classDiagram
direction TB
class ProductRow {
  +val id: Int; +val name: String; +val note: String; +val cents: Int; +val category: String; +val basePoints: Int; +val stock: Int; +val listed: Boolean; +val imageUrl: String; +fun model() Product
}
class OrderRow {
  +val id: Int = 0; +val requestId: String; +val ownerId: Int; +val cashCents: Long; +val pointsSpent: Long; +val pointsEarned: Long
  +val name: String; +val phone: String; +val address: String; +val shipped: Boolean = false; +val shippedAt: Long? = null; +val reminded: Boolean = false; +val reminderRead: Boolean = false; +val createdAt: Long = 0L
}
class OrderLineRow {
  +val id: Int = 0; +val orderId: Int; +val productId: Int; +val name: String; +val quantity: Int; +val unitCents: Int; +val unitPoints: Int
}
class PointsRow {
  +val id: Int = 0; +val orderId: Int; +val delta: Long
}
class OrderRecord {
  +val row: OrderRow; +val items: List~OrderLineRow~; +fun model() MarketOrder
}
class CommerceDao {
  +fun observeProducts() Flow~List~ProductRow~~; +suspend fun productCount() Int
  +suspend fun getProducts(ids: Set~Int~) List~ProductRow~
  +suspend fun insertProducts(products: List~ProductRow~); +suspend fun insertProduct(product: ProductRow); +suspend fun updateProduct(product: ProductRow) Int; +suspend fun deductStock(id: Int, quantity: Int) Int; +suspend fun existingOrder(requestId: String, owner: Int) Int?
  +fun observeOrders(owner: Int, admin: Boolean) Flow~List~OrderRecord~~
  +suspend fun insertOrder(order: OrderRow) Long
  +suspend fun insertLines(lines: List~OrderLineRow~)
  +suspend fun insertPoints(entries: List~PointsRow~)
  +fun observePoints(owner: Int) Flow~Long~; +suspend fun availablePoints(owner: Int) Long; +suspend fun remindShipment(id: Int, owner: Int) Int; +suspend fun markReminderRead(id: Int); +suspend fun shipOrder(id: Int, time: Long) Int
}
class AccountRow {
  +val id: Int = 0; +val username: String; +val salt: ByteArray; +val verifier: ByteArray; +val admin: Boolean; +val sha256: Boolean; +val nickname: String; +val name: String = ""; +val phone: String = ""
  +fun model() Account
}
class AccountDao {
  +suspend fun find(username: String) AccountRow?; +suspend fun insert(row: AccountRow) Long; +suspend fun update(id: Int, nickname: String, name: String, phone: String) Int
}
class LocalAccounts {
  -val dao: AccountDao; -val usernames: Regex; -fun String.normalized() String; -suspend fun derive(password: String, salt: ByteArray, sha256: Boolean) ByteArray; -suspend fun create(username: String, password: String, admin: Boolean) Account
  +override suspend fun register(username: String, password: String) SignInResult; +override suspend fun login(username: String, password: String) SignInResult; +override suspend fun update(account: Account, profile: ProfileInfo) Account; +override fun shoppingFor(account: Account) ShoppingRepository
}
class AddressRow {
  +val id: Int = 0; +val ownerId: Int; +val name: String; +val phone: String; +val address: String
}
class CartRow {
  +val ownerId: Int; +val productId: Int; +val quantity: Int
}
class ShoppingDao {
  +fun observeAddresses(owner: Int) Flow~List~AddressRow~~; +suspend fun insertAddress(row: AddressRow); +suspend fun updateAddress(id: Int, owner: Int, name: String, phone: String, address: String) Int; +suspend fun deleteAddress(id: Int, owner: Int)
  +fun observeCart(owner: Int) Flow~List~CartRow~~
  +suspend fun quantity(productId: Int, owner: Int) Int?; +suspend fun putCart(row: CartRow); +suspend fun removeFromCart(productId: Int, owner: Int); +suspend fun currentCart(owner: Int) List~CartRow~; +suspend fun address(id: Int, owner: Int) AddressRow?
}
class MarketDatabase {
  +abstract fun shoppingDao() ShoppingDao; +abstract fun commerceDao() CommerceDao; +abstract fun accountDao() AccountDao
}
class RoomShoppingRepository {
  -val owner: Int; -val dao: ShoppingDao; -val commerce: CommerceDao; +override val shopping: Flow~ShoppingState~; -suspend fun initializeProducts()
  +override suspend fun saveAddress(id: Int, delivery: Delivery); +override suspend fun deleteAddress(id: Int); +override suspend fun changeCart(productId: Int, delta: Int); +override suspend fun removeFromCart(productId: Int); +override suspend fun saveProduct(product: Product); +override suspend fun remindShipment(orderId: Int) Boolean; +override suspend fun markReminderRead(orderId: Int); +override suspend fun shipOrder(orderId: Int) Boolean; +override suspend fun submitCheckout(request: CheckoutRequest) CheckoutResult
}
OrderRecord *-- OrderRow : 1..1 row
OrderRecord *-- OrderLineRow : 1..0..* items
OrderLineRow --> OrderRow : 多..1 orderId 物理外键 CASCADE
PointsRow --> OrderRow : 多..1 orderId 物理外键 NO ACTION
MarketDatabase o-- ShoppingDao : 1..1
MarketDatabase o-- CommerceDao : 1..1
MarketDatabase o-- AccountDao : 1..1
LocalAccounts ..> MarketDatabase
RoomShoppingRepository ..> MarketDatabase
```

图 2-4 数据层类图

界面层包含导航与状态枚举、认证状态、加载状态密封类型及视图模型，如图 2-5 所示。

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

图 2-5 界面状态与视图模型类图

### 2.2 类间关系

系统类间关系涵盖实现、组合、聚合、关联与依赖五类，主干关系如图 2-6 所示。三个密封接口的结果子类型、聚合状态集合及数据库逻辑关联分别见图 2-2、图 2-5 与第 4 章。认证服务与业务仓储分别由 `LocalAccounts` 与 `RoomShoppingRepository` 实现；账户与资料、订单与明细、地址与收货快照构成组合关系；订单明细与积分流水由物理外键约束，分别采用级联删除与 NO ACTION；跨层调用自入口经视图模型向下依赖领域契约与数据层实现。

```mermaid
classDiagram
direction LR
Accounts <|.. LocalAccounts : 实现
ShoppingRepository <|.. RoomShoppingRepository : 实现
Account *-- ProfileInfo : 1..1
MarketOrder *-- OrderLine : 1..1..* 成交快照
MarketOrder *-- Delivery : 1..1 下单快照
SavedAddress *-- Delivery : 1..1
ShoppingState o-- MarketOrder : 1..0..*
OrderRow "1" *-- "1..*" OrderLineRow : orderId 物理外键 CASCADE
OrderRow "1" *-- "0..2" PointsRow : orderId 物理外键 NO ACTION
MainActivity ..> ShoppingViewModel : 1..1
MarketApplication ..> LocalAccounts : 认证服务
ShoppingViewModel --> Accounts : 1..1
ShoppingViewModel ..> ShoppingRepository : 业务请求
```

图 2-6 类间关系总图

### 2.3 命名规范

系统全部具名类、接口、密封接口及枚举均采用帕斯卡尔命名法，数据层实体以 `Row` 结尾、数据访问对象以 `Dao` 结尾，领域模型与视图模型直接以业务概念命名。属性与参数统一采用驼峰命名法，金额、积分、时间及归属分别以 `cents`、`points`、`At` 与 `ownerId` 等语义词根表达。方法采用动宾结构命名，查询、写入与状态变更职责清晰，参数表与返回类型在声明中完整给出；可空性与集合、流等泛型均通过显式 Kotlin 类型表达。

## 第 3 章 用户界面设计

### 3.1 界面总体架构

系统界面以单 Activity 结构组织。MainActivity 通过 Mobile_supermarketTheme 应用统一的浅色配色与字体体系，由 MarketPrototype 订阅认证状态与业务数据状态。未登录时进入 AuthFlow，呈现欢迎、登录与注册三个认证界面；登录后依据数据加载的加载、失败、就绪三种状态，分别呈现加载提示、失败重试入口或主框架 PrototypeFrame。主框架以 Scaffold 组织顶部催发货提醒、首页购物车悬浮入口、底部四栏导航与 Snackbar 反馈区，并依据账户管理员标记划分管理员与普通用户两套导航项。二级界面通过详情状态覆盖当前主栏，由系统返回回调统一控制回退。

```mermaid
flowchart TD
  MainActivity["MainActivity"] --> Theme["Mobile_supermarketTheme"]
  Theme --> Root["MarketPrototype"]
  Root -->|"未登录"| Auth["AuthFlow"]
  Auth --> W["Welcome"]
  Auth --> L["LoginForm"]
  Auth --> R["RegisterForm"]
  Root -->|"已登录"| Load{"数据加载状态"}
  Load -->|"加载中"| Loading["加载提示界面"]
  Load -->|"加载失败"| Failed["失败重试界面"]
  Load -->|"就绪"| Frame["PrototypeFrame"]
  Frame --> Role{"账户管理员标记"}
  Role -->|"管理员"| AdminTabs["看板 / 商品 / 订单 / 我的"]
  Role -->|"普通用户"| UserTabs["首页 / 分类 / 购物车 / 我的"]
  Frame --> Scaffold["Scaffold"]
  Scaffold --> TopBar["顶部催发货提醒 ElevatedCard"]
  Scaffold --> Fab["购物车悬浮入口 FloatingActionButton + BadgedBox"]
  Scaffold --> Nav["底部导航 NavigationBar + NavigationBarItem"]
  Scaffold --> Snack["反馈区 SnackbarHost"]
  Scaffold --> Body["内容区：返回行与页面分派"]
```

图 3-1 界面总体架构

### 3.2 页面流转设计

认证流程包含欢迎、登录、注册三个界面状态，登录与注册入口可相互切换并返回欢迎界面；账户校验失败时保留当前界面并提示错误原因，校验通过后按账户角色进入对应主栏，退出登录则返回认证入口。

```mermaid
flowchart TD
  Start["未登录"] --> AF["AuthFlow"]
  AF -->|"AuthPage.Welcome"| Welcome["Welcome"]
  AF -->|"AuthPage.Login"| Login["LoginForm"]
  AF -->|"AuthPage.Register"| Register["RegisterForm"]
  Welcome -->|"onLogin"| Login
  Welcome -->|"onRegister"| Register
  Login -->|"onRegister"| Register
  Register -->|"onLogin"| Login
  Login -->|"onBack"| Welcome
  Register -->|"onBack"| Welcome
  Login -->|"authenticate"| AuthCall["ShoppingViewModel.authenticate"]
  Register -->|"authenticate"| AuthCall
  AuthCall -->|"校验失败"| Err["AuthState(error)"]
  Err --> Login
  Err --> Register
  AuthCall -->|"SignInResult.Success"| ThreeState["ShoppingLoad Loading / Failed / Ready"]
  ThreeState -->|"Ready"| FrameEnter["PrototypeFrame 按 Account.admin 分流"]
  FrameEnter -->|"signOut"| Start
```

图 3-2 认证页面流转

主界面共设 15 个页面状态，普通用户以首页、分类、购物车、我的为主栏，管理员以看板、商品、订单、我的为主栏，商品编辑、订单详情、地址簿与结算等作为二级页面叠置于主栏之上。结算请求在生成时附带唯一请求标识以保证重复提交的一致性；地址簿通过两个对话框分别完成地址新增编辑与删除确认；二级页面由系统返回回调与页面内返回行共同控制回退。

```mermaid
flowchart TD
  UT["普通用户主栏"] --> Home["Home"]
  UT --> Categories["Categories"]
  UT --> Cart["Cart"]
  UT --> Profile["Profile"]
  AT["管理员主栏"] --> Dashboard["Dashboard"]
  AT --> Products["Products"]
  AT --> AdminOrders["AdminOrders"]
  AT --> Profile
  Home -->|"onRedeem"| Redeem["Redeem"]
  Cart -->|"onCheckout"| Checkout["Checkout"]
  Profile -->|"onOrders"| MyOrders["MyOrders"]
  Profile -->|"onAddresses"| Addresses["Addresses"]
  Profile -->|"onEdit"| EditProfile["EditProfile"]
  EditProfile -->|"onSave"| Profile
  Redeem -->|"onSelect"| Checkout
  Addresses -->|"新增或编辑"| Dlg1["AlertDialog 地址表单"]
  Addresses -->|"删除"| Dlg2["AlertDialog 删除确认"]
  Request["openCheckout 生成唯一请求标识"] --> Checkout
  Checkout -->|"onPick"| PickAddress["PickAddress"]
  Checkout -->|"onPay"| Submit["订单提交"]
  Submit -->|"成功"| MyOrders
  Dashboard -->|"onOrders"| AdminOrders
  Products -->|"onEdit"| Edit["Edit"]
  Edit -->|"onSave"| Products
  AdminOrders -->|"onDetails"| OrderDetail["OrderDetail"]
  Back["系统返回回调与返回行"] -->|"二级页面回退"| CurTab["当前主栏"]
```

图 3-3 双端页面流转

### 3.3 组件结构与组件选用

界面组件命名遵循 PascalCase，事件回调采用 onXxx 形式，布局参数统一通过 Modifier 传递；标题、分区、标签、容器面板、主按钮与键值行等基础单元在各页面间复用。组件选用以交互语义为依据：底部导航采用 NavigationBar 与 NavigationBarItem，轮播采用 HorizontalPager，分类筛选采用 FilterChip，购物车入口采用 FloatingActionButton 与 BadgedBox 组合角标，文本输入采用 OutlinedTextField 并对密码字段启用密码可视变换，上架状态与结算选项分别采用 Switch 与 Checkbox，地址新增编辑与删除确认采用 AlertDialog，操作反馈采用 SnackbarHost；线性图标与商品插画由 Canvas 自绘。系统由此形成框架基础组件树与业务页面组件树。

```mermaid
flowchart TD
  Theme["Mobile_supermarketTheme"] --> Root["MarketPrototype"]
  Root --> Auth["AuthFlow"]
  Root --> Frame["PrototypeFrame"]
  Auth --> Welcome["Welcome"]
  Auth --> Login["LoginForm"]
  Auth --> Register["RegisterForm"]
  Frame --> Scaffold["Scaffold"]
  Scaffold --> Top["topBar ElevatedCard"]
  Scaffold --> Fab["FloatingActionButton + BadgedBox + Badge"]
  Scaffold --> Nav["NavigationBar + NavigationBarItem"]
  Scaffold --> Snack["SnackbarHost"]
  LP["LoginPreview"] --> Frame
  HP["HomePreview"] --> Frame
  AP["AdminPreview"] --> Frame
  subgraph Base["可复用基础组件"]
    direction LR
    Heading["Heading"]
    Section["Section"]
    LabelTag["LabelTag"]
    Panel["Panel"]
    BackRow["BackRow"]
    AuthError["AuthError"]
    Primary["Primary"]
    Hero["Hero"]
    Line["Line"]
    OrderItemSummary["OrderItemSummary"]
    Btn["Button / OutlinedButton"]
    Field["OutlinedTextField + 密码可视变换"]
  end
```

图 3-4 框架与基础组件树

```mermaid
flowchart TD
  Home["Home"] --> Carousel["HomeCarousel"]
  Carousel --> Pager["HorizontalPager"]
  Home --> Grid["SnackGrid"]
  Grid --> Card["Card"]
  Grid --> Art["ProductArt"]
  Art --> Pic["ProductImage"]
  Art --> Illus["SnackIllustration"]
  Pic --> Img["Image"]
  Icon["OutlineIcon"] --> Canvas["Canvas"]
  Illus --> Canvas
  Cat["Categories"] --> Chip["FilterChip"]
  Cat --> Row["SnackRow"]
  Cart["Cart"] --> Row
  Redeem["Redeem"] --> Row
  Checkout["Checkout"] --> Check["Checkbox"]
  AB["AddressBook"] --> D1["AlertDialog 地址新增与编辑"]
  AB --> D2["AlertDialog 地址删除确认"]
  EditProfile --> Input["OutlinedTextField"]
  Prods["Products"] --> EditProduct["EditProduct"]
  EditProduct --> Input
  EditProduct --> Switch["Switch"]
  EditProduct --> Picker["rememberPickProductImage"]
  EditProduct --> Pic
  Orders --> Summary["OrderItemSummary"]
  Detail["OrderDetail"] --> Summary
```

图 3-5 业务页面与图形组件树

## 第 4 章 数据库设计

### 4.1 数据库 E-R 图

系统采用 Android Room（SQLite）本地数据库 `market.db`，当前版本为 v5，包含 7 张数据表、50 个字段、6 个索引（其中唯一索引 2 个）及 2 个物理外键。图 4-1 仅绘出 2 条物理外键约束；其余以 `ownerId`、`productId` 维护的逻辑关联及字段允许值详见 4.2 节。

```mermaid
erDiagram
    orders ||--|{ order_items : "物理外键 orderId CASCADE"
    orders ||--o{ points_ledger : "物理外键 orderId NO ACTION"
    accounts {
        int id PK "自增 作为ownerId"
        string username UK "3-24位 唯一索引"
        blob salt "16字节随机盐"
        blob verifier "32字节校验值 不存明文"
        boolean admin "0普通用户 1管理员"
        boolean sha256 "HmacSHA256标志"
        string nickname "1-40字符"
        string name "不超过40字符"
        string phone "不超过32字符"
    }
    addresses {
        int id PK "自增"
        int ownerId "所属账户 普通索引"
        string name "收货人姓名"
        string phone "联系电话"
        string address "详细地址"
    }
    cart_items {
        int ownerId PK "联合主键 所属账户"
        int productId PK "联合主键 商品ID"
        int quantity "1到99"
    }
    products {
        int id PK "自增"
        string name "商品名称"
        string note "规格卖点"
        int cents "现金售价 分 1到1000000"
        string category "分类"
        int basePoints "兑换基准积分 实际乘10"
        int stock "库存 大于等于0"
        boolean listed "上下架"
        string imageUrl "本地路径或网络URL"
    }
    orders {
        int id PK "自增"
        string requestId UK "幂等请求号 全局唯一"
        int ownerId "所属账户 默认0 普通索引"
        bigint cashCents "现金实付总额 分"
        bigint pointsSpent "本单扣减积分"
        bigint pointsEarned "本单获得积分 实付分除100"
        string name "收货人姓名快照"
        string phone "联系电话快照"
        string address "详细地址快照"
        boolean shipped "0待发货 1已发货"
        bigint shippedAt "可空 发货毫秒时间戳"
        boolean reminded "用户是否已催发货"
        boolean reminderRead "管理员是否已读提醒"
        bigint createdAt "下单毫秒时间戳"
    }
    order_items {
        int id PK "自增"
        int orderId FK "物理外键 orders.id CASCADE"
        int productId "商品ID快照引用"
        string name "成交时商品名称快照"
        int quantity "1到99"
        int unitCents "现金行成交单价分"
        int unitPoints "兑换行每件实扣积分"
    }
    points_ledger {
        int id PK "自增"
        int orderId FK "物理外键 orders.id NO ACTION"
        bigint delta "积分变动 扣减为负 发放为正"
    }
```

图 4-1 数据库 E-R 图

### 4.2 数据表结构

表 4-1 列出 7 张数据表的全部 50 个字段及其类型、约束与业务含义。

表 4-1 数据表字段结构

| 表名            | 字段名         | Kotlin 类型 | Room 亲和类型 | 规范类型（长度）    | 约束与索引                                                             | 含义与允许值                                            |
| --------------- | -------------- | ----------- | ------------- | ------------------- | ---------------------------------------------------------------------- | ------------------------------------------------------- |
| `accounts`      | `id`           | `Int`       | INTEGER       | INTEGER（8B，自增） | PK                                                                     | 账户标识，作为业务表 `ownerId` 来源                     |
| `accounts`      | `username`     | `String`    | TEXT          | VARCHAR(24)         | NOT NULL，UNIQUE `index_accounts_username`                             | 登录名，3–24 位小写字母、数字或下划线                   |
| `accounts`      | `salt`         | `ByteArray` | BLOB          | BLOB(16)            | NOT NULL                                                               | 16 字节随机盐                                           |
| `accounts`      | `verifier`     | `ByteArray` | BLOB          | BLOB(32)            | NOT NULL                                                               | 256 位 PBKDF2 密码校验值，不存明文                      |
| `accounts`      | `admin`        | `Boolean`   | INTEGER       | BOOLEAN(1)          | NOT NULL                                                               | 0 普通用户，1 管理员                                    |
| `accounts`      | `sha256`       | `Boolean`   | INTEGER       | BOOLEAN(1)          | NOT NULL                                                               | 1 采用 HmacSHA256，0 采用 HmacSHA1                      |
| `accounts`      | `nickname`     | `String`    | TEXT          | VARCHAR(40)         | NOT NULL                                                               | 昵称，1–40 字符                                         |
| `accounts`      | `name`         | `String`    | TEXT          | VARCHAR(40)         | NOT NULL                                                               | 姓名，不超过 40 字符                                    |
| `accounts`      | `phone`        | `String`    | TEXT          | VARCHAR(32)         | NOT NULL                                                               | 联系电话，不超过 32 字符                                |
| `addresses`     | `id`           | `Int`       | INTEGER       | INTEGER（8B，自增） | PK                                                                     | 地址标识，0 表示新增                                    |
| `addresses`     | `ownerId`      | `Int`       | INTEGER       | INTEGER（8B）       | NOT NULL，索引 `index_addresses_ownerId`                               | 所属账户                                                |
| `addresses`     | `name`         | `String`    | TEXT          | VARCHAR(40)         | NOT NULL                                                               | 收货人姓名，非空白                                      |
| `addresses`     | `phone`        | `String`    | TEXT          | VARCHAR(32)         | NOT NULL                                                               | 联系电话，非空白                                        |
| `addresses`     | `address`      | `String`    | TEXT          | VARCHAR(200)        | NOT NULL                                                               | 详细地址，非空白                                        |
| `cart_items`    | `ownerId`      | `Int`       | INTEGER       | INTEGER（8B）       | 联合 PK 之一                                                           | 所属账户                                                |
| `cart_items`    | `productId`    | `Int`       | INTEGER       | INTEGER（8B）       | 联合 PK 之一                                                           | 商品标识                                                |
| `cart_items`    | `quantity`     | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 购买数量，1–99                                          |
| `products`      | `id`           | `Int`       | INTEGER       | INTEGER（8B，自增） | PK                                                                     | 商品标识，0 表示新增                                    |
| `products`      | `name`         | `String`    | TEXT          | VARCHAR(40)         | NOT NULL                                                               | 商品名称，非空白                                        |
| `products`      | `note`         | `String`    | TEXT          | VARCHAR(60)         | NOT NULL                                                               | 规格与卖点说明                                          |
| `products`      | `cents`        | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 现金售价（分），1–1,000,000                             |
| `products`      | `category`     | `String`    | TEXT          | VARCHAR(30)         | NOT NULL                                                               | 商品分类，非空白                                        |
| `products`      | `basePoints`   | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 每件兑换基准积分 0–100,000，实际每件所需积分 = 基准 ×10 |
| `products`      | `stock`        | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 可售库存，≥0                                            |
| `products`      | `listed`       | `Boolean`   | INTEGER       | BOOLEAN(1)          | NOT NULL                                                               | 1 已上架，0 已下架                                      |
| `products`      | `imageUrl`     | `String`    | TEXT          | VARCHAR(500)        | NOT NULL                                                               | `local:` 私有文件路径、网络 URL 或空串                  |
| `orders`        | `id`           | `Int`       | INTEGER       | INTEGER（8B，自增） | PK                                                                     | 订单标识，外键父键                                      |
| `orders`        | `requestId`    | `String`    | TEXT          | VARCHAR(64)         | NOT NULL，UNIQUE `index_orders_requestId`                              | 幂等请求号，重复提交返回原订单                          |
| `orders`        | `ownerId`      | `Int`       | INTEGER       | INTEGER（8B）       | NOT NULL DEFAULT 0，索引 `index_orders_ownerId`                        | 所属账户，管理员可查看全部订单                          |
| `orders`        | `cashCents`    | `Long`      | INTEGER       | BIGINT（8B）        | NOT NULL                                                               | 现金实付总额（分），全积分订单为 0                      |
| `orders`        | `pointsSpent`  | `Long`      | INTEGER       | BIGINT（8B）        | NOT NULL                                                               | 本单扣减积分，不超过账户可用积分                        |
| `orders`        | `pointsEarned` | `Long`      | INTEGER       | BIGINT（8B）        | NOT NULL                                                               | 本单获得积分，等于实付分除以 100 向下取整               |
| `orders`        | `name`         | `String`    | TEXT          | VARCHAR(40)         | NOT NULL                                                               | 收货人姓名快照                                          |
| `orders`        | `phone`        | `String`    | TEXT          | VARCHAR(32)         | NOT NULL                                                               | 联系电话快照                                            |
| `orders`        | `address`      | `String`    | TEXT          | VARCHAR(200)        | NOT NULL                                                               | 详细地址快照                                            |
| `orders`        | `shipped`      | `Boolean`   | INTEGER       | BOOLEAN(1)          | NOT NULL                                                               | 0 待发货，1 已发货                                      |
| `orders`        | `shippedAt`    | `Long?`     | INTEGER       | BIGINT（8B）        | 可空 DEFAULT NULL                                                      | 首次发货毫秒时间戳                                      |
| `orders`        | `reminded`     | `Boolean`   | INTEGER       | BOOLEAN(1)          | NOT NULL DEFAULT 0                                                     | 是否已催发货，每单至多一次                              |
| `orders`        | `reminderRead` | `Boolean`   | INTEGER       | BOOLEAN(1)          | NOT NULL DEFAULT 0                                                     | 管理员是否已读催发货提醒                                |
| `orders`        | `createdAt`    | `Long`      | INTEGER       | BIGINT（8B）        | NOT NULL DEFAULT 0                                                     | 下单毫秒时间戳                                          |
| `order_items`   | `id`           | `Int`       | INTEGER       | INTEGER（8B，自增） | PK                                                                     | 明细行标识                                              |
| `order_items`   | `orderId`      | `Int`       | INTEGER       | INTEGER（8B）       | NOT NULL，索引 `index_order_items_orderId`，FK→`orders.id` CASCADE     | 所属订单，物理外键                                      |
| `order_items`   | `productId`    | `Int`       | INTEGER       | INTEGER（8B）       | NOT NULL                                                               | 商品标识快照，不建外键                                  |
| `order_items`   | `name`         | `String`    | TEXT          | VARCHAR(40)         | NOT NULL                                                               | 成交时商品名称快照                                      |
| `order_items`   | `quantity`     | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 购买或兑换数量，1–99                                    |
| `order_items`   | `unitCents`    | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 现金行成交单价（分），兑换行为 0                        |
| `order_items`   | `unitPoints`   | `Int`       | INTEGER       | INTEGER（4B）       | NOT NULL                                                               | 兑换行每件实际扣除积分，现金行为 0                      |
| `points_ledger` | `id`           | `Int`       | INTEGER       | INTEGER（8B，自增） | PK                                                                     | 流水标识                                                |
| `points_ledger` | `orderId`      | `Int`       | INTEGER       | INTEGER（8B）       | NOT NULL，索引 `index_points_ledger_orderId`，FK→`orders.id` NO ACTION | 关联订单，物理外键                                      |
| `points_ledger` | `delta`        | `Long`      | INTEGER       | BIGINT（8B）        | NOT NULL                                                               | 积分变动值，扣减为负、发放为正                          |

金额与积分均以整数存储，单价与基准积分采用 `Int`，合计金额、扣减与发放积分及流水变动采用 `Long`，汇总时先转为长整型再相乘，避免浮点误差与溢出。布尔状态由 Room 映射为 `INTEGER` 的 0/1 值；时间戳采用毫秒长整型，发货时间允许为空；账户表以 `BLOB` 保存随机盐与密码校验值，不保存明文密码。账户可用积分由流水表按账户归属汇总 `delta` 得到，不设置冗余余额字段。

### 4.3 表名与类名的对应关系及数据一致性约束

数据表与领域类及 Room 实体之间保持稳定的命名对应，表名取业务概念复数形式，持久化行类以 `Row` 后缀标识，如表 4-2 所示。

表 4-2 数据表与类名对应关系

| 表名            | Room 实体      | 领域类或状态表示             | 对应关系说明                         |
| --------------- | -------------- | ---------------------------- | ------------------------------------ |
| `products`      | `ProductRow`   | `Product`                    | 商品实体与领域模型一一映射           |
| `orders`        | `OrderRow`     | `MarketOrder`、`OrderRecord` | 订单主记录及订单与明细的聚合载体     |
| `order_items`   | `OrderLineRow` | `OrderLine`                  | 订单明细行及成交快照                 |
| `points_ledger` | `PointsRow`    | `ShoppingState.points`       | 积分流水，余额由流水汇总得出         |
| `accounts`      | `AccountRow`   | `Account`、`ProfileInfo`     | 账户实体及个人资料值对象             |
| `addresses`     | `AddressRow`   | `Delivery`、`SavedAddress`   | 地址簿条目与收货快照                 |
| `cart_items`    | `CartRow`      | `ShoppingState.cart`         | 按账户与商品联合主键组织的购物车映射 |

数据一致性由约束、索引与事务共同保障：`accounts.username` 与 `orders.requestId` 的唯一索引分别保证登录名唯一与结算幂等；`order_items.orderId` 外键采用级联删除，`points_ledger.orderId` 外键采用 `NO ACTION`；`ownerId` 相关逻辑关联通过全部数据访问方法的账户过滤条件实现隔离。商品兑换所需积分按基准值的 10 倍计算，提交结算在单个 Room 事务内完成校验、条件扣库存、写入订单主表与明细、登记积分流水及清理购物车，任一步骤失败即整体回滚；订单与明细的观察查询同样置于事务内以保证快照一致。数据库由 v1 升级至 v5，其中 v1→v2 与 v2→v3 采用自动迁移，v3→v4 手写迁移清理匿名历史订单并引入账户归属与账户表，v4→v5 手写迁移增加下单时间字段并为历史记录补齐时间戳。
