package com.paylog.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paylog.app.R
import com.paylog.app.data.Payment
import com.paylog.app.sound.SuccessSound
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private fun seg(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

private fun easeOut(x: Float): Float = 1f - (1f - x) * (1f - x) * (1f - x)

private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val u = x - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}

/** Draws the first [progress] part of a tick that fits a box of [side] at [topLeft]. */
private fun DrawScope.drawTick(progress: Float, color: Color, topLeft: Offset, side: Float, width: Float) {
    if (progress <= 0f) return
    val tick = Path().apply {
        moveTo(topLeft.x + side * 0.24f, topLeft.y + side * 0.52f)
        lineTo(topLeft.x + side * 0.43f, topLeft.y + side * 0.70f)
        lineTo(topLeft.x + side * 0.77f, topLeft.y + side * 0.32f)
    }
    val measure = PathMeasure().apply { setPath(tick, false) }
    val part = Path()
    measure.getSegment(0f, measure.length * progress, part, true)
    drawPath(part, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Runs one linear 0..1 clock over [millis] and calls [onFinished] at the end. */
@Composable
private fun rememberClock(millis: Int, onFinished: () -> Unit): Animatable<Float, *> {
    val clock = remember { Animatable(0f) }
    val finished = rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        clock.animateTo(1f, tween(millis, easing = LinearEasing))
        finished.value()
    }
    return clock
}

private fun Modifier.tapToSkip(onSkip: () -> Unit): Modifier =
    clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onSkip)

// ------------------------------------------------------------------ PhonePe

private const val PP_MS = 2600
private const val PP_SOUND_MS = 480L

@Composable
fun PhonePeSuccess(amount: String, whenMillis: Long, onDone: () -> Unit) {
    StatusBarIcons(darkIcons = false)
    val context = LocalContext.current
    val clock = rememberClock(PP_MS, onDone)
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(PP_SOUND_MS)
        SuccessSound.play(context, R.raw.phonepe_success)
    }
    val t = clock.value * PP_MS / 1000f // seconds

    Box(
        Modifier.fillMaxSize().background(Pal.SuccessGreen).tapToSkip(onDone),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Canvas(Modifier.size(150.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                val base = size.minDimension * 0.34f

                // Pulsing ring after the circle lands.
                val ring = seg(t, 0.45f, 1.3f)
                if (ring > 0f && ring < 1f) {
                    drawCircle(
                        Color.White.copy(alpha = 0.45f * (1f - ring)),
                        radius = base * (1f + 0.9f * easeOut(ring)),
                        center = c,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
                val pop = easeOutBack(seg(t, 0f, 0.4f))
                drawCircle(Color.White, radius = base * pop, center = c)
                val side = base * 2f * pop
                drawTick(
                    seg(t, 0.48f, 0.95f),
                    Pal.TickGreen,
                    Offset(c.x - side / 2, c.y - side / 2),
                    side,
                    width = 7.dp.toPx(),
                )
            }
            Column(
                Modifier.alpha(easeOut(seg(t, 0.5f, 1.0f))),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Payment Successful", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(Fmt.amount(amount), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Text(Fmt.phonePeSplash(whenMillis), color = Pal.Cream, fontSize = 15.sp)
            }
        }
    }
}

// --------------------------------------------------------------- Google Pay

private const val GP_MS = 3800
private const val GP_SOUND_MS = 1780L

private fun wavyBadge(cx: Float, cy: Float, radius: Float): Path {
    val lobes = 12
    val steps = 180
    return Path().apply {
        for (i in 0..steps) {
            val a = (2.0 * PI * i / steps).toFloat()
            val r = radius * (1f + 0.07f * cos(lobes * a))
            val x = cx + r * cos(a)
            val y = cy + r * sin(a)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

@Composable
fun GpaySuccess(payment: Payment, onDone: () -> Unit) {
    StatusBarIcons(darkIcons = false)
    val context = LocalContext.current
    val clock = rememberClock(GP_MS, onDone)
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(GP_SOUND_MS)
        SuccessSound.play(context, R.raw.gpay_success)
    }
    val t = clock.value * GP_MS / 1000f
    val amount = Fmt.amount(payment.amount)
    val swap = easeOut(seg(t, 1.9f, 2.3f))

    Box(Modifier.fillMaxSize().background(Pal.GNavy).tapToSkip(onDone), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            Canvas(Modifier.size(200.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                val r = size.minDimension * 0.30f

                // Blue pill and dot slide in from the sides.
                val slide = easeOut(seg(t, 0f, 0.6f))
                val fade = 1f - seg(t, 0.6f, 0.9f)
                if (fade > 0f) {
                    val pillW = r * 1.5f
                    val pillH = r * 0.5f
                    val x = c.x - size.width * 0.5f * (1f - slide) - pillW / 2
                    drawRoundRect(
                        Pal.GBadgeBlue.copy(alpha = fade),
                        topLeft = Offset(x, c.y - pillH / 2),
                        size = Size(pillW, pillH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2),
                    )
                    drawCircle(
                        Pal.GBadgeBlue.copy(alpha = fade),
                        radius = pillH / 2,
                        center = Offset(c.x + size.width * 0.5f * (1f - slide) + pillW * 0.65f, c.y),
                    )
                }

                // Lavender badge rotates in, then fills blue.
                val appear = seg(t, 0.6f, 1.5f)
                if (appear > 0f) {
                    val s = easeOutBack(appear)
                    val spin = (1f - easeOut(appear)) * -120f
                    val fill = seg(t, 1.5f, 1.75f)
                    rotate(spin, pivot = c) {
                        scale(s, s, pivot = c) {
                            val badge = wavyBadge(c.x, c.y, r)
                            drawPath(badge, Pal.GBadgeLavender)
                            if (fill > 0f) drawPath(badge, Pal.GBadgeBlue.copy(alpha = fill))
                        }
                    }
                    if (fill < 1f) {
                        // The rupee mark fades out as the fill arrives.
                        drawContext.canvas.nativeCanvas.apply {
                            val paint = android.graphics.Paint().apply {
                                isAntiAlias = true
                                color = android.graphics.Color.argb(
                                    (255 * (1f - fill) * appear).toInt(),
                                    0x3D, 0x5A, 0xFE,
                                )
                                textSize = r * 1.1f
                                textAlign = android.graphics.Paint.Align.CENTER
                                typeface = android.graphics.Typeface.DEFAULT_BOLD
                            }
                            drawText("₹", c.x, c.y + r * 0.38f, paint)
                        }
                    }
                }

                // Sparkles burst when the tick lands.
                val burst = seg(t, 1.75f, 2.5f)
                if (burst > 0f && burst < 1f) {
                    val e = easeOut(burst)
                    for (i in 0 until 10) {
                        val a = (2.0 * PI * i / 10).toFloat()
                        val d = r * (1.15f + 0.65f * e)
                        val p = Offset(c.x + d * cos(a), c.y + d * sin(a))
                        drawCircle(
                            (if (i % 2 == 0) Pal.GBadgeBlueSoft else Pal.GBadgeLavender).copy(alpha = 1f - burst),
                            radius = (if (i % 2 == 0) 5.dp else 3.dp).toPx() * (1f - burst * 0.6f),
                            center = p,
                        )
                    }
                }

                val side = r * 1.7f
                drawTick(
                    seg(t, 1.75f, 2.1f),
                    Color.White,
                    Offset(c.x - side / 2, c.y - side / 2),
                    side,
                    width = 6.dp.toPx(),
                )
            }

            Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.TopCenter) {
                Text(
                    "Paying $amount securely to ${payment.name}",
                    modifier = Modifier.padding(horizontal = 32.dp).alpha(easeOut(seg(t, 0.3f, 0.7f)) * (1f - swap)),
                    color = Pal.GNavyText,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
                Column(
                    Modifier.alpha(swap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(amount, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Medium)
                    Text("Paid to ${payment.name}", color = Color.White, fontSize = 16.sp)
                    Text(Fmt.dateShort(payment.whenMillis), color = Pal.GNavyText, fontSize = 13.sp)
                }
            }
        }
    }
}
