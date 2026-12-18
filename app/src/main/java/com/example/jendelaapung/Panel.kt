package com.example.jendelaapung

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*

/** Strip ikon sempit di samping gelembung, mirip sidebar jendela mengambang Redmi. */
@SuppressLint("ClickableViewAccessibility")
class Panel(
    private val c: Context, private val wm: WindowManager,
    left: Boolean, anchorY: Int, bubbleSize: Int,
    private val onPick: (AppItem) -> Unit, private val onMini: (String) -> Unit, private val onClose: () -> Unit
) {
    private val dm = c.resources.displayMetrics
    private var closed = false
    private fun dp(v: Int) = T.dp(c, v)
    private val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
    private val root = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = T.rr(c, T.SURFACE, 18, T.S2)
        setPadding(0, dp(8), 0, dp(8))
    }
    private val lp = T.lp(dp(52), minOf(dp(340), dm.heightPixels * 55 / 100), T.NF or T.NTM or T.WO).apply {
        x = if (left) bubbleSize + dp(6) else dm.widthPixels - bubbleSize - dp(6) - dp(52)
        y = (anchorY - dp(20)).coerceIn(dp(40), dm.heightPixels - height - dp(40))
    }

    private fun chip(t: String, f: () -> Unit) = T.tv(c, t, 10f, T.TEXT, true).apply {
        gravity = Gravity.CENTER
        background = T.rr(c, T.S2, 10)
        setOnClickListener { f() }
    }

    private fun build() {
        col.removeAllViews()
        for (a in AppRepo.list(c, "")) {
            col.addView(ImageView(c).apply {
                setImageDrawable(a.icon)
                setOnClickListener { close(); onPick(a) }
                setOnLongClickListener {
                    val on = AppRepo.toggle(c, a.pkg)
                    Toast.makeText(c, if (on) "Disematkan di atas" else "Sematan dilepas", Toast.LENGTH_SHORT).show()
                    build()
                    true
                }
            }, LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(0, dp(4), 0, dp(4)) })
        }
    }

    fun show() { runCatching { wm.addView(root, lp) } }

    fun close() {
        if (closed) return
        closed = true
        runCatching { wm.removeView(root) }
        onClose()
    }

    init {
        root.addView(chip("Web") { onMini("web"); close() }, LinearLayout.LayoutParams(dp(38), dp(30)).apply { bottomMargin = dp(4) })
        root.addView(chip("Catat") { onMini("note"); close() }, LinearLayout.LayoutParams(dp(38), dp(30)))
        root.addView(View(c).apply { setBackgroundColor(T.S2) }, LinearLayout.LayoutParams(dp(30), dp(1)).apply { setMargins(0, dp(8), 0, dp(4)) })
        val sv = ScrollView(c).apply { isVerticalScrollBarEnabled = false; addView(col) }
        root.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))
        build()
        root.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_OUTSIDE) close(); false }
    }
}
