package com.happypuppy.galaxyswarm.sim

/**
 * Deterministic PRNG (SplitMix64) and wave/sector progression catalog.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class SplitMix64(seed: Long = 0x5A7A_5EA2_1981_1995L) {
    private var state: Long = if (seed == 0L) -7046029254386353131L else seed

    fun nextLong(): Long {
        state += -7046029254386353131L // 0x9E3779B97F4A7C15L
        var z = state
        z = (z xor (z ushr 30)) * -4658895280553007687L // 0xBF58476D1CE4E5B9L
        z = (z xor (z ushr 27)) * -7723592293110705685L // 0x94D049BB133111EBL
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float {
        val bits = (nextLong() ushr 40).toInt()
        return bits / 16777216f // 2^24
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        val r = (nextLong() ushr 1) % bound.toLong()
        return r.toInt()
    }

    fun nextRange(min: Float, max: Float): Float = min + (max - min) * nextFloat()
}

data class SectorInfo(
    val index: Int,
    val name: String,
    val backdropKey: String,
    val bossType: BossType,
    val bossName: String,
    val baseBossHp: Int,
)

data class WaveSpec(
    val waveNumber: Int,
    val cycleWave: Int,
    val loopNumber: Int,
    val sector: SectorInfo,
    val kind: WaveKind,
    val velocityScale: Float,
    val scoreMultiplier: Float,
    val bossHp: Int,
    val titleBanner: String,
)

object SectorCatalog {
    val SECTORS = listOf(
        SectorInfo(
            index = 0,
            name = "ORION NEBULA",
            backdropKey = "bg_nebula",
            bossType = BossType.DREADNOUGHT_CARRIER,
            bossName = "DREADNOUGHT CARRIER",
            baseBossHp = 420,
        ),
        SectorInfo(
            index = 1,
            name = "CERES ASTEROID BELT",
            backdropKey = "bg_asteroids",
            bossType = BossType.HIVE_QUEEN_MANTIS,
            bossName = "HIVE QUEEN MANTIS",
            baseBossHp = 580,
        ),
        SectorInfo(
            index = 2,
            name = "CRIMSON SUPERNOVA",
            backdropKey = "bg_supernova",
            bossType = BossType.SIEGE_CRUISER_LEVIATHAN,
            bossName = "SIEGE CRUISER LEVIATHAN",
            baseBossHp = 740,
        ),
        SectorInfo(
            index = 3,
            name = "HYPER-VOID CITADEL",
            backdropKey = "bg_void_citadel",
            bossType = BossType.OVERMIND_CORE,
            bossName = "OVERMIND CORE",
            baseBossHp = 920,
        ),
    )

    fun waveSpecFor(waveNumber: Int, mode: GameMode): WaveSpec {
        val safeWave = waveNumber.coerceAtLeast(1)
        val cycleWave = ((safeWave - 1) % 16) + 1
        val loopNumber = (safeWave - 1) / 16 + 1
        val sectorIndex = (cycleWave - 1) / 4
        val sector = SECTORS[sectorIndex]

        val kind = when (mode) {
            GameMode.DELUXE -> when (cycleWave) {
                3, 10 -> WaveKind.CHALLENGE
                6, 14 -> WaveKind.METEOR_STORM
                4, 8, 12, 16 -> WaveKind.BOSS
                else -> WaveKind.STANDARD
            }
            GameMode.CLASSIC -> {
                if (safeWave >= 3 && (safeWave - 3) % 4 == 0) {
                    WaveKind.CHALLENGE
                } else {
                    WaveKind.STANDARD
                }
            }
        }

        val velocityScale = 1f + 0.20f * (loopNumber - 1)
        val scoreMultiplier = 1f + 0.50f * (loopNumber - 1)
        val bossHp = (sector.baseBossHp * (1f + 0.35f * (loopNumber - 1))).toInt()

        val titleBanner = when (kind) {
            WaveKind.CHALLENGE -> "CHALLENGING STAGE"
            WaveKind.METEOR_STORM -> "METEOR STORM!"
            WaveKind.BOSS -> "WARNING: ${sector.bossName}"
            WaveKind.STANDARD -> if (loopNumber > 1 && cycleWave == 1) {
                "VETERAN LOOP $loopNumber"
            } else {
                "WAVE $safeWave - ${sector.name}"
            }
        }

        return WaveSpec(
            waveNumber = safeWave,
            cycleWave = cycleWave,
            loopNumber = loopNumber,
            sector = sector,
            kind = kind,
            velocityScale = velocityScale,
            scoreMultiplier = scoreMultiplier,
            bossHp = bossHp,
            titleBanner = titleBanner,
        )
    }
}
