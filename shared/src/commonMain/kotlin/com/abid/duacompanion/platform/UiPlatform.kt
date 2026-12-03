package com.abid.duacompanion.platform

enum class UiPlatform {
    Android,
    Ios,
}

expect val currentUiPlatform: UiPlatform

val isIosGlass: Boolean
    get() = currentUiPlatform == UiPlatform.Ios
