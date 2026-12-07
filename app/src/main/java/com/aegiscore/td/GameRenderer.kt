package com.aegiscore.td

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class GameRenderer(private val engine: GameEngine) {

    // Reusable Paints (zero allocations per frame)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
    }

    private val workRect = RectF()
    private val workPath = Path()

    // Color palette
    private val colBg = Color.parseColor("#060913")
    private val colPanelBg = Color.parseColor("#0D1528")
    private val colPanelBorder = Color.parseColor("#1E3359")
    private val colCyan = Color.parseColor("#00F0FF")
    private val colGold = Color.parseColor("#FACC15")
    private val colGreen = Color.parseColor("#00FF88")
    private val colCrimson = Color.parseColor("#FF2A6D")
    private val colMuted = Color.parseColor("#8FA3C7")

    fun render(canvas: Canvas) {
        when (engine.screenState) {
            ScreenState.MAIN_MENU -> drawMainMenu(canvas)
            ScreenState.CODEX -> drawCodex(canvas)
            ScreenState.PLAYING,
            ScreenState.PAUSED,
            ScreenState.CARD_SELECT,
            ScreenState.VICTORY,
            ScreenState.DEFEAT -> {
                drawGameWorld(canvas)
                drawHud(canvas)
                when (engine.screenState) {
                    ScreenState.PAUSED -> drawPauseOverlay(canvas)
                    ScreenState.CARD_SELECT -> drawCardSelectOverlay(canvas)
                    ScreenState.VICTORY -> drawVictoryOverlay(canvas)
                    ScreenState.DEFEAT -> drawDefeatOverlay(canvas)
                    else -> Unit
                }
            }
        }
    }

    // =========================================================================
    // MAIN MENU & CODEX
    // =========================================================================

    private fun drawCyberBackground(canvas: Canvas) {
        val w = engine.screenW
        val h = engine.screenH
        canvas.drawColor(colBg)

        // Subtle scrolling cyber grid
        strokePaint.color = Color.argb(24, 0, 240, 255)
        strokePaint.strokeWidth = 1.5f
        val spacing = w / 10f
        val offsetY = (engine.globalTime * 22f) % spacing
        var gx = 0f
        while (gx <= w) {
            canvas.drawLine(gx, 0f, gx, h, strokePaint)
            gx += spacing
        }
        var gy = offsetY
        while (gy <= h) {
            canvas.drawLine(0f, gy, w, gy, strokePaint)
            gy += spacing
        }

        // Drifting neon particles
        for (s in engine.bgStars) {
            fillPaint.color = withAlpha(s.color, 130)
            canvas.drawCircle(s.x, s.y, s.size, fillPaint)
        }
    }

    private fun drawMainMenu(canvas: Canvas) {
        drawCyberBackground(canvas)
        val w = engine.screenW
        val h = engine.screenH
        val cx = w * 0.5f

        // Rotating core emblem
        val logoY = engine.topSafe + h * 0.115f
        val r = w * 0.105f
        drawHexPolygon(canvas, cx, logoY, r * 1.15f, engine.globalTime * 0.45f, withAlpha(colCyan, 38), withAlpha(colCyan, 190), 3.5f)
        drawHexPolygon(canvas, cx, logoY, r * 0.72f, -engine.globalTime * 0.85f, withAlpha(Color.parseColor("#C84BFF"), 65), colCyan, 3f)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx, logoY, r * 0.22f, fillPaint)

        // Title
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.095f
        textPaint.color = withAlpha(colCyan, 70)
        canvas.drawText("AEGIS CORE", cx, logoY + r * 1.72f + 4f, textPaint)
        textPaint.color = Color.WHITE
        canvas.drawText("AEGIS CORE", cx, logoY + r * 1.72f, textPaint)

        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.032f
        subTextPaint.color = colCyan
        canvas.drawText("NEON CITADEL • TAKTİKSEL KULE SAVUNMASI", cx, logoY + r * 2.18f, subTextPaint)

        // Map Selector Cards
        for (i in MapDefinitions.maps.indices) {
            val map = MapDefinitions.maps[i]
            val rect = engine.rectMenuMapCards[i]
            val prog = engine.storage.getMapProgress(i)
            val selected = (engine.selectedMenuMapId == i && prog.unlocked)

            val bg = if (selected) Color.parseColor("#112344") else if (prog.unlocked) colPanelBg else Color.parseColor("#0A0F1C")
            val border = if (selected) map.accentColor else if (prog.unlocked) colPanelBorder else Color.parseColor("#1A2236")
            drawRoundedPanel(canvas, rect, 24f, bg, border, if (selected) 4.5f else 2.2f)

            // Left color bar
            fillPaint.color = if (prog.unlocked) map.accentColor else Color.parseColor("#334155")
            workRect.set(rect.left + 12f, rect.top + 16f, rect.left + 22f, rect.bottom - 16f)
            canvas.drawRoundRect(workRect, 6f, 6f, fillPaint)

            val tx = rect.left + 42f
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = w * 0.044f
            textPaint.color = if (prog.unlocked) Color.WHITE else Color.parseColor("#64748B")
            canvas.drawText("${i + 1}. ${map.name}", tx, rect.top + rect.height() * 0.40f, textPaint)

            subTextPaint.textAlign = Paint.Align.LEFT
            subTextPaint.textSize = w * 0.029f
            subTextPaint.color = if (prog.unlocked) colMuted else Color.parseColor("#475569")
            val infoLine = if (prog.unlocked) {
                "${map.subtitle}  •  ${map.totalWaves} Dalga"
            } else {
                "KİLİTLİ — Önceki haritayı tamamla"
            }
            canvas.drawText(infoLine, tx, rect.top + rect.height() * 0.67f, subTextPaint)

            // Best wave & stars on right
            if (prog.unlocked) {
                val rightX = rect.right - 26f
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.textSize = w * 0.030f
                textPaint.color = colGold
                val starsStr = buildString {
                    for (s in 1..3) append(if (s <= prog.bestStars) "★" else "☆")
                }
                canvas.drawText(starsStr, rightX, rect.top + rect.height() * 0.42f, textPaint)

                subTextPaint.textAlign = Paint.Align.RIGHT
                subTextPaint.textSize = w * 0.026f
                subTextPaint.color = colCyan
                canvas.drawText("En İyi: D${prog.bestWave}", rightX, rect.top + rect.height() * 0.72f, subTextPaint)
            }
        }

        // Play Button
        val mapAccent = MapDefinitions.maps[engine.selectedMenuMapId].accentColor
        drawRoundedPanel(canvas, engine.rectMenuPlay, 26f, withAlpha(mapAccent, 46), mapAccent, 4.5f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.052f
        textPaint.color = Color.WHITE
        canvas.drawText("SAVUNMAYI BAŞLAT", engine.rectMenuPlay.centerX(), centerTextY(engine.rectMenuPlay, textPaint), textPaint)

        // Codex / Sound / Haptics Row
        drawRoundedPanel(canvas, engine.rectMenuCodex, 20f, colPanelBg, colCyan, 2.5f)
        textPaint.textSize = w * 0.034f
        textPaint.color = colCyan
        canvas.drawText("KÜTÜPHANE", engine.rectMenuCodex.centerX(), centerTextY(engine.rectMenuCodex, textPaint), textPaint)

        val sndCol = if (engine.storage.soundEnabled) colGreen else colCrimson
        drawRoundedPanel(canvas, engine.rectMenuSound, 20f, colPanelBg, sndCol, 2.5f)
        textPaint.textSize = w * 0.030f
        textPaint.color = sndCol
        canvas.drawText(if (engine.storage.soundEnabled) "SES: AÇIK" else "SES: KAPALI", engine.rectMenuSound.centerX(), centerTextY(engine.rectMenuSound, textPaint), textPaint)

        val hapCol = if (engine.storage.hapticsEnabled) colGreen else colCrimson
        drawRoundedPanel(canvas, engine.rectMenuHaptics, 20f, colPanelBg, hapCol, 2.5f)
        textPaint.textSize = w * 0.028f
        textPaint.color = hapCol
        canvas.drawText(if (engine.storage.hapticsEnabled) "TİTR: AÇIK" else "TİTR: YOK", engine.rectMenuHaptics.centerX(), centerTextY(engine.rectMenuHaptics, textPaint), textPaint)

        // Footer version tag
        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.025f
        subTextPaint.color = Color.parseColor("#475569")
        canvas.drawText("SAF KOTLIN ENGINE • 60 FPS • ROGUELIKE KART SİSTEMİ", cx, h - h * 0.028f, subTextPaint)
    }

    private fun drawCodex(canvas: Canvas) {
        drawCyberBackground(canvas)
        val w = engine.screenW
        val h = engine.screenH
        val margin = w * 0.055f

        drawRoundedPanel(canvas, engine.rectCodexBack, 16f, colPanelBg, colCyan, 2.5f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.034f
        textPaint.color = Color.WHITE
        canvas.drawText("← GERİ", engine.rectCodexBack.centerX(), centerTextY(engine.rectCodexBack, textPaint), textPaint)

        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.textSize = w * 0.048f
        textPaint.color = colCyan
        canvas.drawText("SİBER KÜTÜPHANE", w - margin, engine.rectCodexBack.centerY() + textPaint.textSize * 0.34f, textPaint)

        // Tabs
        drawRoundedPanel(
            canvas,
            engine.rectCodexTabTowers,
            18f,
            if (engine.codexTabTowers) withAlpha(colCyan, 45) else colPanelBg,
            if (engine.codexTabTowers) colCyan else colPanelBorder,
            3f
        )
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.035f
        textPaint.color = if (engine.codexTabTowers) Color.WHITE else colMuted
        canvas.drawText("KULELER (5)", engine.rectCodexTabTowers.centerX(), centerTextY(engine.rectCodexTabTowers, textPaint), textPaint)

        drawRoundedPanel(
            canvas,
            engine.rectCodexTabEnemies,
            18f,
            if (!engine.codexTabTowers) withAlpha(colCrimson, 45) else colPanelBg,
            if (!engine.codexTabTowers) colCrimson else colPanelBorder,
            3f
        )
        textPaint.color = if (!engine.codexTabTowers) Color.WHITE else colMuted
        canvas.drawText("DÜŞMANLAR (7)", engine.rectCodexTabEnemies.centerX(), centerTextY(engine.rectCodexTabEnemies, textPaint), textPaint)

        val listTop = engine.rectCodexTabTowers.bottom + h * 0.022f
        val availH = h - listTop - h * 0.035f

        if (engine.codexTabTowers) {
            val towers = TowerType.values()
            val rowH = (availH / towers.size) - 12f
            for (i in towers.indices) {
                val t = towers[i]
                val top = listTop + i * (rowH + 12f)
                workRect.set(margin, top, w - margin, top + rowH)
                drawRoundedPanel(canvas, workRect, 20f, colPanelBg, withAlpha(t.color, 170), 2.5f)

                val iconCx = workRect.left + rowH * 0.52f
                val iconCy = workRect.centerY()
                drawTowerIcon(canvas, t, iconCx, iconCy, rowH * 0.30f, -0.5f, 1, 0f)

                val tx = workRect.left + rowH * 1.05f
                textPaint.textAlign = Paint.Align.LEFT
                textPaint.textSize = w * 0.039f
                textPaint.color = t.color
                canvas.drawText("${t.displayName}  •  ${t.baseCost}g", tx, top + rowH * 0.36f, textPaint)

                subTextPaint.textAlign = Paint.Align.LEFT
                subTextPaint.textSize = w * 0.028f
                subTextPaint.color = Color.WHITE
                canvas.drawText(t.roleDesc, tx, top + rowH * 0.62f, subTextPaint)

                subTextPaint.textSize = w * 0.025f
                subTextPaint.color = colMuted
                val stats = "Hasar: ${t.baseDamage.toInt()}  |  Hız: ${t.baseFireRate}/s  |  Menzil: ${t.baseRangeCells}"
                canvas.drawText(stats, tx, top + rowH * 0.85f, subTextPaint)
            }
        } else {
            val enemiesList = EnemyType.values().filter { it != EnemyType.MINI_DRONE }
            val rowH = (availH / enemiesList.size) - 10f
            for (i in enemiesList.indices) {
                val e = enemiesList[i]
                val top = listTop + i * (rowH + 10f)
                workRect.set(margin, top, w - margin, top + rowH)
                drawRoundedPanel(canvas, workRect, 18f, colPanelBg, withAlpha(e.color, 170), 2.2f)

                val iconCx = workRect.left + rowH * 0.52f
                val iconCy = workRect.centerY()
                drawEnemyShape(canvas, e, iconCx, iconCy, rowH * 0.28f, 0f, engine.globalTime * 2f)

                val tx = workRect.left + rowH * 1.05f
                textPaint.textAlign = Paint.Align.LEFT
                textPaint.textSize = w * 0.036f
                textPaint.color = e.color
                canvas.drawText("${e.displayName}  (+${e.reward}g)", tx, top + rowH * 0.38f, textPaint)

                subTextPaint.textAlign = Paint.Align.LEFT
                subTextPaint.textSize = w * 0.026f
                subTextPaint.color = Color.WHITE
                canvas.drawText(e.desc, tx, top + rowH * 0.65f, subTextPaint)

                subTextPaint.textSize = w * 0.023f
                subTextPaint.color = colMuted
                val extra = "Can: ${e.baseHp.toInt()}  |  Zırh: ${(e.armor * 100).toInt()}%  |  Üs Hasarı: ${e.livesCost}"
                canvas.drawText(extra, tx, top + rowH * 0.88f, subTextPaint)
            }
        }
    }

    // =========================================================================
    // GAMEPLAY WORLD
    // =========================================================================

    private fun drawGameWorld(canvas: Canvas) {
        canvas.drawColor(colBg)

        canvas.save()
        if (engine.shakeTimer > 0f) {
            val sx = (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity
            val sy = (Random.nextFloat() * 2f - 1f) * engine.shakeIntensity
            canvas.translate(sx, sy)
        }

        drawBoardGrid(canvas)
        drawPath(canvas)
        drawBuildPads(canvas)
        drawSelectionRanges(canvas)
        drawTowers(canvas)
        drawEnemies(canvas)
        drawProjectiles(canvas)
        drawBeams(canvas)
        drawShockwaves(canvas)
        drawParticles(canvas)
        drawFloatingTexts(canvas)

        canvas.restore()

        // Meteor aiming overlay border
        if (engine.meteorAiming) {
            val pulse = (0.5f + 0.5f * sin(engine.globalTime * 9f)).coerceIn(0f, 1f)
            strokePaint.color = withAlpha(Color.parseColor("#FF6B00"), (120 + pulse * 135).toInt())
            strokePaint.strokeWidth = 10f
            workRect.set(6f, engine.topHudHeight + 4f, engine.screenW - 6f, engine.screenH - engine.bottomHudHeight - 4f)
            canvas.drawRoundRect(workRect, 20f, 20f, strokePaint)

            fillPaint.color = Color.argb(215, 36, 14, 4)
            workRect.set(engine.screenW * 0.08f, engine.topHudHeight + 18f, engine.screenW * 0.92f, engine.topHudHeight + 82f)
            canvas.drawRoundRect(workRect, 16f, 16f, fillPaint)
            strokePaint.color = Color.parseColor("#FF6B00")
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(workRect, 16f, 16f, strokePaint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = engine.screenW * 0.032f
            textPaint.color = Color.parseColor("#FFE066")
            canvas.drawText("YÖRÜNGE METEORU: HEDEF NOKTAYA DOKUN!", workRect.centerX(), centerTextY(workRect, textPaint), textPaint)
        }
    }

    private fun drawBoardGrid(canvas: Canvas) {
        val map = engine.currentMap
        val cs = engine.cellSize
        val left = engine.boardLeft
        val top = engine.boardTop
        val right = left + map.cols * cs
        val bottom = top + map.rows * cs

        // Board backdrop
        fillPaint.color = Color.parseColor("#080E1E")
        workRect.set(left, top, right, bottom)
        canvas.drawRoundRect(workRect, 18f, 18f, fillPaint)

        // Subtle grid lines
        strokePaint.color = Color.argb(30, 56, 189, 248)
        strokePaint.strokeWidth = 1.5f
        for (c in 0..map.cols) {
            val x = left + c * cs
            canvas.drawLine(x, top, x, bottom, strokePaint)
        }
        for (r in 0..map.rows) {
            val y = top + r * cs
            canvas.drawLine(left, y, right, y, strokePaint)
        }

        // Outer board frame
        strokePaint.color = withAlpha(map.accentColor, 95)
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(workRect, 18f, 18f, strokePaint)
    }

    private fun drawPath(canvas: Canvas) {
        val pts = engine.pathPointsPx
        if (pts.size < 2) return
        val cs = engine.cellSize
        val accent = engine.currentMap.accentColor

        workPath.reset()
        workPath.moveTo(pts[0].first, pts[0].second)
        for (i in 1 until pts.size) {
            workPath.lineTo(pts[i].first, pts[i].second)
        }

        // Outer road glow
        strokePaint.color = withAlpha(accent, 34)
        strokePaint.strokeWidth = cs * 0.86f
        canvas.drawPath(workPath, strokePaint)

        // Road dark body
        strokePaint.color = Color.parseColor("#0F1B33")
        strokePaint.strokeWidth = cs * 0.68f
        canvas.drawPath(workPath, strokePaint)

        // Road center energy trace
        strokePaint.color = withAlpha(accent, 110)
        strokePaint.strokeWidth = 4f
        canvas.drawPath(workPath, strokePaint)

        // Animated flowing energy pulses along path
        val pulseSpeed = cs * 1.45f
        val pulseSpacing = cs * 1.1f
        val phaseOffset = (engine.globalTime * pulseSpeed) % pulseSpacing
        fillPaint.color = withAlpha(accent, 175)
        var accumDist = 0f
        for (i in 0 until pts.size - 1) {
            val x1 = pts[i].first
            val y1 = pts[i].second
            val x2 = pts[i + 1].first
            val y2 = pts[i + 1].second
            val segLen = hypot(x2 - x1, y2 - y1)
            if (segLen < 1f) continue
            val ux = (x2 - x1) / segLen
            val uy = (y2 - y1) / segLen

            var d = (pulseSpacing - ((accumDist - phaseOffset) % pulseSpacing + pulseSpacing) % pulseSpacing) % pulseSpacing
            while (d < segLen) {
                val px = x1 + ux * d
                val py = y1 + uy * d
                drawArrowChevron(canvas, px, py, ux, uy, cs * 0.14f, withAlpha(accent, 190))
                d += pulseSpacing
            }
            accumDist += segLen
        }

        // Spawn Portal (start point)
        val start = pts.first()
        val portalR = cs * 0.42f
        drawHexPolygon(canvas, start.first, start.second, portalR, engine.globalTime * 1.6f, withAlpha(colCrimson, 60), colCrimson, 3.5f)
        drawHexPolygon(canvas, start.first, start.second, portalR * 0.56f, -engine.globalTime * 2.5f, withAlpha(colCrimson, 120), Color.WHITE, 2f)

        // Citadel Core (end point)
        val end = pts.last()
        val coreColor = if (engine.coreHitFlash > 0f || engine.lives <= 5) colCrimson else colCyan
        val coreR = cs * 0.46f
        val beat = 1f + 0.06f * sin(engine.globalTime * 5f)
        drawHexPolygon(canvas, end.first, end.second, coreR * beat, engine.globalTime * 0.9f, withAlpha(coreColor, 55), coreColor, 4f)
        drawHexPolygon(canvas, end.first, end.second, coreR * 0.62f, -engine.globalTime * 1.5f, withAlpha(coreColor, 140), Color.WHITE, 2.5f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = cs * 0.28f
        textPaint.color = Color.WHITE
        canvas.drawText("${engine.lives}", end.first, end.second + textPaint.textSize * 0.35f, textPaint)
    }

    private fun drawBuildPads(canvas: Canvas) {
        val cs = engine.cellSize
        val padR = cs * 0.37f
        for (pad in engine.currentMap.buildPads) {
            val occupied = engine.towers.any { it.col == pad.col && it.row == pad.row }
            if (occupied) continue

            val cx = engine.cellCenterX(pad.col)
            val cy = engine.cellCenterY(pad.row)
            val isSelected = (engine.selectedPad == pad)

            val fillCol = if (isSelected) withAlpha(colCyan, 58) else Color.argb(145, 16, 30, 56)
            val strokeCol = if (isSelected) colCyan else Color.argb(125, 56, 189, 248)
            drawHexPolygon(canvas, cx, cy, padR, (PI / 6.0).toFloat(), fillCol, strokeCol, if (isSelected) 4f else 2f)

            // Center plus icon
            strokePaint.color = if (isSelected) Color.WHITE else Color.argb(115, 125, 211, 252)
            strokePaint.strokeWidth = if (isSelected) 3.5f else 2.2f
            val cross = cs * 0.12f
            canvas.drawLine(cx - cross, cy, cx + cross, cy, strokePaint)
            canvas.drawLine(cx, cy - cross, cx, cy + cross, strokePaint)
        }
    }

    private fun drawSelectionRanges(canvas: Canvas) {
        val cs = engine.cellSize
        val selPad = engine.selectedPad
        val prevType = engine.previewTowerType
        if (selPad != null && prevType != null) {
            val cx = engine.cellCenterX(selPad.col)
            val cy = engine.cellCenterY(selPad.row)
            val rangePx = prevType.baseRangeCells * cs
            fillPaint.color = withAlpha(prevType.color, 28)
            canvas.drawCircle(cx, cy, rangePx, fillPaint)
            dashPaint.color = withAlpha(prevType.color, 210)
            dashPaint.strokeWidth = 3f
            canvas.drawCircle(cx, cy, rangePx, dashPaint)
            // Ghost turret preview
            drawTowerIcon(canvas, prevType, cx, cy, cs * 0.36f, -1.57f, 1, 0f)
        }

        val selTower = engine.selectedTower
        if (selTower != null) {
            val cx = engine.cellCenterX(selTower.col)
            val cy = engine.cellCenterY(selTower.row)
            val rangePx = selTower.rangeCells() * cs
            fillPaint.color = withAlpha(selTower.type.color, 26)
            canvas.drawCircle(cx, cy, rangePx, fillPaint)
            dashPaint.color = withAlpha(selTower.type.color, 215)
            dashPaint.strokeWidth = 3.2f
            canvas.drawCircle(cx, cy, rangePx, dashPaint)

            // Upgrade range preview ring if not max level
            if (selTower.level < 3) {
                val nextRange = (selTower.rangeCells() + 0.32f) * cs
                strokePaint.color = withAlpha(colGreen, 90)
                strokePaint.strokeWidth = 2f
                canvas.drawCircle(cx, cy, nextRange, strokePaint)
            }
        }
    }

    private fun drawTowers(canvas: Canvas) {
        val cs = engine.cellSize
        for (t in engine.towers) {
            val cx = engine.cellCenterX(t.col)
            val cy = engine.cellCenterY(t.row)
            val animScale = (0.45f + 0.55f * t.buildAnim).coerceIn(0.45f, 1f)
            val r = cs * 0.38f * animScale

            // Base socket
            val isSelected = (engine.selectedTower?.id == t.id)
            drawHexPolygon(
                canvas,
                cx,
                cy,
                r * 1.05f,
                (PI / 6.0).toFloat(),
                Color.parseColor("#0D172B"),
                if (isSelected) Color.WHITE else withAlpha(t.type.color, 185),
                if (isSelected) 4f else 2.5f
            )

            drawTowerIcon(canvas, t.type, cx, cy, r, t.angle, t.level, t.recoil)

            // Level stars/pips at bottom of tower
            val pipY = cy + r * 0.85f
            val pipSpacing = cs * 0.14f
            val startX = cx - (t.level - 1) * pipSpacing * 0.5f
            for (lv in 0 until t.level) {
                fillPaint.color = colGold
                canvas.drawCircle(startX + lv * pipSpacing, pipY, cs * 0.05f, fillPaint)
            }

            // EMP Stun visual
            if (t.stunTimer > 0f) {
                strokePaint.color = colCrimson
                strokePaint.strokeWidth = 3f
                canvas.drawCircle(cx, cy, r * 1.15f, strokePaint)
            }
        }
    }

    private fun drawTowerIcon(
        canvas: Canvas,
        type: TowerType,
        cx: Float,
        cy: Float,
        r: Float,
        angle: Float,
        level: Int,
        recoil: Float
    ) {
        canvas.save()
        canvas.translate(cx, cy)
        val kick = recoil * r * 0.22f

        when (type) {
            TowerType.PULSE -> {
                canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
                // Barrels
                fillPaint.color = type.accentColor
                val barrelLen = r * 1.12f - kick
                if (level == 1) {
                    workRect.set(0f, -r * 0.16f, barrelLen, r * 0.16f)
                    canvas.drawRoundRect(workRect, 4f, 4f, fillPaint)
                } else {
                    workRect.set(0f, -r * 0.34f, barrelLen, -r * 0.10f)
                    canvas.drawRoundRect(workRect, 4f, 4f, fillPaint)
                    workRect.set(0f, r * 0.10f, barrelLen, r * 0.34f)
                    canvas.drawRoundRect(workRect, 4f, 4f, fillPaint)
                    if (level >= 3) {
                        fillPaint.color = Color.WHITE
                        workRect.set(r * 0.1f, -r * 0.08f, barrelLen * 1.12f, r * 0.08f)
                        canvas.drawRoundRect(workRect, 3f, 3f, fillPaint)
                    }
                }
                // Turret dome
                fillPaint.color = type.color
                canvas.drawCircle(0f, 0f, r * 0.54f, fillPaint)
                fillPaint.color = Color.parseColor("#0A1526")
                canvas.drawCircle(0f, 0f, r * 0.26f, fillPaint)
            }

            TowerType.MORTAR -> {
                canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
                // Heavy cannon tube
                fillPaint.color = Color.parseColor("#2A1B12")
                strokePaint.color = type.color
                strokePaint.strokeWidth = 3f
                workRect.set(-r * 0.35f - kick, -r * 0.36f, r * 0.98f - kick, r * 0.36f)
                canvas.drawRoundRect(workRect, 8f, 8f, fillPaint)
                canvas.drawRoundRect(workRect, 8f, 8f, strokePaint)

                // Plasma chamber glow
                fillPaint.color = type.accentColor
                canvas.drawCircle(-kick * 0.4f, 0f, r * (0.28f + level * 0.05f), fillPaint)
            }

            TowerType.CRYO -> {
                val spin = engine.globalTime * (1.2f + level * 0.4f)
                drawHexPolygon(canvas, 0f, 0f, r * 0.72f, spin, withAlpha(type.color, 95), type.accentColor, 3f)
                drawHexPolygon(canvas, 0f, 0f, r * 0.38f, -spin * 1.4f, Color.WHITE, type.color, 2f)
            }

            TowerType.TESLA -> {
                // Concentric coils
                strokePaint.color = type.color
                strokePaint.strokeWidth = 3.5f
                canvas.drawCircle(0f, 0f, r * 0.72f, strokePaint)
                strokePaint.color = type.accentColor
                strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(0f, 0f, r * 0.44f, strokePaint)
                val pulseR = r * (0.24f + 0.06f * sin(engine.globalTime * 10f))
                fillPaint.color = Color.WHITE
                canvas.drawCircle(0f, 0f, pulseR, fillPaint)
            }

            TowerType.RAILGUN -> {
                canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
                // Twin long accelerator rails
                fillPaint.color = type.color
                val len = r * 1.38f - kick
                workRect.set(-r * 0.2f, -r * 0.30f, len, -r * 0.12f)
                canvas.drawRoundRect(workRect, 3f, 3f, fillPaint)
                workRect.set(-r * 0.2f, r * 0.12f, len, r * 0.30f)
                canvas.drawRoundRect(workRect, 3f, 3f, fillPaint)

                // Glowing rail core
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 3f
                canvas.drawLine(0f, 0f, len * 0.92f, 0f, strokePaint)

                // Rear breech
                fillPaint.color = Color.parseColor("#2A0A1B")
                strokePaint.color = type.accentColor
                strokePaint.strokeWidth = 2.5f
                workRect.set(-r * 0.62f, -r * 0.40f, r * 0.15f, r * 0.40f)
                canvas.drawRoundRect(workRect, 6f, 6f, fillPaint)
                canvas.drawRoundRect(workRect, 6f, 6f, strokePaint)
            }
        }
        canvas.restore()
    }

    private fun drawEnemies(canvas: Canvas) {
        val cs = engine.cellSize
        for (e in engine.enemies) {
            if (!e.alive) continue
            val r = cs * e.type.radiusScale

            // Slow / Freeze aura
            if (e.freezeTimer > 0f) {
                fillPaint.color = Color.argb(95, 125, 249, 255)
                canvas.drawCircle(e.x, e.y, r * 1.45f, fillPaint)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 2.5f
                canvas.drawCircle(e.x, e.y, r * 1.45f, strokePaint)
            } else if (e.slowTimer > 0f) {
                strokePaint.color = withAlpha(colCyan, 160)
                strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(e.x, e.y, r * 1.28f, strokePaint)
            }

            drawEnemyShape(canvas, e.type, e.x, e.y, r, e.angle, e.visualPhase, hitFlash = e.hitFlash > 0f)

            // Energy Shield ring
            if (e.shield > 0f) {
                strokePaint.color = Color.argb(210, 56, 182, 255)
                strokePaint.strokeWidth = 3.2f
                canvas.drawCircle(e.x, e.y, r * 1.24f, strokePaint)
            }

            // Health + Shield bars
            if (e.hp < e.maxHp || e.shield > 0f || e.type.isBoss) {
                val barW = r * 2.3f
                val barH = if (e.type.isBoss) 9f else 6f
                val bx = e.x - barW * 0.5f
                val by = e.y - r - 14f

                fillPaint.color = Color.argb(195, 8, 12, 24)
                workRect.set(bx - 1f, by - 1f, bx + barW + 1f, by + barH + 1f)
                canvas.drawRoundRect(workRect, 3f, 3f, fillPaint)

                val hpFrac = (e.hp / e.maxHp).coerceIn(0f, 1f)
                fillPaint.color = if (hpFrac > 0.5f) colGreen else if (hpFrac > 0.25f) colGold else colCrimson
                workRect.set(bx, by, bx + barW * hpFrac, by + barH)
                canvas.drawRoundRect(workRect, 2f, 2f, fillPaint)

                if (e.maxShield > 0f && e.shield > 0f) {
                    val shFrac = (e.shield / e.maxShield).coerceIn(0f, 1f)
                    fillPaint.color = Color.parseColor("#38B6FF")
                    workRect.set(bx, by - 5f, bx + barW * shFrac, by - 1.5f)
                    canvas.drawRoundRect(workRect, 2f, 2f, fillPaint)
                }
            }
        }
    }

    private fun drawEnemyShape(
        canvas: Canvas,
        type: EnemyType,
        x: Float,
        y: Float,
        r: Float,
        angle: Float,
        phase: Float,
        hitFlash: Boolean = false
    ) {
        val mainColor = if (hitFlash) Color.WHITE else type.color
        canvas.save()
        canvas.translate(x, y)

        when (type) {
            EnemyType.SCOUT, EnemyType.MINI_DRONE -> {
                canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
                workPath.reset()
                workPath.moveTo(r * 1.25f, 0f)
                workPath.lineTo(-r * 0.9f, -r * 0.85f)
                workPath.lineTo(-r * 0.45f, 0f)
                workPath.lineTo(-r * 0.9f, r * 0.85f)
                workPath.close()
                fillPaint.color = withAlpha(mainColor, 215)
                canvas.drawPath(workPath, fillPaint)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 2f
                canvas.drawPath(workPath, strokePaint)
            }

            EnemyType.TROOPER -> {
                canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
                drawHexPolygon(canvas, 0f, 0f, r, 0f, withAlpha(mainColor, 195), Color.WHITE, 2.2f)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(r * 0.3f, 0f, r * 0.22f, fillPaint)
            }

            EnemyType.TANK -> {
                canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
                fillPaint.color = Color.parseColor("#2E1705")
                strokePaint.color = mainColor
                strokePaint.strokeWidth = 4f
                workRect.set(-r, -r * 0.86f, r, r * 0.86f)
                canvas.drawRoundRect(workRect, 8f, 8f, fillPaint)
                canvas.drawRoundRect(workRect, 8f, 8f, strokePaint)
                fillPaint.color = mainColor
                canvas.drawCircle(0f, 0f, r * 0.42f, fillPaint)
            }

            EnemyType.SHIELDED -> {
                drawHexPolygon(canvas, 0f, 0f, r, phase * 0.35f, withAlpha(mainColor, 180), Color.WHITE, 2.5f)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(0f, 0f, r * 0.30f, fillPaint)
            }

            EnemyType.SPLITTER -> {
                val wobble = 1f + 0.08f * sin(phase)
                drawHexPolygon(canvas, 0f, 0f, r * wobble, -phase * 0.4f, withAlpha(mainColor, 180), Color.WHITE, 2.5f)
                fillPaint.color = Color.parseColor("#112208")
                canvas.drawCircle(-r * 0.28f, 0f, r * 0.22f, fillPaint)
                canvas.drawCircle(r * 0.28f, 0f, r * 0.22f, fillPaint)
            }

            EnemyType.MEDIC -> {
                fillPaint.color = withAlpha(mainColor, 190)
                canvas.drawCircle(0f, 0f, r, fillPaint)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 4.5f
                canvas.drawLine(-r * 0.52f, 0f, r * 0.52f, 0f, strokePaint)
                canvas.drawLine(0f, -r * 0.52f, 0f, r * 0.52f, strokePaint)
            }

            EnemyType.BOSS -> {
                drawHexPolygon(canvas, 0f, 0f, r * 1.12f, phase * 0.25f, Color.parseColor("#2A0615"), mainColor, 5f)
                drawHexPolygon(canvas, 0f, 0f, r * 0.72f, -phase * 0.45f, withAlpha(mainColor, 160), Color.WHITE, 3f)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(0f, 0f, r * 0.28f, fillPaint)
            }
        }
        canvas.restore()
    }

    private fun drawProjectiles(canvas: Canvas) {
        for (p in engine.projectiles) {
            if (!p.alive) continue
            // Glow trail
            strokePaint.color = withAlpha(p.color, 130)
            strokePaint.strokeWidth = if (p.type == TowerType.MORTAR) 12f else 7f
            canvas.drawLine(p.prevX, p.prevY, p.x, p.y, strokePaint)

            // Bright core
            fillPaint.color = Color.WHITE
            canvas.drawCircle(p.x, p.y, if (p.type == TowerType.MORTAR) 7.5f else 4.5f, fillPaint)
        }
    }

    private fun drawBeams(canvas: Canvas) {
        for (b in engine.beams) {
            if (b.points.size < 2) continue
            val alpha = (b.life / b.maxLife).coerceIn(0f, 1f)

            workPath.reset()
            workPath.moveTo(b.points[0].first, b.points[0].second)
            for (i in 1 until b.points.size) {
                val p0 = b.points[i - 1]
                val p1 = b.points[i]
                if (b.jagged) {
                    val steps = 4
                    for (s in 1 until steps) {
                        val t = s.toFloat() / steps
                        val mx = p0.first + (p1.first - p0.first) * t + (Random.nextFloat() - 0.5f) * 26f
                        val my = p0.second + (p1.second - p0.second) * t + (Random.nextFloat() - 0.5f) * 26f
                        workPath.lineTo(mx, my)
                    }
                }
                workPath.lineTo(p1.first, p1.second)
            }

            // Outer glow
            strokePaint.color = withAlpha(b.color, (alpha * 110).toInt())
            strokePaint.strokeWidth = b.width * 2.6f
            canvas.drawPath(workPath, strokePaint)

            // Mid beam
            strokePaint.color = withAlpha(b.color, (alpha * 235).toInt())
            strokePaint.strokeWidth = b.width
            canvas.drawPath(workPath, strokePaint)

            // White hot core
            strokePaint.color = withAlpha(Color.WHITE, (alpha * 240).toInt())
            strokePaint.strokeWidth = max(2f, b.width * 0.38f)
            canvas.drawPath(workPath, strokePaint)
        }
    }

    private fun drawShockwaves(canvas: Canvas) {
        for (sw in engine.shockwaves) {
            val t = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
            val rad = sw.maxRadius * t
            val alpha = ((1f - t) * 210).toInt().coerceIn(0, 255)
            if (sw.filled) {
                fillPaint.color = withAlpha(sw.color, (alpha * 0.30f).toInt())
                canvas.drawCircle(sw.x, sw.y, rad, fillPaint)
            }
            strokePaint.color = withAlpha(sw.color, alpha)
            strokePaint.strokeWidth = (1f - t) * 7f + 2f
            canvas.drawCircle(sw.x, sw.y, rad, strokePaint)
        }
    }

    private fun drawParticles(canvas: Canvas) {
        for (p in engine.particles) {
            val a = ((p.life / p.maxLife).coerceIn(0f, 1f) * 240).toInt()
            fillPaint.color = withAlpha(p.color, a)
            canvas.drawCircle(p.x, p.y, p.size * (0.4f + 0.6f * (p.life / p.maxLife)), fillPaint)
        }
    }

    private fun drawFloatingTexts(canvas: Canvas) {
        textPaint.textAlign = Paint.Align.CENTER
        for (ft in engine.floatingTexts) {
            val a = ((ft.life / ft.maxLife).coerceIn(0f, 1f) * 255).toInt()
            textPaint.textSize = engine.screenW * 0.032f * ft.scale
            textPaint.color = Color.argb(a, 0, 0, 0)
            canvas.drawText(ft.text, ft.x + 2f, ft.y + 2f, textPaint)
            textPaint.color = withAlpha(ft.color, a)
            canvas.drawText(ft.text, ft.x, ft.y, textPaint)
        }
    }

    // =========================================================================
    // HUD (TOP BAR, BOSS BAR, BANNER, BOTTOM PANELS)
    // =========================================================================

    private fun drawHud(canvas: Canvas) {
        val w = engine.screenW
        val h = engine.screenH

        // Top HUD container
        fillPaint.color = Color.argb(238, 8, 13, 27)
        canvas.drawRect(0f, 0f, w, engine.topHudHeight, fillPaint)
        strokePaint.color = colPanelBorder
        strokePaint.strokeWidth = 2.5f
        canvas.drawLine(0f, engine.topHudHeight, w, engine.topHudHeight, strokePaint)

        // Left stats: Lives, Gold, Wave
        val statY1 = engine.topSafe + (engine.topHudHeight - engine.topSafe) * 0.38f
        val statY2 = engine.topSafe + (engine.topHudHeight - engine.topSafe) * 0.80f
        val padL = w * 0.036f

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = w * 0.038f
        textPaint.color = if (engine.lives <= 5) colCrimson else colGreen
        canvas.drawText("♥ ${engine.lives}", padL, statY1, textPaint)

        textPaint.color = if (engine.goldFlashTimer > 0f) Color.WHITE else colGold
        canvas.drawText("◆ ${engine.gold}g", padL + w * 0.19f, statY1, textPaint)

        subTextPaint.textAlign = Paint.Align.LEFT
        subTextPaint.textSize = w * 0.029f
        subTextPaint.color = colCyan
        val waveLabel = if (engine.endlessMode) {
            "SONSUZ • DALGA ${engine.wave}"
        } else {
            "DALGA ${engine.wave}/${engine.currentMap.totalWaves}"
        }
        canvas.drawText("$waveLabel  •  ${engine.score} P", padL, statY2, subTextPaint)

        // Top-right buttons: AUTO / SPEED / PAUSE
        val autoCol = if (engine.autoWave) colGreen else colMuted
        drawRoundedPanel(canvas, engine.rectHudAuto, 14f, colPanelBg, autoCol, 2.2f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.027f
        textPaint.color = autoCol
        canvas.drawText("OTO", engine.rectHudAuto.centerX(), centerTextY(engine.rectHudAuto, textPaint), textPaint)

        val spdCol = if (engine.gameSpeed > 1) colGold else colCyan
        drawRoundedPanel(canvas, engine.rectHudSpeed, 14f, colPanelBg, spdCol, 2.2f)
        textPaint.textSize = w * 0.030f
        textPaint.color = spdCol
        canvas.drawText("${engine.gameSpeed}x", engine.rectHudSpeed.centerX(), centerTextY(engine.rectHudSpeed, textPaint), textPaint)

        drawRoundedPanel(canvas, engine.rectHudPause, 14f, colPanelBg, colCyan, 2.2f)
        textPaint.textSize = w * 0.034f
        textPaint.color = Color.WHITE
        canvas.drawText("❚❚", engine.rectHudPause.centerX(), centerTextY(engine.rectHudPause, textPaint), textPaint)

        // Pinned Boss HP Bar
        val boss = engine.currentBoss()
        if (boss != null) {
            val bw = w * 0.84f
            val bx = (w - bw) * 0.5f
            val by = engine.topHudHeight + 10f
            val bh = 38f
            workRect.set(bx, by, bx + bw, by + bh)
            drawRoundedPanel(canvas, workRect, 12f, Color.argb(220, 26, 6, 16), colCrimson, 2.5f)
            val frac = ((boss.hp + boss.shield) / (boss.maxHp + boss.maxShield)).coerceIn(0f, 1f)
            fillPaint.color = withAlpha(colCrimson, 190)
            workRect.set(bx + 4f, by + 4f, bx + 4f + (bw - 8f) * frac, by + bh - 4f)
            canvas.drawRoundRect(workRect, 8f, 8f, fillPaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = w * 0.026f
            textPaint.color = Color.WHITE
            canvas.drawText("OMEGA TİTAN — ${(boss.hp + boss.shield).roundToInt()} HP", w * 0.5f, by + bh * 0.68f, textPaint)
        }

        // Dynamic Toast Banner
        if (engine.bannerTimer > 0f && !engine.meteorAiming) {
            val alpha = (engine.bannerTimer / 0.5f).coerceIn(0f, 1f)
            val bY = if (boss != null) engine.topHudHeight + 58f else engine.topHudHeight + 14f
            workRect.set(w * 0.08f, bY, w * 0.92f, bY + 56f)
            drawRoundedPanel(
                canvas,
                workRect,
                16f,
                Color.argb((alpha * 220).toInt(), 9, 17, 34),
                withAlpha(engine.bannerColor, (alpha * 235).toInt()),
                2.5f
            )
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = w * 0.030f
            textPaint.color = withAlpha(Color.WHITE, (alpha * 255).toInt())
            canvas.drawText(engine.bannerText, workRect.centerX(), centerTextY(workRect, textPaint), textPaint)
        }

        // Bottom HUD Container
        val bottomTop = h - engine.bottomHudHeight
        fillPaint.color = Color.argb(244, 8, 13, 27)
        canvas.drawRect(0f, bottomTop, w, h, fillPaint)
        strokePaint.color = colPanelBorder
        strokePaint.strokeWidth = 2.5f
        canvas.drawLine(0f, bottomTop, w, bottomTop, strokePaint)

        when {
            engine.selectedPad != null -> drawBuildDock(canvas)
            engine.selectedTower != null -> drawTowerInspector(canvas)
            else -> drawActionBottomBar(canvas)
        }
    }

    private fun drawActionBottomBar(canvas: Canvas) {
        val w = engine.screenW

        // Meteor Button
        val mReady = engine.meteorCd <= 0f
        val mCol = if (engine.meteorAiming) colGold else if (mReady) Color.parseColor("#FF6B00") else Color.parseColor("#475569")
        drawRoundedPanel(
            canvas,
            engine.rectBtnMeteor,
            20f,
            if (engine.meteorAiming) Color.parseColor("#3B1C06") else colPanelBg,
            mCol,
            if (engine.meteorAiming) 4f else 2.5f
        )
        if (!mReady) {
            val cdFrac = (engine.meteorCd / (engine.meteorBaseCd * engine.mods.abilityCooldownMult)).coerceIn(0f, 1f)
            fillPaint.color = Color.argb(120, 0, 0, 0)
            workRect.set(engine.rectBtnMeteor.left, engine.rectBtnMeteor.top, engine.rectBtnMeteor.right, engine.rectBtnMeteor.top + engine.rectBtnMeteor.height() * cdFrac)
            canvas.drawRoundRect(workRect, 20f, 20f, fillPaint)
        }
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.031f
        textPaint.color = mCol
        canvas.drawText(if (engine.meteorAiming) "HEDEF SEÇ" else "METEOR", engine.rectBtnMeteor.centerX(), engine.rectBtnMeteor.centerY() - 6f, textPaint)
        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.026f
        subTextPaint.color = Color.WHITE
        canvas.drawText(if (mReady) "HAZIR" else "${engine.meteorCd.roundToInt()} sn", engine.rectBtnMeteor.centerX(), engine.rectBtnMeteor.centerY() + w * 0.034f, subTextPaint)

        // EMP Button
        val eReady = engine.empCd <= 0f
        val eCol = if (eReady) colCyan else Color.parseColor("#475569")
        drawRoundedPanel(canvas, engine.rectBtnEmp, 20f, colPanelBg, eCol, 2.5f)
        if (!eReady) {
            val cdFrac = (engine.empCd / (engine.empBaseCd * engine.mods.abilityCooldownMult)).coerceIn(0f, 1f)
            fillPaint.color = Color.argb(120, 0, 0, 0)
            workRect.set(engine.rectBtnEmp.left, engine.rectBtnEmp.top, engine.rectBtnEmp.right, engine.rectBtnEmp.top + engine.rectBtnEmp.height() * cdFrac)
            canvas.drawRoundRect(workRect, 20f, 20f, fillPaint)
        }
        textPaint.textSize = w * 0.031f
        textPaint.color = eCol
        canvas.drawText("EMP DONDUR", engine.rectBtnEmp.centerX(), engine.rectBtnEmp.centerY() - 6f, textPaint)
        subTextPaint.textSize = w * 0.026f
        subTextPaint.color = Color.WHITE
        canvas.drawText(if (eReady) "HAZIR" else "${engine.empCd.roundToInt()} sn", engine.rectBtnEmp.centerX(), engine.rectBtnEmp.centerY() + w * 0.034f, subTextPaint)

        // Next Wave / Wave Active Button
        val wReady = !engine.waveActive
        val wCol = if (wReady) colGreen else colPanelBorder
        drawRoundedPanel(
            canvas,
            engine.rectBtnNextWave,
            20f,
            if (wReady) withAlpha(colGreen, 34) else colPanelBg,
            wCol,
            if (wReady) 3.5f else 2f
        )
        textPaint.textSize = w * 0.033f
        textPaint.color = if (wReady) Color.WHITE else colMuted
        val mainLbl = if (wReady) "DALGA ${engine.wave + 1} BAŞLAT" else "SAVAŞ SÜRÜYOR"
        canvas.drawText(mainLbl, engine.rectBtnNextWave.centerX(), engine.rectBtnNextWave.centerY() - 6f, textPaint)

        subTextPaint.textSize = w * 0.025f
        subTextPaint.color = if (wReady) colGold else colCyan
        val subLbl = if (wReady) {
            if (engine.wave > 0 && engine.wavePrepTimer > 0.5f) {
                val bonus = (engine.wavePrepTimer * 3.5f).roundToInt().coerceIn(5, 35)
                "Erken Çağır: +${bonus}g"
            } else {
                "Kule kurmak için sokete dokun"
            }
        } else {
            "Kalan Düşman: ${engine.enemies.size}"
        }
        canvas.drawText(subLbl, engine.rectBtnNextWave.centerX(), engine.rectBtnNextWave.centerY() + w * 0.034f, subTextPaint)
    }

    private fun drawBuildDock(canvas: Canvas) {
        val w = engine.screenW
        val types = TowerType.values()
        for (i in types.indices) {
            val t = types[i]
            val rect = engine.rectBuildCards[i]
            val cost = engine.getBuildCost(t)
            val affordable = engine.gold >= cost
            val previewing = (engine.previewTowerType == t)

            val bg = when {
                previewing -> withAlpha(t.color, 55)
                affordable -> colPanelBg
                else -> Color.parseColor("#0A0F1D")
            }
            val border = when {
                previewing -> Color.WHITE
                affordable -> withAlpha(t.color, 190)
                else -> Color.parseColor("#253047")
            }
            drawRoundedPanel(canvas, rect, 18f, bg, border, if (previewing) 4f else 2.2f)

            val iconY = rect.top + rect.height() * 0.34f
            drawTowerIcon(canvas, t, rect.centerX(), iconY, min(rect.width(), rect.height()) * 0.24f, -1.57f, 1, 0f)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = w * 0.025f
            textPaint.color = if (affordable) Color.WHITE else Color.parseColor("#64748B")
            canvas.drawText(t.displayName, rect.centerX(), rect.top + rect.height() * 0.67f, textPaint)

            textPaint.textSize = w * 0.024f
            textPaint.color = when {
                previewing -> colGreen
                affordable -> colGold
                else -> colCrimson
            }
            val bottomTxt = if (previewing) "KUR!" else "${cost}g"
            canvas.drawText(bottomTxt, rect.centerX(), rect.top + rect.height() * 0.89f, textPaint)
        }
    }

    private fun drawTowerInspector(canvas: Canvas) {
        val t = engine.selectedTower ?: return
        val w = engine.screenW
        val bTop = engine.screenH - engine.bottomHudHeight + 12f

        // Header line above the 3 buttons
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = w * 0.032f
        textPaint.color = t.type.color
        canvas.drawText("${t.type.displayName}  SV ${t.level}/3", w * 0.038f, bTop + w * 0.034f, textPaint)

        subTextPaint.textAlign = Paint.Align.RIGHT
        subTextPaint.textSize = w * 0.027f
        subTextPaint.color = colMuted
        canvas.drawText("Hasar: ${t.totalDamageDealt.roundToInt()}  •  Leş: ${t.kills}", w - w * 0.038f, bTop + w * 0.034f, subTextPaint)

        // Upgrade Button
        val isMax = t.level >= 3
        val upgCost = t.upgradeCost(engine.mods)
        val canAfford = !isMax && engine.gold >= upgCost
        val upgCol = when {
            isMax -> colGold
            canAfford -> colGreen
            else -> Color.parseColor("#475569")
        }
        drawRoundedPanel(canvas, engine.rectInspectorUpgrade, 18f, if (canAfford) withAlpha(colGreen, 32) else colPanelBg, upgCol, 2.8f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.031f
        textPaint.color = upgCol
        canvas.drawText(if (isMax) "MAKS SEVİYE" else "YÜKSELT", engine.rectInspectorUpgrade.centerX(), engine.rectInspectorUpgrade.centerY() - 5f, textPaint)
        if (!isMax) {
            subTextPaint.textAlign = Paint.Align.CENTER
            subTextPaint.textSize = w * 0.027f
            subTextPaint.color = if (canAfford) colGold else colCrimson
            canvas.drawText("${upgCost}g", engine.rectInspectorUpgrade.centerX(), engine.rectInspectorUpgrade.centerY() + w * 0.034f, subTextPaint)
        }

        // Target Mode Button
        drawRoundedPanel(canvas, engine.rectInspectorTarget, 18f, colPanelBg, colCyan, 2.5f)
        textPaint.textSize = w * 0.025f
        textPaint.color = colMuted
        canvas.drawText("HEDEF", engine.rectInspectorTarget.centerX(), engine.rectInspectorTarget.centerY() - 7f, textPaint)
        textPaint.textSize = w * 0.032f
        textPaint.color = colCyan
        canvas.drawText(t.targetMode.shortLabel, engine.rectInspectorTarget.centerX(), engine.rectInspectorTarget.centerY() + w * 0.034f, textPaint)

        // Sell Button
        drawRoundedPanel(canvas, engine.rectInspectorSell, 18f, withAlpha(colCrimson, 28), colCrimson, 2.5f)
        textPaint.textSize = w * 0.028f
        textPaint.color = colCrimson
        canvas.drawText("SAT", engine.rectInspectorSell.centerX(), engine.rectInspectorSell.centerY() - 6f, textPaint)
        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.026f
        subTextPaint.color = colGold
        canvas.drawText("+${t.sellValue()}g", engine.rectInspectorSell.centerX(), engine.rectInspectorSell.centerY() + w * 0.034f, subTextPaint)
    }

    // =========================================================================
    // OVERLAYS: ROGUELIKE CARDS, PAUSE, VICTORY, DEFEAT
    // =========================================================================

    private fun drawCardSelectOverlay(canvas: Canvas) {
        val w = engine.screenW
        val h = engine.screenH
        canvas.drawColor(Color.argb(215, 4, 7, 16))

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.058f
        textPaint.color = colGold
        canvas.drawText("TAKTİK KARTI SEÇ", w * 0.5f, h * 0.145f, textPaint)

        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.032f
        subTextPaint.color = colMuted
        canvas.drawText("Dalga ${engine.wave} tamamlandı! Kalıcı bir güçlendirme seç.", w * 0.5f, h * 0.188f, subTextPaint)

        for (i in engine.offeredCards.indices) {
            val perk = engine.offeredCards[i]
            val rect = engine.rectCardChoices[i]
            drawRoundedPanel(canvas, rect, 26f, perk.rarity.bgColor, perk.rarity.borderColor, 4f)

            // Rarity pill
            val pillW = w * 0.25f
            val pillH = 38f
            workRect.set(rect.left + 28f, rect.top + 22f, rect.left + 28f + pillW, rect.top + 22f + pillH)
            drawRoundedPanel(canvas, workRect, 12f, withAlpha(perk.rarity.borderColor, 45), perk.rarity.borderColor, 2f)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = w * 0.023f
            textPaint.color = perk.rarity.borderColor
            canvas.drawText(perk.rarity.label, workRect.centerX(), centerTextY(workRect, textPaint), textPaint)

            // Title & Description
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = w * 0.048f
            textPaint.color = Color.WHITE
            canvas.drawText(perk.title, rect.left + 30f, rect.top + rect.height() * 0.56f, textPaint)

            subTextPaint.textAlign = Paint.Align.LEFT
            subTextPaint.textSize = w * 0.031f
            subTextPaint.color = Color.parseColor("#CBD5E1")
            canvas.drawText(perk.description, rect.left + 30f, rect.top + rect.height() * 0.80f, subTextPaint)

            // Right accent hex emblem
            drawHexPolygon(canvas, rect.right - 68f, rect.centerY(), 34f, engine.globalTime + i, withAlpha(perk.accentColor, 65), perk.accentColor, 3f)
        }
    }

    private fun drawPauseOverlay(canvas: Canvas) {
        val w = engine.screenW
        val h = engine.screenH
        canvas.drawColor(Color.argb(205, 4, 7, 16))

        workRect.set(w * 0.09f, h * 0.24f, w * 0.91f, h * 0.80f)
        drawRoundedPanel(canvas, workRect, 30f, colPanelBg, colCyan, 3.5f)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.068f
        textPaint.color = Color.WHITE
        canvas.drawText("DURAKLATILDI", w * 0.5f, h * 0.34f, textPaint)

        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.033f
        subTextPaint.color = colMuted
        canvas.drawText("${engine.currentMap.name}  •  Dalga ${engine.wave}", w * 0.5f, h * 0.39f, subTextPaint)
        canvas.drawText("Aktif Kartlar: ${engine.mods.acquiredPerks.size}  •  Öldürülen: ${engine.totalKills}", w * 0.5f, h * 0.44f, subTextPaint)

        drawModalButton(canvas, engine.rectModalBtn1, "DEVAM ET", colGreen)
        drawModalButton(canvas, engine.rectModalBtn2, "YENİDEN BAŞLA", colCyan)
        drawModalButton(canvas, engine.rectModalBtn3, "ANA MENÜ", colCrimson)
    }

    private fun drawVictoryOverlay(canvas: Canvas) {
        val w = engine.screenW
        val h = engine.screenH
        canvas.drawColor(Color.argb(215, 4, 10, 18))

        workRect.set(w * 0.08f, h * 0.17f, w * 0.92f, h * 0.83f)
        drawRoundedPanel(canvas, workRect, 30f, Color.parseColor("#0B1C24"), colGreen, 4f)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.072f
        textPaint.color = colGreen
        canvas.drawText("ZAFER!", w * 0.5f, h * 0.26f, textPaint)

        val stars = when {
            engine.lives >= engine.maxLives -> 3
            engine.lives >= (engine.maxLives * 0.6f).toInt() -> 2
            else -> 1
        }
        textPaint.textSize = w * 0.085f
        textPaint.color = colGold
        val starStr = buildString { for (s in 1..3) append(if (s <= stars) "★ " else "☆ ") }.trim()
        canvas.drawText(starStr, w * 0.5f, h * 0.335f, textPaint)

        drawMatchStatsBlock(canvas, h * 0.40f)

        drawModalButton(canvas, engine.rectModalBtn1, "SONSUZ MODA DEVAM ET", colGold)
        val hasNext = engine.currentMap.id + 1 < MapDefinitions.maps.size
        drawModalButton(canvas, engine.rectModalBtn2, if (hasNext) "SONRAKİ HARİTA" else "TEKRAR OYNA", colCyan)
        drawModalButton(canvas, engine.rectModalBtn3, "ANA MENÜ", colMuted)
    }

    private fun drawDefeatOverlay(canvas: Canvas) {
        val w = engine.screenW
        val h = engine.screenH
        canvas.drawColor(Color.argb(215, 16, 4, 10))

        workRect.set(w * 0.08f, h * 0.20f, w * 0.92f, h * 0.78f)
        drawRoundedPanel(canvas, workRect, 30f, Color.parseColor("#1D0B16"), colCrimson, 4f)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = w * 0.068f
        textPaint.color = colCrimson
        canvas.drawText("ÇEKİRDEK DÜŞTÜ", w * 0.5f, h * 0.30f, textPaint)

        drawMatchStatsBlock(canvas, h * 0.38f)

        drawModalButton(canvas, engine.rectModalBtn1, "TEKRAR DENE", colCyan)
        drawModalButton(canvas, engine.rectModalBtn2, "ANA MENÜ", colCrimson)
    }

    private fun drawMatchStatsBlock(canvas: Canvas, startY: Float) {
        val w = engine.screenW
        val mvp = engine.getMvpTower()
        val mvpText = if (mvp != null) {
            "MVP Kule: ${mvp.type.displayName} SV${mvp.level} (${mvp.totalDamageDealt.roundToInt()} hasar)"
        } else {
            "MVP Kule: -"
        }
        subTextPaint.textAlign = Paint.Align.CENTER
        subTextPaint.textSize = w * 0.032f
        subTextPaint.color = Color.WHITE
        canvas.drawText("Ulaşılan Dalga: ${engine.wave}  •  Skor: ${engine.score}", w * 0.5f, startY, subTextPaint)
        subTextPaint.color = colGold
        canvas.drawText("Öldürülen: ${engine.totalKills}  •  Kazanılan Altın: ${engine.totalGoldEarned}g", w * 0.5f, startY + w * 0.048f, subTextPaint)
        subTextPaint.color = colCyan
        canvas.drawText(mvpText, w * 0.5f, startY + w * 0.096f, subTextPaint)
    }

    private fun drawModalButton(canvas: Canvas, rect: RectF, label: String, color: Int) {
        drawRoundedPanel(canvas, rect, 22f, withAlpha(color, 36), color, 3.2f)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = engine.screenW * 0.038f
        textPaint.color = Color.WHITE
        canvas.drawText(label, rect.centerX(), centerTextY(rect, textPaint), textPaint)
    }

    // =========================================================================
    // DRAWING HELPERS
    // =========================================================================

    private fun drawRoundedPanel(canvas: Canvas, rect: RectF, radius: Float, fillCol: Int, borderCol: Int, strokeW: Float) {
        fillPaint.color = fillCol
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        strokePaint.color = borderCol
        strokePaint.strokeWidth = strokeW
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawHexPolygon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        rotRad: Float,
        fillCol: Int,
        strokeCol: Int,
        strokeW: Float
    ) {
        workPath.reset()
        for (i in 0 until 6) {
            val a = rotRad + i * (PI.toFloat() / 3f)
            val px = cx + cos(a) * radius
            val py = cy + sin(a) * radius
            if (i == 0) workPath.moveTo(px, py) else workPath.lineTo(px, py)
        }
        workPath.close()
        fillPaint.color = fillCol
        canvas.drawPath(workPath, fillPaint)
        strokePaint.color = strokeCol
        strokePaint.strokeWidth = strokeW
        canvas.drawPath(workPath, strokePaint)
    }

    private fun drawArrowChevron(canvas: Canvas, cx: Float, cy: Float, ux: Float, uy: Float, size: Float, color: Int) {
        val px = -uy
        val py = ux
        strokePaint.color = color
        strokePaint.strokeWidth = 3f
        val tipX = cx + ux * size * 0.6f
        val tipY = cy + uy * size * 0.6f
        val backX = cx - ux * size * 0.5f
        val backY = cy - uy * size * 0.5f
        canvas.drawLine(backX + px * size * 0.65f, backY + py * size * 0.65f, tipX, tipY, strokePaint)
        canvas.drawLine(backX - px * size * 0.65f, backY - py * size * 0.65f, tipX, tipY, strokePaint)
    }

    private fun centerTextY(rect: RectF, paint: Paint): Float {
        val fm = paint.fontMetrics
        return rect.centerY() - (fm.ascent + fm.descent) * 0.5f
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        val a = alpha.coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
