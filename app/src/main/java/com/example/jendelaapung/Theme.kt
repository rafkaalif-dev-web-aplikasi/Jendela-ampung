package com.example.jendelaapung

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/** Warna dan helper tampilan. Palet gelap yang kalem, aksen hijau-teal redup. */
object T {
    val BG = Color.parseColor("#14181C")
    val SURFACE = Color.parseColor("#1E242A")
    val S2 = Color.parseColor("#2A323A")
    val ACCENT = Color.parseColor("#4C9A86")
    val TEXT = Color.parseColor("#E4E7EA")
    val SUB = Color.parseColor("#8D97A0")

    val NF = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    val NTM = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
    val NL = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    val WO = WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun rr(c: Context, color: Int, r: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(c, r).toFloat()
        if (stroke != 0) setStroke(dp(c, 1), stroke)
    }

    fun tv(c: Context, t: String, sp: Float, color: Int = TEXT, bold: Boolean = false) = TextView(c).apply {
        text = t; textSize = sp; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    fun btn(c: Context, t: String, filled: Boolean = false, f: () -> Unit) =
        tv(c, t, 14f, if (filled) BG else TEXT, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10))
            background = rr(c, if (filled) ACCENT else S2, 10)
            setOnClickListener { f() }
        }

    fun lp(w: Int, h: Int, flags: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }
}

/** Logo: dua jendela yang saling tumpuk. */
class LogoView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(cv: Canvas) {
        val w = width.toFloat(); val r = w * .16f
        p.color = T.ACCENT; cv.drawRoundRect(w * .12f, w * .12f, w * .64f, w * .64f, r, r, p)
        p.color = T.TEXT; cv.drawRoundRect(w * .36f, w * .36f, w * .88f, w * .88f, r, r, p)
        p.color = T.BG; cv.drawRoundRect(w * .44f, w * .50f, w * .80f, w * .56f, w * .03f, w * .03f, p)
    }
}
