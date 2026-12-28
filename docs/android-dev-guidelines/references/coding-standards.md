# Android 软件开发基本准则

本文件覆盖日常编码的统一规范：命名、Kotlin 写法、Compose、资源、依赖、性能、安全与测试。适用于本项目的 Kotlin + Jetpack Compose 技术栈。

## 1. 命名规范

| 对象 | 规则 | 示例 |
|------|------|------|
| 类 / 接口 / 枚举 | PascalCase | `CartViewModel`、`UserRepository` |
| 函数 / 变量 / 参数 | camelCase | `loadProducts()`、`itemCount` |
| 常量（`const val` / 顶层） | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| Composable 函数 | PascalCase，名词或 `XxxScreen` / `XxxItem` | `ProductListScreen()`、`ProductCard()` |
| 包名 | 全小写，点分隔，不留下划线 | `com.example.mobile_supermarket.ui.cart` |
| 资源名（drawables / layout） | 小写 + 下划线 + 前缀 | `ic_add_cart.xml`、`bg_card.xml` |
| 字符串资源 | 小写 + 下划线，语义化 | `add_to_cart`、`error_network` |

补充约定：

- 布尔变量/函数用 `is` / `has` / `should` 开头：`isLoading`、`hasPermission`。
- 集合用复数：`products`、`orderItems`。
- 避免在名字里写类型后缀（如 `userListString`）和缩写黑话（用 `button` 不用 `btn` 于代码逻辑，资源名可用前缀）。

## 2. Kotlin 编码准则

### 2.1 变量与不可变性

- 优先 `val`，只在确实需要重新赋值时用 `var`。
- 优先使用不可变集合 `List` / `Map` / `Set`，需要修改时再显式用 `MutableList`。
- 函数尽量无副作用：相同输入得到相同输出，便于测试。

```kotlin
// 推荐
val prices = listOf(12.5, 8.0)
val total = prices.sum()

// 避免：无谓的可变状态
var total = 0.0
for (p in prices) total += p
```

### 2.2 空安全

- 避免 `!!`（强制解引用），它会在 null 时抛异常崩溃。用 `?.let`、`?:` 默认值、`requireNotNull`（带信息）替代。
- 可空类型只在确实可能为 null 时使用；领域模型字段尽量非空。
- 用 `sealed interface Result` 或 `Result<T>` 表达成功/失败，而不是用 null 表示失败。

```kotlin
// 避免
val name = user!!.name

// 推荐
val name = user?.name ?: "未知用户"
```

### 2.3 表达式与语法

- 条件赋值优先用 `when` 表达式、`if` 表达式，而非一长串 `if-else`。
- 单个表达式函数可省略大括号；但复杂逻辑保持清晰结构，不要过度压缩。
- 用扩展函数给现有类型加能力时，语义要窄、命名要清楚，避免污染通用类型。
- 字符串拼接用插值 `"$count 件商品"`，不要 `+` 拼接。

### 2.4 协程与 Flow

- 在 `ViewModel` 中用 `viewModelScope` 启动协程；不要在全局用 `GlobalScope`（泄漏、无法取消）。
- 指定正确的调度器：IO 用 `Dispatchers.IO`，CPU 密集用 `Dispatchers.Default`，UI 更新用 `Dispatchers.Main`。
- Flow 的收集要与生命周期绑定：在 Compose 中用 `collectAsStateWithLifecycle()`，在 Fragment 中用 `repeatOnLifecycle`。
- 冷流每次收集都会重新执行；需要共享时用 `stateIn` / `shareIn`。
- 长时间运行任务要能被取消：定期检查 `isActive` 或使用 `ensureActive()`。

```kotlin
// 推荐：生命周期感知的收集
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```

## 3. Jetpack Compose 准则

### 3.1 无状态优先与状态提升

- Composable 尽量无状态：把 state 和事件向上提升到 ViewModel 或父 Composable。
- 需要内部 UI 状态（如展开/收起）时用 `remember`；跨重组保留用 `rememberSaveable`。
- 状态向下传、事件向上抛（hoisting）：子 Composable 接收值 + `onXxx` 回调，不自己改业务状态。

```kotlin
@Composable
fun ProductCard(product: Product, onClick: () -> Unit) {
    Card(modifier = Modifier.clickable { onClick() }) {
        Text(text = product.name)
    }
}
```

### 3.2 避免副作用与重组陷阱

- Composable 应是纯函数：不要在组合期间做网络请求、数据库写入、计时器注册等副作用。
- 副作用放到 `LaunchedEffect` / `DisposableEffect` / `SideEffect`，并注意 key 与清理。
- 不要在 Composable 里创建 ViewModel 之外的对象实例（如 `remember { Repository() }`），依赖应从外部注入。
- 谨慎在 lambda 中捕获变化频繁的对象，避免无效重组；必要时用 `derivedStateOf`、`key`。
- `LazyColumn` / `LazyRow` 必须提供稳定的 `key`，提升列表正确性。

```kotlin
LazyColumn {
    items(products, key = { it.id }) { product ->
        ProductCard(product = product, onClick = { viewModel.onProductClick(product) })
    }
}
```

### 3.3 布局与 UI

- 用 Modifier 链控制样式，顺序有意义（如 `padding` 与 `background`、`size` 的先后会影响结果）。
- 尺寸用 `dp`，字号用 `sp`（尊重系统字体缩放）；不要写死像素 `px`。
- 提供 `@Preview` 覆盖常见状态（加载/空/错误/正常），便于快速检查 UI。
- 内容描述用 `contentDescription`，图标按钮要有语义；装饰性元素传 `null`。
- 使用 Material 3 组件与主题颜色，避免自造一套不统一的样式。

## 4. 资源与清单

- 所有用户可见文案放 `res/values/strings.xml`，支持多语言与统一修改，禁止在代码里硬编码中文文案。
- 颜色、尺寸、样式放对应的 `values/` 文件，主题色走 `Theme.kt` / `Color.kt`。
- 图片优先矢量图（VectorDrawable / `<Image>` 的 painterResource），大图用 WebP 减小体积。
- 资源命名加语义前缀：`ic_`（图标）、`bg_`（背景）、`img_`（图片）、`shape_` 等。
- `AndroidManifest.xml` 只声明必要组件与权限；权限遵循最小必要原则。

## 5. 依赖与构建

- 依赖版本统一在 `gradle/libs.versions.toml`（Version Catalog）声明，模块里只写 `libs.xxx` 引用，禁止散落硬编码版本号。
- 依赖最小化：不引入职责重复的库；新增依赖前先确认现有依赖是否已覆盖。
- 区分依赖范围：`implementation` 默认，仅对外暴露 API 时用 `api`；测试用 `testImplementation` / `androidTestImplementation`。
- 保持 compileSdk / targetSdk 与依赖库兼容；升级 SDK 时检查行为变更。
- 提交前确认无未使用依赖与资源（可用 Android Studio 的 lint / Analyze 检查）。

## 6. 性能准则

- 主线程只做 UI 相关轻量工作；网络、数据库、大文件解析全部移到后台线程。
- 列表用 `LazyColumn` / `LazyRow`，避免一次性加载全部数据；分页加载大数据集。
- 图片加载用 Coil 等库并做尺寸裁剪与缓存，避免内存峰值。
- 避免重组中重复计算：耗时计算缓存或用 `derivedStateOf`。
- 注意泄漏：注册监听/回调要成对注销，协程随作用域取消，Context 不长期持有。
- 使用 Baseline Profile / R8 优化启动与包体（本项目 release 已启用 optimization）。

## 7. 安全与隐私

- 敏感数据（token、密码、个人信息）不明文写入 `SharedPreferences` / 文件 / 日志；使用 EncryptedSharedPreferences / Keystore 或 DataStore + 加密。
- 日志不打印用户隐私、token、密钥；release 构建关闭或混淆敏感日志。
- 网络请求使用 HTTPS，校验证书；不要把密钥硬编码在客户端。
- 运行时权限按需申请，用户拒绝后给出解释与降级路径，不反复弹窗骚扰。
- 对外导出的组件设置 `android:exported`，避免暴露内部组件。

## 8. 测试准则

- 遵循测试金字塔：大量单元测试（业务逻辑）→ 少量集成测试 → 关键路径 UI 测试。
- 单元测试用 JUnit，协程用 `kotlinx-coroutines-test`，Flow 用 `turbine`；UI 测试用 Compose testing（`createComposeRule`）。
- 测试命名表达场景与预期：`addToCart_whenItemExists_increasesQuantity()`。
- 每个测试只验证一个行为，遵循 Given-When-Then 结构。
- 优先测纯 Kotlin 的 ViewModel / UseCase / Repository；它们不依赖 Android 运行时，运行快且稳定。
- 遇 bug 先补一个能复现的失败测试，再修复，防止回归。

## 9. 提交前自检

- [ ] 命名符合本文件规范
- [ ] 无硬编码文案、魔法数字、`!!`
- [ ] Composable 无副作用、用了正确的 State API
- [ ] 依赖版本来自 Version Catalog
- [ ] 敏感数据未明文存储/打印
- [ ] 关键逻辑有测试覆盖
- [ ] lint 无新增警告
