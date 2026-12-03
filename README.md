<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg" />
    <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.svg" />
    <img alt="KRouter — Type-safe Routing for Kotlin Multiplatform &amp; Compose Navigation 3" src="docs/assets/banner-dark.svg" width="100%" />
  </picture>
</p>

# KRouter

[![Maven Central](https://img.shields.io/maven-central/v/io.github.limuyang2/router.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.limuyang2/router)
[![Context7](https://img.shields.io/badge/Context7-AI-5D5FEC.svg)](https://context7.com/limuyang2/krouter)

中文 | [English](README_EN.md)

面向 Kotlin Multiplatform 与 Compose Navigation 3 的路由库。通过注解、KSP 和 Gradle 模块聚合，将 URL、页面实例、参数注入、拦截器与结果回传接入同一套导航 API。

**项目状态：已发布 [1.6.2](https://central.sonatype.com/artifact/io.github.limuyang2/router)（Maven Central）。**

## 项目定位

本项目不是 Vibe Coding 项目。KRouter 以明确的 API 语义、可维护的实现、代码审查和可复现的回归测试为开发基础，重点关注页面实例身份、异步返回目标绑定、结果生命周期与多模块注册等导航行为。

KRouter 提供路由解析、导航栈操作和模块注册能力；页面展示、场景策略及页面状态管理通过 Navigation 3 的 `NavDisplay` 和 entry decorators 接入。

## 功能

- **路由声明**：使用 `@Router` 声明页面，KSP 生成路由信息、实例工厂和页面注册代码。
- **初始路由**：构造期间同步解析并种入栈底，首帧即真实页面，无启动闪屏，也不经过 Push 拦截器。
- **跳转方式**：支持页面实例和 URL，使用 `@RouterParam` 注入构造参数及属性。
- **结果回传**：区分成功、无结果、取消和类型不匹配；Compose 使用 Consumer 接收结果。
- **返回控制**：关闭当前页、回退到指定页、移除匹配页、清栈、`popUpTo` 锚点修剪、`singleTask` 复用拉顶及根页保护；受保护页面无论在栈内哪个位置都不可被移除。
- **拦截器**：支持全局、页面声明和 Owner 外置绑定的 Push / Pop 拦截器，链上可获取执行当前操作的 `Navigator`；`interceptorResolver` 可接入 DI 容器（如 Koin）提供拦截器实例。
- **多模块**：按宿主实际编译依赖聚合模块索引，处理传递依赖和菱形依赖去重。
- **跨平台**：共享路由 API，目标包括 Android、JVM Desktop、iOS、macOS（Arm64）、Kotlin/JS 和 Wasm。

## 目录

- [安装](#安装)
- [AI 辅助](#ai-辅助)
- [快速开始](#快速开始)
- [场景布局](#场景布局)
- [路由与参数](#路由与参数)
- [导航与返回](#导航与返回)
- [结果回传](#结果回传)
- [拦截器](#拦截器)
- [多模块注册](#多模块注册)
- [运行 Demo](#运行-demo)
- [常见问题](#常见问题)
- [许可证](#许可证)

## 安装

KRouter 已发布到 [Maven Central](https://central.sonatype.com/artifact/io.github.limuyang2/router)，当前版本 1.6.2。运行时库、KSP 处理器和 Gradle 插件随同一版本发布，请保持三者版本一致。

| 构件 | 坐标 | 说明 |
| --- | --- | --- |
| 运行时库 | [io.github.limuyang2:router](https://central.sonatype.com/artifact/io.github.limuyang2/router) | KMP 库，按 target 解析 Android / JVM / iOS / macOS (Arm64) / JS / Wasm 变体。 |
| KSP 处理器 | [io.github.limuyang2:router-ksp](https://central.sonatype.com/artifact/io.github.limuyang2/router-ksp) | 生成路由信息、实例工厂和注册代码，每个 target 单独添加。 |
| 宿主插件 | [io.github.limuyang2.router](https://central.sonatype.com/artifact/io.github.limuyang2.router/io.github.limuyang2.router.gradle.plugin) | 聚合依赖索引，生成 `RouterAggregatedRegistry`。 |
| 业务模块插件 | [io.github.limuyang2.router.module](https://central.sonatype.com/artifact/io.github.limuyang2.router.module/io.github.limuyang2.router.module.gradle.plugin) | 生成模块索引。两个插件共用 [router-gradle-plugin](https://central.sonatype.com/artifact/io.github.limuyang2/router-gradle-plugin) 实现。 |

环境要求：JDK 21；Android 目标 compileSdk 37、minSdk 26；需另行应用与 Kotlin 版本匹配的 KSP 插件（仓库使用 Kotlin 2.4.21 + KSP 2.3.13）。

### 1. 配置仓库

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
```

### 2. 业务模块

```kotlin
plugins {
    id("io.github.limuyang2.router.module") version "1.6.2"
    id("com.google.devtools.ksp") version "<与 Kotlin 匹配的版本>"
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                // 使用 api 暴露运行时库，宿主才能聚合本模块及其传递依赖的索引。
                api("io.github.limuyang2:router:1.6.2")
            }
        }
    }
}

// KSP 按 target / compilation 配置，这里以 Android 和 iOS 为例；纯 JVM 模块可直接使用 ksp(...)。
dependencies {
    add("kspAndroid", "io.github.limuyang2:router-ksp:1.6.2")
    add("kspIosArm64", "io.github.limuyang2:router-ksp:1.6.2")
}

// 可选：覆盖默认 moduleId（默认取 group:name）。
router {
    moduleId.set("com.example:feature-help")
}
```

### 3. 宿主模块

```kotlin
plugins {
    id("io.github.limuyang2.router") version "1.6.2"
    id("com.google.devtools.ksp") version "<与 Kotlin 匹配的版本>"
}

dependencies {
    implementation(project(":feature-product"))
    implementation("io.github.limuyang2:router:1.6.2")
    add("kspAndroid", "io.github.limuyang2:router-ksp:1.6.2")
    add("kspIosArm64", "io.github.limuyang2:router-ksp:1.6.2")
}

// 聚合当前编译依赖的模块索引，生成 RouterAggregatedRegistry。
router {
    registryPackage.set("com.example.app.generated")
    registryName.set("RouterAggregatedRegistry")
    // AGP 宿主默认开启：聚合目录注册为 static variant 源，Android Studio 可解析生成类。
    // static 不携带任务依赖，不影响 KSP；冲突时可设为 false 退回仅编译接入。
    // registerIdeSources.set(true)
}
```

宿主插件包含业务模块插件的能力，单模块项目只需应用宿主插件。宿主按实际编译依赖选择索引，规则见[多模块注册](#多模块注册)。

## AI 辅助

KRouter 的文档已收录到 [Context7](https://context7.com/limuyang2/krouter)。在 Cursor、Claude Code、Codex 等集成了 Context7 MCP 的 AI 编程助手中，输入 `use context7` 后再提问（例如“如何用 KRouter 接收页面返回结果”），助手会基于本库最新文档回答，而不是凭记忆猜测 API。

## 快速开始

完成宿主的代码生成与模块聚合配置后，可按以下步骤接入。仓库内的完整配置可参考 [composeApp](composeApp/build.gradle.kts) 和 [业务模块示例](demo-feature-product/build.gradle.kts)。

### 1. 声明页面

路由类实现 `IRouterEntryProvider`，在 `UI()` 中提供界面。

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.limuyang2.router.IRouterEntryProvider
import io.github.limuyang2.router.LocalNavigator
import io.github.limuyang2.router.anno.Router
import io.github.limuyang2.router.anno.RouterParam

@Router(scheme = "demo", host = "app", path = "/home")
class HomeRoute : IRouterEntryProvider {
    @Composable
    override fun UI() {
        val navigator = LocalNavigator.current
        Button(onClick = { navigator.push(UserRoute(42L)) }) {
            Text("打开用户页面")
        }
    }
}

@Router(scheme = "demo", host = "app", path = "/user")
class UserRoute(
    @param:RouterParam("id") val id: Long,
) : IRouterEntryProvider {
    @Composable
    override fun UI() {
        val navigator = LocalNavigator.current
        Column {
            Text("用户 ID：$id")
            Button(onClick = { navigator.pop() }) {
                Text("返回")
            }
        }
    }
}
```

对应的路由 URL 为 `demo://app/home` 和 `demo://app/user?id=42`。

### 2. 初始化并注册模块

在创建和使用 `Navigator` 前初始化，再调用宿主生成的聚合入口：

```kotlin
import io.github.limuyang2.router.initRouter
import io.github.limuyang2.router.generated.RouterAggregatedRegistry

fun initializeNavigation() {
    initRouter {
        defaultScheme("demo")
        isLog(false)
    }
    RouterAggregatedRegistry.registerAll()
}
```

示例使用聚合插件的默认包名。修改 `router.registryPackage` 后，应导入对应包中的生成类。

在平台启动入口调用 `initializeNavigation()`，完成后再显示下文的 `App()`。

`initRouter` 保留首次初始化的配置。未显式声明 scheme 的路由使用 `defaultScheme`，其默认值为 `"route"`。模块注册必须在初始化之后进行。`Navigator` 在构造期间同步解析初始路由并种入栈底，因此必须在初始化与模块注册完成之后创建；URL 解析失败时栈底为 `UnknownRoute`，可由 fallback 页面展示，不会停留在空白占位页。

KMP 的聚合入口按 target 生成，`commonMain` 不能直接引用平台生成类。可以在各平台入口初始化，也可以通过 `expect/actual` 分发；仓库示例见 [DemoRuntime.kt](composeApp/src/commonMain/kotlin/io/github/limuyang2/router/demo/DemoRuntime.kt)。

### 3. 接入 NavDisplay

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import io.github.limuyang2.router.LocalNavigator
import io.github.limuyang2.router.Navigator
import io.github.limuyang2.router.rememberRouteResultNavEntryDecorator

@Composable
fun App() {
    val navigator = remember { Navigator(HomeRoute()) }
    val sceneStrategies = remember {
        listOf(
            DialogSceneStrategy<Any>(),
            SinglePaneSceneStrategy<Any>(),
        )
    }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        NavDisplay(
            backStack = navigator.backStack,
            onBack = { navigator.pop() },
            sceneStrategies = sceneStrategies,
            entryDecorators = listOf(
                rememberRouteResultNavEntryDecorator(),
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider<Any> {
                navigator.pageProviderInstaller.forEach { install ->
                    install(this)
                }
            },
        )
    }
}
```

`LocalNavigator` 提供当前导航器。`rememberRouteResultNavEntryDecorator()` 为页面提供结果接收上下文；使用 `rememberRouteResult` 时必须安装它。其余 decorators 分别处理可保存的页面状态与页面级 ViewModel。

完整宿主示例见 [RouterApp.kt](composeApp/src/commonMain/kotlin/io/github/limuyang2/router/demo/RouterApp.kt)。

## 场景布局

`SceneStrategy` 是 Navigation 3 的布局决策 API，用于决定当前返回栈中的页面如何组成一个可显示的 `Scene`。它只影响展示方式，不改变 `navigator.backStack` 本身。

如果没有特殊布局需求，可以不传 `sceneStrategies`，`NavDisplay` 会退回为单页显示；也可以只显式配置单页策略：

```kotlin
val sceneStrategies = remember { listOf(SinglePaneSceneStrategy<Any>()) }
```

多个策略会按列表顺序尝试。某个策略能处理当前返回栈时返回 `Scene`，后续策略不再生效；不能处理时返回 `null`，机会交给下一个策略。自定义策略通常用于双栏、对话框等特殊布局：

```kotlin
class CustomSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(
        entries: List<NavEntry<T>>,
    ): Scene<T>? {
        return null
    }
}
```

覆盖形态由路由自己声明。KSP 生成的 `entry(...)` 会把 `IRouterEntryProvider.metadata()` 传给 Navigation 3；路由重写该方法，并让宿主安装对应的覆盖策略。例如 Dialog 覆盖层应把 `DialogSceneStrategy` 放在单页策略之前：

```kotlin
import androidx.navigation3.scene.DialogSceneStrategy

@Router(scheme = "demo", host = "app", path = "/dialog")
class DialogRoute : IRouterEntryProvider {
    override fun metadata() = DialogSceneStrategy.dialog()

    @Composable
    override fun UI() {
        DialogPage()
    }
}
```

`DialogSceneStrategy.dialog()` 返回带覆盖标记的 metadata，只描述该路由在 `NavDisplay` 中的展示形态，不改变路由 URL、实例身份或返回栈操作。普通路由默认返回空 metadata，仍由后面的 `SinglePaneSceneStrategy` 或 `NavDisplay` 的默认单页布局处理。

创建 `Scene` 时需要提供稳定的 `key`、参与显示的 `entries`、执行返回时要保留的 `previousEntries`，以及组合式 `content`。自定义 `Scene` 的 `previousEntries` 决定系统返回手势或返回事件移除哪些页面，应与实际交互预期保持一致。

## 路由与参数

### URL 与实例

URL 使用 `scheme://host/path` 形式，查询参数作为页面参数传入：

```kotlin
// 在点击事件或业务方法中发起跳转。
navigator.push(UserRoute(id = 42L))
navigator.push("demo://app/user?id=42")
```

`@Router(path = "")` 的页面只生成实例注册，不生成 URL 映射。需要通过 URL 打开的页面应声明非空 path。

`@RouterParam` 可以标记构造参数，也可以标记可变属性：

```kotlin
@Router(scheme = "demo", host = "app", path = "/article")
class ArticleRoute(
    @param:RouterParam("id") val id: Long,
) : IRouterEntryProvider {
    @RouterParam("source")
    var source: String = ""

    @Composable
    override fun UI() {
        Text("文章：$id，来源：$source")
    }
}
```

例如 `demo://app/article?id=7&source=home` 会注入 `id` 和 `source`。手动提供的同名 extras 优先于 URL 查询参数。

### 页面身份

同一个对象不能重复存在于返回栈中，判断依据为 `===`。这一约束始终生效，包括开启 `greenChannel` 或关闭 `preventDuplicates` 时。对象离栈后可以再次入栈。栈顶同类型的「拒收」用 `preventDuplicates`，「复用已有实例拉回顶部」用 `singleTask`（见跳转配置）。

不同对象即使参数相同也可以入栈。`contentKey()` 标识页面内容作用域；相同 key 会共享该作用域的状态、ViewModel 和结果归属，需要独立状态时应提供不同且稳定的 key。

## 导航与返回

### 跳转配置

```kotlin
navigator.push {
    destination = UserRoute(42L)
    preventDuplicates = true
    isCleanStack = false
    isPopCurrent = false
    greenChannel = false
}
```

| 配置 | 含义 |
| --- | --- |
| `destination` | 页面实例；非空时优先于 `url`。 |
| `url` | 用于解析路由和查询参数的 URL。 |
| `extras` | 额外参数，同名项覆盖 URL 参数。 |
| `preventDuplicates` | 阻止与栈顶页面类型相同的重复跳转。 |
| `isCleanStack` | 成功跳转后移除旧页面，仅保留新页面。 |
| `isPopCurrent` | 成功打开新页面后关闭旧 current。 |
| `popUpTo(clazz / url / instance)` | 成功入栈后保留锚点及其以下页面，移除锚点与新页面之间的夹层。 |
| `singleTask(enabled)` | 复用拉顶：目标类型已在栈中时移动已有实例到栈顶而非新压实例，详见下文。 |
| `greenChannel` | 跳过 Push 拦截器，仍执行目标解析和实例唯一性检查。 |

`isPopCurrent` 是关闭旧页面的操作，新页面不会继承旧页面的结果关系。旧页面被上游等待结果时，该请求会结算为 `Cancelled`；`isPopCurrent = true` 不能同时绑定 `resultTo` 或 `onRouteResult`。

`popUpTo` 是「修剪到锚点再压入新页」的一步原子语义，适合登出门禁等场景：

```kotlin
navigator.push {
    destination = LoginRoute()
    popUpTo<HomeRoute>()   // [Home, A, B] -> [Home, Login]，登录成功后 pop() 自然回 Home
}
```

被移除的夹层页面按 `Cancelled` 结算；锚点不在栈中时跳过修剪、仅完成普通入栈；锚点为根页时结果为 `[根页, 新页]`，不会触发连根清。`popUpTo` 与 `isCleanStack`、`isPopCurrent`、`resultTo`/`onRouteResult` 互斥，组合配置会被拒绝。拦截器内可通过 `newBuilder().popUpTo(...)` 附加同一语义。

只保留锚点和新页面、清掉锚点之下所有页（含原根）时，用 `asRoot = true` 把锚点提为新栈底：

```kotlin
navigator.push {
    destination = LoginRoute()
    popUpTo<HomeRoute>(asRoot = true)   // [Root, Home, A, B] -> [Home, Login]
}
```

锚点实例按 `===` 保留；锚点成为新根后再 pop 会撞根页保护，与 `isCleanStack` 后新页成根是同一类状态。

### singleTask 复用拉顶

`singleTask` 是「栈中已有则复用」的跳转意图：目标类型已在栈中时，移动已有实例回到顶部而不是新压一个实例——实例身份（`===`）与页面状态保留，本次请求解析出的参数不会注入旧实例。

```kotlin
// 调用时栈中已有 Detail
navigator.push {
    url = "demo://app/detail?itemId=7"
    singleTask()   // [Detail, A, B] -> [Detail]，复用原实例，参数不刷新
}

// 页面级默认：对该页面的所有 push 生效（含深链等入口）
@Router(scheme = "demo", host = "app", path = "/home", singleTask = true)
class HomeRoute : IRouterEntryProvider
```

匹配与结算规则：

- URL 跳转按目标类型匹配，取栈中最靠上的一个；`push(instance)` 按 `===` 匹配该实例本身，传入未入栈的新实例不会复用其它同类型实例，按普通 push 入栈。
- 目标已是栈顶时幂等成功：无栈变更、不发事件，成功与完成回调照常触发。
- 目标上方页面按 `Cancelled` 结算移除；受保护页面不被移除，但目标仍移动到**实际栈顶**（受保护页面位于目标之下，与 `isCleanStack`/`popUpTo` 修剪后新页在顶同口径）。目标成为栈顶后立即消费其收到的 Cancelled 结果。
- 配置优先级：builder 显式设置（`singleTask()` / `singleTask(false)`）> `@Router(singleTask = ...)` 默认值 > 关闭。同一类多条 `@Router` 声明的该值必须一致，否则编译失败。
- 与 `popUpTo`、`isCleanStack`、`isPopCurrent`、`preventDuplicates`、`resultTo`/`onRouteResult` 互斥；组合是否拒绝按合并后的生效值判定（注解默认同样触发）。拦截器内可通过 `newBuilder().singleTask(...)` 附加或关闭该意图。
- 与 `preventDuplicates` 的分工：后者是拒收式——栈顶同类型时本次跳转失败并触发失败回调；`singleTask` 是复用式——收下请求并移动原实例回顶。已在栈顶时的「复用式 singleTop」语义由 `singleTask` 的幂等分支覆盖。

### 受保护页面

根页保护是位置性的（栈底恒不可移除）；受保护页面是**身份性**的——声明的类型无论处于栈内哪个位置，都不被任何移除操作带走：

```kotlin
val navigator = Navigator(HomeRoute()) {
    protect(HomeRoute::class, LockScreenRoute::class)
}
// 运行期可调
navigator.protect(LockScreenRoute::class)
navigator.unprotect(LockScreenRoute::class)
```

语义是「柱子」而非「墙」：`pop`/`remove`/`all()` 的目标选择将其剔除（剔除后为空则操作无效）；`backTo`/`popUpTo`/`cleanStack` 的修剪**穿透继续**、仅其自身豁免保留原位；受保护页在栈顶时 `pop()` 无效（同根页行为）。`isPopCurrent` 的目标撞上受保护页时降级为普通叠加。根页保护不变，是受保护页在栈底时的特例。

### 返回与移除

| 调用 | 行为 |
| --- | --- |
| `navigator.pop()` | 关闭绑定的当前页，不携带业务结果。 |
| `navigator.pop(value)` | 关闭绑定的当前页并返回业务值。 |
| `navigator.pop { to<HomeRoute>() }` | 保留最近的 HomeRoute，移除其上方绑定的页面。 |
| `navigator.pop { last(UserRoute::class) }` | 移除最近一个 UserRoute，其上方其他页面保留。 |
| `navigator.pop { last(page) }` | 按 `===` 移除栈中的指定实例，即使它位于栈中间；其余页面保持原位。 |
| `navigator.pop { all(UserRoute::class) }` | 移除所有匹配页面；全部命中时保留原根页。 |

`to` 支持类型、URL 和页面实例；`last` 支持类型、类型集合、URL 和页面实例；`all` 支持类型、类型集合和 URL。按实例选择使用 `===`，URL 选择按路由类型匹配，查询参数不参与页面选择。

`last(实例)` 可以移除栈中间的某一页而不动其他页面，适合子流程被外部终止时只清理入口页：

```kotlin
// 栈为 [Home, List, Detail]，持有 listPage 实例引用：
navigator.pop { last(listPage) }   // -> [Home, Detail]
```

`to` 未匹配或目标已经位于栈顶时不执行。仅剩根页时，普通返回不会清空导航栈。

### 异步返回

返回目标在进入拦截器前绑定。拦截器等待期间新增的页面不属于原请求：

```text
[A, B]     B 发起返回，拦截器等待
[A, B, C]  等待期间打开 C
[A, C]     放行后关闭原来绑定的 B
```

任一待移除实例或定向返回的接收页提前离栈，原请求会失效；同一对象重新入栈不会恢复旧请求。重复返回请求也不会继续删除其他页面。

`backStack` 用于界面观察，栈变更应通过 `Navigator` 发起，以保留目标绑定、根页保护和结果结算规则。

## 结果回传

### Compose UI

**Compose UI 禁止使用 `pushForResult(onResult)`、`onRouteResult(block)` 或带 callback 的 `destination`。应使用 `rememberRouteResult` 创建 Consumer，并通过 `resultTo` 绑定。**

以下示例在点击事件中打开编辑页，返回后显示完整结果：

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.limuyang2.router.IRouterEntryProvider
import io.github.limuyang2.router.LocalNavigator
import io.github.limuyang2.router.RouteResult
import io.github.limuyang2.router.anno.Router
import io.github.limuyang2.router.rememberRouteResult

data class UserResult(val saved: Boolean)

@Composable
fun ResultExample() {
    val navigator = LocalNavigator.current
    var feedback by rememberSaveable { mutableStateOf("尚未收到结果") }
    val resultTo = rememberRouteResult<UserResult> { result ->
        feedback = when (result) {
            is RouteResult.Success -> "已保存：${result.value?.saved}"
            RouteResult.NoResult -> "没有返回业务值"
            RouteResult.Cancelled -> "结果请求已取消"
            is RouteResult.TypeMismatch -> "返回类型不匹配"
        }
    }

    Column {
        Text(feedback)
        Button(
            onClick = {
                navigator.pushForResult(EditUserRoute(), resultTo = resultTo)
            },
        ) {
            Text("编辑用户")
        }
    }
}

@Router(scheme = "demo", host = "app", path = "/edit-user")
class EditUserRoute : IRouterEntryProvider {
    @Composable
    override fun UI() {
        val navigator = LocalNavigator.current
        Button(onClick = { navigator.pop(UserResult(saved = true)) }) {
            Text("保存并返回")
        }
    }
}
```

同一个 Consumer 也可用于 URL 跳转，例如在点击事件中调用：

```kotlin
navigator.pushForResult("demo://app/edit-user", resultTo = resultTo)
```

Consumer 保存稳定的接收槽位，普通重组时使用最新闭包，页面离开 Composition 后重新进入时绑定新的接收器。同一 entry 内，key 和结果类型共同确定槽位。

### 结果状态

| 返回或移除行为 | 接收结果 |
| --- | --- |
| `pop(value)` | `RouteResult.Success(value)` |
| `pop(result = null)` | `RouteResult.Success(null)` |
| `pop()` | `RouteResult.NoResult` |
| 等待中的请求因目标页被连带移除而取消 | `RouteResult.Cancelled` |
| 实际返回值与接收端声明类型不兼容 | `RouteResult.TypeMismatch` |

`result.get()` 仅提取成功结果中的业务值，其他状态返回 null；它无法区分 `Success(null)` 与无结果、取消或类型不匹配。

结果默认只回传给打开当前页并等待结果的直接调用方。`A → B → C` 中，C 的结果不会自动穿透给 A；B 如需转发，应接收 C 的结果后再显式返回给 A。接收页在后台时，结果等待它回到前台后消费。

### 定向返回

目标页先注册指定 key 的 Consumer：

```kotlin
// HomeRoute 的 UI 内。
val refreshResult = rememberRouteResult<UserResult>(key = "refresh") { result ->
    // 使用 result 刷新首页状态。
}
```

其他页面可直接将结果投递给 HomeRoute，并关闭解析时位于它上方的页面：

```kotlin
navigator.pop {
    to<HomeRoute, UserResult>(
        result = UserResult(saved = true),
        key = "refresh",
    )
}
```

目标 entry 必须曾注册匹配 key 和结果类型的 Consumer。暂时离开 Composition 的接收器会在返回后重新绑定；未注册过匹配槽位的直接结果会被丢弃。中间页面不会因此收到成功结果。

### 非 Compose 业务代码

普通 callback 保存发起请求时的闭包，适用于非 Compose 业务代码：

```kotlin
fun openEditor(
    navigator: Navigator,
    onResult: (RouteResult<UserResult>) -> Unit,
) {
    navigator.pushForResult(EditUserRoute(), onResult = onResult)
}
```

它不会随页面重组或重建替换闭包，调用方应保证捕获对象在结果派发时仍有效。`@DisallowComposableCalls` 不能阻止捕获外部 Compose 状态，因此不能替代上述 Compose UI 使用约定。

## 拦截器

### Push：改写参数或目标

```kotlin
import io.github.limuyang2.router.IRouterPushInterceptor
import io.github.limuyang2.router.PushResponse
import io.github.limuyang2.router.anno.RouterGlobalPushInterceptor

// priority 数值越小优先级越高、越先执行（默认值为 10）
@RouterGlobalPushInterceptor(priority = 1)
class SourcePushInterceptor : IRouterPushInterceptor {
    override suspend fun intercept(
        chain: IRouterPushInterceptor.Chain,
    ): PushResponse {
        val request = chain.request().newBuilder()
            .setExtra("source", "home")
            .build()
        return chain.proceed(request)
    }
}
```

页面可通过 `@Router(pushInterceptors = [...])` 绑定；全局拦截器通过 `@RouterGlobalPushInterceptor` 声明，Owner 外置绑定通过 `@RouterOwnerPushInterceptor` 声明。Pop 提供对应的注解。优先级数值越小越先执行，同一次操作先处理全局拦截器，再处理页面拦截器。

Push 改写目标类型后会重新执行适用的拦截器链。调用 `chain.interrupt()` 可以中断跳转。

全局拦截器默认适用于所有 `Navigator`；可在 `@RouterGlobalPushInterceptor` / `@RouterGlobalPopInterceptor` 中通过 `navigatorTags` 限定标签，并在创建时用 `Navigator(start) { tags("main") }` 为 Navigator 添加标签。标签按 OR 匹配；`navigatorTags` 为空表示不限制，Navigator 未设置标签时只会使用未限制标签的全局拦截器。`chain.navigator()` 返回发起本次操作的 `Navigator`，多栈场景可据此检查所属栈。不建议在拦截器中重入 push/pop：那会启动另一条拦截器链，与本次操作的先后顺序未定义。Pop 拦截器链同样提供该方法。

可在运行期通过 `navigator.addPushInterceptor(...)` / `removePushInterceptor(...)` 或对应的 Pop API 修改当前 Navigator 的拦截器链。注册按实例身份去重，按优先级升序执行，同优先级的新拦截器排在已有项之后；增删返回 `Boolean` 表示注册表是否改变。每次导航固定使用启动时的拦截器快照，运行中的链不会被增删影响。请在该 Navigator 所属的 UI 线程调用这些 API。

初始路由是导航栈的初始状态而非一次跳转：`Navigator` 构造时同步种入栈底，不经过 Push 拦截器，也不派发 `BackStackEvent.Push`。需要按条件决定初始页（如登录门禁）时，应在构造前选择 `startDestination`，或在初始页就位后显式跳转。

### Pop：检查已绑定的页面

```kotlin
import io.github.limuyang2.router.IRouterPopInterceptor
import io.github.limuyang2.router.PopResponse
import io.github.limuyang2.router.anno.RouterGlobalPopInterceptor

// priority 数值越小优先级越高、越先执行（默认值为 10）
@RouterGlobalPopInterceptor(priority = 1)
class AuditPopInterceptor : IRouterPopInterceptor {
    override suspend fun intercept(
        chain: IRouterPopInterceptor.Chain,
    ): PopResponse {
        val request = chain.request()
        // 根据 request.removeTargets 检查实际将被关闭的页面。
        return chain.proceed()
    }
}
```

| PopRequest 属性 | 含义 |
| --- | --- |
| `operation` | `CURRENT`、`REMOVE` 或 `BACK_TO`。 |
| `removeTargets` | 已绑定的待移除实例，按解析时栈顶到栈底排列。 |
| `backToPage` | `BACK_TO` 保留的目标页，其他操作为 null。 |
| `hasResult` | 是否明确提供了业务值，显式 null 也为 true。 |
| `result` | 原始业务值；需要结合 `hasResult` 判断 null。 |

改变页面选择使用 `redirect`：

```kotlin
return chain.redirect {
    to<HomeRoute>()
}
```

只修改返回值时保留原绑定目标：

```kotlin
return chain.proceed(chain.request().withResult(newValue))
```

`CURRENT` 支持改写结果；`BACK_TO` 需要原请求已配置结果 key 和类型；`REMOVE` 不支持业务结果。每个 Pop 拦截器阶段最多调用一次 `proceed` 或 `redirect`，也可以通过 `chain.interrupt()` 中断。选择条件改变时重新解析目标；相同条件保留原绑定实例。

### DI 接入（interceptorResolver）

注解声明的拦截器默认由生成代码无参构造。构造带依赖的拦截器（如经 Koin 注入 `LoginRepository`）时，在 `initRouter` 中注册解析器，生成代码会优先经它获取实例：

```kotlin
@RouterGlobalPushInterceptor(priority = 1)
class LoginGateInterceptor(
    private val loginRepository: LoginRepository, // DI 构造注入
) : IRouterPushInterceptor {
    override suspend fun intercept(chain: IRouterPushInterceptor.Chain): PushResponse =
        chain.proceed(chain.request())
}

initRouter {
    interceptorResolver { clazz ->
        koin.getOrNull<Any>(clazz) // 未命中返回 null，走无参构造兜底
    }
}
```

解析规则：

- resolver 返回实例则采用；实例由容器管理 scope——Koin `single` 跨 `Navigator` 共享，`factory` 每个 Navigator 一个。
- 返回 null 或未注册 resolver 时，走生成代码的无参构造兜底；不配置 resolver 的行为与旧版本一致。
- 拦截器类没有可从生成代码调用的无参构造（构造参数无默认值，或构造器为 private/protected）时，生成代码不含兜底，实例只能由 resolver 提供；未配置或未命中会在 `Navigator` 构造时抛出 `IllegalStateException`。
- `object` 拦截器不经过 resolver，保持直接引用。
- 手写 `ModuleRouter` 也可调用 `resolvePushInterceptor` / `resolvePopInterceptor` 获得同样的解析行为。
- 拦截器未实现对应接口会在编译期报错（KSP 校验全局、Owner、`@Router` 参数三种绑定方式）。
- resolver 随 `initRouter` 首次配置生效，需在首个 `Navigator` 构造前就位。

接口和更多约束见 [运行库 API 注释](lib_router/src/commonMain/kotlin/io/github/limuyang2/router)。

## 多模块注册

KRouter 使用显式模块索引和宿主聚合入口完成跨平台注册。

| 模块角色 | 插件 | 职责 |
| --- | --- | --- |
| 业务模块 | `io.github.limuyang2.router.module` | 为本模块的路由和拦截器提供索引。 |
| 宿主模块 | `io.github.limuyang2.router` | 包含业务模块能力，聚合选中依赖的索引并生成注册入口。 |

每个生产 target / compilation 配置对应的 KSP 处理器。宿主生成 `RouterAggregatedRegistry.registerAll()`，启动时显式注册；各平台使用同样的初始化顺序。

- `moduleId` 标识逻辑模块，同一模块的各 target 和变体保持一致。
- 默认 ID 来自 `project.group:project.name`；group 为空时使用项目名，可通过 `router.moduleId` 覆写。
- 宿主按实际依赖选择索引，不扫描无关子项目，菱形依赖中的同一模块只注册一次。
- 生成的静态入口必须编译可见；宿主显式依赖业务模块，或通过中间模块的 `api` 暴露。
- 模块 ID 冲突、索引损坏或协议不兼容在构建阶段报告。
- 聚合输出按平台生成，不应加入 `commonMain` 或手动接入 KSP 输入；AGP 宿主由插件以 static 源登记（无任务依赖）。

仓库示例为 `composeApp → 商品 / 账户 → 共享帮助`。商品和账户模块都通过 `api` 暴露帮助模块；宿主聚合四个模块入口，帮助模块只注册一次。

实现细节见 [模块聚合架构文档](docs/router-plugin-architecture.md)。

## 运行 Demo

克隆仓库后使用 Gradle Wrapper。需要 JDK 21；Android Demo 需要对应 SDK，iOS 与原生 macOS（`macosApp`）需要 macOS 和 Xcode，浏览器测试需要 Chrome。当前构建版本以 [版本目录](gradle/libs.versions.toml) 和 [Wrapper 配置](gradle/wrapper/gradle-wrapper.properties) 为准。

| 平台 | 入口 | 运行或构建 |
| --- | --- | --- |
| Android | `androidApp` | `./gradlew :androidApp:assembleDebug`，随后安装 APK。 |
| Desktop | `desktopApp` | `./gradlew :desktopApp:run` |
| iOS | `iosApp` | 使用 Xcode 打开 `iosApp/iosApp.xcodeproj` 并运行。 |
| macOS (Native) | `macosApp` | 使用 Xcode 打开 `macosApp/macosApp.xcodeproj` 并运行。 |
| Wasm | `webApp` | `./gradlew :webApp:wasmJsBrowserDevelopmentRun` |
| Kotlin/JS | `webApp` | `./gradlew :webApp:jsBrowserDevelopmentRun` |

首页“路由验证台”按五类组织用例：跳转与参数、拦截器、结果回传、导航栈和跨模块。每个用例给出输入、预期和实际反馈，页面展示当前导航栈。

未注册 URL 用例在跳转失败回调中打开 Demo 兜底页，保留原始 URL；未注册实例通过 `NavDisplay` 的 fallback 展示兜底内容。清栈用例提供“重建首页”，用于恢复其他验证入口。

## 常见问题

### 为什么结果回传必须安装 decorator？

`rememberRouteResult` 需要由 `rememberRouteResultNavEntryDecorator()` 提供当前 entry 的结果作用域。只提供 `LocalNavigator` 不足以创建结果接收槽位。

### 未注册 URL 为什么没有自动打开 404 页面？

未匹配 URL 会被拒绝入栈，导航栈保持原状。业务侧可在 `routeFailureCallback` 中定义兜底策略。Demo 的 404 页面是宿主定义的处理方式。

### 是否可以把 NavDisplay 的 backStack 当普通列表修改？

请通过 `Navigator` 修改。直接增删列表会绕过实例唯一性、异步目标失效和结果结算规则。

### 路由 URL 会同步到浏览器地址栏吗？

当前 URL 用于应用内部导航，不会自动同步浏览器地址栏或接管浏览器历史记录。

### 找不到生成的 RouterAggregatedRegistry 怎么办？

先确认宿主启用了聚合、目标模块编译可见且配置了对应 target 的 KSP，再构建该 target。KMP 生成入口位于平台 source set，不能直接从 `commonMain` 引用。自定义包名后还需要调整导入。

## 许可证

KRouter 使用 [MIT License](LICENSE)。
