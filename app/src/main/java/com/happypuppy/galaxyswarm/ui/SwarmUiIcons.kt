package com.happypuppy.galaxyswarm.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Galaxy Swarm HUD,
 * classic arcade buttons, Nova EMP trigger, settings rows, and modal utility buttons.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass
 * (with GameUiPrimitives.enableAlphaBlend() already called).
 */
object SwarmUiIcons {
    private const val DEG_TO_RAD = (PI / 180.0).toFloat()

    // Precomputed 8-tooth gear unit vectors (zero per-frame trig)
    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }

    // Precomputed 8-point starburst EMP nova unit vectors (16 alternating outer/inner vertices)
    private val NOVA_COS = FloatArray(16) { i -> cos((90.0 + i * 22.5) * PI / 180.0).toFloat() }
    private val NOVA_SIN = FloatArray(16) { i -> sin((90.0 + i * 22.5) * PI / 180.0).toFloat() }

    fun drawPauseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val barW = 5.2f * scale
        val barH = 20.0f * scale
        val gap = 6.0f * scale
        val corner = 1.8f * scale
        val bottomY = cy - barH * 0.5f
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - gap * 0.5f - barW, bottomY, barW, barH, corner, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + gap * 0.5f, bottomY, barW, barH, corner, color)
    }

    fun drawLeftArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 3.4f * scale
        val leftX = cx - 9.4f * scale
        val rightX = cx + 9.6f * scale
        drawThickLine(shapes, leftX + 2.0f * scale, cy, rightX, cy, thick)
        drawThickLine(shapes, leftX, cy, cx - 1.2f * scale, cy + 7.8f * scale, thick)
        drawThickLine(shapes, leftX, cy, cx - 1.2f * scale, cy - 7.8f * scale, thick)
        shapes.circle(leftX, cy, thick * 0.5f, 8)
        shapes.circle(rightX, cy, thick * 0.5f, 8)
        shapes.circle(cx - 1.2f * scale, cy + 7.8f * scale, thick * 0.5f, 8)
        shapes.circle(cx - 1.2f * scale, cy - 7.8f * scale, thick * 0.5f, 8)
    }

    fun drawRightArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 3.4f * scale
        val leftX = cx - 9.6f * scale
        val rightX = cx + 9.4f * scale
        drawThickLine(shapes, leftX, cy, rightX - 2.0f * scale, cy, thick)
        drawThickLine(shapes, rightX, cy, cx + 1.2f * scale, cy + 7.8f * scale, thick)
        drawThickLine(shapes, rightX, cy, cx + 1.2f * scale, cy - 7.8f * scale, thick)
        shapes.circle(leftX, cy, thick * 0.5f, 8)
        shapes.circle(rightX, cy, thick * 0.5f, 8)
        shapes.circle(cx + 1.2f * scale, cy + 7.8f * scale, thick * 0.5f, 8)
        shapes.circle(cx + 1.2f * scale, cy - 7.8f * scale, thick * 0.5f, 8)
    }

    fun drawBackArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        drawLeftArrowIcon(shapes, cx, cy, color, scale)
    }

    fun drawChevronRightIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 2.6f * scale
        val leftX = cx - 4.0f * scale
        val rightX = cx + 4.0f * scale
        drawThickLine(shapes, leftX, cy + 6.4f * scale, rightX, cy, thick)
        drawThickLine(shapes, leftX, cy - 6.4f * scale, rightX, cy, thick)
        shapes.circle(rightX, cy, thick * 0.5f, 8)
        shapes.circle(leftX, cy + 6.4f * scale, thick * 0.5f, 8)
        shapes.circle(leftX, cy - 6.4f * scale, thick * 0.5f, 8)
    }

    /**
     * Tactical crosshair reticle icon for the classic arcade FIRE button.
     */
    fun drawFireReticleIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val ringR = 14.5f * scale
        val thick = 2.6f * scale
        shapes.color = primaryColor
        drawArcStroke(shapes, cx, cy, ringR - thick, ringR, startDeg = 0f, endDeg = 360f, segments = 24)
        val tickW = 2.8f * scale
        val tickLen = 8.2f * scale
        shapes.rect(cx - tickW * 0.5f, cy + ringR - 3.6f * scale, tickW, tickLen)
        shapes.rect(cx - tickW * 0.5f, cy - ringR - tickLen + 3.6f * scale, tickW, tickLen)
        shapes.rect(cx + ringR - 3.6f * scale, cy - tickW * 0.5f, tickLen, tickW)
        shapes.rect(cx - ringR - tickLen + 3.6f * scale, cy - tickW * 0.5f, tickLen, tickW)

        shapes.color = accentColor
        val d = 5.4f * scale
        shapes.triangle(cx, cy + d, cx + d, cy, cx, cy - d)
        shapes.triangle(cx, cy + d, cx - d, cy, cx, cy - d)
        shapes.color = primaryColor
        shapes.circle(cx, cy, 2.4f * scale, 12)
    }

    /**
     * 8-point starburst / EMP pulse icon for the Deluxe NOVA bomb button.
     */
    fun drawNovaStarburstIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        coreColor: Color,
        scale: Float = 1f,
    ) {
        val rOut = 12.4f * scale
        val rIn = 5.2f * scale
        shapes.color = color
        for (i in 0 until 16) {
            val next = (i + 1) % 16
            val r1 = if (i % 2 == 0) rOut else rIn
            val r2 = if (next % 2 == 0) rOut else rIn
            shapes.triangle(
                cx, cy,
                cx + NOVA_COS[i] * r1, cy + NOVA_SIN[i] * r1,
                cx + NOVA_COS[next] * r2, cy + NOVA_SIN[next] * r2,
            )
        }
        shapes.color = coreColor
        shapes.circle(cx, cy, 3.2f * scale, 12)
    }

    fun drawCloseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val d = 8.0f * scale
        val thick = 3.2f * scale
        drawThickLine(shapes, cx - d, cy - d, cx + d, cy + d, thick)
        drawThickLine(shapes, cx - d, cy + d, cx + d, cy - d, thick)
        shapes.circle(cx - d, cy - d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx - d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy - d, thick * 0.5f, 8)
    }

    fun drawSettingsGearIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        val innerR = 7.4f * scale
        val outerR = 12.6f * scale
        val halfW = 2.4f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 9.2f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 4.3f * scale, 16)
    }

    fun drawHelpIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx, cy, 12.2f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 9.8f * scale, 22)

        shapes.color = color
        drawArcStroke(shapes, cx, cy + 2.8f * scale, 2.3f * scale, 4.9f * scale, startDeg = 175f, endDeg = -45f, segments = 14)
        drawThickLine(shapes, cx + 2.5f * scale, cy + 0.3f * scale, cx, cy - 1.7f * scale, 2.5f * scale)
        shapes.rect(cx - 1.35f * scale, cy - 4.4f * scale, 2.7f * scale, 3.0f * scale)
        shapes.circle(cx, cy - 6.8f * scale, 1.55f * scale, 12)
    }

    fun drawInfoIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx, cy, 12.2f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 9.8f * scale, 22)

        shapes.color = color
        shapes.circle(cx, cy + 5.2f * scale, 1.85f * scale, 12)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 1.65f * scale,
            cy - 6.6f * scale,
            3.3f * scale,
            8.8f * scale,
            1.4f * scale,
            color,
        )
    }

    fun drawHomeIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.triangle(
            cx - 13.5f * scale, cy + 0.5f * scale,
            cx + 13.5f * scale, cy + 0.5f * scale,
            cx, cy + 12.2f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 9.6f * scale,
            cy - 11.2f * scale,
            19.2f * scale,
            12.8f * scale,
            2.0f * scale,
            color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 3.2f * scale,
            cy - 11.4f * scale,
            6.4f * scale,
            7.8f * scale,
            1.4f * scale,
            bgCutout,
        )
    }

    fun drawSpeakerIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        shapes.rect(cx - 8.5f * scale, cy - 3.6f * scale, 4.2f * scale, 7.2f * scale)
        drawQuad(
            shapes,
            cx - 4.6f * scale, cy - 3.6f * scale,
            cx + 1.0f * scale, cy - 8.2f * scale,
            cx + 1.0f * scale, cy + 8.2f * scale,
            cx - 4.6f * scale, cy + 3.6f * scale,
        )
        if (!muted) {
            drawArcStroke(shapes, cx + 1.6f * scale, cy, 3.2f * scale, 5.0f * scale, startDeg = 48f, endDeg = -48f, segments = 8)
            drawArcStroke(shapes, cx + 1.6f * scale, cy, 6.8f * scale, 8.6f * scale, startDeg = 52f, endDeg = -52f, segments = 10)
        } else {
            drawThickLine(shapes, cx + 3.6f * scale, cy - 4.0f * scale, cx + 9.6f * scale, cy + 4.0f * scale, 2.2f * scale)
            drawThickLine(shapes, cx + 3.6f * scale, cy + 4.0f * scale, cx + 9.6f * scale, cy - 4.0f * scale, 2.2f * scale)
        }
    }

    fun drawMusicNoteIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx - 5.2f * scale, cy - 5.2f * scale, 3.0f * scale, 12)
        shapes.circle(cx + 4.4f * scale, cy - 3.8f * scale, 3.0f * scale, 12)
        shapes.rect(cx - 3.2f * scale, cy - 5.2f * scale, 2.2f * scale, 12.2f * scale)
        shapes.rect(cx + 6.4f * scale, cy - 3.8f * scale, 2.2f * scale, 12.6f * scale)
        drawQuad(
            shapes,
            cx - 3.2f * scale, cy + 7.0f * scale,
            cx + 8.6f * scale, cy + 9.2f * scale,
            cx + 8.6f * scale, cy + 6.4f * scale,
            cx - 3.2f * scale, cy + 4.2f * scale,
        )
        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.0f * scale, cx + 9.0f * scale, cy + 8.5f * scale, 2.4f * scale)
        }
    }

    fun drawHapticsIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 4.6f * scale, cy - 8.2f * scale, 9.2f * scale, 16.4f * scale, 2.0f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 3.0f * scale, cy - 5.4f * scale, 6.0f * scale, 10.8f * scale, 1.0f * scale, bgCutout)
        shapes.color = color
        if (!muted) {
            shapes.rect(cx - 7.8f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx + 6.0f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx - 10.6f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
            shapes.rect(cx + 9.0f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
        } else {
            drawThickLine(shapes, cx - 8.8f * scale, cy - 7.8f * scale, cx + 8.8f * scale, cy + 7.8f * scale, 2.3f * scale)
        }
    }

    fun drawMotionIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, reduced: Boolean, scale: Float = 1f) {
        shapes.color = color
        val r = 5.4f * scale
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale + r, cy, cx + 3.0f * scale, cy - r)
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale - r, cy, cx + 3.0f * scale, cy - r)
        if (!reduced) {
            shapes.rect(cx - 9.4f * scale, cy + 3.2f * scale, 6.6f * scale, 2.0f * scale)
            shapes.rect(cx - 10.8f * scale, cy - 1.0f * scale, 7.6f * scale, 2.0f * scale)
            shapes.rect(cx - 8.4f * scale, cy - 5.2f * scale, 5.6f * scale, 2.0f * scale)
        } else {
            shapes.rect(cx - 9.2f * scale, cy - 1.0f * scale, 5.8f * scale, 2.0f * scale)
        }
    }

    private fun drawArcStroke(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        startDeg: Float,
        endDeg: Float,
        segments: Int,
    ) {
        val step = (endDeg - startDeg) / segments
        var prevRad = startDeg * DEG_TO_RAD
        var prevCos = cos(prevRad)
        var prevSin = sin(prevRad)
        for (i in 1..segments) {
            val nextRad = (startDeg + step * i) * DEG_TO_RAD
            val nextCos = cos(nextRad)
            val nextSin = sin(nextRad)
            drawQuad(
                shapes,
                cx + prevCos * rIn, cy + prevSin * rIn,
                cx + prevCos * rOut, cy + prevSin * rOut,
                cx + nextCos * rOut, cy + nextSin * rOut,
                cx + nextCos * rIn, cy + nextSin * rIn,
            )
            prevCos = nextCos
            prevSin = nextSin
        }
    }

    private fun drawThickLine(shapes: ShapeRenderer, x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
