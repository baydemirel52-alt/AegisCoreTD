package com.aegiscore.td

import android.content.Context

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("aegis_core_td_prefs", Context.MODE_PRIVATE)

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) = prefs.edit().putBoolean("haptics_enabled", value).apply()

    fun getMapProgress(mapId: Int): MapProgress {
        val unlocked = if (mapId == 0) true else prefs.getBoolean("map_unlocked_$mapId", false)
        val bestWave = prefs.getInt("map_best_wave_$mapId", 0)
        val bestStars = prefs.getInt("map_best_stars_$mapId", 0)
        return MapProgress(unlocked, bestWave, bestStars)
    }

    fun recordProgress(mapId: Int, waveReached: Int, starsEarned: Int, victory: Boolean) {
        val cur = getMapProgress(mapId)
        val editor = prefs.edit()
        if (waveReached > cur.bestWave) {
            editor.putInt("map_best_wave_$mapId", waveReached)
        }
        if (starsEarned > cur.bestStars) {
            editor.putInt("map_best_stars_$mapId", starsEarned)
        }
        if (victory && mapId + 1 < MapDefinitions.maps.size) {
            editor.putBoolean("map_unlocked_${mapId + 1}", true)
        }
        editor.apply()
    }
}
