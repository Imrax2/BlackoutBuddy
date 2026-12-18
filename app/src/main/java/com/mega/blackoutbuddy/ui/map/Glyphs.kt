package com.mega.blackoutbuddy.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Tiny hand-drawn glyphs for resource types. [c] is the centre, [r] the radius of the icon box. */
fun DrawScope.drawTypeGlyph(type: String, c: Offset, r: Float, color: Color) {
    val s = r * 0.62f
    val w = r * 0.18f
    when (type.lowercase()) {
        "drinking water" -> {
            val p = Path().apply {
                moveTo(c.x, c.y - s)
                cubicTo(c.x + s * 0.9f, c.y, c.x + s * 0.7f, c.y + s, c.x, c.y + s)
                cubicTo(c.x - s * 0.7f, c.y + s, c.x - s * 0.9f, c.y, c.x, c.y - s)
                close()
            }
            drawPath(p, color, style = Stroke(w))
        }
        "phone charging", "power for a medical device" -> {
            val p = Path().apply {
                moveTo(c.x + s * 0.2f, c.y - s)
                lineTo(c.x - s * 0.5f, c.y + s * 0.1f)
                lineTo(c.x + s * 0.05f, c.y + s * 0.1f)
                lineTo(c.x - s * 0.2f, c.y + s)
                lineTo(c.x + s * 0.5f, c.y - s * 0.1f)
                lineTo(c.x - s * 0.05f, c.y - s * 0.1f)
                close()
            }
            drawPath(p, color)
        }
        "medicine cooling", "food cooling" -> {
            for (i in 0 until 3) {
                val a = Math.toRadians(90.0 + i * 60.0)
                val dx = (kotlin.math.cos(a) * s).toFloat()
                val dy = (kotlin.math.sin(a) * s).toFloat()
                drawLine(color, Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy), w, StrokeCap.Round)
            }
        }
        "warm room" -> {
            val p = Path().apply {
                moveTo(c.x - s, c.y)
                lineTo(c.x, c.y - s)
                lineTo(c.x + s, c.y)
                moveTo(c.x - s * 0.7f, c.y - s * 0.2f)
                lineTo(c.x - s * 0.7f, c.y + s * 0.9f)
                lineTo(c.x + s * 0.7f, c.y + s * 0.9f)
                lineTo(c.x + s * 0.7f, c.y - s * 0.2f)
            }
            drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round))
        }
        "hot meals" -> {
            val p = Path().apply {
                moveTo(c.x, c.y - s)
                cubicTo(c.x + s * 0.9f, c.y - s * 0.1f, c.x + s * 0.6f, c.y + s, c.x, c.y + s)
                cubicTo(c.x - s * 0.6f, c.y + s, c.x - s * 0.9f, c.y - s * 0.1f, c.x, c.y - s)
                close()
            }
            drawPath(p, color, style = Stroke(w))
        }
        else -> drawCircle(color, s * 0.4f, c)
    }
}
