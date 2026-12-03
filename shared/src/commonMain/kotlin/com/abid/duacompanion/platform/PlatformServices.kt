package com.abid.duacompanion.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

expect fun decodeImageBitmap(bytes: ByteArray, maxDim: Int = 2048): ImageBitmap?

expect fun readClipboardText(): String?

/**
 * Returns (dayOfMonth, monthIndex0Based, hijriYear) using Umm al-Qura calendar.
 */
expect fun currentHijriDate(): Triple<Int, Int, Int>

@Composable
expect fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit

@Composable
expect fun rememberZipExporter(onResult: (Boolean) -> Unit): (fileName: String, bytes: ByteArray) -> Unit

@Composable
expect fun rememberZipImporter(onPicked: (ByteArray?) -> Unit): () -> Unit
