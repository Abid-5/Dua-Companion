package com.abid.duacompanion.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.abid.duacompanion.di.AppContainer
import com.abid.duacompanion.platform.decodeImageBitmap
import com.abid.duacompanion.ui.icons.NoorIcons
import duacompanion.shared.generated.resources.Res
import duacompanion.shared.generated.resources.cover_eating
import duacompanion.shared.generated.resources.cover_prayer
import duacompanion.shared.generated.resources.cover_sleeping
import duacompanion.shared.generated.resources.cover_travelling
import duacompanion.shared.generated.resources.cover_walking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

object BitmapLruCache {
    private const val MAX_ENTRIES = 30
    private val map = LinkedHashMap<String, ImageBitmap>()

    fun get(key: String): ImageBitmap? {
        val value = map.remove(key) ?: return null
        map[key] = value
        return value
    }

    fun put(key: String, bitmap: ImageBitmap) {
        map.remove(key)
        map[key] = bitmap
        if (map.size > MAX_ENTRIES) {
            val oldest = map.keys.firstOrNull()
            if (oldest != null) map.remove(oldest)
        }
    }
}

private fun coverResourceForKey(key: String?): DrawableResource? = when (key) {
    "eating" -> Res.drawable.cover_eating
    "prayer" -> Res.drawable.cover_prayer
    "walking" -> Res.drawable.cover_walking
    "travelling" -> Res.drawable.cover_travelling
    "sleeping" -> Res.drawable.cover_sleeping
    else -> null
}

@Composable
fun LocalImage(
    relativePath: String?,
    defaultCoverKey: String? = null,
    fallbackIcon: ImageVector = NoorIcons.Image,
    fallbackIconSize: Dp = 36.dp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val decodedBitmap by produceState<ImageBitmap?>(initialValue = relativePath?.let { BitmapLruCache.get(it) }, relativePath) {
        if (relativePath == null) {
            value = null
            return@produceState
        }
        val cached = BitmapLruCache.get(relativePath)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.Default) {
            val bytes = AppContainer.imageStore.readBytes(relativePath) ?: return@withContext null
            decodeImageBitmap(bytes, maxDim = 1600)
        }
        if (loaded != null) {
            BitmapLruCache.put(relativePath, loaded)
        }
        value = loaded
    }

    val bundledRes = coverResourceForKey(defaultCoverKey)

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap!!,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier,
            )
        }
        bundledRes != null -> {
            Image(
                painter = painterResource(bundledRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier,
            )
        }
        else -> {
            Box(
                modifier = modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.primary,
                        ),
                    ),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.size(fallbackIconSize),
                )
            }
        }
    }
}
