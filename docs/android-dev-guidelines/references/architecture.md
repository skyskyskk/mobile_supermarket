# Android 应用架构准则

本文件定义分层架构、依赖方向、状态管理、导航、模块化、依赖注入与错误处理的结构性约定。目标是职责清晰、依赖单向、可测试、可演进。

## 1. 总体架构

推荐 **MVVM + 单向数据流（UDF）**，按三层划分：

```
┌─────────────────────────────────────────────┐
│  UI 层（presentation）                        │
│  Compose Screen / ViewModel / UiState / 事件  │
└───────────────────┬─────────────────────────┘
                    │ 调用
┌───────────────────▼─────────────────────────┐
│  领域层（domain）                             │
│  UseCase / 领域模型 / Repository 接口          │
└───────────────────┬─────────────────────────┘
                    │ 实现
┌───────────────────▼─────────────────────────┐
│  数据层（data）                               │
│  Repository 实现 / 网络 / 本地数据库 / DataStore │
└─────────────────────────────────────────────┘
```

各层职责：

| 层 | 职责 | 可依赖 |
|----|------|--------|
| UI 层 | 渲染界面、收集用户事件、展示状态 | 领域层 |
| 领域层 | 业务规则、用例编排、领域模型 | 仅 Kotlin 标准库，不依赖 Android |
| 数据层 | 数据获取与持久化、数据源选择、数据映射 | 领域层（实现其接口）、Android 框架 |

> 核心：**依赖向内**。外层可以依赖内层，内层绝不依赖外层；领域层保持纯 Kotlin，不 import `android.*`。

## 2. 依赖规则

- UI → 领域 → 数据，单向流动；禁止数据层反向依赖 ViewModel 或 Composable。
- 层间通过接口解耦：领域层定义 `Repository` 接口，数据层实现它（依赖倒置）。
- 禁止跨层跳跃：UI 不直接访问网络/数据库，必须经过领域层/数据层。
- 模块内部也遵守单向依赖，避免循环依赖。
- 用 `internal` 限制可见性，只暴露必要的公开 API。

## 3. 状态管理

### 3.1 UiState

- 每个页面用一个不可变 `data class` 描述完整 UI 状态，集中暴露给 UI。
- 状态覆盖所有情况：Loading / Success / Error / Empty，避免用一堆零散布尔值。

```kotlin
data class ProductListUiState(
    val isLoading: Boolean = false,
    val products: List<Product> = emptyList(),
    val error: String? = null
)
```

### 3.2 事件与单向数据流

- UI 只发送**事件（Intent / Event）**给 ViewModel，不直接修改状态。
- ViewModel 处理事件 → 调用领域层 → 更新 `StateFlow<UiState>`。
- UI 通过 `collectAsStateWithLifecycle()` 观察状态并重组。
- 一次性事件（Toast、跳转、弹窗）用 `SharedFlow` / `Channel` 的 `Effect`，不要混进 UiState。

```
用户点击 → 事件 → ViewModel → UseCase → Repository → 新 UiState → UI 重组
```

### 3.3 ViewModel 约定

- ViewModel 不持有 `Activity` / `Context` / `View` 引用（泄漏 + 不可测）。
- 需要资源字符串时用 `resources` 抽象或把文案生成放在 UI 层。
- 协程用 `viewModelScope`；状态用 `StateFlow`，且对外暴露只读接口（`asStateFlow()`）。
- ViewModel 只做状态管理与事件分发，业务逻辑下沉到 UseCase。

## 4. 导航

- 用 Navigation Compose，路由集中定义在 `NavHost` / `Screen` 密封类中，避免散落字符串。
- 路由参数用类型安全方式传递，参数序列化/反序列化集中处理。
- 页面跳转由事件驱动：ViewModel 发导航 Effect，Composable 执行 `navController.navigate()`。
- 返回栈与深链策略统一设计，避免重复入栈。

```kotlin
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data class Detail(val id: String) : Screen("detail/{id}") {
        fun route(id: String) = "detail/$id"
    }
}
```

## 5. 模块化

按规模演进，避免过度拆分：

- **起步**：单 module，用 package 分层（`ui/`、`domain/`、`data/`）。
- **成长**：拆 `app` + `core`（公共/网络/存储）+ `feature_xxx`（按业务功能）。
- **大型**：每个 feature 独立 module，内部再分三层；`core` 提供共享能力。
- 模块依赖单向：feature 依赖 core，core 之间不循环依赖。
- KMP 场景可把 domain 做成 `commonMain`，平台相关放 `androidMain` / `iosMain`。

## 6. 依赖注入

- 依赖通过**构造函数注入**，不在内部 `new` 依赖，不用可变全局单例。
- 小型项目可手写简单容器；中大型项目用 Hilt / Koin。
- 接口与实现分离：ViewModel 依赖 `Repository` 接口，测试时注入 fake 实现。
- 作用域清晰：单例（网络客户端/数据库）与 ViewModel 作用域（状态）区分开。

```kotlin
class ProductViewModel(
    private val getProducts: GetProductsUseCase   // 构造函数注入
) : ViewModel()
```

## 7. 错误处理

- 用 `sealed interface Result<out T>` 表达 `Success` / `Error`，不要用异常做正常流程控制，也不要用 null 表示失败。
- 错误分类：网络错误、服务端错误、本地存储错误、业务错误；携带可读信息。
- Repository 负责捕获底层异常并转换为领域错误，上层只处理领域错误。
- UI 根据 UiState 的 error 展示友好提示；网络异常给重试入口。
- 关键异常上报监控；日志不打印敏感数据。

```kotlin
sealed interface Result<out T> {
    data class Success<T>(val data: T) : Result<T>
    data class Error(val cause: AppError, val message: String? = null) : Result<Nothing>
}
```

## 8. 数据流示意（完整链路）

以「加载商品列表」为例：

1. Composable 首次组合 → `LaunchedEffect` 发送 `LoadProducts` 事件。
2. ViewModel 收到事件 → 把 UiState 置为 `isLoading = true`。
3. ViewModel 调用 `GetProductsUseCase`。
4. UseCase 调用 `ProductRepository.getProducts()`。
5. Repository 决定从网络或缓存取数，映射为领域模型，返回 `Result`。
6. ViewModel 根据结果更新 UiState（列表 / 错误）。
7. UI 观察到新状态并重组，展示对应界面。

## 9. 常见反模式（务必避免）

| 反模式 | 问题 | 正确做法 |
|--------|------|----------|
| God ViewModel / Activity | 职责过多、难维护 | 拆 UseCase，ViewModel 只管状态 |
| ViewModel 持有 Context | 泄漏、不可测 | 用应用上下文或资源抽象 |
| 领域层 import `android.*` | 与平台强耦合、无法复用/测试 | 保持纯 Kotlin |
| UI 直接访问网络/数据库 | 绕过领域规则 | 经过 Repository / UseCase |
| 用一堆布尔值管状态 | 组合爆炸、状态不一致 | 用单个 UiState 密封建模 |
| Composable 中做耗时操作 | 阻塞主线程、无效重组 | 移到 ViewModel/后台线程 |
| 散落的字符串路由 | 易写错、难重构 | 集中定义类型安全路由 |

## 10. 架构评审清单

- [ ] 依赖单向，领域层不含 `android.*`
- [ ] 层间通过接口解耦，无跨层跳跃
- [ ] 状态不可变、集中建模，覆盖 Loading/Success/Error/Empty
- [ ] 事件向上、状态向下，一次性事件单独处理
- [ ] ViewModel 无 Android 上下文引用
- [ ] 依赖构造函数注入，无全局可变单例
- [ ] 路由集中定义且类型安全
- [ ] 错误统一为 Result 模型，UI 有友好提示
