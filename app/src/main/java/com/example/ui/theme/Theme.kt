package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class MarketTerminalColors(
  val background: Color,
  val headerBackground: Color,
  val tabSurface: Color,
  val selectedRowBackground: Color,
  val border: Color,
  val divider: Color,
  val accentCyan: Color,
  val accentCyanTint: Color,
  val gainPill: Color,
  val lossPill: Color,
  val starGold: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
)

val LocalMarketColors = staticCompositionLocalOf {
  MarketTerminalColors(
    background = SlateBackground,
    headerBackground = SlateHeader,
    tabSurface = SlateSurface,
    selectedRowBackground = SlateSelectedRow,
    border = SlateBorder,
    divider = SlateDivider,
    accentCyan = CyanAccent,
    accentCyanTint = CyanAccentContainer,
    gainPill = EmeraldGain,
    lossPill = CoralLoss,
    starGold = AmberStar,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
  )
}

private val TerminalColorScheme = darkColorScheme(
  primary = CyanAccent,
  onPrimary = SlateHeader,
  primaryContainer = CyanAccentContainer,
  onPrimaryContainer = CyanAccent,
  secondary = EmeraldGain,
  onSecondary = TextPrimary,
  background = SlateBackground,
  onBackground = TextPrimary,
  surface = SlateSurface,
  onSurface = TextPrimary,
  surfaceVariant = SlateSurfaceVariant,
  onSurfaceVariant = TextSecondary,
  outline = SlateBorder,
  outlineVariant = SlateDivider,
  error = CoralLoss,
  onError = TextPrimary,
)

@Composable
fun BinanceMoversTheme(
  content: @Composable () -> Unit,
) {
  val marketColors = LocalMarketColors.current
  CompositionLocalProvider(LocalMarketColors provides marketColors) {
    MaterialTheme(
      colorScheme = TerminalColorScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
