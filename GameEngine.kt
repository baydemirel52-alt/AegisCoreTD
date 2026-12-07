package com.aegiscore.td

import android.graphics.Color
import android.graphics.RectF
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    val storage: GameStorage,
    val sound: SoundEngine,
    val haptics: Haptics
) {
    // Viewport metrics
    var screenW: Float = 1080f
        private set
    var screenH: Float = 2200f
        private set

    var topSafe: Float = 60f
        private set
    var topHudHeight: Float = 240f
        private set
    var bottomHudHeight: Float = 300f
        private set
    var boardLeft: Float = 30f
        private set
    var boardTop: Float = 260f
        private set
    var cellSize: Float = 110f
        private set

    // High-level state
    var screenState: ScreenState = ScreenState.MAIN_MENU
    var selectedMenuMapId: Int = 0
    var codexTabTowers: Boolean = true

    // Active match state
    var currentMap: MapConfig = MapDefinitions.maps[0]
    var gold: Int = 185
    var lives: Int = 20
    var maxLives: Int = 20
    var score: Int = 0
    var wave: Int = 0
    var endlessMode: Boolean = false
    var gameSpeed: Int = 1 // 1, 2, 3
    var autoWave: Boolean = false
    var totalKills: Int = 0
    var totalGoldSpent: Int = 0
    var totalGoldEarned: Int = 0

    // Wave management
    var waveActive: Boolean = false
    var wavePrepTimer: Float = 0f
    private val spawnQueue = ArrayDeque<SpawnEntry>()
    private var spawnTimer: Float = 0f

    // Perks
    var mods: PerkModifiers = PerkModifiers()
    val offeredCards = mutableListOf<PerkId>()

    // Active abilities
    val meteorBaseCd: Float = 26f
    val empBaseCd: Float = 36f
    var meteorCd: Float = 0f
    var empCd: Float = 0f
    var meteorAiming: Boolean = false

    // Selection state
    var selectedPad: GridPos? = null
    var previewTowerType: TowerType? = null
    var selectedTower: Tower? = null

    // Entities
    val towers = mutableListOf<Tower>()
    val enemies = mutableListOf<Enemy>()
    val projectiles = mutableListOf<Projectile>()
    val beams = mutableListOf<BeamEffect>()
    val shockwaves = mutableListOf<ShockwaveEffect>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()

    // Visual & feedback timers
    var globalTime: Float = 0f
    var shakeTimer: Float = 0f
    var shakeIntensity: Float = 0f
    var bannerText: String = ""
    var bannerColor: Int = Color.parseColor("#00F0FF")
    var bannerTimer: Float = 0f
    var goldFlashTimer: Float = 0f
    var coreHitFlash: Float = 0f

    // Precomputed path segments
    val pathPointsPx = mutableListOf<Pair<Float, Float>>()
    val pathCells = HashSet<GridPos>()

    // Ambient menu particles
    val bgStars = mutableListOf<Particle>()

    // UI Hitboxes (populated in recomputeLayout)
    val rectMenuPlay = RectF()
    val rectMenuCodex = RectF()
    val rectMenuSound = RectF()
    val rectMenuHaptics = RectF()
    val rectMenuMapCards = List(3) { RectF() }

    val rectCodexBack = RectF()
    val rectCodexTabTowers = RectF()
    val rectCodexTabEnemies = RectF()

    val rectHudPause = RectF()
    val rectHudSpeed = RectF()
    val rectHudAuto = RectF()

    val rectBtnMeteor = RectF()
    val rectBtnEmp = RectF()
    val rectBtnNextWave = RectF()

    val rectBuildCards = List(TowerType.values().size) { RectF() }
    val rectInspectorUpgrade = RectF()
    val rectInspectorTarget = RectF()
    val rectInspectorSell = RectF()

    val rectCardChoices = List(3) { RectF() }

    val rectModalBtn1 = RectF()
    val rectModalBtn2 = RectF()
    val rectModalBtn3 = RectF()

    // Thread-safe touch queue
    private data class TapEvent(val x: Float, val y: Float)
    private val tapQueue = ConcurrentLinkedQueue<TapEvent>()

    private var nextEntityId: Int = 1

    init {
        sound.enabled = storage.soundEnabled
        haptics.enabled = storage.hapticsEnabled
        initMenuStars()
        recomputeLayout(1080f, 2200f)
    }

    private fun initMenuStars() {
        bgStars.clear()
        for (i in 0 until 45) {
            bgStars.add(
                Particle(
                    x = Random.nextFloat() * screenW,
                    y = Random.nextFloat() * screenH,
                    vx = (Random.nextFloat() - 0.5f) * 26f,
                    vy = -12f - Random.nextFloat() * 32f,
                    size = 1.8f + Random.nextFloat() * 3.2f,
                    color = if (i % 3 == 0) Color.parseColor("#C84BFF") else Color.parseColor("#00F0FF"),
                    life = 1f,
                    maxLife = 1f,
                    drag = 1f
                )
            )
        }
    }

    fun enqueueTap(x: Float, y: Float) {
        tapQueue.add(TapEvent(x, y))
    }

    fun resize(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        recomputeLayout(w, h)
        if (bgStars.isEmpty()) initMenuStars()
    }

    private fun recomputeLayout(w: Float, h: Float) {
        screenW = w
        screenH = h

        topSafe = (h * 0.036f).coerceAtLeast(36f)
        topHudHeight = topSafe + h * 0.088f
        bottomHudHeight = (h * 0.145f).coerceAtLeast(220f)

        val padX = w * 0.028f
        val availW = w - padX * 2f
        val availH = h - topHudHeight - bottomHudHeight - 16f

        cellSize = min(availW / currentMap.cols, availH / currentMap.rows)
        val boardW = cellSize * currentMap.cols
        val boardH = cellSize * currentMap.rows
        boardLeft = (w - boardW) * 0.5f
        boardTop = topHudHeight + (availH - boardH) * 0.5f + 8f

        rebuildPathGeometry()
        layoutUiRects()
    }

    private fun rebuildPathGeometry() {
        pathPointsPx.clear()
        pathCells.clear()
        for (wp in currentMap.waypoints) {
            pathPointsPx.add(cellCenterX(wp.col) to cellCenterY(wp.row))
        }
        for (i in 0 until currentMap.waypoints.size - 1) {
            val a = currentMap.waypoints[i]
            val b = currentMap.waypoints[i + 1]
            val cMin = min(a.col, b.col)
            val cMax = max(a.col, b.col)
            val rMin = min(a.row, b.row)
            val rMax = max(a.row, b.row)
            for (c in cMin..cMax) {
                for (r in rMin..rMax) {
                    pathCells.add(GridPos(c, r))
                }
            }
        }
    }

    private fun layoutUiRects() {
        val w = screenW
        val h = screenH
        val margin = w * 0.055f

        // --- MAIN MENU ---
        val cardTopStart = h * 0.31f
        val cardH = h * 0.118f
        val cardGap = h * 0.018f
        for (i in 0 until 3) {
            val top = cardTopStart + i * (cardH + cardGap)
            rectMenuMapCards[i].set(margin, top, w - margin, top + cardH)
        }

        val playTop = cardTopStart + 3 * (cardH + cardGap) + h * 0.025f
        val playH = h * 0.075f
        rectMenuPlay.set(margin, playTop, w - margin, playTop + playH)

        val row2Top = playTop + playH + h * 0.02f
        val row2H = h * 0.058f
        val smallGap = w * 0.025f
        val codexW = (w - margin * 2f - smallGap * 2f) * 0.46f
        val toggleW = (w - margin * 2f - smallGap * 2f - codexW) * 0.5f
        rectMenuCodex.set(margin, row2Top, margin + codexW, row2Top + row2H)
        rectMenuSound.set(rectMenuCodex.right + smallGap, row2Top, rectMenuCodex.right + smallGap + toggleW, row2Top + row2H)
        rectMenuHaptics.set(rectMenuSound.right + smallGap, row2Top, w - margin, row2Top + row2H)

        // --- CODEX ---
        val codexHeaderY = topSafe + h * 0.02f
        rectCodexBack.set(margin, codexHeaderY, margin + w * 0.24f, codexHeaderY + h * 0.048f)
        val tabY = codexHeaderY + h * 0.068f
        val tabW = (w - margin * 2f - w * 0.03f) * 0.5f
        rectCodexTabTowers.set(margin, tabY, margin + tabW, tabY + h * 0.05f)
        rectCodexTabEnemies.set(margin + tabW + w * 0.03f, tabY, w - margin, tabY + h * 0.05f)

        // --- TOP HUD BUTTONS ---
        val hudBtnSize = (h * 0.044f).coerceIn(58f, 110f)
        val hudBtnY = topSafe + (topHudHeight - topSafe - hudBtnSize) * 0.5f
        val hudGap = w * 0.018f
        rectHudPause.set(w - w * 0.03f - hudBtnSize, hudBtnY, w - w * 0.03f, hudBtnY + hudBtnSize)
        rectHudSpeed.set(rectHudPause.left - hudGap - hudBtnSize * 1.12f, hudBtnY, rectHudPause.left - hudGap, hudBtnY + hudBtnSize)
        rectHudAuto.set(rectHudSpeed.left - hudGap - hudBtnSize * 1.18f, hudBtnY, rectHudSpeed.left - hudGap, hudBtnY + hudBtnSize)

        // --- BOTTOM HUD (Default: Abilities + Next Wave) ---
        val bTop = h - bottomHudHeight + 14f
        val bBot = h - (h * 0.024f).coerceAtLeast(24f)
        val bMargin = w * 0.035f
        val bGap = w * 0.025f
        val bUsableW = w - bMargin * 2f - bGap * 2f
        val abilW = bUsableW * 0.30f
        val waveW = bUsableW * 0.40f
        rectBtnMeteor.set(bMargin, bTop, bMargin + abilW, bBot)
        rectBtnEmp.set(rectBtnMeteor.right + bGap, bTop, rectBtnMeteor.right + bGap + abilW, bBot)
        rectBtnNextWave.set(rectBtnEmp.right + bGap, bTop, w - bMargin, bBot)

        // --- BOTTOM BUILD DOCK (5 Tower cards) ---
        val tGap = w * 0.014f
        val tMargin = w * 0.022f
        val tCardW = (w - tMargin * 2f - tGap * 4f) / 5f
        for (i in 0 until 5) {
            val l = tMargin + i * (tCardW + tGap)
            rectBuildCards[i].set(l, bTop, l + tCardW, bBot)
        }

        // --- BOTTOM TOWER INSPECTOR (Upgrade / Target / Sell) ---
        val insTop = bTop + (bBot - bTop) * 0.34f
        val insGap = w * 0.022f
        val insW = (w - bMargin * 2f - insGap * 2f)
        val upgW = insW * 0.42f
        val tgtW = insW * 0.31f
        val sellW = insW * 0.27f
        rectInspectorUpgrade.set(bMargin, insTop, bMargin + upgW, bBot)
        rectInspectorTarget.set(rectInspectorUpgrade.right + insGap, insTop, rectInspectorUpgrade.right + insGap + tgtW, bBot)
        rectInspectorSell.set(rectInspectorTarget.right + insGap, insTop, w - bMargin, bBot)

        // --- ROGUELIKE CARD SELECT (3 Stacked Horizontal Cards) ---
        val rcMargin = w * 0.06f
        val rcStartY = h * 0.24f
        val rcH = h * 0.165f
        val rcGap = h * 0.026f
        for (i in 0 until 3) {
            val top = rcStartY + i * (rcH + rcGap)
            rectCardChoices[i].set(rcMargin, top, w - rcMargin, top + rcH)
        }

        // --- MODAL BUTTONS (Pause / Victory / Defeat) ---
        val mMargin = w * 0.14f
        val mBtnH = h * 0.062f
        val mGap = h * 0.018f
        val mStartY = h * 0.56f
        rectModalBtn1.set(mMargin, mStartY, w - mMargin, mStartY + mBtnH)
        rectModalBtn2.set(mMargin, mStartY + (mBtnH + mGap), w - mMargin, mStartY + mBtnH * 2f + mGap)
        rectModalBtn3.set(mMargin, mStartY + (mBtnH + mGap) * 2f, w - mMargin, mStartY + mBtnH * 3f + mGap * 2f)
    }

    fun cellCenterX(col: Int): Float = boardLeft + (col + 0.5f) * cellSize
    fun cellCenterY(row: Int): Float = boardTop + (row + 0.5f) * cellSize

    fun startNewMatch(mapId: Int) {
        currentMap = MapDefinitions.maps[mapId.coerceIn(0, MapDefinitions.maps.lastIndex)]
        recomputeLayout(screenW, screenH)

        gold = currentMap.startGold
        lives = currentMap.startLives
        maxLives = currentMap.startLives
        score = 0
        wave = 0
        endlessMode = false
        gameSpeed = 1
        totalKills = 0
        totalGoldSpent = 0
        totalGoldEarned = 0

        waveActive = false
        wavePrepTimer = 6.0f
        spawnQueue.clear()
        spawnTimer = 0f

        mods = PerkModifiers()
        offeredCards.clear()

        meteorCd = 0f
        empCd = 0f
        meteorAiming = false
        selectedPad = null
        previewTowerType = null
        selectedTower = null

        towers.clear()
        enemies.clear()
        projectiles.clear()
        beams.clear()
        shockwaves.clear()
        particles.clear()
        floatingTexts.clear()

        shakeTimer = 0f
        shakeIntensity = 0f
        coreHitFlash = 0f
        showBanner("GÖREV: ${currentMap.name}", currentMap.accentColor, 2.5f)
        screenState = ScreenState.PLAYING
        sound.play(SfxType.BUILD)
        haptics.confirm()
    }

    fun getBuildCost(type: TowerType): Int {
        return (type.baseCost * mods.costMult).toInt().coerceAtLeast(20)
    }

    fun getMvpTower(): Tower? {
        return towers.maxByOrNull { it.totalDamageDealt }
    }

    fun currentBoss(): Enemy? {
        return enemies.firstOrNull { it.alive && it.type.isBoss }
    }

    fun showBanner(text: String, color: Int, duration: Float = 2.2f) {
        bannerText = text
        bannerColor = color
        bannerTimer = duration
    }

    fun triggerShake(intensity: Float, duration: Float) {
        if (intensity >= shakeIntensity || shakeTimer <= 0f) {
            shakeIntensity = intensity
            shakeTimer = duration
        }
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        globalTime += dt

        // Process queued UI taps on render thread (zero concurrency issues)
        while (true) {
            val tap = tapQueue.poll() ?: break
            handleTap(tap.x, tap.y)
        }

        // Update background stars on Menu/Codex
        if (screenState == ScreenState.MAIN_MENU || screenState == ScreenState.CODEX) {
            for (s in bgStars) {
                s.x += s.vx * dt
                s.y += s.vy * dt
                if (s.y < -10f) {
                    s.y = screenH + 10f
                    s.x = Random.nextFloat() * screenW
                }
                if (s.x < -10f) s.x = screenW + 10f
                if (s.x > screenW + 10f) s.x = -10f
            }
            return
        }

        if (screenState != ScreenState.PLAYING) {
            // Still gently animate particles/banners when paused/card select if needed
            if (bannerTimer > 0f) bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
            return
        }

        // Gameplay simulation step (supports 1x, 2x, 3x with sub-steps for accuracy)
        val subSteps = gameSpeed.coerceIn(1, 3)
        val stepDt = dt
        for (step in 0 until subSteps) {
            if (screenState != ScreenState.PLAYING) break
            simulateStep(stepDt)
        }
    }

    private fun simulateStep(dt: Float) {
        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (bannerTimer > 0f) bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
        if (goldFlashTimer > 0f) goldFlashTimer = (goldFlashTimer - dt).coerceAtLeast(0f)
        if (coreHitFlash > 0f) coreHitFlash = (coreHitFlash - dt).coerceAtLeast(0f)

        if (meteorCd > 0f) meteorCd = (meteorCd - dt).coerceAtLeast(0f)
        if (empCd > 0f) empCd = (empCd - dt).coerceAtLeast(0f)

        // Wave progression
        if (!waveActive) {
            if (wavePrepTimer > 0f) {
                wavePrepTimer = (wavePrepTimer - dt).coerceAtLeast(0f)
                if (wavePrepTimer <= 0f && autoWave) {
                    launchNextWave(earlyBonus = false)
                }
            } else if (autoWave) {
                launchNextWave(earlyBonus = false)
            }
        } else {
            // Spawning
            if (spawnQueue.isNotEmpty()) {
                spawnTimer -= dt
                while (spawnQueue.isNotEmpty() && spawnTimer <= 0f) {
                    val entry = spawnQueue.removeFirst()
                    spawnEnemy(entry)
                    spawnTimer += if (spawnQueue.isNotEmpty()) spawnQueue.first().delayAfterPrev else 0f
                }
            } else if (enemies.isEmpty()) {
                onWaveCleared()
            }
        }

        updateEnemies(dt)
        updateTowers(dt)
        updateProjectiles(dt)
        updateVisualEffects(dt)
    }

    private fun launchNextWave(earlyBonus: Boolean) {
        if (waveActive) return
        val bonusGold = if (earlyBonus && wave > 0 && wavePrepTimer > 0.5f) {
            (wavePrepTimer * 3.5f).roundToInt().coerceIn(5, 35)
        } else if (autoWave && wave > 0) {
            10
        } else {
            0
        }

        if (bonusGold > 0) {
            addGold(bonusGold)
            val startPt = pathPointsPx.firstOrNull()
            if (startPt != null) {
                spawnFloatingText(startPt.first, startPt.second + 20f, "+${bonusGold}g ERKEN!", Color.parseColor("#FACC15"), 1.15f)
            }
        }

        wave++
        waveActive = true
        val generated = WaveGenerator.generateWave(wave, currentMap.id)
        spawnQueue.clear()
        spawnQueue.addAll(generated)
        spawnTimer = generated.firstOrNull()?.delayAfterPrev ?: 0.3f

        val preview = WaveGenerator.wavePreviewText(wave)
        val isBossWave = generated.any { it.enemyType.isBoss }
        if (isBossWave) {
            showBanner("DALGA $wave • $preview", Color.parseColor("#FF0055"), 3.2f)
            sound.play(SfxType.BOSS_HORN)
            haptics.heavy()
            triggerShake(12f, 0.45f)
        } else {
            showBanner("DALGA $wave • $preview", Color.parseColor("#00F0FF"), 2.4f)
            sound.play(SfxType.UI_CLICK)
        }
    }

    private fun onWaveCleared() {
        waveActive = false
        val clearBonus = 18 + wave * 4
        addGold(clearBonus)
        score += wave * 120

        storage.recordProgress(
            mapId = currentMap.id,
            waveReached = wave,
            starsEarned = 0,
            victory = false
        )

        // Check Victory (only when not already in endless mode)
        if (!endlessMode && wave >= currentMap.totalWaves) {
            val stars = when {
                lives >= maxLives -> 3
                lives >= (maxLives * 0.6f).toInt() -> 2
                else -> 1
            }
            storage.recordProgress(
                mapId = currentMap.id,
                waveReached = wave,
                starsEarned = stars,
                victory = true
            )
            selectedPad = null
            selectedTower = null
            meteorAiming = false
            screenState = ScreenState.VICTORY
            sound.play(SfxType.VICTORY)
            haptics.heavy()
            return
        }

        // Every 3 waves -> Roguelike Card Selection!
        if (wave % 3 == 0) {
            openCardSelection()
        } else {
            showBanner("DALGA $wave TEMİZLENDİ! +${clearBonus}g", Color.parseColor("#00FF88"), 2.2f)
        }

        wavePrepTimer = if (autoWave) 3.2f else 10.0f
    }

    private fun openCardSelection() {
        offeredCards.clear()
        val pool = PerkId.values().toMutableList()
        pool.shuffle()
        offeredCards.addAll(pool.take(3))
        selectedPad = null
        selectedTower = null
        meteorAiming = false
        screenState = ScreenState.CARD_SELECT
        sound.play(SfxType.UPGRADE)
        haptics.confirm()
    }

    private fun applyPerk(perk: PerkId) {
        mods.acquiredPerks.add(perk)
        when (perk) {
            PerkId.OVERCLOCK -> mods.fireRateMult += 0.16f
            PerkId.CRIT_CORE -> mods.critChance = (mods.critChance + 0.15f).coerceAtMost(0.75f)
            PerkId.WIDE_BLAST -> {
                mods.mortarSplashMult += 0.35f
                mods.mortarDamageMult += 0.18f
            }
            PerkId.ABSOLUTE_ZERO -> {
                mods.cryoSlowBonus += 0.14f
                mods.cryoBrittleBonus += 0.25f
            }
            PerkId.HIGH_VOLTAGE -> {
                mods.teslaBonusChains += 2
                mods.teslaDamageMult += 0.20f
            }
            PerkId.WAR_BOUNTY -> mods.goldMult += 0.25f
            PerkId.CORE_REPAIR -> {
                lives = (lives + 5).coerceAtMost(maxLives)
                addGold(80)
            }
            PerkId.DISCOUNT_PROTOCOL -> mods.costMult = (mods.costMult * 0.85f).coerceAtLeast(0.55f)
            PerkId.THERMAL_ROUNDS -> mods.pulseBurnDps += 14f
            PerkId.RAPID_CAPACITOR -> mods.abilityCooldownMult = (mods.abilityCooldownMult * 0.75f).coerceAtLeast(0.45f)
            PerkId.ARMOR_BREAKER -> mods.globalArmorPierce = (mods.globalArmorPierce + 0.50f).coerceAtMost(0.95f)
            PerkId.ORBITAL_FURY -> {
                mods.abilityDamageMult += 0.65f
                meteorCd = 0f
                empCd = 0f
            }
        }
        screenState = ScreenState.PLAYING
        showBanner("KART AKTİF: ${perk.title}", perk.accentColor, 2.5f)
        sound.play(SfxType.CARD_PICK)
        haptics.confirm()
    }

    private fun spawnEnemy(entry: SpawnEntry) {
        val start = pathPointsPx.firstOrNull() ?: return
        val type = entry.enemyType
        val maxHp = type.baseHp * entry.hpMult
        val maxShield = maxHp * type.shieldRatio
        val speedPx = type.baseSpeed * entry.speedMult * cellSize
        val e = Enemy(
            id = nextEntityId++,
            type = type,
            x = start.first,
            y = start.second,
            maxHp = maxHp,
            maxShield = maxShield,
            speed = speedPx,
            reward = type.reward
        )
        enemies.add(e)
    }

    private fun spawnMiniDrones(parent: Enemy) {
        val type = EnemyType.MINI_DRONE
        val hp = (parent.maxHp * 0.30f).coerceAtLeast(30f)
        val spd = type.baseSpeed * cellSize * 1.05f
        for (i in 0 until 2) {
            val offset = (i - 0.5f) * cellSize * 0.22f
            val child = Enemy(
                id = nextEntityId++,
                type = type,
                x = parent.x + offset,
                y = parent.y - offset * 0.5f,
                maxHp = hp,
                maxShield = 0f,
                speed = spd,
                reward = type.reward
            )
            child.waypointIndex = parent.waypointIndex
            child.distanceTraveled = parent.distanceTraveled - i * 8f
            enemies.add(child)
        }
    }

    private fun updateEnemies(dt: Float) {
        var i = enemies.size - 1
        while (i >= 0) {
            val e = enemies[i]
            if (!e.alive) {
                enemies.removeAt(i)
                i--
                continue
            }

            e.visualPhase += dt * 4.5f
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)

            // Shield regen
            if (e.maxShield > 0f) {
                if (e.shieldRegenDelay > 0f) {
                    e.shieldRegenDelay -= dt
                } else if (e.shield < e.maxShield) {
                    e.shield = (e.shield + e.maxShield * 0.12f * dt).coerceAtMost(e.maxShield)
                }
            }

            // Burn DoT
            if (e.burnTimer > 0f) {
                e.burnTimer -= dt
                applyDamage(e, e.burnDps * dt, armorPierce = 0.5f, source = null, isCrit = false, showNumber = false)
                if (Random.nextFloat() < dt * 8f) {
                    spawnParticle(e.x, e.y, Color.parseColor("#FF7A00"), 35f, 0.35f, 4f)
                }
                if (!e.alive) {
                    enemies.removeAt(i)
                    i--
                    continue
                }
            }

            // Medic heal pulse
            if (e.type == EnemyType.MEDIC) {
                e.medicTimer -= dt
                if (e.medicTimer <= 0f) {
                    e.medicTimer = 2.8f
                    val healRadius = cellSize * 1.7f
                    shockwaves.add(ShockwaveEffect(e.x, e.y, healRadius, Color.parseColor("#00FF88"), 0.45f, 0.45f, false))
                    for (ally in enemies) {
                        if (ally.alive && hypot(ally.x - e.x, ally.y - e.y) <= healRadius) {
                            val heal = ally.maxHp * 0.14f
                            ally.hp = (ally.hp + heal).coerceAtMost(ally.maxHp)
                        }
                    }
                }
            }

            // Boss EMP stun pulse
            if (e.type.isBoss) {
                e.bossEmpTimer -= dt
                if (e.bossEmpTimer <= 0f) {
                    e.bossEmpTimer = 8.0f
                    val empRad = cellSize * 2.4f
                    shockwaves.add(ShockwaveEffect(e.x, e.y, empRad, Color.parseColor("#FF0055"), 0.55f, 0.55f, true))
                    triggerShake(9f, 0.25f)
                    sound.play(SfxType.EMP)
                    for (t in towers) {
                        val tx = cellCenterX(t.col)
                        val ty = cellCenterY(t.row)
                        if (hypot(tx - e.x, ty - e.y) <= empRad) {
                            t.stunTimer = 1.6f
                            spawnFloatingText(tx, ty - cellSize * 0.4f, "EMP!", Color.parseColor("#FF0055"), 0.9f)
                        }
                    }
                }
            }

            // Status timers & movement
            if (e.slowTimer > 0f) e.slowTimer = (e.slowTimer - dt).coerceAtLeast(0f)
            val effectiveSpeed = if (e.freezeTimer > 0f) {
                e.freezeTimer = (e.freezeTimer - dt).coerceAtLeast(0f)
                0f
            } else {
                val slow = if (e.slowTimer > 0f) e.slowAmount else 0f
                e.speed * (1f - slow).coerceAtLeast(0.28f)
            }

            if (effectiveSpeed > 0f && e.waypointIndex < pathPointsPx.size) {
                val target = pathPointsPx[e.waypointIndex]
                val dx = target.first - e.x
                val dy = target.second - e.y
                val dist = hypot(dx, dy)
                val step = effectiveSpeed * dt
                if (dist <= step) {
                    e.x = target.first
                    e.y = target.second
                    e.distanceTraveled += dist
                    e.waypointIndex++
                    if (e.waypointIndex >= pathPointsPx.size) {
                        onEnemyReachedCore(e)
                        enemies.removeAt(i)
                        i--
                        continue
                    }
                } else if (dist > 0.001f) {
                    e.x += (dx / dist) * step
                    e.y += (dy / dist) * step
                    e.distanceTraveled += step
                    e.angle = atan2(dy, dx)
                }
            }
            i--
        }
    }

    private fun onEnemyReachedCore(e: Enemy) {
        e.alive = false
        e.reachedCore = true
        lives = (lives - e.type.livesCost).coerceAtLeast(0)
        coreHitFlash = 0.55f
        triggerShake(15f, 0.35f)
        sound.play(SfxType.CORE_HIT)
        haptics.damage()

        val endPt = pathPointsPx.lastOrNull()
        if (endPt != null) {
            shockwaves.add(ShockwaveEffect(endPt.first, endPt.second, cellSize * 1.8f, Color.parseColor("#FF2A6D"), 0.45f, 0.45f, true))
            spawnFloatingText(endPt.first, endPt.second - 24f, "-${e.type.livesCost} CAN!", Color.parseColor("#FF2A6D"), 1.3f)
        }

        if (lives <= 0) {
            storage.recordProgress(currentMap.id, wave, 0, false)
            selectedPad = null
            selectedTower = null
            meteorAiming = false
            screenState = ScreenState.DEFEAT
            sound.play(SfxType.DEFEAT)
        }
    }

    private fun updateTowers(dt: Float) {
        for (t in towers) {
            if (t.buildAnim < 1f) t.buildAnim = (t.buildAnim + dt * 4.2f).coerceAtMost(1f)
            if (t.recoil > 0f) t.recoil = (t.recoil - dt * 5.5f).coerceAtLeast(0f)
            if (t.stunTimer > 0f) {
                t.stunTimer = (t.stunTimer - dt).coerceAtLeast(0f)
                continue
            }
            if (t.cooldown > 0f) t.cooldown -= dt

            val tx = cellCenterX(t.col)
            val ty = cellCenterY(t.row)
            val rangePx = t.rangeCells() * cellSize
            val target = findTarget(t, tx, ty, rangePx) ?: continue

            val desiredAngle = atan2(target.y - ty, target.x - tx)
            t.angle = desiredAngle

            if (t.cooldown <= 0f) {
                fireTower(t, tx, ty, target)
                t.cooldown = 1f / t.fireRate(mods)
                t.recoil = 1f
            }
        }
    }

    private fun findTarget(tower: Tower, tx: Float, ty: Float, rangePx: Float): Enemy? {
        var best: Enemy? = null
        var bestMetric = Float.NEGATIVE_INFINITY
        for (e in enemies) {
            if (!e.alive) continue
            val d = hypot(e.x - tx, e.y - ty)
            if (d > rangePx) continue
            val metric = when (tower.targetMode) {
                TargetMode.FIRST -> e.distanceTraveled
                TargetMode.STRONG -> e.hp + e.shield
                TargetMode.CLOSE -> -d
                TargetMode.WEAK -> -(e.hp + e.shield)
            }
            if (metric > bestMetric) {
                bestMetric = metric
                best = e
            }
        }
        return best
    }

    private fun fireTower(t: Tower, tx: Float, ty: Float, target: Enemy) {
        val baseDmg = t.damage(mods)
        val isCrit = Random.nextFloat() < mods.critChance
        val finalDmg = if (isCrit) baseDmg * 2f else baseDmg

        val muzzleX = tx + cos(t.angle) * (cellSize * 0.34f)
        val muzzleY = ty + sin(t.angle) * (cellSize * 0.34f)

        when (t.type) {
            TowerType.PULSE -> {
                sound.play(SfxType.PULSE_SHOT)
                projectiles.add(
                    Projectile(
                        sourceTower = t,
                        type = t.type,
                        x = muzzleX,
                        y = muzzleY,
                        targetEnemy = target,
                        targetX = target.x,
                        targetY = target.y,
                        speed = cellSize * 11.5f,
                        damage = finalDmg,
                        isCrit = isCrit,
                        splashRadiusPx = 0f,
                        color = t.type.color
                    )
                )
                spawnParticle(muzzleX, muzzleY, t.type.accentColor, 65f, 0.14f, 4f)
            }

            TowerType.MORTAR -> {
                sound.play(SfxType.PULSE_SHOT)
                projectiles.add(
                    Projectile(
                        sourceTower = t,
                        type = t.type,
                        x = muzzleX,
                        y = muzzleY,
                        targetEnemy = target,
                        targetX = target.x,
                        targetY = target.y,
                        speed = cellSize * 6.8f,
                        damage = finalDmg,
                        isCrit = isCrit,
                        splashRadiusPx = t.splashCells(mods) * cellSize,
                        color = t.type.color
                    )
                )
                spawnParticle(muzzleX, muzzleY, Color.parseColor("#FFCC66"), 85f, 0.22f, 6f)
            }

            TowerType.CRYO -> {
                sound.play(SfxType.CRYO_PULSE)
                val splashPx = t.splashCells(mods) * cellSize
                beams.add(BeamEffect(listOf(tx to ty, target.x to target.y), t.type.color, 5.5f, 0.20f, 0.20f, false))
                shockwaves.add(ShockwaveEffect(target.x, target.y, splashPx, t.type.color, 0.30f, 0.30f, true))

                val slowStrength = (t.type.slowFactor + (t.level - 1) * 0.08f + mods.cryoSlowBonus).coerceAtMost(0.72f)
                val slowDur = t.type.slowDuration + (t.level - 1) * 0.45f
                for (e in enemies.toList()) {
                    if (!e.alive) continue
                    if (hypot(e.x - target.x, e.y - target.y) <= splashPx) {
                        e.slowAmount = max(e.slowAmount, slowStrength)
                        e.slowTimer = max(e.slowTimer, slowDur)
                        applyDamage(e, finalDmg, t.type.armorPierce, t, isCrit, showNumber = (e == target))
                    }
                }
            }

            TowerType.TESLA -> {
                sound.play(SfxType.TESLA_ZAP)
                val maxChains = t.chainCount(mods)
                val hitSet = HashSet<Int>()
                val pts = mutableListOf<Pair<Float, Float>>()
                pts.add(tx to ty)

                var cur: Enemy? = target
                var dmgFactor = 1f
                val jumpRange = cellSize * 2.15f

                for (c in 0 until maxChains) {
                    val e = cur ?: break
                    if (!e.alive) break
                    hitSet.add(e.id)
                    pts.add(e.x to e.y)
                    applyDamage(e, finalDmg * dmgFactor, t.type.armorPierce, t, isCrit && c == 0, showNumber = (c == 0 || isCrit))
                    for (p in 0 until 3) spawnParticle(e.x, e.y, t.type.accentColor, 110f, 0.22f, 3.5f)
                    dmgFactor *= 0.84f

                    // Find next closest unhit enemy
                    var nextEnemy: Enemy? = null
                    var minDist = jumpRange
                    for (cand in enemies) {
                        if (!cand.alive || hitSet.contains(cand.id)) continue
                        val d = hypot(cand.x - e.x, cand.y - e.y)
                        if (d < minDist) {
                            minDist = d
                            nextEnemy = cand
                        }
                    }
                    cur = nextEnemy
                }
                if (pts.size >= 2) {
                    beams.add(BeamEffect(pts, t.type.color, 6f, 0.22f, 0.22f, jagged = true))
                }
            }

            TowerType.RAILGUN -> {
                sound.play(SfxType.RAILGUN_SHOT)
                triggerShake(4.5f, 0.12f)
                beams.add(BeamEffect(listOf(muzzleX to muzzleY, target.x to target.y), t.type.color, 9.5f, 0.30f, 0.30f, false))
                shockwaves.add(ShockwaveEffect(target.x, target.y, cellSize * 0.55f, t.type.accentColor, 0.22f, 0.22f, false))
                applyDamage(target, finalDmg, t.type.armorPierce, t, isCrit, showNumber = true)
                for (p in 0 until 8) spawnParticle(target.x, target.y, t.type.color, 180f, 0.32f, 4.5f)
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        var i = projectiles.size - 1
        while (i >= 0) {
            val p = projectiles[i]
            if (!p.alive) {
                projectiles.removeAt(i)
                i--
                continue
            }
            p.prevX = p.x
            p.prevY = p.y

            if (p.targetEnemy != null && p.targetEnemy.alive) {
                p.targetX = p.targetEnemy.x
                p.targetY = p.targetEnemy.y
            }

            val dx = p.targetX - p.x
            val dy = p.targetY - p.y
            val dist = hypot(dx, dy)
            val step = p.speed * dt

            if (dist <= step || dist < 6f) {
                p.x = p.targetX
                p.y = p.targetY
                onProjectileHit(p)
                projectiles.removeAt(i)
            } else {
                p.x += (dx / dist) * step
                p.y += (dy / dist) * step
            }
            i--
        }
    }

    private fun onProjectileHit(p: Projectile) {
        p.alive = false
        if (p.splashRadiusPx > 0f) {
            // Mortar AoE blast
            sound.play(SfxType.MORTAR_BOOM)
            triggerShake(5.5f, 0.14f)
            shockwaves.add(ShockwaveEffect(p.x, p.y, p.splashRadiusPx, p.color, 0.32f, 0.32f, true))
            for (k in 0 until 12) {
                spawnParticle(p.x, p.y, if (k % 2 == 0) p.color else Color.parseColor("#FFE066"), 190f, 0.38f, 5.5f)
            }
            for (e in enemies.toList()) {
                if (!e.alive) continue
                val d = hypot(e.x - p.x, e.y - p.y)
                if (d <= p.splashRadiusPx) {
                    val falloff = (1f - (d / p.splashRadiusPx) * 0.35f).coerceAtLeast(0.65f)
                    applyDamage(e, p.damage * falloff, p.type.armorPierce, p.sourceTower, p.isCrit, showNumber = (d < p.splashRadiusPx * 0.55f))
                }
            }
        } else {
            val target = p.targetEnemy
            if (target != null && target.alive) {
                applyDamage(target, p.damage, p.type.armorPierce, p.sourceTower, p.isCrit, showNumber = p.isCrit)
                if (p.type == TowerType.PULSE && mods.pulseBurnDps > 0f) {
                    target.burnTimer = 3.0f
                    target.burnDps = max(target.burnDps, mods.pulseBurnDps)
                }
            }
            for (k in 0 until 4) {
                spawnParticle(p.x, p.y, p.color, 110f, 0.22f, 3.5f)
            }
        }
    }

    private fun applyDamage(
        e: Enemy,
        rawDamage: Float,
        armorPierce: Float,
        source: Tower?,
        isCrit: Boolean,
        showNumber: Boolean
    ) {
        if (!e.alive) return

        val effectivePierce = max(armorPierce, mods.globalArmorPierce).coerceIn(0f, 1f)
        val effectiveArmor = e.type.armor * (1f - effectivePierce)
        var dmg = rawDamage * (1f - effectiveArmor)

        // Cryo brittle bonus
        if (e.slowTimer > 0f || e.freezeTimer > 0f) {
            val brittle = mods.cryoBrittleBonus + if (source?.type == TowerType.CRYO && source.level >= 3) 0.20f else 0f
            dmg *= (1f + brittle)
        }

        dmg = dmg.coerceAtLeast(1f)
        e.hitFlash = 0.11f
        e.shieldRegenDelay = 3.5f

        var remaining = dmg
        if (e.shield > 0f) {
            val absorbed = min(e.shield, remaining)
            e.shield -= absorbed
            remaining -= absorbed
        }
        if (remaining > 0f) {
            e.hp -= remaining
        }

        if (source != null) { source.totalDamageDealt += dmg }

        if (showNumber) {
            val txt = if (isCrit) "${dmg.roundToInt()}!" else "${dmg.roundToInt()}"
            val col = if (isCrit) Color.parseColor("#FFE600") else Color.WHITE
            spawnFloatingText(
                e.x + (Random.nextFloat() - 0.5f) * 20f,
                e.y - cellSize * 0.28f,
                txt,
                col,
                if (isCrit) 1.25f else 0.85f
            )
        }

        if (e.hp <= 0f) {
            killEnemy(e, source)
        }
    }

    private fun killEnemy(e: Enemy, source: Tower?) {
        if (!e.alive) return
        e.alive = false
        if (source != null) { source.kills += 1 }
        totalKills++

        val earned = (e.reward * mods.goldMult).roundToInt().coerceAtLeast(1)
        addGold(earned)
        score += earned * 15

        sound.play(SfxType.ENEMY_KILL)
        spawnFloatingText(e.x, e.y - 12f, "+${earned}g", Color.parseColor("#FACC15"), 0.92f)

        val pCount = if (e.type.isBoss) 32 else 10
        for (k in 0 until pCount) {
            spawnParticle(e.x, e.y, e.type.color, if (e.type.isBoss) 320f else 170f, 0.45f, if (e.type.isBoss) 7f else 4.5f)
        }
        if (e.type.isBoss) {
            shockwaves.add(ShockwaveEffect(e.x, e.y, cellSize * 2.6f, Color.parseColor("#FF0055"), 0.6f, 0.6f, true))
            triggerShake(18f, 0.5f)
            haptics.heavy()
        }

        if (e.type == EnemyType.SPLITTER) {
            spawnMiniDrones(e)
        }
    }

    private fun addGold(amount: Int) {
        gold += amount
        totalGoldEarned += amount
        goldFlashTimer = 0.25f
    }

    private fun triggerMeteorAt(x: Float, y: Float) {
        meteorAiming = false
        meteorCd = meteorBaseCd * mods.abilityCooldownMult
        val blastRadius = cellSize * 2.25f
        val dmg = (240f + wave * 42f) * mods.abilityDamageMult

        beams.add(BeamEffect(listOf(x to topHudHeight, x to y), Color.parseColor("#FF6B00"), 26f, 0.42f, 0.42f, false))
        beams.add(BeamEffect(listOf(x to topHudHeight, x to y), Color.parseColor("#FFF2B2"), 10f, 0.36f, 0.36f, false))
        shockwaves.add(ShockwaveEffect(x, y, blastRadius, Color.parseColor("#FF5500"), 0.55f, 0.55f, true))
        shockwaves.add(ShockwaveEffect(x, y, blastRadius * 1.15f, Color.parseColor("#FFE066"), 0.45f, 0.45f, false))

        for (k in 0 until 28) {
            spawnParticle(x, y, if (k % 2 == 0) Color.parseColor("#FF5500") else Color.parseColor("#FFE600"), 310f, 0.55f, 7f)
        }

        triggerShake(18f, 0.42f)
        sound.play(SfxType.METEOR)
        haptics.heavy()

        for (e in enemies.toList()) {
            if (!e.alive) continue
            if (hypot(e.x - x, e.y - y) <= blastRadius) {
                e.burnTimer = 4.0f
                e.burnDps = max(e.burnDps, 28f * mods.abilityDamageMult)
                applyDamage(e, dmg, armorPierce = 0.85f, source = null, isCrit = true, showNumber = true)
            }
        }
    }

    private fun triggerCryoEmp() {
        empCd = empBaseCd * mods.abilityCooldownMult
        val origin = pathPointsPx.lastOrNull() ?: (screenW * 0.5f to screenH * 0.5f)
        shockwaves.add(ShockwaveEffect(origin.first, origin.second, max(screenW, screenH), Color.parseColor("#00F0FF"), 0.75f, 0.75f, false))
        shockwaves.add(ShockwaveEffect(origin.first, origin.second, max(screenW, screenH) * 0.85f, Color.parseColor("#A5F3FC"), 0.60f, 0.60f, true))

        triggerShake(12f, 0.32f)
        sound.play(SfxType.EMP)
        haptics.heavy()
        showBanner("EMP AKTİF: TÜM DÜŞMANLAR DONDU!", Color.parseColor("#5CE1FF"), 2.0f)

        val empDmg = (55f + wave * 12f) * mods.abilityDamageMult
        for (e in enemies.toList()) {
            if (!e.alive) continue
            e.shield = 0f
            e.freezeTimer = max(e.freezeTimer, if (e.type.isBoss) 2.4f else 4.4f)
            applyDamage(e, empDmg, armorPierce = 1.0f, source = null, isCrit = false, showNumber = false)
            for (k in 0 until 4) {
                spawnParticle(e.x, e.y, Color.parseColor("#7DF9FF"), 90f, 0.4f, 4f)
            }
        }
    }

    private fun updateVisualEffects(dt: Float) {
        var i = beams.size - 1
        while (i >= 0) {
            beams[i].life -= dt
            if (beams[i].life <= 0f) beams.removeAt(i)
            i--
        }

        i = shockwaves.size - 1
        while (i >= 0) {
            shockwaves[i].life -= dt
            if (shockwaves[i].life <= 0f) shockwaves.removeAt(i)
            i--
        }

        i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life -= dt
            if (p.life <= 0f) {
                particles.removeAt(i)
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= p.drag
                p.vy *= p.drag
            }
            i--
        }

        i = floatingTexts.size - 1
        while (i >= 0) {
            val ft = floatingTexts[i]
            ft.life -= dt
            if (ft.life <= 0f) {
                floatingTexts.removeAt(i)
            } else {
                ft.y -= 48f * dt
            }
            i--
        }
    }

    private fun spawnParticle(x: Float, y: Float, color: Int, maxSpeed: Float, life: Float, size: Float) {
        if (particles.size > 260) return
        val a = Random.nextFloat() * (2f * PI.toFloat())
        val spd = maxSpeed * (0.3f + Random.nextFloat() * 0.7f)
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = cos(a) * spd,
                vy = sin(a) * spd,
                size = size * (0.7f + Random.nextFloat() * 0.6f),
                color = color,
                life = life,
                maxLife = life
            )
        )
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, color: Int, scale: Float) {
        if (floatingTexts.size > 40) floatingTexts.removeAt(0)
        floatingTexts.add(FloatingText(x, y, text, color, scale, 0.85f, 0.85f))
    }

    // =========================================================================
    // INPUT HANDLING
    // =========================================================================

    private fun handleTap(x: Float, y: Float) {
        when (screenState) {
            ScreenState.MAIN_MENU -> handleMainMenuTap(x, y)
            ScreenState.CODEX -> handleCodexTap(x, y)
            ScreenState.PLAYING -> handlePlayingTap(x, y)
            ScreenState.PAUSED -> handlePauseTap(x, y)
            ScreenState.CARD_SELECT -> handleCardSelectTap(x, y)
            ScreenState.VICTORY -> handleVictoryTap(x, y)
            ScreenState.DEFEAT -> handleDefeatTap(x, y)
        }
    }

    private fun handleMainMenuTap(x: Float, y: Float) {
        for (i in 0 until 3) {
            if (rectMenuMapCards[i].contains(x, y)) {
                val prog = storage.getMapProgress(i)
                if (prog.unlocked) {
                    selectedMenuMapId = i
                    sound.play(SfxType.UI_CLICK)
                    haptics.tick()
                } else {
                    haptics.damage()
                }
                return
            }
        }
        if (rectMenuPlay.contains(x, y)) {
            startNewMatch(selectedMenuMapId)
            return
        }
        if (rectMenuCodex.contains(x, y)) {
            screenState = ScreenState.CODEX
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectMenuSound.contains(x, y)) {
            val next = !storage.soundEnabled
            storage.soundEnabled = next
            sound.enabled = next
            if (next) sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectMenuHaptics.contains(x, y)) {
            val next = !storage.hapticsEnabled
            storage.hapticsEnabled = next
            haptics.enabled = next
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
        }
    }

    private fun handleCodexTap(x: Float, y: Float) {
        if (rectCodexBack.contains(x, y)) {
            screenState = ScreenState.MAIN_MENU
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectCodexTabTowers.contains(x, y)) {
            codexTabTowers = true
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectCodexTabEnemies.contains(x, y)) {
            codexTabTowers = false
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
        }
    }

    private fun handlePlayingTap(x: Float, y: Float) {
        // 1. Top HUD buttons
        if (rectHudPause.contains(x, y)) {
            meteorAiming = false
            screenState = ScreenState.PAUSED
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectHudSpeed.contains(x, y)) {
            gameSpeed = when (gameSpeed) {
                1 -> 2
                2 -> 3
                else -> 1
            }
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectHudAuto.contains(x, y)) {
            autoWave = !autoWave
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            if (autoWave && !waveActive && wavePrepTimer <= 0.1f) {
                wavePrepTimer = 1.5f
            }
            return
        }

        // 2. Bottom panel interaction depending on current selection
        if (y >= screenH - bottomHudHeight) {
            if (selectedPad != null) {
                handleBuildDockTap(x, y)
                return
            }
            if (selectedTower != null) {
                handleInspectorTap(x, y)
                return
            }
            // Default bottom bar: Meteor / EMP / Next Wave
            if (rectBtnMeteor.contains(x, y)) {
                if (meteorCd <= 0f) {
                    meteorAiming = !meteorAiming
                    sound.play(SfxType.UI_CLICK)
                    haptics.tick()
                }
                return
            }
            if (rectBtnEmp.contains(x, y)) {
                if (empCd <= 0f) {
                    meteorAiming = false
                    triggerCryoEmp()
                }
                return
            }
            if (rectBtnNextWave.contains(x, y)) {
                if (!waveActive) {
                    meteorAiming = false
                    launchNextWave(earlyBonus = true)
                    haptics.confirm()
                }
                return
            }
            return
        }

        // 3. Meteor targeting mode on battlefield
        if (meteorAiming && y > topHudHeight && y < screenH - bottomHudHeight) {
            triggerMeteorAt(x, y)
            return
        }

        // 4. Battlefield grid tap
        val col = ((x - boardLeft) / cellSize).toInt()
        val row = ((y - boardTop) / cellSize).toInt()
        if (col in 0 until currentMap.cols && row in 0 until currentMap.rows) {
            val tappedTower = towers.firstOrNull { it.col == col && it.row == row }
            if (tappedTower != null) {
                selectedTower = if (selectedTower?.id == tappedTower.id) null else tappedTower
                selectedPad = null
                previewTowerType = null
                sound.play(SfxType.UI_CLICK)
                haptics.tick()
                return
            }

            val pad = GridPos(col, row)
            if (currentMap.buildPads.contains(pad)) {
                if (selectedPad == pad) {
                    selectedPad = null
                    previewTowerType = null
                } else {
                    selectedPad = pad
                    previewTowerType = null
                    selectedTower = null
                }
                sound.play(SfxType.UI_CLICK)
                haptics.tick()
                return
            }
        }

        // Tapping empty non-pad space dismisses selection
        selectedPad = null
        previewTowerType = null
        selectedTower = null
    }

    private fun handleBuildDockTap(x: Float, y: Float) {
        val pad = selectedPad ?: return
        val types = TowerType.values()
        for (i in types.indices) {
            if (rectBuildCards[i].contains(x, y)) {
                val type = types[i]
                val cost = getBuildCost(type)
                if (gold < cost) {
                    haptics.damage()
                    showBanner("YETERSİZ ALTIN! (${cost}g GEREKLİ)", Color.parseColor("#FF4D6D"), 1.3f)
                    return
                }
                if (previewTowerType == type) {
                    // Second tap confirms & builds!
                    gold -= cost
                    totalGoldSpent += cost
                    val newTower = Tower(
                        id = nextEntityId++,
                        type = type,
                        col = pad.col,
                        row = pad.row,
                        totalInvested = cost
                    )
                    towers.add(newTower)
                    selectedPad = null
                    previewTowerType = null
                    sound.play(SfxType.BUILD)
                    haptics.confirm()
                    val cx = cellCenterX(pad.col)
                    val cy = cellCenterY(pad.row)
                    shockwaves.add(ShockwaveEffect(cx, cy, cellSize * 0.95f, type.color, 0.32f, 0.32f, false))
                    for (k in 0 until 10) spawnParticle(cx, cy, type.color, 130f, 0.35f, 4.5f)
                } else {
                    // First tap previews range & stats
                    previewTowerType = type
                    sound.play(SfxType.UI_CLICK)
                    haptics.tick()
                }
                return
            }
        }
    }

    private fun handleInspectorTap(x: Float, y: Float) {
        val t = selectedTower ?: return
        if (rectInspectorUpgrade.contains(x, y)) {
            if (t.level >= 3) return
            val cost = t.upgradeCost(mods)
            if (gold >= cost) {
                gold -= cost
                totalGoldSpent += cost
                t.totalInvested += cost
                t.level++
                t.buildAnim = 0.25f
                sound.play(SfxType.UPGRADE)
                haptics.confirm()
                val cx = cellCenterX(t.col)
                val cy = cellCenterY(t.row)
                shockwaves.add(ShockwaveEffect(cx, cy, cellSize * 1.2f, t.type.accentColor, 0.38f, 0.38f, false))
                spawnFloatingText(cx, cy - cellSize * 0.45f, "SV ${t.level}!", Color.parseColor("#00FF88"), 1.2f)
            } else {
                haptics.damage()
                showBanner("YÜKSELTME İÇİN ${cost}g GEREKLİ", Color.parseColor("#FF4D6D"), 1.3f)
            }
            return
        }
        if (rectInspectorTarget.contains(x, y)) {
            t.targetMode = t.targetMode.next()
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
            return
        }
        if (rectInspectorSell.contains(x, y)) {
            val refund = t.sellValue()
            addGold(refund)
            val cx = cellCenterX(t.col)
            val cy = cellCenterY(t.row)
            spawnFloatingText(cx, cy, "+${refund}g", Color.parseColor("#FACC15"), 1.15f)
            for (k in 0 until 8) spawnParticle(cx, cy, Color.parseColor("#FACC15"), 120f, 0.35f, 4f)
            towers.removeAll { it.id == t.id }
            selectedTower = null
            sound.play(SfxType.SELL)
            haptics.tick()
        }
    }

    private fun handleCardSelectTap(x: Float, y: Float) {
        for (i in offeredCards.indices) {
            if (rectCardChoices[i].contains(x, y)) {
                applyPerk(offeredCards[i])
                return
            }
        }
    }

    private fun handlePauseTap(x: Float, y: Float) {
        if (rectModalBtn1.contains(x, y)) {
            screenState = ScreenState.PLAYING
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
        } else if (rectModalBtn2.contains(x, y)) {
            startNewMatch(currentMap.id)
        } else if (rectModalBtn3.contains(x, y)) {
            screenState = ScreenState.MAIN_MENU
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
        }
    }

    private fun handleVictoryTap(x: Float, y: Float) {
        if (rectModalBtn1.contains(x, y)) {
            // Continue into Endless Mode!
            endlessMode = true
            screenState = ScreenState.PLAYING
            wavePrepTimer = 4.0f
            showBanner("SONSUZ MOD BAŞLADI!", Color.parseColor("#FBBF24"), 2.8f)
            sound.play(SfxType.UPGRADE)
            haptics.confirm()
        } else if (rectModalBtn2.contains(x, y)) {
            val nextMap = (currentMap.id + 1).coerceAtMost(MapDefinitions.maps.lastIndex)
            startNewMatch(nextMap)
        } else if (rectModalBtn3.contains(x, y)) {
            screenState = ScreenState.MAIN_MENU
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
        }
    }

    private fun handleDefeatTap(x: Float, y: Float) {
        if (rectModalBtn1.contains(x, y)) {
            startNewMatch(currentMap.id)
        } else if (rectModalBtn2.contains(x, y)) {
            screenState = ScreenState.MAIN_MENU
            sound.play(SfxType.UI_CLICK)
            haptics.tick()
        }
    }

    fun onBackPressed(): Boolean {
        return when (screenState) {
            ScreenState.PLAYING -> {
                if (meteorAiming) {
                    meteorAiming = false
                } else if (selectedPad != null || selectedTower != null) {
                    selectedPad = null
                    previewTowerType = null
                    selectedTower = null
                } else {
                    screenState = ScreenState.PAUSED
                }
                true
            }
            ScreenState.PAUSED -> {
                screenState = ScreenState.PLAYING
                true
            }
            ScreenState.CODEX -> {
                screenState = ScreenState.MAIN_MENU
                true
            }
            ScreenState.VICTORY, ScreenState.DEFEAT -> {
                screenState = ScreenState.MAIN_MENU
                true
            }
            ScreenState.CARD_SELECT -> true
            ScreenState.MAIN_MENU -> false
        }
    }
}
