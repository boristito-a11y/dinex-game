package com.dinex.batalla.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dinex.batalla.R

object Pal {
    val Ink = Color(0xFF0B1410)
    val Panel = Color(0xFF12201A)
    val Panel2 = Color(0xFF1B2E26)
    val Card = Color(0xFF22382E)
    val Line = Color(0xFF31493D)
    val Gold = Color(0xFFE2B23A)
    val GoldLight = Color(0xFFFFDF7A)
    val GoldDark = Color(0xFF9A6C10)
    val Brown = Color(0xFF5E4023)
    val Text = Color(0xFFEEF3EC)
    val Mute = Color(0xFFA9B8AE)
    val Green = Color(0xFF63D896)
    val Red = Color(0xFFC8434F)
    val RedLight = Color(0xFFFF8A95)
    val Plus1 = Color(0xFF2A1E5A)
    val Plus2 = Color(0xFF7B3FA0)
    val PlusLine = Color(0xFFC9B8FF)
    val Gem = Color(0xFF3EC6F0)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun manrope(w: Int) = Font(R.font.manrope, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
val Manrope = FontFamily(manrope(400), manrope(600), manrope(700), manrope(800))

private val Scheme = darkColorScheme(
    primary = Pal.Gold, onPrimary = Color(0xFF2A1B00), secondary = Pal.Green, onSecondary = Pal.Ink,
    tertiary = Pal.PlusLine, background = Pal.Ink, onBackground = Pal.Text, surface = Pal.Panel, onSurface = Pal.Text,
    surfaceVariant = Pal.Panel2, onSurfaceVariant = Pal.Mute, outline = Pal.Line, error = Pal.Red,
)

private val Type = Typography(
    displaySmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp),
    headlineSmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
    bodyMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp),
    labelSmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 11.sp),
)

@Composable
fun BatallaTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
