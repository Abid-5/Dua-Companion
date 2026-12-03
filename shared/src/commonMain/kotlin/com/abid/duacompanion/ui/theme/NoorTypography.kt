package com.abid.duacompanion.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import duacompanion.shared.generated.resources.Res
import duacompanion.shared.generated.resources.instrument_sans
import duacompanion.shared.generated.resources.instrument_serif_regular
import duacompanion.shared.generated.resources.noto_naskh_arabic
import org.jetbrains.compose.resources.Font

val LocalArabicStyle = compositionLocalOf {
    TextStyle(
        fontSize = 26.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.Medium,
        textDirection = TextDirection.Rtl,
    )
}

val LocalTranslationFontSize = compositionLocalOf { 16f }

@Composable
fun rememberNoorSerifFamily(): FontFamily {
    val regular = Font(Res.font.instrument_serif_regular, weight = FontWeight.Normal)
    return remember(regular) { FontFamily(regular) }
}

@Composable
fun rememberNoorSansFamily(): FontFamily {
    val w400 = Font(
        Res.font.instrument_sans,
        weight = FontWeight(400),
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    )
    val w500 = Font(
        Res.font.instrument_sans,
        weight = FontWeight(500),
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    )
    val w600 = Font(
        Res.font.instrument_sans,
        weight = FontWeight(600),
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    )
    return remember(w400, w500, w600) { FontFamily(w400, w500, w600) }
}

@Composable
fun rememberNoorArabicFamily(): FontFamily {
    val w500 = Font(
        Res.font.noto_naskh_arabic,
        weight = FontWeight(500),
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    )
    return remember(w500) { FontFamily(w500) }
}

@Composable
fun rememberNoorTypography(
    serif: FontFamily,
    sans: FontFamily,
    translationSize: Float,
): Typography {
    return remember(serif, sans, translationSize) {
        val bodyLgSize = translationSize.sp
        val bodyLgLine = (translationSize * 1.5f).sp
        Typography(
            displayLarge = TextStyle(
                fontFamily = serif,
                fontSize = 30.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 34.sp,
                letterSpacing = (-0.25).sp,
            ),
            headlineLarge = TextStyle(
                fontFamily = serif,
                fontSize = 28.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 34.sp,
                letterSpacing = (-0.25).sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = sans,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp,
                letterSpacing = (-0.15).sp,
            ),
            titleMedium = TextStyle(
                fontFamily = sans,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = sans,
                fontSize = bodyLgSize,
                fontWeight = FontWeight.Normal,
                lineHeight = bodyLgLine,
                letterSpacing = 0.sp,
            ),
            bodyMedium = TextStyle(
                fontFamily = sans,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
            ),
            labelLarge = TextStyle(
                fontFamily = sans,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
            labelMedium = TextStyle(
                fontFamily = sans,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                letterSpacing = 0.2.sp,
            ),
            labelSmall = TextStyle(
                fontFamily = sans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 14.sp,
                letterSpacing = 0.3.sp,
            ),
        )
    }
}
