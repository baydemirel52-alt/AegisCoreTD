package com.aegiscore.td

import android.graphics.Color

enum class ScreenState {
    MAIN_MENU,
    CODEX,
    PLAYING,
    PAUSED,
    CARD_SELECT,
    VICTORY,
    DEFEAT
}

enum class TargetMode(val shortLabel: String) {
    FIRST("ÖN"),
    STRONG("GÜÇ"),
    CLOSE("YAKIN"),
    WEAK("ZAYIF");

    fun next(): TargetMode {
        val list = values()
        return list[(ordinal + 1) % list.size]
    }
}

enum class TowerType(
    val displayName: String,
    val roleDesc: String,
    val baseCost: Int,
    val color: Int,
    val accentColor: Int,
    val baseDamage: Float,
    val baseRangeCells: Float,
    val baseFireRate: Float, // shots per second
    val splashCells: Float = 0f,
    val slowFactor: Float = 0f,
    val slowDuration: Float = 0f,
    val chainCount: Int = 0,
    val armorPierce: Float = 0f
) {
    PULSE(
        displayName = "DARBE",
        roleDesc = "Hızlı seri atış, dengeli savunma",
        baseCost = 50,
        color = Color.parseColor("#00F0FF"),
        accentColor = Color.parseColor("#80FAFF"),
        baseDamage = 18f,
        baseRangeCells = 2.65f,
        baseFireRate = 2.6f
    ),
    MORTAR(
        displayName = "TOPÇU",
        roleDesc = "Geniş alan hasarı, sürü kırıcı",
        baseCost = 90,
        color = Color.parseColor("#FF6B00"),
        accentColor = Color.parseColor("#FFC168"),
        baseDamage = 44f,
        baseRangeCells = 3.05f,
        baseFireRate = 0.72f,
        splashCells = 1.25f,
        armorPierce = 0.35f
    ),
    CRYO(
        displayName = "BUZUL",
        roleDesc = "Yavaşlatır ve kırılganlık verir",
        baseCost = 75,
        color = Color.parseColor("#5CE1FF"),
        accentColor = Color.parseColor("#D8FAFF"),
        baseDamage = 13f,
        baseRangeCells = 2.45f,
        baseFireRate = 1.35f,
        splashCells = 0.85f,
        slowFactor = 0.38f,
        slowDuration = 2.4f
    ),
    TESLA(
        displayName = "TESLA",
        roleDesc = "Zırh delici zincirleme yıldırım",
        baseCost = 115,
        color = Color.parseColor("#C84BFF"),
        accentColor = Color.parseColor("#F0B8FF"),
        baseDamage = 29f,
        baseRangeCells = 2.75f,
        baseFireRate = 1.25f,
        chainCount = 3,
        armorPierce = 1.0f
    ),
    RAILGUN(
        displayName = "KESKİN",
        roleDesc = "Uzun menzil, dev boss avcısı",
        baseCost = 130,
        color = Color.parseColor("#FF2A6D"),
        accentColor = Color.parseColor("#FF99BA"),
        baseDamage = 118f,
        baseRangeCells = 4.6f,
        baseFireRate = 0.56f,
        armorPierce = 0.90f
    )
}

enum class EnemyType(
    val displayName: String,
    val desc: String,
    val color: Int,
    val baseHp: Float,
    val baseSpeed: Float, // cells per second
    val reward: Int,
    val armor: Float = 0f, // 0..0.7
    val shieldRatio: Float = 0f,
    val radiusScale: Float = 0.28f,
    val livesCost: Int = 1,
    val isBoss: Boolean = false
) {
    SCOUT(
        displayName = "İZCİ",
        desc = "Çok hızlı sürü birimi",
        color = Color.parseColor("#FFE600"),
        baseHp = 44f,
        baseSpeed = 2.05f,
        reward = 7,
        radiusScale = 0.22f
    ),
    TROOPER(
        displayName = "PİYADE",
        desc = "Standart siber birim",
        color = Color.parseColor("#FF4D6D"),
        baseHp = 88f,
        baseSpeed = 1.28f,
        reward = 10,
        radiusScale = 0.27f
    ),
    TANK(
        displayName = "ZIRHLI",
        desc = "%40 zırhlı ağır birim",
        color = Color.parseColor("#FF8800"),
        baseHp = 235f,
        baseSpeed = 0.78f,
        reward = 19,
        armor = 0.40f,
        radiusScale = 0.34f,
        livesCost = 2
    ),
    SHIELDED(
        displayName = "KALKANLI",
        desc = "Yenilenen enerji kalkanı",
        color = Color.parseColor("#38B6FF"),
        baseHp = 125f,
        baseSpeed = 1.15f,
        reward = 17,
        shieldRatio = 0.75f,
        radiusScale = 0.30f
    ),
    SPLITTER(
        displayName = "BÖLÜNEN",
        desc = "Ölünce 2 hızlı dron doğurur",
        color = Color.parseColor("#B5FF00"),
        baseHp = 135f,
        baseSpeed = 1.12f,
        reward = 16,
        radiusScale = 0.31f
    ),
    MEDIC(
        displayName = "ŞİFACI",
        desc = "Yakındaki dostları iyileştirir",
        color = Color.parseColor("#00FF88"),
        baseHp = 155f,
        baseSpeed = 1.05f,
        reward = 22,
        radiusScale = 0.30f
    ),
    MINI_DRONE(
        displayName = "MİNİ DRON",
        desc = "Bölünenden çıkan hızlı parça",
        color = Color.parseColor("#D4FF5E"),
        baseHp = 38f,
        baseSpeed = 2.15f,
        reward = 4,
        radiusScale = 0.18f
    ),
    BOSS(
        displayName = "OMEGA TİTAN",
        desc = "EMP atan dev zırhlı çekirdek",
        color = Color.parseColor("#FF0055"),
        baseHp = 1650f,
        baseSpeed = 0.56f,
        reward = 135,
        armor = 0.28f,
        shieldRatio = 0.45f,
        radiusScale = 0.48f,
        livesCost = 6,
        isBoss = true
    )
}

enum class CardRarity(val label: String, val borderColor: Int, val bgColor: Int) {
    COMMON("STANDART", Color.parseColor("#38BDF8"), Color.parseColor("#0D1D33")),
    RARE("NADİR", Color.parseColor("#C084FC"), Color.parseColor("#1D1233")),
    EPIC("EFSANEVİ", Color.parseColor("#FBBF24"), Color.parseColor("#2B1F0A"))
}

enum class PerkId(
    val title: String,
    val description: String,
    val rarity: CardRarity,
    val accentColor: Int
) {
    OVERCLOCK(
        "AŞIRI YÜK",
        "Tüm kulelerin saldırı hızı +%16 artar.",
        CardRarity.COMMON,
        Color.parseColor("#00F0FF")
    ),
    CRIT_CORE(
        "KRİTİK ÇEKİRDEK",
        "Tüm kuleler +%15 kritik şansı kazanır (2x hasar).",
        CardRarity.RARE,
        Color.parseColor("#FF2A6D")
    ),
    WIDE_BLAST(
        "GENİŞ PATLAMA",
        "Topçu patlama alanı +%35, hasarı +%18 artar.",
        CardRarity.RARE,
        Color.parseColor("#FF6B00")
    ),
    ABSOLUTE_ZERO(
        "MUTLAK SIFIR",
        "Buzul yavaşlatması güçlenir; donanlar +%25 hasar alır.",
        CardRarity.RARE,
        Color.parseColor("#5CE1FF")
    ),
    HIGH_VOLTAGE(
        "YÜKSEK VOLTAJ",
        "Tesla +2 ek hedefe sıçrar ve +%20 hasar verir.",
        CardRarity.EPIC,
        Color.parseColor("#C84BFF")
    ),
    WAR_BOUNTY(
        "SAVAŞ GANİMETİ",
        "Ölen düşmanlardan +%25 daha fazla altın düşer.",
        CardRarity.COMMON,
        Color.parseColor("#FACC15")
    ),
    CORE_REPAIR(
        "ACİL ONARIM",
        "Üs canı +5 yenilenir ve anında +80 altın kazanırsın.",
        CardRarity.COMMON,
        Color.parseColor("#00FF88")
    ),
    DISCOUNT_PROTOCOL(
        "İNDİRİM PROTOKOLÜ",
        "Kule kurulum ve yükseltmeleri %15 ucuzlar.",
        CardRarity.RARE,
        Color.parseColor("#34D399")
    ),
    THERMAL_ROUNDS(
        "TERMAL MERMİ",
        "Darbe kuleleri düşmanı 3 sn yakar (+hasar).",
        CardRarity.RARE,
        Color.parseColor("#FB923C")
    ),
    RAPID_CAPACITOR(
        "HIZLI ŞARJ",
        "Meteor ve EMP bekleme süreleri %25 kısalır.",
        CardRarity.COMMON,
        Color.parseColor("#60A5FA")
    ),
    ARMOR_BREAKER(
        "ZIRH DELİCİ",
        "Tüm kuleler düşman zırhının %50'sini yoksayar.",
        CardRarity.EPIC,
        Color.parseColor("#F43F5E")
    ),
    ORBITAL_FURY(
        "YÖRÜNGE GÜCÜ",
        "Meteor ve EMP hasarı +%65 artar, anında hazır olur.",
        CardRarity.EPIC,
        Color.parseColor("#FBBF24")
    )
}

data class GridPos(val col: Int, val row: Int)

data class MapConfig(
    val id: Int,
    val name: String,
    val subtitle: String,
    val accentColor: Int,
    val totalWaves: Int,
    val startGold: Int,
    val startLives: Int,
    val cols: Int,
    val rows: Int,
    val waypoints: List<GridPos>,
    val buildPads: List<GridPos>
)

data class PerkModifiers(
    var fireRateMult: Float = 1f,
    var critChance: Float = 0.05f,
    var mortarSplashMult: Float = 1f,
    var mortarDamageMult: Float = 1f,
    var cryoBrittleBonus: Float = 0f,
    var cryoSlowBonus: Float = 0f,
    var teslaBonusChains: Int = 0,
    var teslaDamageMult: Float = 1f,
    var goldMult: Float = 1f,
    var costMult: Float = 1f,
    var pulseBurnDps: Float = 0f,
    var abilityCooldownMult: Float = 1f,
    var globalArmorPierce: Float = 0f,
    var abilityDamageMult: Float = 1f,
    val acquiredPerks: MutableList<PerkId> = mutableListOf()
)

class Tower(
    val id: Int,
    val type: TowerType,
    val col: Int,
    val row: Int,
    var level: Int = 1,
    var targetMode: TargetMode = TargetMode.FIRST,
    var totalInvested: Int = type.baseCost
) {
    var angle: Float = -1.5708f
    var cooldown: Float = 0f
    var recoil: Float = 0f
    var stunTimer: Float = 0f
    var totalDamageDealt: Float = 0f
    var kills: Int = 0
    var buildAnim: Float = 0f

    fun damage(mods: PerkModifiers): Float {
        val levelMult = when (level) {
            1 -> 1f
            2 -> 1.62f
            else -> 2.55f
        }
        var d = type.baseDamage * levelMult
        if (type == TowerType.MORTAR) d *= mods.mortarDamageMult
        if (type == TowerType.TESLA) d *= mods.teslaDamageMult
        return d
    }

    fun rangeCells(): Float {
        return type.baseRangeCells + (level - 1) * 0.32f
    }

    fun fireRate(mods: PerkModifiers): Float {
        val levelMult = 1f + (level - 1) * 0.16f
        return type.baseFireRate * levelMult * mods.fireRateMult
    }

    fun splashCells(mods: PerkModifiers): Float {
        if (type.splashCells <= 0f) return 0f
        val lvBonus = 1f + (level - 1) * 0.15f
        return if (type == TowerType.MORTAR) {
            type.splashCells * lvBonus * mods.mortarSplashMult
        } else {
            type.splashCells * lvBonus
        }
    }

    fun chainCount(mods: PerkModifiers): Int {
        if (type.chainCount <= 0) return 0
        return type.chainCount + (level - 1) * 2 + mods.teslaBonusChains
    }

    fun upgradeCost(mods: PerkModifiers): Int {
        if (level >= 3) return 0
        val raw = if (level == 1) (type.baseCost * 0.85f) else (type.baseCost * 1.45f)
        return (raw * mods.costMult).toInt().coerceAtLeast(15)
    }

    fun sellValue(): Int {
        return (totalInvested * 0.75f).toInt().coerceAtLeast(10)
    }
}

class Enemy(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var maxHp: Float,
    var maxShield: Float,
    var speed: Float,
    var reward: Int
) {
    var hp: Float = maxHp
    var shield: Float = maxShield
    var waypointIndex: Int = 1
    var distanceTraveled: Float = 0f
    var angle: Float = 0f
    var slowTimer: Float = 0f
    var slowAmount: Float = 0f
    var freezeTimer: Float = 0f
    var burnTimer: Float = 0f
    var burnDps: Float = 0f
    var hitFlash: Float = 0f
    var shieldRegenDelay: Float = 0f
    var medicTimer: Float = 2.6f
    var bossEmpTimer: Float = 7.5f
    var alive: Boolean = true
    var reachedCore: Boolean = false
    var visualPhase: Float = (id * 0.73f)
}

class Projectile(
    val sourceTower: Tower,
    val type: TowerType,
    var x: Float,
    var y: Float,
    val targetEnemy: Enemy?,
    var targetX: Float,
    var targetY: Float,
    val speed: Float,
    val damage: Float,
    val isCrit: Boolean,
    val splashRadiusPx: Float,
    val color: Int
) {
    var prevX: Float = x
    var prevY: Float = y
    var alive: Boolean = true
}

class BeamEffect(
    val points: List<Pair<Float, Float>>,
    val color: Int,
    val width: Float,
    var life: Float,
    val maxLife: Float,
    val jagged: Boolean = false
)

class ShockwaveEffect(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val color: Int,
    var life: Float,
    val maxLife: Float,
    val filled: Boolean = false
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    val color: Int,
    var life: Float,
    val maxLife: Float,
    val drag: Float = 0.94f
)

class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Int,
    val scale: Float,
    var life: Float,
    val maxLife: Float
)

data class SpawnEntry(
    val enemyType: EnemyType,
    val delayAfterPrev: Float,
    val hpMult: Float,
    val speedMult: Float
)

data class MapProgress(
    val unlocked: Boolean,
    val bestWave: Int,
    val bestStars: Int
)
