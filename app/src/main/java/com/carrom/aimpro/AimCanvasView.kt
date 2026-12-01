package com.carrom.aimpro

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PointF
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class AimCanvasView(
    context: Context,
    var config: AimConfig
) : View(context) {

    private val boardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6600E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    private val strikerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF1744")
        style = Paint.Style.FILL
    }

    private val strikerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val directRayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E676")
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    private val reflectRayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD600")
        style = Paint.Style.STROKE
        strokeWidth = 4f
        pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!config.aimEnabled) return

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val left = config.boardLeft * w
        val top = config.boardTop * h
        val right = config.boardRight * w
        val bottom = config.boardBottom * h

        if (config.showBoardBox) {
            canvas.drawRect(left, top, right, bottom, boardPaint)
        }

        val startX = config.strikerX * w
        val startY = config.strikerY * h

        val points = computeReflectionPath(
            startX = startX,
            startY = startY,
            angleDeg = config.aimAngleDeg,
            maxTotalLen = config.aimLength * max(w, h),
            maxBounces = config.reflections.coerceIn(0, 5),
            left = left,
            top = top,
            right = right,
            bottom = bottom
        )

        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            val paint = if (i == 0) directRayPaint else reflectRayPaint
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, paint)
        }

        val strikerRadius = min(w, h) * 0.022f
        canvas.drawCircle(startX, startY, strikerRadius, strikerPaint)
        canvas.drawCircle(startX, startY, strikerRadius + 3f, strikerRingPaint)
    }

    private fun computeReflectionPath(
        startX: Float,
        startY: Float,
        angleDeg: Float,
        maxTotalLen: Float,
        maxBounces: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): List<PointF> {
        val result = mutableListOf(PointF(startX, startY))
        if (maxTotalLen <= 1f || right <= left || bottom <= top) return result

        val rad = Math.toRadians(angleDeg.toDouble())
        var dx = cos(rad).toFloat()
        var dy = sin(rad).toFloat()

        var cx = startX
        var cy = startY
        var remaining = maxTotalLen
        var bounces = 0

        while (remaining > 1f && bounces <= maxBounces) {
            var tMin = remaining
            var hitVertical = false
            var hitHorizontal = false

            if (dx > 1e-5f) {
                val tRight = (right - cx) / dx
                if (tRight >= 0f && tRight < tMin) {
                    tMin = tRight
                    hitVertical = true
                    hitHorizontal = false
                }
            } else if (dx < -1e-5f) {
                val tLeft = (left - cx) / dx
                if (tLeft >= 0f && tLeft < tMin) {
                    tMin = tLeft
                    hitVertical = true
                    hitHorizontal = false
                }
            }

            if (dy > 1e-5f) {
                val tBottom = (bottom - cy) / dy
                if (tBottom >= 0f && tBottom < tMin) {
                    tMin = tBottom
                    hitVertical = false
                    hitHorizontal = true
                } else if (tBottom >= 0f && abs(tBottom - tMin) < 1e-3f) {
                    hitHorizontal = true
                }
            } else if (dy < -1e-5f) {
                val tTop = (top - cy) / dy
                if (tTop >= 0f && tTop < tMin) {
                    tMin = tTop
                    hitVertical = false
                    hitHorizontal = true
                } else if (tTop >= 0f && abs(tTop - tMin) < 1e-3f) {
                    hitHorizontal = true
                }
            }

            val nx = cx + dx * tMin
            val ny = cy + dy * tMin
            result.add(PointF(nx, ny))

            remaining -= tMin
            cx = nx
            cy = ny

            if (remaining <= 1f || bounces >= maxBounces) break

            if (hitVertical) dx = -dx
            if (hitHorizontal) dy = -dy
            bounces++
        }

        return result
    }
}
