package com.happypuppy.galaxyswarm.sim

/**
 * Pure-Kotlin constants, enums, entities, events, and snapshots for Galaxy Swarm.
 * Strictly zero android.* or com.badlogic.gdx.* imports.
 */
object SwarmConstants {
    const val WORLD_W = 540f
    const val WORLD_H = 960f
    const val HUD_BOTTOM_Y = 892f
    const val PLAYER_Y = 160f
    const val DECK_TOP_Y = 124f

    const val SINGLE_MIN_X = 36f
    const val SINGLE_MAX_X = 504f
    const val DUAL_MIN_X = 54f
    const val DUAL_MAX_X = 486f
    const val DUAL_HULL_HALF_SPAN = 16f // 32u center-to-center spacing

    const val PLAYER_HIT_W = 22f
    const val PLAYER_HIT_H = 24f

    const val FIXED_STEP = 1f / 60f
    const val MAX_FRAME_DT = 0.05f
    const val MAX_SUBSTEPS = 4

    const val INITIAL_LIVES = 3
    const val MAX_LIVES = 5
    const val MAX_SHIELDS = 2
    const val MAX_NOVA_BOMBS = 3
    const val MAX_WEAPON_LEVEL = 4
    const val MAX_VOLLEY_CAP = 8
    const val MAX_THRUSTER_TIER = 3

    const val FIRST_EXTRA_LIFE_SCORE = 20_000
    const val SECOND_EXTRA_LIFE_SCORE = 70_000
    const val RECURRING_EXTRA_LIFE_STEP = 70_000

    const val BASE_PLAYER_SPEED = 290f
    const val PLAYER_SHOT_SPEED = 780f
    const val DROP_FALL_SPEED = 115f
    const val METEOR_STORM_DURATION = 22.0f

    const val TRACTOR_BEAM_STOP_Y = 335f
    const val TRACTOR_BEAM_HALF_WIDTH = 34f // 68u wide
    const val TRACTOR_BEAM_BOTTOM_Y = 130f
    const val TRACTOR_BEAM_TELEGRAPH_S = 0.45f
    const val TRACTOR_BEAM_DURATION_S = 2.60f
}

enum class GameMode {
    DELUXE,
    CLASSIC,
}

enum class GamePhase {
    INTRO,
    READY,
    PLAYING,
    PAUSED,
    CHALLENGE_SUMMARY,
    SHOP,
    SECTOR_CLEAR,
    GAME_OVER,
}

enum class WaveKind {
    STANDARD,
    CHALLENGE,
    METEOR_STORM,
    BOSS,
}

enum class EnemyType {
    DRONE,
    ESCORT,
    COMMANDER,
    DRAGONFLY,
    SCORPION,
}

enum class EnemyState {
    QUEUED,
    ENTERING,
    FORMATION,
    DIVING,
    TRACTOR_DESCEND,
    TRACTOR_BEAMING,
    TRACTOR_RETURN,
    ROGUE_PASS,
}

enum class CapturedShipState {
    NONE,
    BEING_PULLED,
    DOCKED_ABOVE_COMMANDER,
    RESCUE_DESCENDING,
    ROGUE_DESCENDING,
}

enum class DropType {
    CREDIT_50,
    CREDIT_100,
    CREDIT_250,
    EXTRA_LETTER,
    SCORE_X2,
    RAPID_BOOST,
    SHIELD_ORB,
    MAGNET_PULSE,
    WARP_CAPSULE,
    CURSED_SKULL,
}

enum class ShopItemId {
    WEAPON_UPGRADE,
    VOLLEY_CAP,
    THRUSTER_SPEED,
    ENERGY_SHIELD,
    NOVA_BOMB,
    EXTRA_LIFE,
}

enum class MusicMode {
    ARCADE_16BIT,
    AMIGA_PAULA,
    OFF,
}

enum class ControlLayout {
    DRAG,
    BUTTONS,
}

enum class BossType {
    DREADNOUGHT_CARRIER,
    HIVE_QUEEN_MANTIS,
    SIEGE_CRUISER_LEVIATHAN,
    OVERMIND_CORE,
}

sealed class SimEvent {
    data object LaserShot : SimEvent()
    data object PlasmaShot : SimEvent()
    data object EnemyDive : SimEvent()
    data object EnemyHit : SimEvent()
    data object CommanderArmorHit : SimEvent()
    data object ExplosionSmall : SimEvent()
    data object ExplosionLarge : SimEvent()
    data object BossExplode : SimEvent()
    data object TractorBeamStart : SimEvent()
    data object TractorBeamStop : SimEvent()
    data object ShipCaptured : SimEvent()
    data object ShipRescued : SimEvent()
    data object ChallengeStart : SimEvent()
    data object ChallengePerfect : SimEvent()
    data object MeteorCrack : SimEvent()
    data object CreditPickup : SimEvent()
    data class ExtraLetter(val letterIndex: Int) : SimEvent()
    data object PowerupPickup : SimEvent()
    data object SkullWarning : SimEvent()
    data object SkullShatter : SimEvent()
    data object NovaBomb : SimEvent()
    data object ShopBuy : SimEvent()
    data object ExtraLife : SimEvent()
    data object PlayerDie : SimEvent()
    data object UiClick : SimEvent()
    data class ScorePopup(
        val x: Float,
        val y: Float,
        val text: String,
        val isAccent: Boolean = false,
    ) : SimEvent()
}

data class PlayerState(
    var x: Float = SwarmConstants.WORLD_W * 0.5f,
    var y: Float = SwarmConstants.PLAYER_Y,
    var alive: Boolean = true,
    var lives: Int = SwarmConstants.INITIAL_LIVES,
    var isDualFighter: Boolean = false,
    var weaponLevel: Int = 1,
    var volleyCap: Int = 2,
    var thrusterTier: Int = 0,
    var shieldCharges: Int = 0,
    var novaBombs: Int = 0,
    var credits: Int = 0,
    var extraLettersMask: Int = 0,
    var scoreX2Timer: Float = 0f,
    var rapidBoostTimer: Float = 0f,
    var magnetTimer: Float = 0f,
    var mirrorJamTimer: Float = 0f,
    var respawnTimer: Float = 0f,
    var respawnInvulnTimer: Float = 0f,
    var fireCooldownTimer: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
) {
    fun effectiveVolleyCap(mode: GameMode): Int =
        if (mode == GameMode.CLASSIC) {
            if (isDualFighter) 4 else 2
        } else {
            volleyCap
        }

    fun speed(): Float = SwarmConstants.BASE_PLAYER_SPEED * (1f + 0.12f * thrusterTier)

    fun minX(): Float = if (isDualFighter) SwarmConstants.DUAL_MIN_X else SwarmConstants.SINGLE_MIN_X

    fun maxX(): Float = if (isDualFighter) SwarmConstants.DUAL_MAX_X else SwarmConstants.SINGLE_MAX_X
}

data class EnemyUnit(
    val id: Int,
    var type: EnemyType,
    val slotIndex: Int,
    val squadIndex: Int,
    val orderInSquad: Int,
    var hp: Int,
    val maxHp: Int,
    var state: EnemyState,
    var x: Float,
    var y: Float,
    var headingDeg: Float = 180f,
    var entryDelay: Float = 0f,
    var pathProgress: Float = 0f,
    var diveDuration: Float = 2.6f,
    var diveStartX: Float = 0f,
    var diveStartY: Float = 0f,
    var diveTargetX: Float = 0f,
    var diveSwaySign: Float = 1f,
    var diveShotFired: Boolean = false,
    var tractorTimer: Float = 0f,
    var escortGroupId: Int = 0,
    var initialEscortCount: Int = 0,
    var triadGroupId: Int = 0,
    var canMorph: Boolean = false,
    var morphTelegraphTimer: Float = 0f,
    var hasMorphed: Boolean = false,
    var hitFlashTimer: Float = 0f,
    var isChallengeUnit: Boolean = false,
    var challengeVariant: Int = 0,
    var alive: Boolean = true,
)

data class CapturedFighter(
    var state: CapturedShipState = CapturedShipState.NONE,
    var commanderId: Int = -1,
    var x: Float = 0f,
    var y: Float = 0f,
    var stateTimer: Float = 0f,
    var startX: Float = 0f,
    var startY: Float = 0f,
    var pendingRejoinNextWave: Boolean = false,
)

data class BossPod(
    val id: Int,
    var offsetX: Float,
    var offsetY: Float,
    var hp: Int,
    val maxHp: Int,
    var hitFlashTimer: Float = 0f,
    var alive: Boolean = true,
)

data class BossState(
    val type: BossType,
    val name: String,
    var x: Float = SwarmConstants.WORLD_W * 0.5f,
    var y: Float = 750f,
    var targetY: Float = 740f,
    var hp: Int,
    val maxHp: Int,
    var movePhase: Float = 0f,
    var fireTimer: Float = 1.2f,
    var secondaryTimer: Float = 3.0f,
    var barrierActive: Boolean = false,
    var barrierTimer: Float = 4.0f,
    var beamX: Float = SwarmConstants.WORLD_W * 0.5f,
    var beamTelegraphTimer: Float = 0f,
    var beamActiveTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var hasEntered: Boolean = false,
    var pods: MutableList<BossPod> = mutableListOf(),
    var alive: Boolean = true,
)

data class PlayerShot(
    val id: Int,
    val volleyId: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val damage: Int,
    val isPlasma: Boolean,
    val splashRadius: Float,
    var alive: Boolean = true,
)

data class EnemyShot(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alive: Boolean = true,
)

data class MeteorEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var hp: Int,
    val maxHp: Int,
    val isTreasureCrate: Boolean,
    var rotationDeg: Float = 0f,
    var rotSpeedDeg: Float = 40f,
    var hitFlashTimer: Float = 0f,
    var alive: Boolean = true,
)

data class DropEntity(
    val id: Int,
    val type: DropType,
    val letterIndex: Int = 0, // 0..4 for E-X-T-R-A
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = -SwarmConstants.DROP_FALL_SPEED,
    var hp: Int = if (type == DropType.CURSED_SKULL) 3 else 1,
    var age: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var alive: Boolean = true,
)

data class ExplosionFx(
    var x: Float,
    var y: Float,
    var age: Float = 0f,
    val duration: Float = 0.34f,
    val scale: Float = 1f,
    var alive: Boolean = true,
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val isAccent: Boolean = false,
    var age: Float = 0f,
    val duration: Float = 0.9f,
    var alive: Boolean = true,
)

data class ShopItemOffer(
    val id: ShopItemId,
    val title: String,
    val subtitle: String,
    val cost: Int,
    val currentTier: Int,
    val maxTier: Int,
    val atMax: Boolean,
    val affordable: Boolean,
)

data class ChallengeSummary(
    val waveNumber: Int,
    val isMeteorStorm: Boolean,
    val hits: Int,
    val totalTargets: Int,
    val cratesBroken: Int,
    val creditsEarned: Int,
    val bonusPoints: Int,
    val isPerfect: Boolean,
)

data class SimInput(
    var dragDeltaX: Float = 0f,
    var moveDir: Int = 0, // -1, 0, +1
    var firing: Boolean = false,
    var triggerNova: Boolean = false,
)

data class SwarmSettings(
    val sfxEnabled: Boolean = true,
    val musicMode: MusicMode = MusicMode.ARCADE_16BIT,
    val hapticsEnabled: Boolean = true,
    val controlLayout: ControlLayout = ControlLayout.DRAG,
    val autoFire: Boolean = true,
    val reducedMotion: Boolean = false,
)

data class SavedState(
    val highScoreDeluxe: Int = 0,
    val highScoreClassic: Int = 0,
    val lastMode: GameMode = GameMode.DELUXE,
    val settings: SwarmSettings = SwarmSettings(),
)

data class HudSnapshot(
    var phase: GamePhase = GamePhase.INTRO,
    var mode: GameMode = GameMode.DELUXE,
    var score: Int = 0,
    var highScore: Int = 0,
    var highScoreDeluxe: Int = 0,
    var highScoreClassic: Int = 0,
    var isNewBest: Boolean = false,
    var waveNumber: Int = 1,
    var loopNumber: Int = 1,
    var sectorIndex: Int = 0,
    var sectorName: String = "",
    var waveKind: WaveKind = WaveKind.STANDARD,
    var lives: Int = SwarmConstants.INITIAL_LIVES,
    var credits: Int = 0,
    var extraLettersMask: Int = 0,
    var weaponLevel: Int = 1,
    var volleyCap: Int = 2,
    var thrusterTier: Int = 0,
    var shieldCharges: Int = 0,
    var novaBombs: Int = 0,
    var isDualFighter: Boolean = false,
    var scoreX2Timer: Float = 0f,
    var rapidBoostTimer: Float = 0f,
    var magnetTimer: Float = 0f,
    var mirrorJamTimer: Float = 0f,
    var bannerText: String = "",
    var bannerTimer: Float = 0f,
    var bossName: String = "",
    var bossHp: Int = 0,
    var bossMaxHp: Int = 0,
    var bossBarrierActive: Boolean = false,
    var challengeSummary: ChallengeSummary? = null,
    var shopOffers: List<ShopItemOffer> = emptyList(),
)
