package com.karthik.see.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom geometric eye / vision-inspired logo for SEE.
 */
@Composable
fun SeeLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "SEE Logo" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        val eyePath = Path().apply {
            moveTo(w * 0.1f, cy)
            cubicTo(
                w * 0.28f, h * 0.18f,
                w * 0.72f, h * 0.18f,
                w * 0.9f, cy
            )
            cubicTo(
                w * 0.72f, h * 0.82f,
                w * 0.28f, h * 0.82f,
                w * 0.1f, cy
            )
            close()
        }

        drawPath(
            path = eyePath,
            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
            style = Stroke(
                width = w * 0.085f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Iris ring
        drawCircle(
            color = secondaryColor,
            radius = w * 0.19f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.065f)
        )

        // Pupil focus dot
        drawCircle(
            color = primaryColor,
            radius = w * 0.095f,
            center = Offset(cx, cy)
        )

        // Specular highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = w * 0.03f,
            center = Offset(cx + w * 0.045f, cy - h * 0.04f)
        )
    }
}
