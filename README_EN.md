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

[中文](README.md) | English

A routing library for Kotlin Multiplatform and Compose Navigation 3. Through annotations, KSP, and Gradle module aggregation, it brings URLs, page instances, parameter injection, interceptors, and result delivery into a single navigation API.

**Status: [1.6.2](https://central.sonatype.com/artifact/io.github.limuyang2/router) released on Maven Central.**

## About this project

This is not a vibe-coding project. KRouter is built on explicit API semantics, a maintainable implementation, code review, and reproducible regression tests, with a focus on navigation behaviors such as page instance identity, asynchronous back-target binding, result lifecycles, and multi-module registration.

KRouter provides route resolution, navigation-stack operations, and module registration. Page presentation, scene strategies, and page state management integrate through Navigation 3's `NavDisplay` and entry decorators.

## Features

- **Route declaration**: Declare pages with `@Router`; KSP generates route metadata, instance factories, and page registration code.
- **Start destination**: Resolved and seeded synchronously during construction — the first frame shows a real page with no startup flash and no push interceptors involved.
- **Navigation**: Supports page instances and URLs; `@RouterParam` injects constructor parameters and properties.
- **Result delivery**: Distinguishes success, no result, cancellation, and type mismatch; Compose receives results through a Consumer.
- **Back control**: Close the current page, roll back to a specific page, remove matching pages, clear the stack, `popUpTo` anchor trimming, `singleTask` reuse-to-top, and root-page protection; protected pages can never be removed wherever they sit in the stack.
- **Interceptors**: Global, page-declared, and owner-bound Push / Pop interceptors, with the executing `Navigator` available on the chain; `interceptorResolver` plugs DI containers (e.g. Koin) into interceptor construction.
- **Multi-module**: Aggregates module indices from the host's actual compile dependencies, handling transitive dependencies and diamond-dependency deduplication.
- **Cross-platform**: A shared routing API targeting Android, JVM Desktop, iOS, macOS (Arm64), Kotlin/JS, and Wasm.

## Contents

- [Installation](#installation)
- [AI assistance](#ai-assistance)
- [Quick start](#quick-start)
- [Scene layouts](#scene-layouts)
- [Routes and parameters](#routes-and-parameters)
- [Navigation and back](#navigation-and-back)
- [Result delivery](#result-delivery)
- [Interceptors](#interceptors)
- [Multi-module registration](#multi-module-registration)
- [Running the demo](#running-the-demo)
- [FAQ](#faq)
- [License](#license)

## Installation

KRouter is published to [Maven Central](https://central.sonatype.com/artifact/io.github.limuyang2/router); the current version is 1.6.2. The runtime library, KSP processor, and Gradle plugins ship with the same version — keep the three in sync.

| Artifact | Coordinates | Notes |
| --- | --- | --- |
| Runtime library | [io.github.limuyang2:router](https://central.sonatype.com/artifact/io.github.limuyang2/router) | KMP library; resolves Android / JVM / iOS / macOS (Arm64) / JS / Wasm variants per target. |
| KSP processor | [io.github.limuyang2:router-ksp](https://central.sonatype.com/artifact/io.github.limuyang2/router-ksp) | Generates route metadata, instance factories, and registration code; add per target. |
| Host plugin | [io.github.limuyang2.router](https://central.sonatype.com/artifact/io.github.limuyang2.router/io.github.limuyang2.router.gradle.plugin) | Aggregates dependency indices and generates `RouterAggregatedRegistry`. |
| Feature-module plugin | [io.github.limuyang2.router.module](https://central.sonatype.com/artifact/io.github.limuyang2.router.module/io.github.limuyang2.router.module.gradle.plugin) | Produces module indices. Both plugins share the [router-gradle-plugin](https://central.sonatype.com/artifact/io.github.limuyang2/router-gradle-plugin) implementation. |

Requirements: JDK 21; Android targets need compileSdk 37 and minSdk 26; apply a KSP plugin matching your Kotlin version (this repository uses Kotlin 2.4.21 + KSP 2.3.13).

### 1. Configure repositories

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

### 2. Feature modules

```kotlin
plugins {
    id("io.github.limuyang2.router.module") version "1.6.2"
    id("com.google.devtools.ksp") version "<version matching your Kotlin>"
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                // Expose the runtime library with api so the host can aggregate
                // this module's index and its transitive dependencies.
                api("io.github.limuyang2:router:1.6.2")
            }
        }
    }
}

// Configure KSP per target / compilation; Android and iOS shown here.
// Pure JVM modules can use ksp(...) directly.
dependencies {
    add("kspAndroid", "io.github.limuyang2:router-ksp:1.6.2")
    add("kspIosArm64", "io.github.limuyang2:router-ksp:1.6.2")
}

// Optional: override the default moduleId (defaults to group:name).
router {
    moduleId.set("com.example:feature-help")
}
```

### 3. Host module

```kotlin
plugins {
    id("io.github.limuyang2.router") version "1.6.2"
    id("com.google.devtools.ksp") version "<version matching your Kotlin>"
}

dependencies {
    implementation(project(":feature-product"))
    implementation("io.github.limuyang2:router:1.6.2")
    add("kspAndroid", "io.github.limuyang2:router-ksp:1.6.2")
    add("kspIosArm64", "io.github.limuyang2:router-ksp:1.6.2")
}

// Aggregates the indices of current compile dependencies into RouterAggregatedRegistry.
router {
    registryPackage.set("com.example.app.generated")
    registryName.set("RouterAggregatedRegistry")
    // On by default for AGP hosts: the aggregate directory is registered as a static variant
    // source so Android Studio resolves the generated class. Static adds no task dependency
    // and never affects KSP; set it to false to fall back to compile-only wiring.
    // registerIdeSources.set(true)
}
```

The host plugin includes the feature-module plugin's capabilities, so a single-module project only needs the host plugin. The host selects indices from its actual compile dependencies — see [multi-module registration](#multi-module-registration).

## AI assistance

KRouter's documentation is indexed on [Context7](https://context7.com/limuyang2/krouter). In AI coding assistants with the Context7 MCP integrated — Cursor, Claude Code, Codex, and others — type `use context7` before asking (e.g. "How do I receive a page result with KRouter?"), and the assistant answers from this library's latest documentation instead of guessing the API from memory.

## Quick start

Once code generation and module aggregation are configured on the host, integrate as follows. For the full in-repo configuration, see [composeApp](composeApp/build.gradle.kts) and the [feature-module example](demo-feature-product/build.gradle.kts).

### 1. Declare pages

Route classes implement `IRouterEntryProvider` and provide their UI in `UI()`.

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
            Text("Open user page")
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
            Text("User ID: $id")
            Button(onClick = { navigator.pop() }) {
                Text("Back")
            }
        }
    }
}
```

The corresponding route URLs are `demo://app/home` and `demo://app/user?id=42`.

### 2. Initialize and register modules

Initialize before creating or using a `Navigator`, then call the host's generated aggregate entry point:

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

The example uses the aggregation plugin's default package. If you change `router.registryPackage`, import the generated class from the corresponding package.

Call `initializeNavigation()` in each platform's launch entry, and only show the `App()` below afterwards.

`initRouter` keeps the first initialization's configuration. Routes without an explicit scheme use `defaultScheme`, whose default value is `"route"`. Module registration must happen after initialization. `Navigator` resolves its start destination synchronously during construction, so create it only after initialization and module registration; an unresolvable URL seeds `UnknownRoute` as the stack root — renderable by a fallback page — instead of a blank placeholder.

The KMP aggregate entry point is generated per target, so `commonMain` cannot reference the platform-generated class directly. Initialize in each platform entry point, or dispatch through `expect/actual`; see [DemoRuntime.kt](composeApp/src/commonMain/kotlin/io/github/limuyang2/router/demo/DemoRuntime.kt) for the in-repo example.

### 3. Wire up NavDisplay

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

`LocalNavigator` provides the current navigator. `rememberRouteResultNavEntryDecorator()` provides the result-receiving context for pages; it must be installed when using `rememberRouteResult`. The remaining decorators handle saveable page state and page-scoped ViewModels respectively.

See [RouterApp.kt](composeApp/src/commonMain/kotlin/io/github/limuyang2/router/demo/RouterApp.kt) for the complete host example.

## Scene layouts

`SceneStrategy` is Navigation 3's layout-decision API. It determines how pages in the current back stack form a displayable `Scene`; it does not modify `navigator.backStack` itself.

For a standard single-page layout, `sceneStrategies` can be omitted because `NavDisplay` falls back to single-pane display. Alternatively, configure only the single-pane strategy explicitly:

```kotlin
val sceneStrategies = remember { listOf(SinglePaneSceneStrategy<Any>()) }
```

Multiple strategies are tried in list order. When a strategy can handle the current back stack, it returns a `Scene` and later strategies are skipped. When it cannot, it returns `null` and passes the opportunity to the next strategy. Custom strategies are typically used for layouts such as two panes or dialogs:

```kotlin
class CustomSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(
        entries: List<NavEntry<T>>,
    ): Scene<T>? {
        return null
    }
}
```

An overlay presentation is declared by the route itself. The generated `entry(...)` forwards `IRouterEntryProvider.metadata()` to Navigation 3; override that method on the route and install the matching overlay strategy in the host. For a dialog overlay, place `DialogSceneStrategy` before the single-pane strategy:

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

`DialogSceneStrategy.dialog()` returns metadata with the overlay marker. It only describes how that route is presented by `NavDisplay`; it does not change the route URL, instance identity, or back-stack operations. Ordinary routes default to empty metadata and remain handled by the later `SinglePaneSceneStrategy` or `NavDisplay`'s default single-pane layout.

When creating a `Scene`, provide a stable `key`, the `entries` shown, the `previousEntries` retained when back is invoked, and composable `content`. A custom scene's `previousEntries` determine which pages system back gestures or back events remove, so keep them consistent with the intended interaction.

## Routes and parameters

### URLs and instances

URLs use the `scheme://host/path` form; query parameters are passed to the page:

```kotlin
// Trigger navigation from a click handler or business method.
navigator.push(UserRoute(id = 42L))
navigator.push("demo://app/user?id=42")
```

A page declared with `@Router(path = "")` only generates instance registration, without a URL mapping. Pages that must open via URL should declare a non-empty path.

`@RouterParam` can mark constructor parameters as well as mutable properties:

```kotlin
@Router(scheme = "demo", host = "app", path = "/article")
class ArticleRoute(
    @param:RouterParam("id") val id: Long,
) : IRouterEntryProvider {
    @RouterParam("source")
    var source: String = ""

    @Composable
    override fun UI() {
        Text("Article: $id, source: $source")
    }
}
```

For example, `demo://app/article?id=7&source=home` injects both `id` and `source`. Manually provided extras with the same name take precedence over URL query parameters.

### Page identity

The same object cannot exist in the back stack twice; identity is determined by `===`. This constraint always applies, including when `greenChannel` is enabled or `preventDuplicates` is disabled. An object can enter the stack again after leaving it. For a same-class top of stack, use `preventDuplicates` to reject the push, or `singleTask` to reuse the existing instance and bring it back to the top (see Push configuration).

Different objects may enter the stack even with identical parameters. `contentKey()` identifies a page's content scope; equal keys share that scope's state, ViewModels, and result ownership — provide distinct, stable keys when independent state is required.

## Navigation and back

### Push configuration

```kotlin
navigator.push {
    destination = UserRoute(42L)
    preventDuplicates = true
    isCleanStack = false
    isPopCurrent = false
    greenChannel = false
}
```

| Option | Meaning |
| --- | --- |
| `destination` | The page instance; takes precedence over `url` when non-null. |
| `url` | URL used to resolve the route and query parameters. |
| `extras` | Extra parameters; same-named entries override URL parameters. |
| `preventDuplicates` | Blocks a duplicate push whose target type matches the top of the stack. |
| `isCleanStack` | Removes old pages after a successful push, keeping only the new page. |
| `isPopCurrent` | Closes the old current page after the new page opens successfully. |
| `popUpTo(clazz / url / instance)` | Retains the anchor and everything below it after a successful push, removing pages between the anchor and the new entry. |
| `singleTask(enabled)` | Reuse-to-top: when the target class already exists in the stack, moves the existing instance to the top instead of pushing a new one. See below. |
| `greenChannel` | Skips Push interceptors; target resolution and instance-identity checks still run. |

`isPopCurrent` closes the old page, and the new page does not inherit its result relationships. If the old page was being awaited for a result, that request settles as `Cancelled`; `isPopCurrent = true` cannot be combined with `resultTo` or `onRouteResult`.

`popUpTo` is a single atomic "trim to an anchor, then push" step, fitting logout gates and similar flows:

```kotlin
navigator.push {
    destination = LoginRoute()
    popUpTo<HomeRoute>()   // [Home, A, B] -> [Home, Login]; after login, pop() returns to Home
}
```

Removed in-between pages settle as `Cancelled`; a missing anchor skips trimming and falls back to a plain push; anchoring at the root yields `[root, new]` instead of clearing the root. `popUpTo` is mutually exclusive with `isCleanStack`, `isPopCurrent` and `resultTo`/`onRouteResult` — conflicting combinations are rejected. Inside interceptors the same intent can be attached via `newBuilder().popUpTo(...)`.

To keep only the anchor and the new page, clearing everything below the anchor (including the original root), pass `asRoot = true` to promote the anchor to the new stack root:

```kotlin
navigator.push {
    destination = LoginRoute()
    popUpTo<HomeRoute>(asRoot = true)   // [Root, Home, A, B] -> [Home, Login]
}
```

The anchor instance is retained by `===`; once the anchor becomes the new root, another pop hits root protection — the same class of state as a new page becoming the root after `isCleanStack`.

### singleTask reuse-to-top

`singleTask` is the "reuse when already stacked" push intent: if the target class already exists in the back stack, the existing instance is moved back to the top instead of pushing a new one — instance identity (`===`) and page state are preserved, and the current push's parameters are not re-injected into the old instance.

```kotlin
// Detail is already in the stack when this runs
navigator.push {
    url = "demo://app/detail?itemId=7"
    singleTask()   // [Detail, A, B] -> [Detail]; the original instance is reused, parameters are not refreshed
}

// Page-level default: applies to every push targeting this page (including deep links)
@Router(scheme = "demo", host = "app", path = "/home", singleTask = true)
class HomeRoute : IRouterEntryProvider
```

Matching and settlement rules:

- URL pushes match by target class and take the topmost instance in the stack; `push(instance)` matches that exact instance by `===` — passing a not-yet-stacked new instance never reuses another same-class instance and falls back to a plain push.
- An already-top target is an idempotent success: no stack change and no events; success and completed callbacks still fire.
- Pages above the target are removed and settle as `Cancelled`; protected pages are kept but the target still moves to the **actual top** of the stack (protected pages end below the target — the same convention as cleanStack/popUpTo leaving the new entry on top). Once the target is the actual top it immediately consumes any Cancelled results it receives.
- Configuration precedence: explicit builder setting (`singleTask()` / `singleTask(false)`) > `@Router(singleTask = ...)` default > off. Repeated `@Router` declarations on one class must agree on this value, otherwise compilation fails.
- Mutually exclusive with `popUpTo`, `isCleanStack`, `isPopCurrent`, `preventDuplicates` and `resultTo`/`onRouteResult`; rejection is decided on the merged effective value (annotation defaults trigger it too). Interceptors can attach or disable the intent via `newBuilder().singleTask(...)`.
- Versus `preventDuplicates`: the latter is reject-style — a same-class top makes the push fail and trigger the failure callback; `singleTask` is reuse-style — the request is accepted and the original instance is moved back to the top. The reuse-style "singleTop at top" semantics is covered by `singleTask`'s idempotent branch.

### Protected pages

Root protection is positional (the stack bottom is never removed); protected pages are **identity-based** — declared classes are never taken away by any removal operation, wherever they sit in the stack:

```kotlin
val navigator = Navigator(HomeRoute()) {
    protect(HomeRoute::class, LockScreenRoute::class)
}
// Adjustable at runtime
navigator.protect(LockScreenRoute::class)
navigator.unprotect(LockScreenRoute::class)
```

The semantics are a "pillar", not a "wall": `pop`/`remove`/`all()` selections exclude them (an empty selection does nothing); `backTo`/`popUpTo`/`cleanStack` trims **pass through** while sparing them in place; a pop with a protected top does nothing (same as root). An `isPopCurrent` targeting a protected page degrades to plain stacking. Root protection is unchanged and remains the stack-bottom special case.

### Back and removal

| Call | Behavior |
| --- | --- |
| `navigator.pop()` | Closes the bound current page without a business result. |
| `navigator.pop(value)` | Closes the bound current page and returns a business value. |
| `navigator.pop { to<HomeRoute>() }` | Keeps the most recent HomeRoute and removes the pages bound above it. |
| `navigator.pop { last(UserRoute::class) }` | Removes the most recent UserRoute; pages above it are kept. |
| `navigator.pop { last(page) }` | Removes the exact instance matched by `===`, even from the middle of the stack; other pages stay in place. |
| `navigator.pop { all(UserRoute::class) }` | Removes all matching pages; if everything matches, the original root page is kept. |

`to` accepts types, URLs, and page instances; `last` accepts types, type collections, URLs, and instances; `all` accepts types, type collections, and URLs. Instance selection uses `===`; URL selection matches by route type, and query parameters do not participate in page selection.

`last(instance)` removes a single page from the middle of the stack without touching the others — useful for cleaning up only the entry page when a flow is terminated externally:

```kotlin
// Stack is [Home, List, Detail] and you hold the listPage instance:
navigator.pop { last(listPage) }   // -> [Home, Detail]
```

`to` does nothing when unmatched or when the target is already on top. When only the root page remains, a normal back does not empty the navigation stack.

### Asynchronous back

Back targets are bound before interceptors run. Pages added while an interceptor waits do not belong to the original request:

```text
[A, B]     B requests back; the interceptor waits
[A, B, C]  C is opened while waiting
[A, C]     Once allowed through, the originally bound B is removed
```

If any instance pending removal — or the receiving page of a directed back — leaves the stack early, the original request is invalidated; re-entering the same object does not revive the old request. Duplicate back requests do not remove additional pages either.

`backStack` is for UI observation; stack changes should go through `Navigator` to preserve target binding, root-page protection, and result settlement rules.

## Result delivery

### Compose UI

**In Compose UI, do not use `pushForResult(onResult)`, `onRouteResult(block)`, or a `destination` carrying a callback. Create a Consumer with `rememberRouteResult` and bind it with `resultTo`.**

The example below opens an edit page from a click handler and shows the full result on return:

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
    var feedback by rememberSaveable { mutableStateOf("No result yet") }
    val resultTo = rememberRouteResult<UserResult> { result ->
        feedback = when (result) {
            is RouteResult.Success -> "Saved: ${result.value?.saved}"
            RouteResult.NoResult -> "No business value returned"
            RouteResult.Cancelled -> "Result request cancelled"
            is RouteResult.TypeMismatch -> "Returned type mismatch"
        }
    }

    Column {
        Text(feedback)
        Button(
            onClick = {
                navigator.pushForResult(EditUserRoute(), resultTo = resultTo)
            },
        ) {
            Text("Edit user")
        }
    }
}

@Router(scheme = "demo", host = "app", path = "/edit-user")
class EditUserRoute : IRouterEntryProvider {
    @Composable
    override fun UI() {
        val navigator = LocalNavigator.current
        Button(onClick = { navigator.pop(UserResult(saved = true)) }) {
            Text("Save and return")
        }
    }
}
```

The same Consumer also works with URL navigation — call it from a click handler:

```kotlin
navigator.pushForResult("demo://app/edit-user", resultTo = resultTo)
```

A Consumer holds a stable receiving slot: during ordinary recomposition the latest closure is used, and a page leaving and re-entering Composition binds a new receiver. Within one entry, the key and result type together identify the slot.

### Result states

| Back or removal behavior | Received result |
| --- | --- |
| `pop(value)` | `RouteResult.Success(value)` |
| `pop(result = null)` | `RouteResult.Success(null)` |
| `pop()` | `RouteResult.NoResult` |
| A pending request cancelled because the target page was removed alongside others | `RouteResult.Cancelled` |
| The actual value is incompatible with the receiver's declared type | `RouteResult.TypeMismatch` |

`result.get()` extracts only the business value of a success; every other state returns null. It cannot distinguish `Success(null)` from no result, cancellation, or type mismatch.

By default, a result returns only to the direct caller that opened the current page and is awaiting it. In `A → B → C`, C's result does not automatically pass through to A; if B needs to forward it, B should receive C's result and explicitly return it to A. While the receiving page is in the background, the result waits for it to return to the foreground before being consumed.

### Directed result return

The target page first registers a Consumer with the chosen key:

```kotlin
// Inside HomeRoute's UI.
val refreshResult = rememberRouteResult<UserResult>(key = "refresh") { result ->
    // Use result to refresh the home page state.
}
```

Other pages can deliver a result directly to HomeRoute and close the pages resolved above it:

```kotlin
navigator.pop {
    to<HomeRoute, UserResult>(
        result = UserResult(saved = true),
        key = "refresh",
    )
}
```

The target entry must have registered a Consumer matching the key and result type. A receiver that temporarily left Composition re-binds on return; a direct result with no matching registered slot is dropped. Intermediate pages do not receive a success because of it.

### Non-Compose business code

Plain callbacks keep the closure captured at request time, which suits non-Compose business code:

```kotlin
fun openEditor(
    navigator: Navigator,
    onResult: (RouteResult<UserResult>) -> Unit,
) {
    navigator.pushForResult(EditUserRoute(), onResult = onResult)
}
```

Such callbacks do not swap closures on recomposition or recreation; the caller must ensure the captured objects remain valid when the result is dispatched. `@DisallowComposableCalls` cannot prevent capturing external Compose state, so it is not a substitute for the Compose UI convention above.

## Interceptors

### Push: rewrite parameters or the target

```kotlin
import io.github.limuyang2.router.IRouterPushInterceptor
import io.github.limuyang2.router.PushResponse
import io.github.limuyang2.router.anno.RouterGlobalPushInterceptor

// Smaller priority values indicate higher priority and execute earlier (default is 10)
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

Pages bind them via `@Router(pushInterceptors = [...])`; global interceptors are declared with `@RouterGlobalPushInterceptor`, owner-bound ones with `@RouterOwnerPushInterceptor`. Pop has corresponding annotations. Lower priority values run first; within one operation, global interceptors run before page interceptors.

When a Push interceptor rewrites the target type, the applicable interceptor chain restarts. Call `chain.interrupt()` to abort the navigation.

Global interceptors apply to every `Navigator` by default. Use `navigatorTags` on `@RouterGlobalPushInterceptor` / `@RouterGlobalPopInterceptor` to limit them, and add tags when constructing a Navigator with `Navigator(start) { tags("main") }`. Tags use OR matching; an empty `navigatorTags` means unrestricted, while a Navigator with no tags only receives unrestricted global interceptors. `chain.navigator()` returns the `Navigator` executing the current operation, allowing multi-stack setups to inspect the owning stack. Reentrant push/pop is discouraged: it starts another interceptor chain whose ordering against the current operation is undefined. The pop interceptor chain exposes the same method.

At runtime, use `navigator.addPushInterceptor(...)` / `removePushInterceptor(...)` or the corresponding Pop APIs to update one Navigator's interceptor chain. Registration is deduplicated by instance identity, sorted by ascending priority, and new interceptors are placed after existing entries at the same priority. The methods return `Boolean` to indicate whether the registry changed. Each navigation captures its interceptor snapshot when it starts, so updates do not affect an in-flight chain. Call these APIs on the UI thread used by that Navigator.

The start destination is the stack's initial state, not a navigation: `Navigator` seeds it synchronously during construction without push interceptors and without emitting `BackStackEvent.Push`. For a conditional start page (e.g. a login gate), choose the `startDestination` before construction, or navigate explicitly once the initial page is in place.

### Pop: inspect bound pages

```kotlin
import io.github.limuyang2.router.IRouterPopInterceptor
import io.github.limuyang2.router.PopResponse
import io.github.limuyang2.router.anno.RouterGlobalPopInterceptor

// Smaller priority values indicate higher priority and execute earlier (default is 10)
@RouterGlobalPopInterceptor(priority = 1)
class AuditPopInterceptor : IRouterPopInterceptor {
    override suspend fun intercept(
        chain: IRouterPopInterceptor.Chain,
    ): PopResponse {
        val request = chain.request()
        // Inspect the pages that will actually be closed via request.removeTargets.
        return chain.proceed()
    }
}
```

| PopRequest property | Meaning |
| --- | --- |
| `operation` | `CURRENT`, `REMOVE`, or `BACK_TO`. |
| `removeTargets` | The bound instances pending removal, ordered top to bottom at resolution time. |
| `backToPage` | The target page kept by `BACK_TO`; null for other operations. |
| `hasResult` | Whether a business value was explicitly provided; an explicit null also counts as true. |
| `result` | The raw business value; combine with `hasResult` to interpret null. |

Use `redirect` to change the page selection:

```kotlin
return chain.redirect {
    to<HomeRoute>()
}
```

To modify only the return value while keeping the original bound targets:

```kotlin
return chain.proceed(chain.request().withResult(newValue))
```

`CURRENT` supports rewriting the result; `BACK_TO` requires the original request to carry a result key and type; `REMOVE` does not support business results. Each Pop interceptor stage may call `proceed` or `redirect` at most once, and may call `chain.interrupt()` to abort. Changing the selection criteria re-resolves targets; identical criteria keep the originally bound instances.

### DI integration (interceptorResolver)

Annotated interceptors are constructed by generated no-arg code by default. For interceptors with constructor dependencies (e.g. a Koin-injected `LoginRepository`), register a resolver in `initRouter`; generated code consults it first when constructing instances:

```kotlin
@RouterGlobalPushInterceptor(priority = 1)
class LoginGateInterceptor(
    private val loginRepository: LoginRepository, // DI constructor injection
) : IRouterPushInterceptor {
    override suspend fun intercept(chain: IRouterPushInterceptor.Chain): PushResponse =
        chain.proceed(chain.request())
}

initRouter {
    interceptorResolver { clazz ->
        koin.getOrNull<Any>(clazz) // a miss returns null and falls back to no-arg construction
    }
}
```

Resolution rules:

- A resolver-provided instance wins; its scope belongs to the container — a Koin `single` is shared across `Navigator`s, a `factory` yields one per Navigator.
- Returning null (or registering no resolver) falls back to the generated no-arg construction; behavior without a resolver matches earlier versions.
- A class without a no-arg construction callable from generated code (constructor parameters without defaults, or private/protected constructors) generates no fallback, so only the resolver can supply it; if absent or missing, `Navigator` construction throws an `IllegalStateException`.
- `object` interceptors bypass the resolver and keep their direct reference.
- Hand-written `ModuleRouter`s can call `resolvePushInterceptor` / `resolvePopInterceptor` for the same resolution behavior.
- An interceptor not implementing the required interface fails compilation (KSP validates all three binding styles: global, owner, and `@Router` parameters).
- The resolver takes effect with the first `initRouter` call and must be in place before the first `Navigator` is constructed.

See the [runtime API docs](lib_router/src/commonMain/kotlin/io/github/limuyang2/router) for interfaces and further constraints.

## Multi-module registration

KRouter completes cross-platform registration with explicit module indices and a host aggregate entry point.

| Module role | Plugin | Responsibility |
| --- | --- | --- |
| Feature module | `io.github.limuyang2.router.module` | Produces indices for this module's routes and interceptors. |
| Host module | `io.github.limuyang2.router` | Includes feature-module capabilities; aggregates selected dependencies' indices and generates the registration entry point. |

Configure the KSP processor for each production target / compilation. The host generates `RouterAggregatedRegistry.registerAll()` and calls it explicitly at startup; every platform uses the same initialization order.

- `moduleId` identifies the logical module and stays identical across its targets and variants.
- The default ID comes from `project.group:project.name`; when the group is empty, the project name is used. Override it with `router.moduleId`.
- The host selects indices from actual dependencies without scanning unrelated subprojects; a module appearing through a diamond dependency registers only once.
- Generated static entry points must be visible at compile time; the host depends on feature modules explicitly, or they are exposed through an intermediate module's `api`.
- Module ID conflicts, corrupt indices, or protocol incompatibilities are reported at build time.
- Aggregate output are generated per platform and must not be added to `commonMain` or wired into KSP inputs manually; on AGP hosts the plugin registers them as static sources (no task dependency).

The in-repo example is `composeApp → product / account → shared help`. The product and account modules both expose the help module via `api`; the host aggregates four module entry points, and the help module registers only once.

See the [module aggregation architecture doc](docs/router-plugin-architecture.md) for implementation details.

## Running the demo

After cloning, use the Gradle Wrapper. JDK 21 is required; the Android demo needs its SDK, iOS and native macOS (`macosApp`) require macOS and Xcode, and browser tests require Chrome. Build versions follow the [version catalog](gradle/libs.versions.toml) and [wrapper configuration](gradle/wrapper/gradle-wrapper.properties).

| Platform | Entry | Run or build |
| --- | --- | --- |
| Android | `androidApp` | `./gradlew :androidApp:assembleDebug`, then install the APK. |
| Desktop | `desktopApp` | `./gradlew :desktopApp:run` |
| iOS | `iosApp` | Open `iosApp/iosApp.xcodeproj` in Xcode and run it. |
| macOS (Native) | `macosApp` | Open `macosApp/macosApp.xcodeproj` in Xcode and run it. |
| Wasm | `webApp` | `./gradlew :webApp:wasmJsBrowserDevelopmentRun` |
| Kotlin/JS | `webApp` | `./gradlew :webApp:jsBrowserDevelopmentRun` |

The home "route verification console" organizes cases into five categories: navigation and parameters, interceptors, result delivery, the navigation stack, and cross-module. Each case shows its input, expected outcome, and actual feedback, and pages display the current navigation stack.

The unregistered-URL case opens the demo fallback page from the push failure callback, preserving the original URL; unregistered instances show fallback content through `NavDisplay`'s fallback. The clean-stack case offers "Rebuild home" to restore the other verification entries.

## FAQ

### Why must a decorator be installed for result delivery?

`rememberRouteResult` needs the current entry's result scope, provided by `rememberRouteResultNavEntryDecorator()`. Providing only `LocalNavigator` is not enough to create the receiving slot.

### Why doesn't an unregistered URL automatically open a 404 page?

An unmatched URL is rejected from the stack, leaving the navigation stack unchanged. The business side can define a fallback strategy in `routeFailureCallback`. The demo's 404 page is one host-defined approach.

### Can I treat NavDisplay's backStack as an ordinary list?

Please modify it through `Navigator`. Direct insertions and removals bypass instance uniqueness, asynchronous target invalidation, and result settlement rules.

### Do route URLs sync to the browser address bar?

Currently URLs drive in-app navigation only; they do not sync the browser address bar or take over browser history.

### What if RouterAggregatedRegistry cannot be found?

Confirm that the host enables aggregation, the target module is visible at compile time with KSP configured for the corresponding target, then build that target. KMP-generated entry points live in platform source sets and cannot be referenced from `commonMain`. After customizing the package name, adjust the imports as well.

## License

KRouter is released under the [MIT License](LICENSE).
