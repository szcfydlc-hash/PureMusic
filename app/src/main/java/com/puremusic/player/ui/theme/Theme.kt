package com.puremusic.player.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.puremusic.player.data.model.LyricFontStyle
import java.io.File
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.core.view.WindowCompat
import com.puremusic.player.data.model.AppAccentColor
import com.puremusic.player.data.model.AppFontStyle
import com.puremusic.player.data.model.KaraokeLyricMode
import com.puremusic.player.data.model.AppFontWeight
import com.puremusic.player.data.model.BackgroundStyle
import com.puremusic.player.data.model.LayoutDensity
import com.puremusic.player.data.model.LiquidGlassLevel
import com.puremusic.player.data.model.MiniPlayerStyle
import kotlin.math.tan

val CinnabarRed = Color(0xFFA9321E)
val ForestGreen = Color(0xFF2F5D50)

data class ModularThemeSpec(
    val isDark: Boolean,
    val chassisHi: Color,
    val chassis: Color,
    val chassisLo: Color,
    val deck: Color,
    val bay: Color,
    val recess: Color,
    val capTop: Color,
    val capBot: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val etchDark: Color,
    val etchLight: Color,
    val orange: Color,
    val orangeHi: Color,
    val orangeLo: Color,
    val specRay: Color,
    val specSoft: Color,
    val wellTop: Color = bay,
    val wellBot: Color = bay,
    val deckTop: Color = deck,
    val deckBot: Color = deck,
    val drawerTop: Color = chassisHi,
    val drawerBot: Color = chassisLo,
    val bayTop: Color = recess,
    val bayBot: Color = deck,
    val slotBot: Color = chassis,
    val ledGlow: Color = Color(0xFFE2623B),
)

private val ModularAluSpec = ModularThemeSpec(
    isDark = false,
    chassisHi = Color(0xFFEAE8E2),
    chassis = Color(0xFFDFDCD4),
    chassisLo = Color(0xFFD1CDC3),
    deck = Color(0xFFEBE7DE),
    bay = Color(0xFFF1EEE6),
    recess = Color(0xFFB8B3A8),
    capTop = Color(0xFFF5F3EE),
    capBot = Color(0xFFCECAC0),
    ink = Color(0xFF1D1C1A),
    ink2 = Color(0xFF5D5952),
    ink3 = Color(0xFF8C877E),
    etchDark = Color(0x291D1C1A),
    etchLight = Color(0xC7FFFFFF),
    orange = Color(0xFFD45932),
    orangeHi = Color(0xFFE77149),
    orangeLo = Color(0xFFB44421),
    specRay = Color(0xD41D1C1A),
    specSoft = Color(0x5246433E),
    wellTop = Color(0xFFF5F2EB),
    wellBot = Color(0xFFEBE7DE),
    deckTop = Color(0xFFDFDCD4),
    deckBot = Color(0xFFD4D0C6),
    drawerTop = Color(0xFFE8E4DB),
    drawerBot = Color(0xFFDBD6CB),
    bayTop = Color(0xFFD5D0C5),
    bayBot = Color(0xFFE2DDD3),
    slotBot = Color(0xFFCFCBC1),
    ledGlow = Color(0xFFE2623B),
)

private val ModularAnodizedSpec = ModularThemeSpec(
    isDark = true,
    chassisHi = Color(0xFF2D2B28),
    chassis = Color(0xFF201E1C),
    chassisLo = Color(0xFF151412),
    deck = Color(0xFF272522),
    bay = Color(0xFF161513),
    recess = Color(0xFF090908),
    capTop = Color(0xFF3A3732),
    capBot = Color(0xFF1A1816),
    ink = Color(0xFFEFEAE0),
    ink2 = Color(0xFF9C968B),
    ink3 = Color(0xFF6B665E),
    etchDark = Color(0xB8000000),
    etchLight = Color(0x1CFFFFFF),
    orange = Color(0xFFD45932),
    orangeHi = Color(0xFFE77149),
    orangeLo = Color(0xFFB44421),
    specRay = Color(0xE6EFEAE0),
    specSoft = Color(0x47EFEAE0),
    wellTop = Color(0xFF191816),
    wellBot = Color(0xFF121110),
    deckTop = Color(0xFF272522),
    deckBot = Color(0xFF1C1A18),
    drawerTop = Color(0xFF272522),
    drawerBot = Color(0xFF1A1816),
    bayTop = Color(0xFF121110),
    bayBot = Color(0xFF1B1917),
    slotBot = Color(0xFF161513),
    ledGlow = Color(0xFFE2623B),
)

val LocalModularTheme = compositionLocalOf<ModularThemeSpec?> { null }

private data class PaperPalette(
    val bg: Color,
    val card: Color,
    val variant: Color,
    val high: Color,
    val ink: Color,
    val muted: Color,
    val outline: Color,
)

// Unified archival warm rice-paper surface system so every accent ink (red/blue/green/ochre/ink)
// sits cleanly on refined museum paper without cold blue/mint tint clashes.
private fun lightPaperFor(accent: AppAccentColor): PaperPalette = when (accent) {
    AppAccentColor.PURE_INK -> PaperPalette(
        bg = Color(0xFFF1F0EC),
        card = Color(0xFFFCFBF9),
        variant = Color(0xFFE7E5DF),
        high = Color(0xFFDDDAD3),
        ink = Color(0xFF1A1918),
        muted = Color(0xFF686560),
        outline = Color(0xFFDFDDD6),
    )
    else -> PaperPalette(
        bg = Color(0xFFF2EFE9),
        card = Color(0xFFFCFBF8),
        variant = Color(0xFFEAE5DC),
        high = Color(0xFFE0D9CD),
        ink = Color(0xFF1E1C1A),
        muted = Color(0xFF6E6960),
        outline = Color(0xFFE2DCD1),
    )
}

private fun darkPaperFor(accent: AppAccentColor): PaperPalette = when (accent) {
    AppAccentColor.PRUSSIAN_BLUE -> PaperPalette(
        bg = Color(0xFF101319),
        card = Color(0xFF171C24),
        variant = Color(0xFF202733),
        high = Color(0xFF2A3342),
        ink = Color(0xFFE6ECF5),
        muted = Color(0xFF909CAE),
        outline = Color(0xFF2C3545),
    )
    AppAccentColor.PINE_GREEN -> PaperPalette(
        bg = Color(0xFF101513),
        card = Color(0xFF161E1B),
        variant = Color(0xFF1F2A26),
        high = Color(0xFF283631),
        ink = Color(0xFFE5EFEA),
        muted = Color(0xFF8FA39A),
        outline = Color(0xFF2B3A34),
    )
    AppAccentColor.CINNABAR_RED -> PaperPalette(
        bg = Color(0xFF151212),
        card = Color(0xFF1E1A19),
        variant = Color(0xFF292321),
        high = Color(0xFF342C2A),
        ink = Color(0xFFF0E7E4),
        muted = Color(0xFFA69691),
        outline = Color(0xFF39302D),
    )
    AppAccentColor.WALNUT_SEPIA -> PaperPalette(
        bg = Color(0xFF151310),
        card = Color(0xFF1E1B17),
        variant = Color(0xFF29241F),
        high = Color(0xFF342E27),
        ink = Color(0xFFEDE6DC),
        muted = Color(0xFFA09588),
        outline = Color(0xFF383129),
    )
    AppAccentColor.ANTIQUE_OCHRE -> PaperPalette(
        bg = Color(0xFF16140F),
        card = Color(0xFF1F1C15),
        variant = Color(0xFF2A261D),
        high = Color(0xFF353024),
        ink = Color(0xFFEEE9DC),
        muted = Color(0xFFA29A86),
        outline = Color(0xFF3A3427),
    )
    AppAccentColor.PURE_INK -> PaperPalette(
        bg = Color(0xFF111112),
        card = Color(0xFF1A1A1C),
        variant = Color(0xFF242427),
        high = Color(0xFF2E2E32),
        ink = Color(0xFFECECEC),
        muted = Color(0xFF9A9A9E),
        outline = Color(0xFF323236),
    )
}

val LocalLayoutDensity = compositionLocalOf { LayoutDensity.STANDARD }
val LocalLiquidGlassLevel = compositionLocalOf { LiquidGlassLevel.FULL }
val LocalFloatingControls = compositionLocalOf { false }
val LocalMiniPlayerStyle = compositionLocalOf { MiniPlayerStyle.CLASSIC_BOOK }
val LocalMiniPlayerHeightDp = compositionLocalOf { 58 }
val LocalHapticEnabled = compositionLocalOf { true }
val LocalCustomFontVersion = compositionLocalOf { 0 }
val LocalAppFontWeightValue = compositionLocalOf { 400 }
val LocalKaraokeLyricMode = compositionLocalOf { KaraokeLyricMode.SMART }

fun sidebarColorFor(isDark: Boolean): Color = if (isDark) Color(0xFF1A1A1C) else Color(0xFFEEECE7)

@Composable
fun PureMusicTheme(
    backgroundStyle: BackgroundStyle,
    accentColor: AppAccentColor,
    fontStyle: AppFontStyle,
    layoutDensity: LayoutDensity = LayoutDensity.STANDARD,
    fontScale: Float = 1.0f,
    fontWeight: AppFontWeight = AppFontWeight.NORMAL,
    fontWeightValue: Int = fontWeight.weightValue,
    fontSlantDegrees: Float = 0f,
    liquidGlassLevel: LiquidGlassLevel = LiquidGlassLevel.FULL,
    floatingControlsEnabled: Boolean = false,
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.CLASSIC_BOOK,
    miniPlayerHeightDp: Int = 58,
    hapticEnabled: Boolean = true,
    customFontVersion: Int = 0,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (backgroundStyle) {
        BackgroundStyle.DEEP_INK, BackgroundStyle.MODULAR_ANODIZED -> true
        BackgroundStyle.SYSTEM, BackgroundStyle.MODULAR_SYSTEM -> systemDark
        BackgroundStyle.WARM_PAPER, BackgroundStyle.PURE_WHITE, BackgroundStyle.MODULAR_ALU -> false
    }

    val modularSpec: ModularThemeSpec? = when (backgroundStyle) {
        BackgroundStyle.MODULAR_ALU -> ModularAluSpec
        BackgroundStyle.MODULAR_ANODIZED -> ModularAnodizedSpec
        BackgroundStyle.MODULAR_SYSTEM -> if (systemDark) ModularAnodizedSpec else ModularAluSpec
        else -> null
    }

    val primaryAccent = when {
        modularSpec != null -> modularSpec.orange
        accentColor == AppAccentColor.PURE_INK && useDark -> Color(0xFFDCDCDC)
        else -> Color(accentColor.colorHex)
    }
    val onPrimaryColor = when {
        modularSpec != null -> Color(0xFFFFFFFF)
        accentColor == AppAccentColor.PURE_INK && useDark -> Color(0xFF111112)
        else -> Color(0xFFFCFBF7)
    }

    val colorScheme = if (modularSpec != null) {
        if (modularSpec.isDark) {
            darkColorScheme(
                primary = modularSpec.orange,
                onPrimary = Color.White,
                primaryContainer = modularSpec.orange.copy(alpha = 0.22f),
                onPrimaryContainer = modularSpec.ink,
                secondary = modularSpec.ink2,
                onSecondary = modularSpec.chassis,
                secondaryContainer = modularSpec.deck,
                onSecondaryContainer = modularSpec.ink,
                tertiary = modularSpec.orangeHi,
                onTertiary = Color.White,
                background = modularSpec.chassis,
                onBackground = modularSpec.ink,
                surface = modularSpec.deck,
                onSurface = modularSpec.ink,
                surfaceVariant = modularSpec.bay,
                onSurfaceVariant = modularSpec.ink2,
                surfaceTint = Color.Transparent,
                surfaceContainerLowest = modularSpec.bay,
                surfaceContainerLow = modularSpec.deck,
                surfaceContainer = modularSpec.deck,
                surfaceContainerHigh = modularSpec.chassisHi,
                surfaceContainerHighest = modularSpec.capBot,
                outline = modularSpec.etchDark,
                outlineVariant = modularSpec.etchLight,
            )
        } else {
            lightColorScheme(
                primary = modularSpec.orange,
                onPrimary = Color.White,
                primaryContainer = modularSpec.orange.copy(alpha = 0.14f),
                onPrimaryContainer = modularSpec.ink,
                secondary = modularSpec.ink2,
                onSecondary = Color.White,
                secondaryContainer = modularSpec.deck,
                onSecondaryContainer = modularSpec.ink,
                tertiary = modularSpec.orangeLo,
                onTertiary = Color.White,
                background = modularSpec.chassis,
                onBackground = modularSpec.ink,
                surface = modularSpec.bay,
                onSurface = modularSpec.ink,
                surfaceVariant = modularSpec.deck,
                onSurfaceVariant = modularSpec.ink2,
                surfaceTint = Color.Transparent,
                surfaceContainerLowest = modularSpec.bay,
                surfaceContainerLow = modularSpec.bay,
                surfaceContainer = modularSpec.deck,
                surfaceContainerHigh = modularSpec.chassis,
                surfaceContainerHighest = modularSpec.recess,
                outline = modularSpec.etchDark,
                outlineVariant = modularSpec.etchLight,
            )
        }
    } else if (useDark) {
        val p = darkPaperFor(accentColor)
        darkColorScheme(
            primary = primaryAccent,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryAccent.copy(alpha = 0.22f),
            onPrimaryContainer = p.ink,
            secondary = primaryAccent.copy(alpha = 0.85f),
            onSecondary = onPrimaryColor,
            secondaryContainer = p.variant,
            onSecondaryContainer = p.ink,
            tertiary = primaryAccent,
            onTertiary = onPrimaryColor,
            tertiaryContainer = p.variant,
            onTertiaryContainer = p.ink,
            background = p.bg,
            onBackground = p.ink,
            surface = p.card,
            onSurface = p.ink,
            surfaceVariant = p.variant,
            onSurfaceVariant = p.muted,
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = p.bg,
            surfaceContainerLow = p.card,
            surfaceContainer = p.card,
            surfaceContainerHigh = p.variant,
            surfaceContainerHighest = p.high,
            outline = p.outline,
            outlineVariant = p.outline.copy(alpha = 0.7f),
        )
    } else if (backgroundStyle == BackgroundStyle.PURE_WHITE) {
        // Pure crisp neutral gallery white — zero warm tint, unmistakably distinct from 宣纸浅色!
        lightColorScheme(
            primary = primaryAccent,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryAccent.copy(alpha = 0.10f),
            onPrimaryContainer = primaryAccent,
            secondary = primaryAccent.copy(alpha = 0.85f),
            onSecondary = onPrimaryColor,
            secondaryContainer = Color(0xFFF2F2F4),
            onSecondaryContainer = Color(0xFF161618),
            tertiary = primaryAccent,
            onTertiary = onPrimaryColor,
            tertiaryContainer = Color(0xFFF2F2F4),
            onTertiaryContainer = Color(0xFF161618),
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF161618),
            surface = Color(0xFFF7F7F8),
            onSurface = Color(0xFF161618),
            surfaceVariant = Color(0xFFEEEEF0),
            onSurfaceVariant = Color(0xFF66666B),
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7F7F8),
            surfaceContainer = Color(0xFFF7F7F8),
            surfaceContainerHigh = Color(0xFFEEEEF0),
            surfaceContainerHighest = Color(0xFFE5E5E8),
            outline = Color(0xFFE2E2E6),
            outlineVariant = Color(0xFFEAEAEF),
        )
    } else {
        val p = lightPaperFor(accentColor)
        lightColorScheme(
            primary = primaryAccent,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryAccent.copy(alpha = 0.14f),
            onPrimaryContainer = primaryAccent,
            secondary = primaryAccent.copy(alpha = 0.85f),
            onSecondary = onPrimaryColor,
            secondaryContainer = p.variant,
            onSecondaryContainer = p.ink,
            tertiary = primaryAccent,
            onTertiary = onPrimaryColor,
            tertiaryContainer = p.variant,
            onTertiaryContainer = p.ink,
            background = p.bg,
            onBackground = p.ink,
            surface = p.card,
            onSurface = p.ink,
            surfaceVariant = p.variant,
            onSurfaceVariant = p.muted,
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = p.card,
            surfaceContainerLow = p.card,
            surfaceContainer = p.bg,
            surfaceContainerHigh = p.card,
            surfaceContainerHighest = p.high,
            outline = p.outline,
            outlineVariant = p.outline.copy(alpha = 0.75f),
        )
    }

    val themeContext = LocalContext.current
    val clampedWeight = fontWeightValue.coerceIn(200, 900)
    val family = remember(fontStyle, customFontVersion, clampedWeight) {
        resolveAppFontFamily(themeContext, fontStyle, clampedWeight)
    }
    val clampedSlant = fontSlantDegrees.coerceIn(0f, 16f)
    val textFontStyle = if (fontStyle == AppFontStyle.SERIF_ITALIC && clampedSlant < 0.5f) {
        FontStyle.Italic
    } else {
        FontStyle.Normal
    }
    val geometricTransform = if (clampedSlant >= 0.5f) {
        TextGeometricTransform(skewX = -tan(Math.toRadians(clampedSlant.toDouble())).toFloat())
    } else {
        null
    }
    val baseWeight = FontWeight(fontWeightValue.coerceIn(200, 900))

    val scale = fontScale.coerceIn(0.85f, 1.25f)
    fun androidx.compose.ui.text.TextStyle.scaled() = copy(
        fontFamily = family,
        fontStyle = textFontStyle,
        fontWeight = baseWeight,
        textGeometricTransform = geometricTransform,
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale,
    )
    val base = Typography()
    val customTypography = Typography(
        displayLarge = base.displayLarge.scaled(),
        displayMedium = base.displayMedium.scaled(),
        displaySmall = base.displaySmall.scaled(),
        headlineLarge = base.headlineLarge.scaled(),
        headlineMedium = base.headlineMedium.scaled(),
        headlineSmall = base.headlineSmall.scaled(),
        titleLarge = base.titleLarge.scaled(),
        titleMedium = base.titleMedium.scaled(),
        titleSmall = base.titleSmall.scaled(),
        bodyLarge = base.bodyLarge.scaled(),
        bodyMedium = base.bodyMedium.scaled(),
        bodySmall = base.bodySmall.scaled(),
        labelLarge = base.labelLarge.scaled(),
        labelMedium = base.labelMedium.scaled(),
        labelSmall = base.labelSmall.scaled(),
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDensity provides layoutDensity,
        LocalLiquidGlassLevel provides liquidGlassLevel,
        LocalFloatingControls provides floatingControlsEnabled,
        LocalMiniPlayerStyle provides miniPlayerStyle,
        LocalMiniPlayerHeightDp provides miniPlayerHeightDp,
        LocalHapticEnabled provides hapticEnabled,
        LocalCustomFontVersion provides customFontVersion,
        LocalAppFontWeightValue provides clampedWeight,
        LocalModularTheme provides modularSpec,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = customTypography,
            content = content,
        )
    }
}

private fun applyWeightToTypeface(base: Typeface, weightValue: Int, italic: Boolean = false): FontFamily {
    val w = weightValue.coerceIn(200, 900)
    val weighted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        Typeface.create(base, w, italic)
    } else {
        val styleInt = when {
            w >= 600 && italic -> Typeface.BOLD_ITALIC
            w >= 600 -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        Typeface.create(base, styleInt)
    }
    return FontFamily(weighted)
}

fun resolveAppFontFamily(context: Context, style: AppFontStyle, weightValue: Int = 400): FontFamily {
    return when (style) {
        AppFontStyle.SERIF -> applyWeightToTypeface(Typeface.SERIF, weightValue, false)
        AppFontStyle.SERIF_ITALIC -> applyWeightToTypeface(Typeface.SERIF, weightValue, true)
        AppFontStyle.SANS -> applyWeightToTypeface(Typeface.SANS_SERIF, weightValue, false)
        AppFontStyle.MONOSPACE -> applyWeightToTypeface(Typeface.MONOSPACE, weightValue, false)
        AppFontStyle.WENKAI -> loadAssetFontOrFallback(context, "fonts/lxgw_wenkai_lite.ttf", Typeface.SERIF, weightValue)
        AppFontStyle.PLAYFAIR -> loadAssetFontOrFallback(context, "fonts/playfair_italic.ttf", Typeface.SERIF, weightValue)
        AppFontStyle.INTER -> loadAssetFontOrFallback(context, "fonts/inter_regular.ttf", Typeface.SANS_SERIF, weightValue)
        AppFontStyle.CUSTOM -> loadCustomUserFontOrFallback(context, Typeface.SANS_SERIF, weightValue)
    }
}

fun resolveLyricFontFamily(context: Context, style: LyricFontStyle, weightValue: Int = 400): FontFamily {
    return when (style) {
        LyricFontStyle.SERIF -> applyWeightToTypeface(Typeface.SERIF, weightValue, false)
        LyricFontStyle.SERIF_ITALIC -> applyWeightToTypeface(Typeface.SERIF, weightValue, true)
        LyricFontStyle.SANS -> applyWeightToTypeface(Typeface.SANS_SERIF, weightValue, false)
        LyricFontStyle.MONOSPACE -> applyWeightToTypeface(Typeface.MONOSPACE, weightValue, false)
        LyricFontStyle.WENKAI -> loadAssetFontOrFallback(context, "fonts/lxgw_wenkai_lite.ttf", Typeface.SERIF, weightValue)
        LyricFontStyle.PLAYFAIR -> loadAssetFontOrFallback(context, "fonts/playfair_italic.ttf", Typeface.SERIF, weightValue)
        LyricFontStyle.CUSTOM -> loadCustomUserFontOrFallback(context, Typeface.SANS_SERIF, weightValue)
    }
}

private fun loadAssetFontOrFallback(context: Context, assetPath: String, fallback: Typeface, weightValue: Int): FontFamily {
    return runCatching {
        val tf = Typeface.createFromAsset(context.assets, assetPath)
        applyWeightToTypeface(tf, weightValue, false)
    }.getOrElse { applyWeightToTypeface(fallback, weightValue, false) }
}

private fun loadCustomUserFontOrFallback(context: Context, fallback: Typeface, weightValue: Int): FontFamily {
    return runCatching {
        val fontFile = File(File(context.filesDir, "custom_fonts"), "user_font.ttf")
        if (fontFile.exists() && fontFile.length() > 1024L) {
            applyWeightToTypeface(Typeface.createFromFile(fontFile), weightValue, false)
        } else {
            applyWeightToTypeface(fallback, weightValue, false)
        }
    }.getOrElse { applyWeightToTypeface(fallback, weightValue, false) }
}
