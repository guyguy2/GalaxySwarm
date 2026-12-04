package com.happypuppy.galaxyswarm.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.Texture.TextureFilter
import com.badlogic.gdx.graphics.g2d.BitmapFont

/**
 * Centralized Texture & BitmapFont registry for Galaxy Swarm.
 * Disposes all GPU textures cleanly when ApplicationAdapter.dispose() runs.
 */
class SwarmSprites {
    private val textures = mutableListOf<Texture>()

    val font = BitmapFont(Gdx.files.internal("fonts/arcade_ui.fnt"))
    val happyPuppyLogo = load("images/happy_puppy_logo.png")

    val bgNebula = load("sprites/bg_nebula.png")
    val bgAsteroids = load("sprites/bg_asteroids.png")
    val bgSupernova = load("sprites/bg_supernova.png")
    val bgVoidCitadel = load("sprites/bg_void_citadel.png")

    val shipPlayer1 = load("sprites/ship_player_1.png")
    val shipPlayer2 = load("sprites/ship_player_2.png")
    val shipCaptured = load("sprites/ship_captured.png")
    val shieldHex = load("sprites/shield_hex.png")

    val enemyDrone1 = load("sprites/enemy_drone_1.png")
    val enemyDrone2 = load("sprites/enemy_drone_2.png")
    val enemyEscort1 = load("sprites/enemy_escort_1.png")
    val enemyEscort2 = load("sprites/enemy_escort_2.png")
    val enemyCommanderFull1 = load("sprites/enemy_commander_full_1.png")
    val enemyCommanderFull2 = load("sprites/enemy_commander_full_2.png")
    val enemyCommanderDmg1 = load("sprites/enemy_commander_dmg_1.png")
    val enemyCommanderDmg2 = load("sprites/enemy_commander_dmg_2.png")
    val enemyDragonfly1 = load("sprites/enemy_dragonfly_1.png")
    val enemyDragonfly2 = load("sprites/enemy_dragonfly_2.png")
    val enemyScorpion1 = load("sprites/enemy_scorpion_1.png")
    val enemyScorpion2 = load("sprites/enemy_scorpion_2.png")

    val bossDreadnought = load("sprites/boss_dreadnought.png")
    val bossHiveQueen = load("sprites/boss_hive_queen.png")
    val bossLeviathan = load("sprites/boss_leviathan.png")
    val bossOvermind = load("sprites/boss_overmind.png")

    val meteorSmall = load("sprites/meteor_small.png")
    val meteorLarge = load("sprites/meteor_large.png")
    val crateTreasure = load("sprites/crate_treasure.png")

    val dropCredit = load("sprites/drop_credit.png")
    val dropLetterCapsule = load("sprites/drop_letter_capsule.png")
    val dropShield = load("sprites/drop_shield.png")
    val dropX2 = load("sprites/drop_x2.png")
    val dropRapid = load("sprites/drop_rapid.png")
    val dropMagnet = load("sprites/drop_magnet.png")
    val dropWarp = load("sprites/drop_warp.png")
    val dropSkull = load("sprites/drop_skull.png")

    val shotLaser = load("sprites/shot_laser.png")
    val shotPlasma = load("sprites/shot_plasma.png")
    val shotEnemy = load("sprites/shot_enemy.png")

    val fxExplosion1 = load("sprites/fx_explosion_1.png")
    val fxExplosion2 = load("sprites/fx_explosion_2.png")
    val fxExplosion3 = load("sprites/fx_explosion_3.png")

    init {
        font.region.texture.setFilter(TextureFilter.Linear, TextureFilter.Linear)
    }

    fun backdropForSector(sectorIndex: Int): Texture = when (sectorIndex.coerceIn(0, 3)) {
        0 -> bgNebula
        1 -> bgAsteroids
        2 -> bgSupernova
        else -> bgVoidCitadel
    }

    private fun load(internalPath: String): Texture {
        val tex = Texture(Gdx.files.internal(internalPath))
        tex.setFilter(TextureFilter.Linear, TextureFilter.Linear)
        textures.add(tex)
        return tex
    }

    fun dispose() {
        font.dispose()
        for (i in textures.indices) {
            textures[i].dispose()
        }
        textures.clear()
    }
}
