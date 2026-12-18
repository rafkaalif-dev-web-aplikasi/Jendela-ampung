package com.example.jendelaapung

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * Memantau jendela aplikasi lain. Kalau jendela didorong ke pinggir layar, jendela disembunyikan
 * dan diganti tab kecil. Tab ditarik ke dalam (atau diketuk) untuk memunculkannya lagi.
 * Eksperimental: bergantung pada format keluaran dumpsys tiap versi Android.
 */
@SuppressLint("ClickableViewAccessibility")
class TaskDock(private val c: Context, private val wm: WindowManager, private val h: Handler, private val onEmpty: () -> Unit) {
    private class Tr(val id: Int, val label: String) {
        var side = 0
        var restore = IntArray(4)
        var last = IntArray(0)
        var stable = 0
        var miss = 0
        var tab: View? = null
    }

    private val list = mutableListOf<Tr>()
    private var running = false
    private var busy = false
    private val W get() = c.resources.displayMetrics.widthPixels

    fun isEmpty() = list.isEmpty()

    fun add(id: Int, label: String) {
        if (list.none { it.id == id }) list.add(Tr(id, label))
        if (!running) { running = true; h.postDelayed(tick, 1500) }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (list.isEmpty()) { running = false; onEmpty(); return }
            if (!busy) {
                busy = true
                Thread {
                    val dump = Sh.run("dumpsys activity activities")
                    h.post { busy = false; handle(dump) }
                }.start()
            }
            h.postDelayed(this, 1500)
        }
    }

    private fun handle(dump: String) {
        for (t in list.toList()) {
            val b = bounds(dump, t.id)
            if (b == null) { if (++t.miss >= 3) drop(t); continue }
            t.miss = 0
            if (t.side != 0) continue
            val w = b[2] - b[0]
            t.stable = if (t.last.contentEquals(b)) t.stable + 1 else 0
            t.last = b
            if (t.stable >= 1 && w > 0 && w < W * 9 / 10) {
                if (b[0] <= T.dp(c, 2)) dock(t, -1, b) else if (b[2] >= W - T.dp(c, 2)) dock(t, 1, b)
            }
        }
    }

    private fun bounds(d: String, id: Int): IntArray? {
        val m = Regex("Task(Record)?\\{[^}\\n]* #$id[ :]").find(d) ?: return null
        val block = d.substring(m.range.first, minOf(d.length, m.range.first + 2500))
        val r = Regex("mBounds=Rect\\((-?\\d+), (-?\\d+) - (-?\\d+), (-?\\d+)\\)").find(block)
            ?: Regex(" bounds=\\[(-?\\d+),(-?\\d+)\\]\\[(-?\\d+),(-?\\d+)\\]").find(block)
            ?: return null
        return IntArray(4) { r.groupValues[it + 1].toInt() }
    }

    private fun dock(t: Tr, side: Int, b: IntArray) {
        val w = b[2] - b[0]; val g = T.dp(c, 10); val s = T.dp(c, 4)
        t.restore = if (side < 0) intArrayOf(g, b[1], g + w, b[3]) else intArrayOf(W - g - w, b[1], W - g, b[3])
        val hide = if (side < 0) intArrayOf(s - w, b[1], s, b[3]) else intArrayOf(W - s, b[1], W - s + w, b[3])
        t.side = side
        resize(t.id, hide)
        showTab(t, b)
    }

    private fun resize(id: Int, r: IntArray) {
        Thread { Sh.run("am task resize $id ${r[0]} ${r[1]} ${r[2]} ${r[3]}") }.start()
    }

    private fun showTab(t: Tr, b: IntArray) {
        val tw = T.dp(c, 28); val th = T.dp(c, 88)
        val v = TextView(c).apply {
            text = if (t.side < 0) "›" else "‹"
            textSize = 20f; setTextColor(T.ACCENT); gravity = Gravity.CENTER
            background = T.rr(c, T.SURFACE, 10, T.ACCENT)
        }
        val lp = T.lp(tw, th, T.NF or T.NTM or T.NL).apply {
            x = if (t.side < 0) 0 else W - tw
            y = ((b[1] + b[3]) / 2 - th / 2).coerceAtLeast(T.dp(c, 40))
        }
        var sx = 0f; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val inward = (e.rawX - sx) * (if (t.side < 0) 1 else -1)
                    if (!moved && inward > T.dp(c, 16)) { moved = true; undock(t) }
                }
                MotionEvent.ACTION_UP -> if (!moved) undock(t)
            }
            true
        }
        runCatching { wm.addView(v, lp); t.tab = v }
    }

    private fun undock(t: Tr) {
        t.tab?.let { runCatching { wm.removeView(it) } }
        t.tab = null
        t.side = 0; t.stable = 0; t.last = IntArray(0)
        resize(t.id, t.restore)
    }

    private fun drop(t: Tr) {
        t.tab?.let { runCatching { wm.removeView(it) } }
        list.remove(t)
    }

    /** Dipanggil saat layanan berhenti: kembalikan semua jendela yang sedang disembunyikan. */
    fun restoreAll() {
        for (t in list.toList()) {
            if (t.side != 0) {
                t.tab?.let { runCatching { wm.removeView(it) } }
                resize(t.id, t.restore)
            }
        }
        list.clear()
    }
}
