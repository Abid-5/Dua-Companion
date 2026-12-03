package com.abid.duacompanion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abid.duacompanion.platform.isIosGlass

val NoorShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NoorTheme(
    arabicFontSize: Float = 26f,
    translationFontSize: Float = 16f,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) NoorDarkColors else NoorLightColors
    val serif = rememberNoorSerifFamily()
    val sans = rememberNoorSansFamily()
    val arabic = rememberNoorArabicFamily()
    val typography = rememberNoorTypography(serif, sans, translationFontSize)

    val arabicStyle = remember(arabic, arabicFontSize) {
        TextStyle(
            fontFamily = arabic,
            fontSize = arabicFontSize.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = (arabicFontSize * 1.7f).sp,
            textDirection = TextDirection.Rtl,
        )
    }

    CompositionLocalProvider(
        LocalArabicStyle provides arabicStyle,
        LocalTranslationFontSize provides translationFontSize,
    ) {
        if (isIosGlass) {
            MaterialTheme(
                colorScheme = colorScheme,
                shapes = NoorShapes,
                typography = typography,
                content = content,
            )
        } else {
            MaterialExpressiveTheme(
                colorScheme = colorScheme,
                motionScheme = MotionScheme.expressive(),
                shapes = NoorShapes,
                typography = typography,
                content = content,
            )
        }
    }
}
