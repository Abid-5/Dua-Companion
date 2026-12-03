package com.abid.duacompanion

import androidx.compose.ui.window.ComposeUIViewController
import com.abid.duacompanion.ui.components.AppTab
import platform.UIKit.UIViewController

fun MainViewController(
    startTab: String,
    onTabRootChanged: (Boolean) -> Unit,
): UIViewController = ComposeUIViewController {
    App(
        startTab = AppTab.from(startTab),
        nativeTabBar = true,
        onTabRootChanged = onTabRootChanged,
    )
}
