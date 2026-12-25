package com.happypuppy.galaxyswarm.input

import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.galaxyswarm.render.SwarmRenderer
import com.happypuppy.galaxyswarm.sim.ControlLayout
import com.happypuppy.galaxyswarm.sim.GameMode
import com.happypuppy.galaxyswarm.sim.GamePhase
import com.happypuppy.galaxyswarm.sim.SimInput
import com.happypuppy.galaxyswarm.sim.SwarmConstants
import com.happypuppy.galaxyswarm.sim.SwarmEngine

/**
 * Multi-touch pointer-isolated input controller supporting:
 * - 1:1 Relative Thumb Drag + Auto-Fire (default)
 * - Classic Arcade Buttons (LEFT / RIGHT / FIRE)
 * - Pointer-isolated NOVA Smart Bomb trigger
 * - Hardware keyboard & Android BACK key
 * - Zero touch passthrough when modals/splash/settings are open
 */
class SwarmInputController(
    private val viewport: ExtendViewport,
    private val engine: SwarmEngine,
    private val renderer: SwarmRenderer,
    private val isModalBlocking: () -> Boolean,
    private val hudBarYProvider: () -> Float = { SwarmConstants.HUD_BOTTOM_Y },
    private val onTapWorld: (wx: Float, wy: Float) -> Unit,
    private val onBackPressed: () -> Unit,
) : InputAdapter() {
    private val scratch = Vector2()

    private var dragPointerId = -1
    private var lastDragWorldX = 0f
    private var pendingDragDeltaX = 0f

    private var leftPointerId = -1
    private var rightPointerId = -1
    private var firePointerId = -1
    private var novaQueued = false

    private var keyLeft = false
    private var keyRight = false
    private var keyFire = false

    fun clearActiveTouches() {
        dragPointerId = -1
        pendingDragDeltaX = 0f
        leftPointerId = -1
        rightPointerId = -1
        firePointerId = -1
        novaQueued = false
    }

    fun fillSimInput(out: SimInput): SimInput {
        val delta = pendingDragDeltaX
        pendingDragDeltaX = 0f

        val nova = novaQueued
        novaQueued = false

        val moveDir = when {
            (leftPointerId != -1 || keyLeft) && !(rightPointerId != -1 || keyRight) -> -1
            (rightPointerId != -1 || keyRight) && !(leftPointerId != -1 || keyLeft) -> 1
            else -> 0
        }

        val settings = engine.settings
        val touchingDrag = dragPointerId != -1
        val autoFiring = settings.autoFire && settings.controlLayout == ControlLayout.DRAG &&
            (touchingDrag || engine.sim.phase == GamePhase.PLAYING)
        val firing = firePointerId != -1 || keyFire || autoFiring

        out.dragDeltaX = delta
        out.moveDir = moveDir
        out.firing = firing
        out.triggerNova = nova
        return out
    }

    fun consumeSimInput(): SimInput = fillSimInput(SimInput())

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        unproject(screenX, screenY)
        val wx = scratch.x
        val wy = scratch.y

        if (isModalBlocking() || engine.sim.phase != GamePhase.PLAYING) {
            onTapWorld(wx, wy)
            return true
        }

        // Top HUD pause button check passes straight to HUD hit-handler
        if (wy >= hudBarYProvider()) {
            onTapWorld(wx, wy)
            return true
        }

        // Pointer-isolated Nova Smart Bomb button (Deluxe mode)
        if (engine.sim.mode == GameMode.DELUXE &&
            engine.sim.player.novaBombs > 0 &&
            renderer.novaBtnRect.contains(wx, wy)
        ) {
            novaQueued = true
            return true
        }

        if (engine.settings.controlLayout == ControlLayout.BUTTONS) {
            when {
                renderer.leftBtnRect.contains(wx, wy) -> {
                    leftPointerId = pointer
                    return true
                }
                renderer.rightBtnRect.contains(wx, wy) -> {
                    rightPointerId = pointer
                    return true
                }
                renderer.fireBtnRect.contains(wx, wy) -> {
                    firePointerId = pointer
                    return true
                }
            }
        } else {
            // Drag mode: lower thumb deck + mid-lower arena (y <= 340)
            if (dragPointerId == -1 && wy <= 340f) {
                dragPointerId = pointer
                lastDragWorldX = wx
                return true
            } else if (!engine.settings.autoFire && firePointerId == -1) {
                firePointerId = pointer
                return true
            }
        }
        return true
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (isModalBlocking() || engine.sim.phase != GamePhase.PLAYING) return true
        unproject(screenX, screenY)
        val wx = scratch.x
        if (pointer == dragPointerId && engine.settings.controlLayout == ControlLayout.DRAG) {
            val dx = wx - lastDragWorldX
            lastDragWorldX = wx
            pendingDragDeltaX += dx
        }
        return true
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer == dragPointerId) dragPointerId = -1
        if (pointer == leftPointerId) leftPointerId = -1
        if (pointer == rightPointerId) rightPointerId = -1
        if (pointer == firePointerId) firePointerId = -1
        return true
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean =
        touchUp(screenX, screenY, pointer, button)

    override fun keyDown(keycode: Int): Boolean {
        when (keycode) {
            Input.Keys.LEFT, Input.Keys.A -> keyLeft = true
            Input.Keys.RIGHT, Input.Keys.D -> keyRight = true
            Input.Keys.SPACE, Input.Keys.Z -> keyFire = true
            Input.Keys.X, Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT -> novaQueued = true
            Input.Keys.P, Input.Keys.ESCAPE, Input.Keys.BACK -> onBackPressed()
            else -> return false
        }
        return true
    }

    override fun keyUp(keycode: Int): Boolean {
        when (keycode) {
            Input.Keys.LEFT, Input.Keys.A -> keyLeft = false
            Input.Keys.RIGHT, Input.Keys.D -> keyRight = false
            Input.Keys.SPACE, Input.Keys.Z -> keyFire = false
            else -> return false
        }
        return true
    }

    private fun unproject(screenX: Int, screenY: Int) {
        scratch.set(screenX.toFloat(), screenY.toFloat())
        viewport.unproject(scratch)
    }
}
