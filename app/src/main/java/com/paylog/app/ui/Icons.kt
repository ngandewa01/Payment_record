package com.paylog.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val pathCache = HashMap<String, Path>()

/** Parses SVG path data once and reuses it. */
fun svgPath(d: String): Path = pathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Icon paths on a 24 x 24 grid. */
object Ic {
    val Back = listOf("M15 5l-7 7 7 7")
    val ArrowBack = listOf("M19 12H5", "M12 5l-7 7 7 7")
    val Tick = listOf("M5 12.5l4.5 4.5L19 7.5")
    val Chevron = listOf("M6 9l6 6 6-6")
    val Person = listOf("M16 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0z", "M4.5 20a7.5 7.5 0 0 1 15 0")
    val Edit = listOf("M4 20h4L19 9l-4-4L4 16v4z", "M13.5 6.5l4 4")
    val Trash = listOf("M4 7h16", "M9 7V4h6v3", "M6 7l1 13h10l1-13", "M10 11v6", "M14 11v6")
    val Image = listOf(
        "M6 3h12a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z",
        "M10.6 9a1.6 1.6 0 1 0-3.2 0 1.6 1.6 0 1 0 3.2 0z",
        "M21 15l-5-5L5 21",
    )
    val Bank = listOf("M3 10l9-6 9 6", "M5 10v8M9.5 10v8M14.5 10v8M19 10v8M3 20h18")
    val Doc = listOf(
        "M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
        "M8 8h8M8 12h8M8 16h5",
    )
    val Phone = listOf(
        "M8.5 2.5h7A2.5 2.5 0 0 1 18 5v14a2.5 2.5 0 0 1-2.5 2.5h-7A2.5 2.5 0 0 1 6 19V5a2.5 2.5 0 0 1 2.5-2.5z",
        "M11 18.5h2",
        "M9.5 7h5M9.5 9.5h5M12.5 7c1.4 0 2 .9 2 1.9S13.4 11 12 11H9.5l4 4",
    )
    val Wallet = listOf(
        "M3 7.5A2.5 2.5 0 0 1 5.5 5H18a1 1 0 0 1 1 1v2.5",
        "M3 7.5v10A2.5 2.5 0 0 0 5.5 20H20a1 1 0 0 0 1-1v-9.5a1 1 0 0 0-1-1H5.5A2.5 2.5 0 0 1 3 7.5z",
        "M17.7 14a1.2 1.2 0 1 0-2.4 0 1.2 1.2 0 1 0 2.4 0z",
    )
    const val Shield = "M12 2.5l7.5 2.8v6.2c0 4.6-3.1 8.2-7.5 10-4.4-1.8-7.5-5.4-7.5-10V5.3z"
}

@Composable
fun SvgIcon(
    paths: List<String>,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    stroke: Float = 2f,
) {
    Canvas(modifier.size(iconSize)) {
        val s = this.size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) {
            paths.forEach { d ->
                drawPath(
                    svgPath(d),
                    tint,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

/** Light or dark status-bar icons, so they stay readable on the screen behind them. */
@Composable
fun StatusBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun BackButton(tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = "Back" }) {
        SvgIcon(Ic.Back, tint, stroke = 2.2f)
    }
}

@Composable
fun ActionIcon(paths: List<String>, description: String, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        SvgIcon(paths, tint, iconSize = 22.dp)
    }
}

/** Green circle with a white tick, for "successful". */
@Composable
fun OkBadge(badgeSize: Dp) {
    Box(
        Modifier.size(badgeSize).clip(CircleShape).background(Pal.Ok),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(Ic.Tick, Pal.White, iconSize = badgeSize * 0.62f, stroke = 3.4f)
    }
}

/** Small label chip in an app's tint colour. */
@Composable
fun Tag(text: String, background: Color, textColor: Color) {
    Text(
        text,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(background).padding(horizontal = 8.dp, vertical = 3.dp),
        color = textColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

/** The thin four-colour strip under the Google Pay header. */
@Composable
fun GoogleStrip() {
    Row(Modifier.fillMaxWidth().height(4.dp)) {
        listOf(Pal.GBlue, Pal.GRed, Pal.GYellow, Pal.GGreen).forEach { c ->
            Box(Modifier.weight(1f).height(4.dp).background(c))
        }
    }
}

/** Original PhonePe-coloured tile (not the real logo). */
@Composable
fun PhonePeLogo(tile: Dp) {
    Box(
        Modifier.size(tile).clip(RoundedCornerShape(tile * 0.3f)).background(Pal.PhonePe),
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(Ic.Phone, Pal.White, iconSize = tile * 0.47f)
    }
}

/** Original Google Pay-coloured tile (not the real logo). */
@Composable
fun GpayLogo(tile: Dp) {
    val shape = RoundedCornerShape(tile * 0.3f)
    Column(
        Modifier.size(tile).clip(shape).background(Pal.White).border(1.5.dp, Pal.GLine, shape),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SvgIcon(Ic.Wallet, Pal.GBlue, iconSize = tile * 0.42f)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf(Pal.GRed, Pal.GYellow, Pal.GGreen, Pal.GBlue).forEach { c ->
                Box(Modifier.width(8.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(c))
            }
        }
    }
}

/** Filled verified-shield used next to a banking name. */
@Composable
fun VerifiedShield(shieldSize: Dp, tick: Color = Pal.White) {
    Canvas(Modifier.size(shieldSize)) {
        val s = this.size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) {
            drawPath(svgPath(Ic.Shield), Pal.Ok, style = Fill)
            drawPath(
                svgPath("M8.5 12l2.5 2.5 4.5-5"),
                tick,
                style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, size: Int = 13) {
    Text(text, modifier, color = Pal.Muted, fontSize = size.sp, style = MaterialTheme.typography.bodyMedium)
}
