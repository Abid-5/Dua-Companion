package com.abid.duacompanion.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierIslamicUmmAlQura
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTTypeZIP
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy
import kotlin.math.max

private var activeIosPickerDelegate: NSObject? = null

actual fun decodeImageBitmap(bytes: ByteArray, maxDim: Int): ImageBitmap? = runCatching {
    Image.makeFromEncoded(bytes).toComposeImageBitmap()
}.getOrNull()

actual fun readClipboardText(): String? = runCatching {
    UIPasteboard.generalPasteboard.string
}.getOrNull()

actual fun currentHijriDate(): Triple<Int, Int, Int> {
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierIslamicUmmAlQura)
    val comps = calendar.components(
        NSCalendarUnitDay or NSCalendarUnitMonth or NSCalendarUnitYear,
        fromDate = NSDate(),
    )
    val day = comps.day.toInt()
    val month = (comps.month.toInt() - 1).coerceIn(0, 11)
    val year = comps.year.toInt()
    return Triple(day, month, year)
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val len = length.toInt()
    if (len == 0) return ByteArray(0)
    val result = ByteArray(len)
    result.usePinned { pinned ->
        memcpy(pinned.addressOf(0), bytes, length)
    }
    return result
}

@OptIn(ExperimentalForeignApi::class)
private fun scaleAndCompressJpeg(image: UIImage, maxDim: Int = 2048): ByteArray? {
    val dims = image.size.useContents { width to height }
    val w = dims.first
    val h = dims.second
    val longest = max(w, h)
    val targetImage = if (longest > maxDim && longest > 0.0) {
        val scale = maxDim.toDouble() / longest
        val newW = (w * scale).coerceAtLeast(1.0)
        val newH = (h * scale).coerceAtLeast(1.0)
        val renderer = UIGraphicsImageRenderer(size = CGSizeMake(newW, newH))
        renderer.imageWithActions { _ ->
            image.drawInRect(CGRectMake(0.0, 0.0, newW, newH))
        }
    } else {
        image
    }
    val data = UIImageJPEGRepresentation(targetImage, 0.85) ?: return null
    return data.toByteArray()
}

private fun topViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val windowScene = scenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val window = (windowScene?.windows?.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow)
        ?: (windowScene?.windows?.firstOrNull() as? UIWindow)
    var top = window?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}

@Composable
actual fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember {
        {
            val presenter = topViewController()
            if (presenter == null) {
                currentOnPicked(null)
            } else {
                val config = PHPickerConfiguration().apply {
                    selectionLimit = 1
                    filter = PHPickerFilter.imagesFilter()
                }
                val picker = PHPickerViewController(configuration = config)
                val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
                    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                        picker.dismissViewControllerAnimated(true, completion = null)
                        val result = didFinishPicking.firstOrNull() as? PHPickerResult
                        if (result == null) {
                            activeIosPickerDelegate = null
                            currentOnPicked(null)
                            return
                        }
                        result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
                            val jpegBytes = data?.let { UIImage(data = it) }?.let { scaleAndCompressJpeg(it) }
                            dispatch_async(dispatch_get_main_queue()) {
                                activeIosPickerDelegate = null
                                currentOnPicked(jpegBytes)
                            }
                        }
                    }
                }
                activeIosPickerDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}

@Composable
actual fun rememberZipExporter(onResult: (Boolean) -> Unit): (fileName: String, bytes: ByteArray) -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    return remember {
        { fileName, bytes ->
            val presenter = topViewController()
            if (presenter == null) {
                currentOnResult(false)
            } else {
                val path = (NSTemporaryDirectory() + fileName).toPath()
                val wrote = runCatching {
                    FileSystem.SYSTEM.write(path) { write(bytes) }
                }.isSuccess
                if (!wrote) {
                    currentOnResult(false)
                } else {
                    val fileUrl = NSURL.fileURLWithPath(path.toString())
                    val sheet = UIActivityViewController(
                        activityItems = listOf(fileUrl),
                        applicationActivities = null,
                    )
                    sheet.popoverPresentationController?.sourceView = presenter.view
                    sheet.completionWithItemsHandler = { _, completed, _, _ ->
                        currentOnResult(completed)
                    }
                    presenter.presentViewController(sheet, animated = true, completion = null)
                }
            }
        }
    }
}

@Composable
actual fun rememberZipImporter(onPicked: (ByteArray?) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember {
        {
            val presenter = topViewController()
            if (presenter == null) {
                currentOnPicked(null)
            } else {
                val picker = UIDocumentPickerViewController(
                    forOpeningContentTypes = listOf(UTTypeZIP),
                    asCopy = true,
                )
                val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                    override fun documentPicker(
                        controller: UIDocumentPickerViewController,
                        didPickDocumentsAtURLs: List<*>,
                    ) {
                        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                        val bytes = url?.let {
                            val accessed = it.startAccessingSecurityScopedResource()
                            try {
                                it.path?.let { filePath ->
                                    runCatching {
                                        FileSystem.SYSTEM.read(filePath.toPath()) { readByteArray() }
                                    }.getOrNull()
                                }
                            } finally {
                                if (accessed) it.stopAccessingSecurityScopedResource()
                            }
                        }
                        activeIosPickerDelegate = null
                        currentOnPicked(bytes)
                    }

                    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                        activeIosPickerDelegate = null
                        currentOnPicked(null)
                    }
                }
                activeIosPickerDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }
}
