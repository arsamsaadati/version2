package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemePreset(
  val id: String,
  val titleFa: String,
  val titleTr: String,
  val isDark: Boolean,
  val previewPrimary: Color,
  val previewSecondary: Color,
  val previewBackground: Color,
) {
  SLATE_TERRACOTTA(
    id = "slate_terracotta",
    titleFa = "سفال و فیروزه",
    titleTr = "Çini & Terakota",
    isDark = false,
    previewPrimary = SlateTealPrimary,
    previewSecondary = TerracottaSecondary,
    previewBackground = AlabasterBg,
  ),
  MIDNIGHT_GOLD(
    id = "midnight_gold",
    titleFa = "شب و طلای لوکس",
    titleTr = "Gece & Altın",
    isDark = true,
    previewPrimary = MidnightPrimary,
    previewSecondary = MidnightSecondary,
    previewBackground = MidnightBg,
  ),
  EMERALD_MARBLE(
    id = "emerald_marble",
    titleFa = "مرمر زمردی",
    titleTr = "Zümrüt Mermer",
    isDark = false,
    previewPrimary = EmeraldPrimary,
    previewSecondary = EmeraldSecondary,
    previewBackground = EmeraldBg,
  ),
  ANATOLIAN_COPPER(
    id = "anatolian_copper",
    titleFa = "مس و کاشی گرم",
    titleTr = "Anadolu Bakır",
    isDark = false,
    previewPrimary = CopperPrimary,
    previewSecondary = CopperSecondary,
    previewBackground = CopperBg,
  ),
  MODERN_COBALT(
    id = "modern_cobalt",
    titleFa = "لاجوردی مدرن",
    titleTr = "Modern Kobalt",
    isDark = false,
    previewPrimary = CobaltPrimary,
    previewSecondary = CobaltSecondary,
    previewBackground = CobaltBg,
  );

  companion object {
    fun fromId(raw: String?): AppThemePreset =
      entries.firstOrNull { it.id == raw } ?: SLATE_TERRACOTTA
  }
}

private val ClassicScheme =
  lightColorScheme(
    primary = SlateTealPrimary,
    onPrimary = Color.White,
    primaryContainer = SlateTealContainer,
    onPrimaryContainer = OnSlateTealContainer,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = BrassTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = AlabasterBg,
    onBackground = CharcoalText,
    surface = IvorySurface,
    onSurface = CharcoalText,
    surfaceVariant = StoneSurfaceVariant,
    onSurfaceVariant = SlateMutedText,
    outline = DraftingOutline,
  )

private val MidnightGoldScheme =
  darkColorScheme(
    primary = MidnightPrimary,
    onPrimary = MidnightOnPrimary,
    primaryContainer = MidnightPrimaryContainer,
    onPrimaryContainer = MidnightOnPrimaryContainer,
    secondary = MidnightSecondary,
    onSecondary = MidnightOnSecondary,
    secondaryContainer = MidnightSecondaryContainer,
    onSecondaryContainer = MidnightOnSecondaryContainer,
    tertiary = MidnightTertiary,
    onTertiary = Color(0xFF3E1200),
    tertiaryContainer = Color(0xFF5D2106),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = MidnightBg,
    onBackground = MidnightText,
    surface = MidnightSurface,
    onSurface = MidnightText,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MidnightTextMuted,
    outline = MidnightOutline,
  )

private val EmeraldMarbleScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = EmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSecondaryContainer,
    onSecondaryContainer = OnEmeraldSecondaryContainer,
    tertiary = BrassTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = EmeraldBg,
    onBackground = CharcoalText,
    surface = EmeraldSurface,
    onSurface = CharcoalText,
    surfaceVariant = EmeraldSurfaceVariant,
    onSurfaceVariant = SlateMutedText,
    outline = EmeraldOutline,
  )

private val AnatolianCopperScheme =
  lightColorScheme(
    primary = CopperPrimary,
    onPrimary = Color.White,
    primaryContainer = CopperPrimaryContainer,
    onPrimaryContainer = OnCopperContainer,
    secondary = CopperSecondary,
    onSecondary = Color.White,
    secondaryContainer = CopperSecondaryContainer,
    onSecondaryContainer = OnCopperSecondaryContainer,
    tertiary = BrassTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = CopperBg,
    onBackground = CharcoalText,
    surface = CopperSurface,
    onSurface = CharcoalText,
    surfaceVariant = CopperSurfaceVariant,
    onSurfaceVariant = SlateMutedText,
    outline = CopperOutline,
  )

private val ModernCobaltScheme =
  lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltPrimaryContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = CobaltSecondary,
    onSecondary = Color.White,
    secondaryContainer = CobaltSecondaryContainer,
    onSecondaryContainer = OnCobaltSecondaryContainer,
    tertiary = BrassTertiary,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = CobaltBg,
    onBackground = CharcoalText,
    surface = CobaltSurface,
    onSurface = CharcoalText,
    surfaceVariant = CobaltSurfaceVariant,
    onSurfaceVariant = SlateMutedText,
    outline = CobaltOutline,
  )

@Composable
private fun animateColor(target: Color): Color =
  animateColorAsState(targetValue = target, animationSpec = tween(durationMillis = 360), label = "themeColor").value

@Composable
fun MozaikChinTheme(
  themePreset: AppThemePreset = AppThemePreset.SLATE_TERRACOTTA,
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val baseScheme: ColorScheme =
    when (themePreset) {
      AppThemePreset.SLATE_TERRACOTTA ->
        if (darkTheme && themePreset == AppThemePreset.SLATE_TERRACOTTA) ClassicScheme else ClassicScheme
      AppThemePreset.MIDNIGHT_GOLD -> MidnightGoldScheme
      AppThemePreset.EMERALD_MARBLE -> EmeraldMarbleScheme
      AppThemePreset.ANATOLIAN_COPPER -> AnatolianCopperScheme
      AppThemePreset.MODERN_COBALT -> ModernCobaltScheme
    }

  val animatedScheme =
    baseScheme.copy(
      primary = animateColor(baseScheme.primary),
      onPrimary = animateColor(baseScheme.onPrimary),
      primaryContainer = animateColor(baseScheme.primaryContainer),
      onPrimaryContainer = animateColor(baseScheme.onPrimaryContainer),
      secondary = animateColor(baseScheme.secondary),
      onSecondary = animateColor(baseScheme.onSecondary),
      secondaryContainer = animateColor(baseScheme.secondaryContainer),
      onSecondaryContainer = animateColor(baseScheme.onSecondaryContainer),
      background = animateColor(baseScheme.background),
      onBackground = animateColor(baseScheme.onBackground),
      surface = animateColor(baseScheme.surface),
      onSurface = animateColor(baseScheme.onSurface),
      surfaceVariant = animateColor(baseScheme.surfaceVariant),
      onSurfaceVariant = animateColor(baseScheme.onSurfaceVariant),
      outline = animateColor(baseScheme.outline),
    )

  MaterialTheme(colorScheme = animatedScheme, typography = AppTypography, content = content)
}
