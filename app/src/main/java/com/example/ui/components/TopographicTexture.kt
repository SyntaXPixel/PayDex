package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

fun Modifier.topographicTexture(
    tint: Color = Color.White.copy(alpha = 0.08f)
): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height

    // Draw topographic contour waves originating from top-right corner
    val centerX = w * 1.1f
    val centerY = -h * 0.1f
    val radii = floatArrayOf(
        w * 0.25f, w * 0.45f, w * 0.65f, w * 0.85f, w * 1.05f, w * 1.25f
    )

    for (r in radii) {
        drawCircle(
            color = tint,
            radius = r,
            center = Offset(centerX, centerY),
            style = Stroke(width = 1.5f)
        )
    }

    // Secondary subtle bottom contour path
    val path = Path().apply {
        moveTo(0f, h * 0.75f)
        cubicTo(
            w * 0.25f, h * 0.6f,
            w * 0.55f, h * 0.9f,
            w, h * 0.65f
        )
    }
    drawPath(
        path = path,
        color = tint.copy(alpha = tint.alpha * 0.6f),
        style = Stroke(width = 1.5f)
    )
}
