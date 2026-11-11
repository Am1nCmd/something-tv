package com.somethingtv.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.somethingtv.launcher.R

// Tokens from artboard 24 (Design system), plus greys sampled from artboard 01.
@Immutable
data class SomethingColors(
    val ink: Color,       // background
    val surface: Color,   // cards, app discs
    val pill: Color,      // action pills
    val paper: Color,     // primary text, focus ring
    val muted: Color,     // secondary text, clock ticks
    val onPaperMuted: Color,
    val divider: Color,
    val signal: Color,    // red accent
)

val DarkColors = SomethingColors(
    ink = Color(0xFF151515),
    surface = Color(0xFF242424),
    pill = Color(0xFF303030),
    paper = Color(0xFFF3F1ED),
    muted = Color(0xFFB9B8B3),
    onPaperMuted = Color(0xFF60605B),
    divider = Color(0xFF2F2F2F),
    signal = Color(0xFFE43B32),
)

// Artboard 25 (Home - light), sampled from the render.
val LightColors = SomethingColors(
    ink = Color(0xFFE5E4E0),
    surface = Color(0xFFF4F3EF),
    pill = Color(0xFFD4D3CD),
    paper = Color(0xFF191919),
    muted = Color(0xFF6E6D6A),
    onPaperMuted = Color(0xFFB9B8B3),
    divider = Color(0xFFD4D3CD),
    signal = Color(0xFFE43B32),
)

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Doto Bold: headings, clock and numbers. */
val Doto = FontFamily(variable(R.font.doto, 700))

/** Space Grotesk Regular + Medium: labels and body. */
val Grotesk = FontFamily(variable(R.font.space_grotesk, 400), variable(R.font.space_grotesk, 500))

val LocalColors = staticCompositionLocalOf { DarkColors }

@Composable
fun SomethingTheme(light: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalColors provides if (light) LightColors else DarkColors, content = content)
}
