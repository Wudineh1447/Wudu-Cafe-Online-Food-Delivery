package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.cos
import kotlin.math.sin

/**
 * Circular crescent-moon / sun theme switcher button matching the sleek outlined circle style.
 * Toggles smoothly between the warm Espresso Brown theme and the true Black theme.
 */
@Composable
fun ThemeToggleCircleButton(
    isBlackTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescriptionText: String = stringResource(
        if (isBlackTheme) R.string.switch_to_brown_theme else R.string.switch_to_black_theme
    )
) {
    val containerColor by animateColorAsState(
        targetValue = if (isBlackTheme) Color(0xFF141414).copy(alpha = 0.85f) else Color(0xFF2E1A11).copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 220),
        label = "theme_btn_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isBlackTheme) Color(0xFFFFC58A).copy(alpha = 0.65f) else Color(0xFFE7C7A5).copy(alpha = 0.65f),
        animationSpec = tween(durationMillis = 220),
        label = "theme_btn_border"
    )
    val glyphColor by animateColorAsState(
        targetValue = if (isBlackTheme) Color(0xFFFFC58A) else Color(0xFFF6E4CE),
        animationSpec = tween(durationMillis = 220),
        label = "theme_btn_icon"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(role = Role.Button, onClick = onToggle)
            .testTag("theme_toggle_button")
    ) {
        Surface(
            color = containerColor,
            shape = CircleShape,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val strokeWidth = w * 0.095f

                    if (isBlackTheme) {
                        // Sleek sun outline icon indicating tap returns to warm Brown theme
                        val coreR = w * 0.23f
                        drawCircle(
                            color = glyphColor,
                            radius = coreR,
                            center = Offset(cx, cy),
                            style = Stroke(width = strokeWidth)
                        )
                        val innerRay = w * 0.34f
                        val outerRay = w * 0.46f
                        for (i in 0 until 8) {
                            val angle = Math.toRadians((i * 45).toDouble())
                            val cosA = cos(angle).toFloat()
                            val sinA = sin(angle).toFloat()
                            drawLine(
                                color = glyphColor,
                                start = Offset(cx + cosA * innerRay, cy + sinA * innerRay),
                                end = Offset(cx + cosA * outerRay, cy + sinA * outerRay),
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        }
                    } else {
                        // Crisp hollow crescent moon matching the reference photo's circular moon icon
                        val path = Path().apply {
                            moveTo(cx + w * 0.09f, cy - h * 0.40f)
                            cubicTo(
                                cx - w * 0.24f, cy - h * 0.36f,
                                cx - w * 0.38f, cy - h * 0.04f,
                                cx - w * 0.25f, cy + h * 0.23f
                            )
                            cubicTo(
                                cx - w * 0.12f, cy + h * 0.46f,
                                cx + w * 0.22f, cy + h * 0.48f,
                                cx + w * 0.38f, cy + h * 0.22f
                            )
                            cubicTo(
                                cx + w * 0.14f, cy + h * 0.28f,
                                cx - w * 0.07f, cy + h * 0.12f,
                                cx - w * 0.07f, cy - h * 0.10f
                            )
                            cubicTo(
                                cx - w * 0.07f, cy - h * 0.23f,
                                cx - w * 0.01f, cy - h * 0.34f,
                                cx + w * 0.09f, cy - h * 0.40f
                            )
                            close()
                        }
                        drawPath(
                            path = path,
                            color = glyphColor,
                            style = Stroke(
                                width = strokeWidth,
                                join = StrokeJoin.Round,
                                cap = StrokeCap.Round
                            )
                        )
                    }
                }
            }
        }
    }
}
