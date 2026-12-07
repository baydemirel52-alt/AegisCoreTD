package com.aegiscore.td

import android.graphics.Color

object MapDefinitions {

    // 9 cols (0..8) x 13 rows (0..12) tactical portrait grid
    val maps: List<MapConfig> = listOf(
        MapConfig(
            id = 0,
            name = "SİBER GEÇİT",
            subtitle = "Klasik S-Kıvrımı • Dengeli Başlangıç",
            accentColor = Color.parseColor("#00F0FF"),
            totalWaves = 15,
            startGold = 185,
            startLives = 20,
            cols = 9,
            rows = 13,
            waypoints = listOf(
                GridPos(1, 0),
                GridPos(1, 3),
                GridPos(7, 3),
                GridPos(7, 6),
                GridPos(1, 6),
                GridPos(1, 9),
                GridPos(7, 9),
                GridPos(7, 12)
            ),
            buildPads = listOf(
                GridPos(3, 1), GridPos(5, 1), GridPos(7, 1),
                GridPos(2, 2), GridPos(4, 2), GridPos(6, 2),
                GridPos(0, 4), GridPos(2, 4), GridPos(4, 4), GridPos(6, 4),
                GridPos(3, 5), GridPos(5, 5),
                GridPos(3, 7), GridPos(5, 7), GridPos(7, 7),
                GridPos(2, 8), GridPos(4, 8), GridPos(6, 8),
                GridPos(2, 10), GridPos(4, 10), GridPos(5, 10),
                GridPos(3, 11), GridPos(5, 11)
            )
        ),
        MapConfig(
            id = 1,
            name = "ÇİFT ÇEKİRDEK",
            subtitle = "Merkez Halka • Çift Geçişli Pusu",
            accentColor = Color.parseColor("#C84BFF"),
            totalWaves = 20,
            startGold = 210,
            startLives = 20,
            cols = 9,
            rows = 13,
            waypoints = listOf(
                GridPos(4, 0),
                GridPos(4, 2),
                GridPos(7, 2),
                GridPos(7, 7),
                GridPos(1, 7),
                GridPos(1, 4),
                GridPos(5, 4),
                GridPos(5, 10),
                GridPos(2, 10),
                GridPos(2, 12)
            ),
            buildPads = listOf(
                GridPos(2, 1), GridPos(6, 1),
                GridPos(1, 2), GridPos(2, 3), GridPos(6, 3),
                GridPos(3, 5), GridPos(4, 5), GridPos(6, 5),
                GridPos(2, 6), GridPos(4, 6), GridPos(6, 6),
                GridPos(0, 8), GridPos(2, 8), GridPos(4, 8), GridPos(7, 8),
                GridPos(3, 9), GridPos(6, 9),
                GridPos(4, 11), GridPos(6, 11), GridPos(0, 10)
            )
        ),
        MapConfig(
            id = 2,
            name = "LABİRENT PROTOKOLÜ",
            subtitle = "Dar Koridor • Uzman Taktik Savaşı",
            accentColor = Color.parseColor("#FF2A6D"),
            totalWaves = 25,
            startGold = 240,
            startLives = 18,
            cols = 9,
            rows = 13,
            waypoints = listOf(
                GridPos(0, 1),
                GridPos(7, 1),
                GridPos(7, 4),
                GridPos(2, 4),
                GridPos(2, 6),
                GridPos(7, 6),
                GridPos(7, 9),
                GridPos(1, 9),
                GridPos(1, 11),
                GridPos(7, 11)
            ),
            buildPads = listOf(
                GridPos(2, 2), GridPos(4, 2), GridPos(6, 2),
                GridPos(1, 3), GridPos(3, 3), GridPos(5, 3),
                GridPos(0, 5), GridPos(3, 5), GridPos(5, 5),
                GridPos(1, 7), GridPos(3, 7), GridPos(5, 7),
                GridPos(2, 8), GridPos(4, 8), GridPos(6, 8),
                GridPos(3, 10), GridPos(5, 10), GridPos(7, 10),
                GridPos(4, 12), GridPos(6, 12)
            )
        )
    )
}
