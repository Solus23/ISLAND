package com.example.dynamicisland.ui.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp

/**
 * Morphs smoothly between a camera-attached Bezier "ear collar" (morphProgress = 0f)
 * and a standard rounded Dynamic Island pill (morphProgress = 1f).
 */
class CameraCollarToPillShape(
    private val morphProgress: Float,
    private val earRadiusPx: Float,
    private val pillCornerPx: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val m = morphProgress.coerceIn(0f, 1f)
        val isExpandedSize = size.height > with(density) { 64f * this.density }
        if (m >= 0.96f || isExpandedSize) {
            val r = pillCornerPx.coerceAtMost(minOf(size.width, size.height) / 2f)
            return Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }
        val ear = earRadiusPx * (1f - m)
        val topCorner = pillCornerPx * m
        val bottomCorner = lerp(
            start = (size.width - ear * 2f) * 0.42f,
            stop = pillCornerPx,
            fraction = m
        ).coerceAtMost(size.height * 0.55f)
        val bodyLeft = ear
        val bodyRight = (size.width - ear).coerceAtLeast(bodyLeft + 4f)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, topCorner)
            if (m > 0.01f) {
                quadraticTo(0f, 0f, topCorner, 0f)
                lineTo(w - topCorner, 0f)
                quadraticTo(w, 0f, w, topCorner)
            } else {
                lineTo(w, 0f)
            }
            if (ear > 0.5f) {
                cubicTo(
                    w - ear * 0.35f, 0f,
                    bodyRight, ear * 0.25f,
                    bodyRight, ear.coerceAtMost(h * 0.45f)
                )
            }
            lineTo(bodyRight, (h - bottomCorner).coerceAtLeast(ear))
            quadraticTo(
                bodyRight, h,
                (bodyRight - bottomCorner).coerceAtLeast(w * 0.5f), h
            )
            lineTo((bodyLeft + bottomCorner).coerceAtMost(w * 0.5f), h)
            quadraticTo(
                bodyLeft, h,
                bodyLeft, (h - bottomCorner).coerceAtLeast(ear)
            )
            lineTo(bodyLeft, ear.coerceAtMost(h * 0.45f))
            if (ear > 0.5f) {
                cubicTo(
                    bodyLeft, ear * 0.25f,
                    ear * 0.35f, 0f,
                    0f, 0f
                )
            }
            close()
        }
        return Outline.Generic(path)
    }
}
