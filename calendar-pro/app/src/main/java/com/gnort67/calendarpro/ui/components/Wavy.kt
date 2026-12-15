package com.gnort67.calendarpro.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** smoothstep 0..1 — dùng để sóng nhỏ dần về 0 ở hai đầu vạch (đầu vạch luôn nằm đúng trên đường tròn). */
private fun smooth(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Vòng tiến độ dạng sóng theo Material 3 Expressive (CircularWavyProgressIndicator):
 * - vạch active uốn sóng, số sóng là số nguyên nên khép kín liền mạch ở 100%;
 * - track là cung tròn phẳng, cách vạch active một khoảng hở cố định (hai đầu bo tròn);
 * - sóng trôi chậm dọc theo vòng, biên độ nhỏ dần về 0 ở hai đầu vạch.
 */
@Composable
fun WavyRing(
    progress: Float,
    modifier: Modifier,
    color: Color,
    track: Color,
    stroke: Dp = 10.dp,
    amplitude: Dp = 3.5.dp,
    wavelength: Dp = 44.dp
) {
    val t = rememberInfiniteTransition(label = "wavy-ring")
    val phase by t.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
    Canvas(modifier) {
        val sw = stroke.toPx()
        val amp = amplitude.toPx()
        val r = min(size.width, size.height) / 2f - sw / 2f - amp
        val c = Offset(size.width / 2f, size.height / 2f)
        val waves = max(1, (2 * PI * r / wavelength.toPx()).roundToInt())
        val p = progress.coerceIn(0f, 1f)
        val full = p >= 0.999f
        val sweep = 2 * PI * p
        val start = -PI / 2
        val gapRad = (sw + 4.dp.toPx()) / r // khoảng hở giữa hai đầu bo tròn ≥ 4dp

        // Track (phẳng): từ sau đầu vạch active tới trước điểm bắt đầu
        if (!full) {
            if (p <= 0.001f) {
                drawCircle(track, r, c, style = Stroke(sw))
            } else {
                val a0 = start + sweep + gapRad
                val a1 = start + 2 * PI - gapRad
                if (a1 > a0) {
                    drawArc(
                        track, startAngle = Math.toDegrees(a0).toFloat(), sweepAngle = Math.toDegrees(a1 - a0).toFloat(),
                        useCenter = false, topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r),
                        style = Stroke(sw, cap = StrokeCap.Round)
                    )
                }
            }
        }
        if (p <= 0.001f) return@Canvas

        // Vạch active (sóng)
        val steps = max(2, (sweep * r / 2.0).toInt())
        val ramp = wavelength.toPx() * 0.75f
        val path = Path()
        for (i in 0..steps) {
            val a = start + sweep * i / steps
            val env = if (full) 1f else smooth(min((a - start) * r, (start + sweep - a) * r).toFloat() / ramp)
            val rr = (r + amp * env * sin(waves * (a - start) + phase)).toFloat()
            val x = c.x + rr * cos(a).toFloat()
            val y = c.y + rr * sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (full) path.close()
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Thanh tiến độ ngang dạng sóng theo Material 3 Expressive (LinearWavyProgressIndicator):
 * vạch active uốn sóng, track phẳng cách một khoảng hở, có chấm dừng ở cuối track.
 */
@Composable
fun WavyLine(
    progress: Float,
    modifier: Modifier = Modifier.fillMaxWidth().height(16.dp),
    color: Color,
    track: Color,
    stroke: Dp = 4.dp,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 40.dp
) {
    val t = rememberInfiniteTransition(label = "wavy-line")
    val phase by t.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
    Canvas(modifier) {
        val sw = stroke.toPx()
        val amp = amplitude.toPx()
        val cy = size.height / 2f
        val left = sw / 2f
        val right = size.width - sw / 2f
        val p = progress.coerceIn(0f, 1f)
        val end = left + (right - left) * p
        val gap = sw + 4.dp.toPx()
        // Track + chấm dừng
        if (p < 0.999f) {
            val tStart = if (p <= 0.001f) left else end + gap
            val tEnd = right - sw * 1.6f
            if (tEnd > tStart) drawLine(track, Offset(tStart, cy), Offset(tEnd, cy), sw, StrokeCap.Round)
            drawCircle(color, sw * 0.5f, Offset(right, cy))
        }
        if (p <= 0.001f) return@Canvas
        val k = (2 * PI / wavelength.toPx()).toFloat()
        val ramp = wavelength.toPx() * 0.5f
        val path = Path()
        var x = left
        path.moveTo(x, cy)
        while (x < end) {
            x = min(end, x + 3f)
            val env = smooth(min(x - left, end - x) / ramp)
            path.lineTo(x, cy + amp * env * sin(k * x + phase))
        }
        drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Hai "đốm màu" mờ trang trí ở góc thẻ (giống các blob trong bản web). */
@Composable
fun BlobDecoration(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        drawCircle(color.copy(alpha = 0.35f), radius = size.minDimension * 0.55f, center = Offset(size.width * 0.92f, size.height * 0.08f))
        drawCircle(color.copy(alpha = 0.25f), radius = size.minDimension * 0.4f, center = Offset(size.width * 0.9f, size.height * 0.95f))
    }
}
