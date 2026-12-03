package com.abid.duacompanion.ui.adaptive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.abid.duacompanion.platform.isIosGlass
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.hazeSource

val LocalHazeState = compositionLocalOf<HazeState?> { null }

fun Modifier.optionalHazeSource(state: HazeState?): Modifier =
    if (isIosGlass && state != null) this.hazeSource(state = state) else this

@Composable
fun GlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    tintAlpha: Float = 0.55f,
    content: @Composable BoxScope.() -> Unit,
) {
    if (isIosGlass) {
        val hazeState = LocalHazeState.current
        val surfaceColor = MaterialTheme.colorScheme.surface
        val rimBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.60f),
                Color.White.copy(alpha = 0.08f),
            ),
        )
        val glassModifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.12f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .clip(shape)
            .then(
                if (hazeState != null) {
                    Modifier.hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = HazeMaterials.ultraThin(containerColor = surfaceColor),
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f))
                },
            )
            .then(
                if (tint != Color.Unspecified) {
                    Modifier.background(tint.copy(alpha = tintAlpha))
                } else {
                    Modifier
                },
            )
            .border(width = 0.75.dp, brush = rimBrush, shape = shape)

        Box(modifier = glassModifier, content = content)
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = if (tint != Color.Unspecified) tint else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(content = content)
        }
    }
}
