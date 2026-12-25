package com.happypuppy.galaxyswarm.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.galaxyswarm.sim.SplitMix64
import com.happypuppy.galaxyswarm.sim.SwarmConstants
import com.happypuppy.galaxyswarm.ui.GameUiPrimitives
import kotlin.math.max
import kotlin.math.sin

/**
 * Cover-aspect sector backdrop renderer + zero-allocation 3-layer parallax starfield.
 */
class StarfieldRenderer {
    private class Star(
        var x: Float,
        var y: Float,
        val speed: Float,
        val size: Float,
        val baseAlpha: Float,
        val twinklePhase: Float,
        val color: Color,
    )

    private val stars: Array<Star>

    init {
        val rng = SplitMix64(1981_07L)
        val colors = arrayOf(
            Color(0.95f, 0.98f, 1.0f, 1f),
            Color(0.55f, 0.90f, 1.0f, 1f),
            Color(1.0f, 0.85f, 0.55f, 1f),
            Color(0.75f, 0.82f, 1.0f, 1f),
        )
        stars = Array(128) { idx ->
            val layer = idx % 3
            val speed = when (layer) {
                0 -> 26f
                1 -> 58f
                else -> 112f
            }
            val size = when (layer) {
                0 -> 1.3f
                1 -> 1.8f
                else -> 2.4f
            }
            val alpha = when (layer) {
                0 -> 0.40f
                1 -> 0.65f
                else -> 0.90f
            }
            Star(
                x = rng.nextRange(-240f, SwarmConstants.WORLD_W + 240f),
                y = rng.nextRange(-160f, 1280f),
                speed = speed,
                size = size,
                baseAlpha = alpha,
                twinklePhase = rng.nextRange(0f, 6.28f),
                color = colors[idx % colors.size],
            )
        }
    }

    fun update(
        dt: Float,
        speedMultiplier: Float,
        reducedMotion: Boolean,
        minY: Float = -8f,
        maxY: Float = 1240f,
    ) {
        val wrapBottom = minY - 8f
        val wrapTop = maxY + 8f
        val effDt = if (reducedMotion) dt * 0.25f else dt * speedMultiplier
        for (i in stars.indices) {
            val s = stars[i]
            s.y -= s.speed * effDt
            if (s.y < wrapBottom) {
                s.y = wrapTop
            } else if (s.y > wrapTop + 40f) {
                s.y = wrapTop
            }
        }
    }

    fun drawBackdrop(
        batch: SpriteBatch,
        sprites: SwarmSprites,
        sectorIndex: Int,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val tex = sprites.backdropForSector(sectorIndex)
        val scale = max(worldW / tex.width.toFloat(), worldH / tex.height.toFloat())
        val drawW = tex.width * scale
        val drawH = tex.height * scale
        batch.setColor(0.92f, 0.94f, 1.0f, 1f)
        batch.draw(
            tex,
            leftX + (worldW - drawW) * 0.5f,
            bottomY + (worldH - drawH) * 0.5f,
            drawW,
            drawH,
        )
        batch.setColor(1f, 1f, 1f, 1f)
    }

    fun drawStars(
        shapes: ShapeRenderer,
        elapsed: Float,
        reducedMotion: Boolean,
    ) {
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in stars.indices) {
            val s = stars[i]
            val twinkle = if (reducedMotion) 1f else (0.65f + 0.35f * sin(elapsed * 3.4f + s.twinklePhase))
            shapes.setColor(s.color.r, s.color.g, s.color.b, s.baseAlpha * twinkle)
            shapes.rect(s.x, s.y, s.size, s.size)
        }
        shapes.end()
    }
}
