package com.aegiscore.td

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.Build
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    val storage = GameStorage(context)
    val sound = SoundEngine()
    val haptics = Haptics(context)
    val engine = GameEngine(storage, sound, haptics)
    private val renderer = GameRenderer(engine)

    @Volatile
    private var running = false
    private var renderThread: Thread? = null

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        engine.resize(width.toFloat(), height.toFloat())
        startLoop()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        engine.resize(width.toFloat(), height.toFloat())
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        stopLoop()
    }

    fun onHostResume() {
        sound.start()
        if (holder.surface.isValid && !running) {
            startLoop()
        }
    }

    fun onHostPause() {
        if (engine.screenState == ScreenState.PLAYING) {
            engine.screenState = ScreenState.PAUSED
        }
        stopLoop()
        sound.stop()
    }

    private fun startLoop() {
        if (running) return
        running = true
        renderThread = Thread({ runGameLoop() }, "AegisRenderThread").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    private fun stopLoop() {
        running = false
        try {
            renderThread?.join(500)
        } catch (_: InterruptedException) {
        }
        renderThread = null
    }

    private fun runGameLoop() {
        var lastNs = System.nanoTime()
        while (running) {
            val nowNs = System.nanoTime()
            val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat()
            lastNs = nowNs

            engine.update(dt)

            if (!holder.surface.isValid) {
                try { Thread.sleep(16) } catch (_: InterruptedException) {}
                continue
            }
            var canvas: Canvas? = null
            try {
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    holder.lockHardwareCanvas()
                } else {
                    holder.lockCanvas()
                }
                if (canvas != null) {
                    renderer.render(canvas)
                }
            } catch (_: Throwable) {
                // Surface might be tearing down during lifecycle transition
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            engine.enqueueTap(event.x, event.y)
            return true
        }
        return super.onTouchEvent(event)
    }
}
