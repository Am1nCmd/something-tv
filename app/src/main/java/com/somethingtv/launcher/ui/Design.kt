package com.somethingtv.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import kotlin.math.roundToInt

/**
 * The artboards are 1920 x 1080. Everything on screen is laid out in those
 * design units ("u") so measurements can be copied straight from Illustrator.
 */
class DesignScale(private val pxPerUnit: Float, private val density: Density) {
    fun px(u: Number): Float = u.toFloat() * pxPerUnit
    fun dp(u: Number): Dp = with(density) { px(u).toDp() }
    // dp -> sp ignores the user's font scale, so text keeps the artboard size.
    fun sp(u: Number): TextUnit = with(density) { dp(u).toSp() }
}

val LocalDesign = staticCompositionLocalOf<DesignScale> { error("No DesignCanvas") }

@Composable
fun DesignCanvas(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val scale = remember(constraints.maxWidth, density) { DesignScale(constraints.maxWidth / 1920f, density) }
        CompositionLocalProvider(LocalDesign provides scale, content = content)
    }
}

/** Positions a box at design coordinates. */
@Composable
fun Modifier.at(x: Number, y: Number, w: Number, h: Number): Modifier {
    val d = LocalDesign.current
    return this
        .offset { IntOffset(d.px(x).roundToInt(), d.px(y).roundToInt()) }
        .size(d.dp(w), d.dp(h))
}

enum class Anchor { Start, Center, End }

/** Text whose first baseline sits at (x, baseline), like Illustrator point text. */
@Composable
fun DText(
    text: String,
    x: Number,
    baseline: Number,
    size: Number,
    color: Color,
    font: FontFamily = Grotesk,
    weight: FontWeight = FontWeight.Normal,
    anchor: Anchor = Anchor.Start,
    modifier: Modifier = Modifier,
) {
    val d = LocalDesign.current
    Text(
        text,
        style = TextStyle(fontFamily = font, fontWeight = weight, fontSize = d.sp(size), color = color),
        maxLines = 1,
        softWrap = false,
        modifier = modifier.layout { measurable, _ ->
            val p = measurable.measure(Constraints())
            val left = d.px(x).roundToInt() - when (anchor) {
                Anchor.Start -> 0
                Anchor.Center -> p.width / 2
                Anchor.End -> p.width
            }
            layout(0, 0) { p.place(left, d.px(baseline).roundToInt() - p[FirstBaseline]) }
        },
    )
}

/** A tinted icon mask (extracted from artboards 22/23), centered at (cx, cy). */
@Composable
fun DIcon(res: Int, cx: Number, cy: Number, box: Number, tint: Color) {
    val b = box.toFloat()
    Image(
        painterResource(res),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = Modifier.at(cx.toFloat() - b / 2, cy.toFloat() - b / 2, b, b),
    )
}

/**
 * Remote focus from artboard 24: a 4u paper ring 4u outside the control,
 * and a red signal dot on the top-right corner.
 */
@Composable
fun Modifier.focusRing(focused: Boolean, cornerU: Number? = null, dot: Boolean = true): Modifier {
    val d = LocalDesign.current
    val c = LocalColors.current
    return drawWithContent {
        drawContent()
        if (!focused) return@drawWithContent
        val gap = d.px(4)
        val stroke = d.px(4)
        val o = gap + stroke / 2
        val radius = cornerU?.let { d.px(it) + o } ?: (size.height / 2 + o)
        drawRoundRect(
            color = c.paper,
            topLeft = Offset(-o, -o),
            size = Size(size.width + 2 * o, size.height + 2 * o),
            cornerRadius = CornerRadius(radius),
            style = Stroke(stroke),
        )
        if (dot) {
            val center = Offset(size.width - d.px(10), d.px(9))
            drawCircle(c.ink, d.px(9), center)
            drawCircle(c.signal, d.px(6), center)
        }
    }
}
