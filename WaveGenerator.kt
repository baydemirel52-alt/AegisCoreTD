package com.aegiscore.td

import kotlin.math.pow

object WaveGenerator {

    fun generateWave(waveNumber: Int, mapId: Int): List<SpawnEntry> {
        val entries = mutableListOf<SpawnEntry>()
        val difficultyBase = 1f + mapId * 0.14f
        val hpScale = difficultyBase * (1f + (waveNumber - 1) * 0.21f + ((waveNumber - 1).toFloat().pow(1.42f) * 0.032f))
        val speedScale = (1f + (waveNumber - 1) * 0.018f).coerceAtMost(1.55f)

        fun addGroup(type: EnemyType, count: Int, spacing: Float, initialDelay: Float = 0.6f) {
            for (i in 0 until count) {
                entries.add(
                    SpawnEntry(
                        enemyType = type,
                        delayAfterPrev = if (i == 0) initialDelay else spacing,
                        hpMult = hpScale,
                        speedMult = speedScale
                    )
                )
            }
        }

        when {
            waveNumber == 1 -> {
                addGroup(EnemyType.TROOPER, 7, 0.92f, 0.3f)
            }
            waveNumber == 2 -> {
                addGroup(EnemyType.TROOPER, 6, 0.85f, 0.3f)
                addGroup(EnemyType.SCOUT, 6, 0.55f, 1.0f)
            }
            waveNumber == 3 -> {
                addGroup(EnemyType.SCOUT, 8, 0.48f, 0.3f)
                addGroup(EnemyType.TROOPER, 8, 0.72f, 0.9f)
            }
            waveNumber == 4 -> {
                addGroup(EnemyType.TANK, 3, 1.45f, 0.4f)
                addGroup(EnemyType.TROOPER, 8, 0.65f, 0.8f)
            }
            waveNumber == 5 -> {
                addGroup(EnemyType.SHIELDED, 6, 0.85f, 0.3f)
                addGroup(EnemyType.SCOUT, 10, 0.40f, 1.0f)
                addGroup(EnemyType.TANK, 3, 1.30f, 0.9f)
            }
            waveNumber % 10 == 0 -> {
                // Major Boss Wave
                val bossCount = (waveNumber / 10).coerceAtLeast(1)
                addGroup(EnemyType.SHIELDED, 5 + waveNumber / 4, 0.65f, 0.3f)
                addGroup(EnemyType.MEDIC, 2 + waveNumber / 8, 1.1f, 0.8f)
                addGroup(EnemyType.BOSS, bossCount, 4.0f, 1.8f)
                addGroup(EnemyType.SCOUT, 8 + waveNumber / 2, 0.32f, 1.2f)
            }
            waveNumber % 5 == 0 -> {
                // Mini-Boss / Elite Wave
                addGroup(EnemyType.TANK, 4 + waveNumber / 5, 1.05f, 0.3f)
                addGroup(EnemyType.SPLITTER, 4 + waveNumber / 5, 0.85f, 0.8f)
                addGroup(EnemyType.MEDIC, 3, 0.95f, 0.7f)
                if (waveNumber >= 15) {
                    addGroup(EnemyType.BOSS, 1, 2.0f, 1.5f)
                }
            }
            waveNumber % 3 == 0 -> {
                // Swarm & Splitter Wave
                addGroup(EnemyType.SCOUT, 10 + waveNumber, 0.30f, 0.3f)
                addGroup(EnemyType.SPLITTER, 4 + waveNumber / 3, 0.78f, 0.9f)
                addGroup(EnemyType.SHIELDED, 4 + waveNumber / 4, 0.72f, 0.8f)
            }
            waveNumber % 2 == 0 -> {
                // Armored & Medic Phalanx
                addGroup(EnemyType.TANK, 3 + waveNumber / 3, 1.05f, 0.3f)
                addGroup(EnemyType.MEDIC, 2 + waveNumber / 5, 0.95f, 0.6f)
                addGroup(EnemyType.TROOPER, 8 + waveNumber / 2, 0.50f, 0.8f)
            }
            else -> {
                // Mixed Tactical Assault
                addGroup(EnemyType.SHIELDED, 5 + waveNumber / 3, 0.68f, 0.3f)
                addGroup(EnemyType.SPLITTER, 3 + waveNumber / 4, 0.80f, 0.7f)
                addGroup(EnemyType.SCOUT, 9 + waveNumber / 2, 0.34f, 0.7f)
                addGroup(EnemyType.TANK, 2 + waveNumber / 4, 1.15f, 0.9f)
            }
        }
        return entries
    }

    fun wavePreviewText(waveNumber: Int): String {
        return when {
            waveNumber % 10 == 0 -> "TEHLİKE: OMEGA TİTAN BOSS DALGASI!"
            waveNumber % 5 == 0 -> "ELİT SALDIRI: Zırhlı & Bölünenler"
            waveNumber == 1 -> "İlk Temas: Piyade Birlikleri"
            waveNumber % 3 == 0 -> "Sürü Baskını: Hızlı İzci & Bölünenler"
            waveNumber % 2 == 0 -> "Ağır Zırhlı & Şifacı Destekli"
            else -> "Karma Siber Taarruz"
        }
    }
}
