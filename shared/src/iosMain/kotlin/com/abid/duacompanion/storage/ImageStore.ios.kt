package com.abid.duacompanion.storage

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual fun appStorageRoot(): String {
    val fm = NSFileManager.defaultManager
    val base = fm.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path ?: error("Cannot resolve iOS Application Support directory")
    val root = "$base/DuaCompanion"
    if (!fm.fileExistsAtPath(root)) {
        fm.createDirectoryAtPath(root, withIntermediateDirectories = true, attributes = null, error = null)
    }
    return root
}
