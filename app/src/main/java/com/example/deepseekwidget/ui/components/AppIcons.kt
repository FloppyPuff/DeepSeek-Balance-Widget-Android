package com.example.deepseekwidget.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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

@Composable
fun KeyOutlineGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 1.75.dp.toPx()
        val headCenter = Offset(w * 0.31f, h * 0.69f)
        val headRadius = w * 0.19f
        val diagOffset = headRadius * 0.7071f

        drawCircle(
            color = tint,
            radius = headRadius,
            center = headCenter,
            style = Stroke(width = strokeWidth),
        )

        val stemPath = Path().apply {
            moveTo(headCenter.x + diagOffset, headCenter.y - diagOffset)
            lineTo(w * 0.82f, h * 0.18f)
            lineTo(w * 0.91f, h * 0.27f)
            moveTo(w * 0.68f, h * 0.32f)
            lineTo(w * 0.77f, h * 0.41f)
        }
        drawPath(
            path = stemPath,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun EyeGlyph(
    visible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.5f)
            cubicTo(w * 0.27f, h * 0.24f, w * 0.73f, h * 0.24f, w * 0.92f, h * 0.5f)
            cubicTo(w * 0.73f, h * 0.76f, w * 0.27f, h * 0.76f, w * 0.08f, h * 0.5f)
            close()
        }
        drawPath(eyePath, color = tint, style = Stroke(width = stroke))
        drawCircle(color = tint, radius = w * 0.115f, center = Offset(w * 0.5f, h * 0.5f))
        if (!visible) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun RefreshGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.105f
        drawArc(
            color = tint,
            startAngle = 50f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val arrow = Path().apply {
            moveTo(w * 0.73f, h * 0.12f)
            lineTo(w * 0.92f, h * 0.15f)
            lineTo(w * 0.85f, h * 0.32f)
        }
        drawPath(arrow, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}
