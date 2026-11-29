package io.github.limuyang2.router.demo

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import platform.AppKit.NSWindow
import platform.Foundation.NSThread

private var activeWindow: NSWindow? = null

fun openMainWindow(title: String = "KRouter Demo"): NSWindow {
    check(NSThread.isMainThread) { "openMainWindow must be called on the main thread." }
    activeWindow?.let { existing ->
        existing.makeKeyAndOrderFront(null)
        return existing
    }
    // Navigator 构造即同步解析初始路由，必须先完成 initRouter 与模块注册。
    initDemoRouter()
    var createdWindow: NSWindow? = null
    Window(
        title = title,
        size = DpSize(1000.dp, 760.dp),
    ) {
        if (createdWindow == null) {
            createdWindow = window
        }
        RouterApp()
    }
    val resolved = checkNotNull(createdWindow) {
        "Compose Window did not create an NSWindow during initial composition."
    }
    resolved.releasedWhenClosed = false
    activeWindow = resolved
    return resolved
}
