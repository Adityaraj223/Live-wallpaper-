package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.MotionEvent
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class WallpaperRenderer {
    private val particles = mutableListOf<Particle>()
    private var width = 0
    private var height = 0

    // Wave phase animation
    private var wavePhase = 0f

    // Touch ripple animation
    private var touchX = -1f
    private var touchY = -1f
    private var rippleRadius = 0f
    private val maxRippleRadius = 350f
    private var isTouching = false

    class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var currentRadius: Float,
        val color: Int
    )

    fun setSize(w: Int, h: Int) {
        if (w == width && h == height) return
        width = w
        height = h
        reinitParticles(particles.size)
    }

    private fun reinitParticles(count: Int) {
        if (width <= 0 || height <= 0) return

        while (particles.size < count) {
            val sizeMultiplier = Random.nextFloat() * 1.5f + 0.5f // relative size multiplier
            val angle = Random.nextFloat() * 2 * Math.PI.toFloat()
            val velocity = Random.nextFloat() * 0.8f + 0.2f
            particles.add(
                Particle(
                    x = Random.nextFloat() * width,
                    y = Random.nextFloat() * height,
                    vx = Math.cos(angle.toDouble()).toFloat() * velocity,
                    vy = Math.sin(angle.toDouble()).toFloat() * velocity,
                    currentRadius = sizeMultiplier,
                    color = if (Random.nextBoolean()) 0 else 1 // indicator for accent color 1 or 2
                )
            )
        }

        while (particles.size > count) {
            particles.removeAt(particles.size - 1)
        }
    }

    fun onTouchEvent(event: MotionEvent, enableTouch: Boolean) {
        if (!enableTouch) {
            isTouching = false
            return
        }
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                touchX = event.x
                touchY = event.y
                isTouching = true
                if (event.action == MotionEvent.ACTION_DOWN) {
                    rippleRadius = 0f
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isTouching = false
            }
        }
    }

    fun render(canvas: Canvas, config: WallpaperConfig, density: Float) {
        // Ensure bounds are set
        if (width <= 0 || height <= 0) return

        // Scale counts
        val targetCount = config.particleCount
        if (particles.size != targetCount) {
            reinitParticles(targetCount)
        }

        val theme = config.theme
        val baseSpeed = config.particleSpeed
        val targetParticleSizeDp = config.particleSize
        val particleSizePx = targetParticleSizeDp * density
        val waveAmpPx = config.waveAmplitude * density

        // Scale animation rates
        wavePhase += 0.012f * config.waveSpeed

        // Soften touch ripples
        if (isTouching) {
            rippleRadius += (maxRippleRadius * density - rippleRadius) * 0.12f
        } else {
            rippleRadius *= 0.88f
        }

        // 1. Draw solid background canvas
        canvas.drawColor(theme.backgroundColor.toInt())

        // 2. Draw ambient radial glow centered on screen
        val radialPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        val glowRadius = width * 0.75f
        if (glowRadius > 10f) {
            // Overlay subtle secondary accent glow
            val gradient = RadialGradient(
                width / 2f,
                height / 2f,
                glowRadius,
                intArrayOf(theme.accentColor2.toInt() and 0x22FFFFFF, 0x00000000),
                null,
                Shader.TileMode.CLAMP
            )
            radialPaint.shader = gradient
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), radialPaint)
        }

        // 3. Draw Quantum Waves
        val wavePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * density
            color = theme.waveColor.toInt()
        }

        val wavePath1 = Path()
        val wavePath2 = Path()

        wavePath1.moveTo(0f, height * 0.5f)
        wavePath2.moveTo(0f, height * 0.55f)

        // Draw multiple smooth overlapping sin/cos equations
        val step = 15
        for (x in 0..width step step) {
            val xF = x.toFloat()
            val y1 = height * 0.5f + sin(xF * 0.0025f + wavePhase) * waveAmpPx + sin(xF * 0.005f + wavePhase * 0.4f) * (waveAmpPx * 0.35f)
            val y2 = height * 0.53f + sin(xF * 0.002f - wavePhase * 1.1f) * (waveAmpPx * 0.85f) + sin(xF * 0.0048f - wavePhase * 0.55f) * (waveAmpPx * 0.22f)
            wavePath1.lineTo(xF, y1)
            wavePath2.lineTo(xF, y2)
        }
        canvas.drawPath(wavePath1, wavePaint)

        // Draw secondary softer wave
        wavePaint.color = (theme.waveColor.toInt() and 0x00FFFFFF) or 0x0E000000 or (theme.waveColor.toInt() and -0x1000000)
        wavePaint.strokeWidth = 1.2f * density
        canvas.drawPath(wavePath2, wavePaint)

        // 4. Draw touch ripple circle mechanics
        if (rippleRadius > 1f && config.touchRipples) {
            val targetRippleMax = maxRippleRadius * density
            val factor = ((targetRippleMax - rippleRadius) / targetRippleMax).coerceIn(0f, 1f)
            
            val ripplePaint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeWidth = factor * 4.5f * density + 1f
                color = (theme.accentColor1.toInt() and 0x00FFFFFF) or ((factor * 80).toInt() shl 24)
            }
            canvas.drawCircle(touchX, touchY, rippleRadius, ripplePaint)

            ripplePaint.style = Paint.Style.FILL
            ripplePaint.color = (theme.accentColor2.toInt() and 0x00FFFFFF) or ((factor * 20).toInt() shl 24)
            canvas.drawCircle(touchX, touchY, rippleRadius * 0.52f, ripplePaint)
        }

        // 5. Draw connection web plexus lines between coordinates
        val linePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 0.8f * density
        }
        val maxConnectDist = 135f * density
        val maxConnectDistSq = maxConnectDist * maxConnectDist

        if (config.connectParticles && particles.isNotEmpty()) {
            for (i in 0 until particles.size) {
                val p1 = particles[i]
                for (j in i + 1 until particles.size) {
                    val p2 = particles[j]
                    val dx = p1.x - p2.x
                    val dy = p1.y - p2.y
                    val distSq = dx * dx + dy * dy
                    if (distSq < maxConnectDistSq) {
                        val dist = sqrt(distSq)
                        val factor = (1f - dist / maxConnectDist).coerceIn(0f, 1f)
                        val alpha = (factor * 70).toInt()
                        if (alpha > 3) {
                            val lineColor = if (p1.color == 0) theme.accentColor1 else theme.accentColor2
                            linePaint.color = (lineColor.toInt() and 0x00FFFFFF) or (alpha shl 24)
                            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, linePaint)
                        }
                    }
                }
            }
        }

        // 6. Draw glowing drift particles
        val pPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        for (p in particles) {
            // Apply physics push if touch ripple is active
            if (config.touchRipples && isTouching && touchX >= 0 && touchY >= 0) {
                val dx = p.x - touchX
                val dy = p.y - touchY
                val dist = sqrt(dx * dx + dy * dy)
                val targetRippleRadius = maxRippleRadius * density
                if (dist < targetRippleRadius && dist > 1.0f) {
                    val force = (1f - dist / targetRippleRadius) * 10f * density
                    p.x += (dx / dist) * force
                    p.y += (dy / dist) * force
                }
            }

            // Standard velocities drift
            p.x += p.vx * baseSpeed * density
            p.y += p.vy * baseSpeed * density

            // Elastic coordinate bounds wrapping
            if (p.x < -10) p.x = width.toFloat() + 5
            if (p.x > width + 10) p.x = -5f
            if (p.y < -10) p.y = height.toFloat() + 5
            if (p.y > height + 10) p.y = -5f

            val size = p.currentRadius * particleSizePx
            val pColor = if (p.color == 0) theme.accentColor1.toInt() else theme.accentColor2.toInt()

            // Outer blur circle glow effect
            pPaint.color = (pColor and 0x00FFFFFF) or (0x40 shl 24)
            canvas.drawCircle(p.x, p.y, size * 2.5f, pPaint)

            // Inner crisp light particle core
            pPaint.color = pColor
            canvas.drawCircle(p.x, p.y, size, pPaint)
        }
    }
}
