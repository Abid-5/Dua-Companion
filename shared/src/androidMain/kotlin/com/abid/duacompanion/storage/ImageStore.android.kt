package com.abid.duacompanion.storage

import com.abid.duacompanion.platform.AndroidAppContext

actual fun appStorageRoot(): String =
    AndroidAppContext.applicationContext.filesDir.absolutePath
