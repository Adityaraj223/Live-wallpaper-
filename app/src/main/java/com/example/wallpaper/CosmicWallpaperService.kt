package com.example.wallpaper

import android.content.SharedPreferences
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder

class CosmicWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return CosmicWallpaperEngine()
    }

    inner class CosmicWallpaperEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val renderer = WallpaperRenderer()
        private var config = WallpaperConfig()

        private val handler = Handler(Looper.getMainLooper())
        private var isVisible = false

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (isVisible) {
                    // Keep rendering at ~60fps
                    handler.postDelayed(this, 16)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            // Load initially saved state
            config = WallpaperConfigRepository.loadConfig(applicationContext)
            // Bind callback for live hot-swapping sliders in SharedPreferences
            WallpaperConfigRepository.registerListener(applicationContext, this)
            // Let system map touch motions
            setTouchEventsEnabled(true)
        }

        override fun onDestroy() {
            super.onDestroy()
            stopLoop()
            WallpaperConfigRepository.unregisterListener(applicationContext, this)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisible = visible
            if (visible) {
                startLoop()
            } else {
                stopLoop()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            renderer.setSize(width, height)
            drawFrame()
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            event?.let {
                renderer.onTouchEvent(it, config.touchRipples)
            }
        }

        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            // Live synchronizing whenever adjustments are submitted from controls panel
            config = WallpaperConfigRepository.loadConfig(applicationContext)
        }

        private fun startLoop() {
            handler.removeCallbacks(drawRunnable)
            handler.post(drawRunnable)
        }

        private fun stopLoop() {
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val density = resources.displayMetrics.density
                    renderer.render(canvas, config, density)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                canvas?.let {
                    try {
                        holder.unlockCanvasAndPost(it)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }
}
