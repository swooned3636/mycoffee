package com.mycoffee.app.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.text.font.FontWeight.Companion.Normal
import androidx.compose.ui.text.font.FontWeight.Companion.SemiBold
import androidx.compose.ui.unit.sp
import com.mycoffee.app.R

@Immutable
data class BrandColors(
    val terracotta: Color,
    val onTerracotta: Color,
    val terracottaDark: Color,
    val header: Color,
    val pill: Color,
    val tabUnselected: Color,
    val background: Color,
    val card: Color,
    val text: Color,
    val label: Color,
    val line: Color,
    val danger: Color,
)

/** Light palette; also used for PDFs and shared images whatever the app theme. */
val LightBrand = BrandColors(
    terracotta = Color(0xFFA65F42),
    onTerracotta = Color.White,
    terracottaDark = Color(0xFF5E2F1D),
    header = Color(0xFFA65F42),
    pill = Color.White,
    tabUnselected = Color.White,
    background = Color(0xFFEDEDF0),
    card = Color.White,
    text = Color(0xFF1C1C1E),
    label = Color(0xFF666669),
    line = Color(0xFF3A3A3C),
    danger = Color(0xFFD03A30),
)

val DarkBrand = BrandColors(
    terracotta = Color(0xFFD48C6D),
    onTerracotta = Color(0xFF151312),
    terracottaDark = Color(0xFFF0C7B4),
    header = Color(0xFF7A4330),
    pill = Color(0xFF2B2624),
    tabUnselected = Color(0xFFF0D5C8),
    background = Color(0xFF151312),
    card = Color(0xFF252120),
    text = Color(0xFFF2EEEB),
    label = Color(0xFFABA39A),
    line = Color(0xFFB8AFA9),
    danger = Color(0xFFFF6B5E),
)

val LocalBrand = staticCompositionLocalOf { LightBrand }

/** Theme-aware brand colors, read from [LocalBrand]. */
object Brand {
    val Terracotta: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.terracotta
    val OnTerracotta: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.onTerracotta
    val TerracottaDark: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.terracottaDark
    val Header: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.header
    val Pill: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.pill
    val TabUnselected: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.tabUnselected
    val Background: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.background
    val Card: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.card
    val Text: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.text
    val Label: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.label
    val Line: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.line
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalBrand.current.danger
}

enum class ThemeMode(val label: String) { SYSTEM("Système"), LIGHT("Clair"), DARK("Sombre") }

/** Appearance preference, persisted in SharedPreferences. */
object AppSettings {
    private const val KEY_THEME = "theme"
    private var prefs: android.content.SharedPreferences? = null

    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs = p
        themeMode = ThemeMode.entries.find { it.name == p.getString(KEY_THEME, null) } ?: ThemeMode.SYSTEM
    }

    fun updateTheme(mode: ThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString(KEY_THEME, mode.name)?.apply()
    }
}

@Composable
fun isAppInDarkTheme(): Boolean = when (AppSettings.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@OptIn(ExperimentalTextApi::class)
private fun sourceSans(weight: FontWeight) = Font(
    R.font.source_sans_3,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val SourceSans = FontFamily(sourceSans(Normal), sourceSans(SemiBold), sourceSans(Bold))

private fun style(size: Int, weight: FontWeight = Normal, line: Int = size + 6) =
    TextStyle(fontFamily = SourceSans, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp)

private val AppTypography = Typography(
    headlineLarge = style(34, Bold, 40),
    headlineSmall = style(24, Bold),
    titleLarge = style(20, SemiBold),
    titleMedium = style(18, SemiBold),
    titleSmall = style(16, SemiBold),
    bodyLarge = style(17),
    bodyMedium = style(15),
    bodySmall = style(13),
    labelLarge = style(16, SemiBold),
    labelMedium = style(14),
    labelSmall = style(12),
)

private fun BrandColors.scheme(dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = terracotta,
    onPrimary = onTerracotta,
    primaryContainer = terracotta,
    onPrimaryContainer = onTerracotta,
    secondary = terracottaDark,
    secondaryContainer = if (dark) Color(0xFF3A2C26) else Color(0xFFF3E4DD),
    onSecondaryContainer = terracottaDark,
    background = background,
    onBackground = text,
    surface = card,
    onSurface = text,
    surfaceVariant = background,
    onSurfaceVariant = label,
    surfaceContainer = card,
    surfaceContainerHigh = card,
    surfaceContainerHighest = card,
    outline = label,
    error = danger,
)

@Composable
fun MyCoffeeTheme(content: @Composable () -> Unit) {
    val dark = isAppInDarkTheme()
    val brand = if (dark) DarkBrand else LightBrand
    CompositionLocalProvider(LocalBrand provides brand) {
        MaterialTheme(colorScheme = brand.scheme(dark), typography = AppTypography, content = content)
    }
}
