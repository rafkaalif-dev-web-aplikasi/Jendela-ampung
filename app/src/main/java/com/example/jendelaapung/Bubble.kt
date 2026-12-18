package com.example.jendelaapung

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import kotlin.math.hypot

/** Logo melayang. Dilepas di pinggir: separuh tersembunyi. Disentuh atau ditarik: muncul. */
@SuppressLint("ClickableViewAccessibility")
class Bubble(private val c: Context, private val wm: WindowManager, private val onTap: (Bubble) -> Unit) {
    val size = T.dp(c, 42)
    private val W get() = c.resources.displayMetrics.widthPixels
    private val H get() = c.resources.displayMetrics.heightPixels
    private val v = FrameLayout(c).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(T.SURFACE); setStroke(T.dp(c, 1), T.ACCENT)
        }
        val p = T.dp(c, 9)
        setPadding(p, p, p, p)
        addView(LogoView(c))
    }
    private val lp = T.lp(size, size, T.NF or T.NTM or T.NL).apply { x = -size / 2; y = T.dp(c, 240) }
    private var anim: ValueAnimator? = null

    private fun upd() { runCatching { wm.updateViewLayout(v, lp) } }

    private fun animX(to: Int) {
        anim?.cancel()
        anim = ValueAnimator.ofInt(lp.x, to).apply {
            duration = 170
            addUpdateListener { lp.x = it.animatedValue as Int; upd() }
            start()
        }
    }

    fun isLeft() = lp.x + size / 2 < W / 2
    fun y() = lp.y

    fun show() { runCatching { wm.addView(v, lp) }; v.alpha = .6f }
    fun remove() { anim?.cancel(); runCatching { wm.removeView(v) } }

    fun dock() {
        val left = lp.x + size / 2 < W / 2
        animX(if (left) -size / 2 else W - size / 2)
        v.animate().alpha(.6f).setDuration(170).start()
    }

    fun reveal() {
        val left = lp.x + size / 2 < W / 2
        v.animate().alpha(1f).setDuration(120).start()
        animX(if (left) 0 else W - size)
    }

    init {
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    anim?.cancel(); v.alpha = 1f
                    sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (!moved && hypot(dx.toDouble(), dy.toDouble()) > T.dp(c, 8)) moved = true
                    if (moved) {
                        lp.x = (ox + dx).toInt()
                        lp.y = (oy + dy).toInt().coerceIn(T.dp(c, 24), H - size)
                        upd()
                    }
                }
                MotionEvent.ACTION_UP -> if (moved) dock() else onTap(this)
            }
            true
        }
    }
}
