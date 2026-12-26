package com.nothing.diary.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.sin

/** Сколько дней осталось до ближайшего Нового года (включая сам день — 0). */
fun daysUntilNewYear(today: LocalDate = LocalDate.now()): Long {
    var target = LocalDate.of(today.year, 1, 1)
    if (today.isAfter(target)) {
        target = LocalDate.of(today.year + 1, 1, 1)
    }
    return ChronoUnit.DAYS.between(today, target).coerceAtLeast(0)
}

fun newYearCountdownLabel(today: LocalDate = LocalDate.now()): String {
    val days = daysUntilNewYear(today)
    return when (days) {
        0L -> "С НОВЫМ ГОДОМ!"
        1L -> "ДО НГ: 1 ДЕНЬ"
        else -> "ДО НГ: $days ДН${if (days % 10 == 1L && days % 100 != 11L) "Ь" else if (days % 10 in 2..4 && days % 100 !in 12..14) "Я" else "ЕЙ"}"
    }
}

/**
 * Лёгкий падающий снег поверх контента. Не перехватывает клики, так как не имеет
 * обработчиков ввода — только Canvas-отрисовка.
 */
@Composable
fun SnowfallOverlay(
    modifier: Modifier = Modifier,
    snowColor: Color = if (NothingBlack == NothingLightColors.Background) Color(0xFF7B9EB8) else NothingWhite
) {
    val flakes = remember {
        val rnd = java.util.Random(20261231L)
        List(46) { index ->
            SnowFlake(
                x = rnd.nextFloat(),
                phase = rnd.nextFloat(),
                speed = 0.35f + rnd.nextFloat() * 0.75f,
                radiusPx = 1.2f + rnd.nextFloat() * 2.4f,
                drift = (rnd.nextFloat() - 0.5f) * 0.05f,
                alpha = 0.25f + rnd.nextFloat() * 0.45f,
                twinklePhase = index * 0.7f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "SnowfallTransition")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SnowfallProgress"
    )

    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        if (h <= 0f || w <= 0f) return@Canvas
        val t = progress
        flakes.forEach { f ->
            val yProgress = ((f.phase + t * f.speed) % 1f)
            val y = yProgress * (h + 24f) - 12f
            val x = ((f.x + sin((yProgress * 3f + f.twinklePhase) * 3.14159f) * f.drift + 1f) % 1f) * w
            val alpha = (f.alpha * (0.75f + 0.25f * abs(sin((t * 4f + f.twinklePhase) * 3.14159f)))).coerceIn(0f, 1f)
            drawCircle(
                color = snowColor.copy(alpha = alpha),
                radius = f.radiusPx,
                center = Offset(x, y)
            )
        }
    }
}

/**
 * Минималистичная гирлянда в стиле Nothing OS — тонкая линия и маленькие мигающие
 * белые и красные точки.
 */
@Composable
fun NewYearGarland(
    modifier: Modifier = Modifier
) {
    val isLight = NothingBlack == NothingLightColors.Background
    val wireColor = NothingBorder.copy(alpha = if (isLight) 0.9f else 0.75f)
    val neutralBulb = if (isLight) Color(0xFF7B9EB8) else NothingWhite

    val transition = rememberInfiniteTransition(label = "GarlandTransition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GarlandPhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val count = 13
        val step = w / (count + 1)
        val wireY = h * 0.22f

        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, wireY)
            for (i in 0..count) {
                val x1 = i * step + step * 0.5f
                val x2 = (i + 1) * step
                quadraticTo(x1, wireY + h * 0.42f, x2, wireY)
            }
        }
        drawPath(
            path = path,
            color = wireColor,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
        )

        for (i in 1..count) {
            val cx = i * step
            val isRed = i % 3 == 0
            val pulse = 0.4f + 0.6f * ((sin(phase + i * 0.85f) + 1f) * 0.5f)
            val bulbColor = if (isRed) NothingRed else neutralBulb

            // Мягкое свечение
            drawCircle(
                color = bulbColor.copy(alpha = 0.24f * pulse),
                radius = 5.5.dp.toPx(),
                center = Offset(cx, wireY + h * 0.14f)
            )
            // Сама точка-лампочка
            drawCircle(
                color = bulbColor.copy(alpha = 0.55f + 0.45f * pulse),
                radius = 2.4.dp.toPx(),
                center = Offset(cx, wireY + h * 0.14f)
            )
        }
    }
}

private data class SnowFlake(
    val x: Float,
    val phase: Float,
    val speed: Float,
    val radiusPx: Float,
    val drift: Float,
    val alpha: Float,
    val twinklePhase: Float
)

@Composable
fun NewYearHeaderAccent(
    modifier: Modifier = Modifier
) {
    val label = remember { newYearCountdownLabel() }
    androidx.compose.material3.Surface(
        color = NothingSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF8FD3FF))
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = NothingWhite
            )
        }
    }
}
