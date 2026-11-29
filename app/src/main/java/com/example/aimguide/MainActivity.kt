package com.example.aimguide

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.hypot

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(AimView(this))
    }
}

class AimView(context: Context) : View(context) {

    private val ballR = 30f
    private val cue = PointF()     // White ball (cue ball)
    private val obj = PointF()     // Object ball
    private val pocket = PointF()  // Target pocket
    private var dragging: PointF? = null
    private var initialized = false

    private val feltPaint = Paint().apply { color = Color.rgb(0, 110, 50) }
    private val pocketPaint = Paint().apply { color = Color.BLACK }
    private val whitePaint = Paint().apply { color = Color.WHITE }
    private val redPaint = Paint().apply { color = Color.RED }
    private val yellowPaint = Paint().apply { color = Color.YELLOW }
    private val ghostPaint = Paint().apply {
        color = Color.LTGRAY
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }
    private val whiteLine = linePaint(Color.WHITE)
    private val redLine = linePaint(Color.RED)
    private val yellowLine = linePaint(Color.YELLOW)
    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 32f
        isAntiAlias = true
    }

    private fun linePaint(c: Int) = Paint().apply {
        color = c
        strokeWidth = 5f
        isAntiAlias = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!initialized) {
            cue.set(w * 0.2f, h * 0.5f)
            obj.set(w * 0.6f, h * 0.5f)
            pocket.set(w * 0.9f, h * 0.2f)
            initialized = true
        }
    }

    // Ghost ball: behind the object ball, on the opposite side from the pocket,
    // at a distance of 2 * radius (the moment of contact).
    private fun ghost(): PointF {
        val dx = obj.x - pocket.x
        val dy = obj.y - pocket.y
        val len = hypot(dx, dy)
        if (len < 1f) return PointF(obj.x, obj.y)
        return PointF(
            obj.x + dx / len * 2 * ballR,
            obj.y + dy / len * 2 * ballR
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), feltPaint)

        // Pockets at the six corners and middle sides
        val pr = 45f
        val w = width.toFloat()
        val h = height.toFloat()
        val pockets = listOf(
            PointF(0f, 0f), PointF(w / 2, 0f), PointF(w, 0f),
            PointF(0f, h), PointF(w / 2, h), PointF(w, h)
        )
        for (p in pockets) canvas.drawCircle(p.x, p.y, pr, pocketPaint)

        val g = ghost()

        // 1. White line: cue ball center -> ghost ball center
        canvas.drawLine(cue.x, cue.y, g.x, g.y, whiteLine)
        // 2. Red line: ghost ball center -> object ball center (contact line)
        canvas.drawLine(g.x, g.y, obj.x, obj.y, redLine)
        // 3. Yellow line: object ball center -> pocket center
        canvas.drawLine(obj.x, obj.y, pocket.x, pocket.y, yellowLine)

        canvas.drawCircle(g.x, g.y, ballR, ghostPaint)
        canvas.drawCircle(cue.x, cue.y, ballR, whitePaint)
        canvas.drawCircle(obj.x, obj.y, ballR, redPaint)
        canvas.drawCircle(pocket.x, pocket.y, 18f, yellowPaint)

        canvas.drawText("White: cue path  Red: contact  Yellow: object path", 20f, 45f, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // Pick the point closest to the finger (within 120 px)
                dragging = listOf(cue, obj, pocket)
                    .minByOrNull { hypot(it.x - x, it.y - y) }
                    ?.takeIf { hypot(it.x - x, it.y - y) < 120f }
            }
            MotionEvent.ACTION_MOVE -> {
                dragging?.let {
                    it.x = x.coerceIn(ballR, width - ballR)
                    it.y = y.coerceIn(ballR, height - ballR)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = null
        }
        invalidate()
        return true
    }
}
