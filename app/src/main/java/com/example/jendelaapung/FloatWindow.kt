package com.example.jendelaapung

import android.annotation.SuppressLint
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

/**
 * Jendela mini (browser / catatan): geser lewat judul, ubah ukuran di pojok kanan bawah,
 * lipat, tutup. Didorong ke pinggir layar: berubah jadi tab kecil, tarik ke dalam untuk membuka.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
class FloatWindow(private val c: Context, private val wm: WindowManager, kind: String, private val onClose: (FloatWindow) -> Unit) {
    private val dm = c.resources.displayMetrics
    private fun dp(v: Int) = T.dp(c, v)
    private val root = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = T.rr(c, T.SURFACE, 14, T.S2)
        outlineProvider = ViewOutlineProvider.BACKGROUND
        clipToOutline = true
    }
    private val fullH = dp(400)
    private val lp = T.lp(minOf(dm.widthPixels - dp(40), dp(320)), fullH, T.NTM or T.NL).apply {
        x = dp(30); y = dp(120)
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
    }
    private var web: WebView? = null
    private var removed = false
    private var tab: View? = null
    private var side = 0

    private fun upd() { runCatching { wm.updateViewLayout(root, lp) } }

    init {
        val bar = LinearLayout(c).apply { setBackgroundColor(T.S2); gravity = Gravity.CENTER_VERTICAL }
        val title = T.tv(c, if (kind == "web") "Browser" else "Catatan", 14f, T.TEXT, true).apply {
            setPadding(dp(14), dp(10), dp(10), dp(10))
        }
        val body = FrameLayout(c)
        fun tb(t: String, f: () -> Unit) = T.tv(c, t, 20f, T.SUB).apply {
            gravity = Gravity.CENTER; setOnClickListener { f() }
        }
        bar.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(tb("–") {
            val hide = body.visibility == View.VISIBLE
            body.visibility = if (hide) View.GONE else View.VISIBLE
            lp.height = if (hide) -2 else fullH
            upd()
        }, LinearLayout.LayoutParams(dp(44), dp(40)))
        bar.addView(tb("×") { close() }, LinearLayout.LayoutParams(dp(44), dp(40)))
        root.addView(bar, LinearLayout.LayoutParams(-1, -2))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0
        title.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = lp.x; sy = lp.y }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx + (e.rawX - dx).toInt()
                    lp.y = (sy + (e.rawY - dy).toInt()).coerceAtLeast(dp(24))
                    upd()
                }
                MotionEvent.ACTION_UP -> {
                    val w = dm.widthPixels
                    if (lp.x <= dp(12)) dock(-1) else if (lp.x + lp.width >= w - dp(12)) dock(1)
                }
            }
            true
        }

        if (kind == "web") buildWeb(body) else buildNote(body)

        val grip = T.tv(c, "◢", 14f, T.SUB).apply { gravity = Gravity.END; setPadding(0, 0, dp(8), dp(2)) }
        var w0 = 0; var h0 = 0
        grip.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; w0 = lp.width; h0 = lp.height }
                MotionEvent.ACTION_MOVE -> {
                    lp.width = maxOf(dp(200), w0 + (e.rawX - dx).toInt())
                    lp.height = maxOf(dp(160), h0 + (e.rawY - dy).toInt())
                    upd()
                }
            }
            true
        }
        root.addView(grip, LinearLayout.LayoutParams(-1, dp(26)))
        runCatching { wm.addView(root, lp) }
    }

    private fun dock(s: Int) {
        side = s
        runCatching { wm.removeView(root) }
        val tw = dp(28); val th = dp(88)
        val v = TextView(c).apply {
            text = if (s < 0) "›" else "‹"
            textSize = 20f; setTextColor(T.ACCENT); gravity = Gravity.CENTER
            background = T.rr(c, T.SURFACE, 10, T.ACCENT)
        }
        val tlp = T.lp(tw, th, T.NF or T.NTM or T.NL).apply {
            x = if (s < 0) 0 else dm.widthPixels - tw
            y = lp.y + dp(20)
        }
        var sx = 0f; var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val inward = (e.rawX - sx) * (if (side < 0) 1 else -1)
                    if (!moved && inward > dp(16)) { moved = true; undock() }
                }
                MotionEvent.ACTION_UP -> if (!moved) undock()
            }
            true
        }
        tab = v
        runCatching { wm.addView(v, tlp) }
    }

    private fun undock() {
        tab?.let { runCatching { wm.removeView(it) } }
        tab = null
        lp.x = if (side < 0) dp(12) else dm.widthPixels - lp.width - dp(12)
        side = 0
        runCatching { wm.addView(root, lp) }
    }

    private fun buildWeb(body: FrameLayout) {
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val url = EditText(c).apply {
            hint = "Cari atau ketik alamat"; setHintTextColor(T.SUB); setTextColor(T.TEXT)
            textSize = 14f; isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_GO
            background = T.rr(c, T.S2, 8)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val wv = WebView(c).apply {
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            setBackgroundColor(T.SURFACE)
            loadUrl("https://duckduckgo.com")
        }
        web = wv
        url.setOnEditorActionListener { v, _, _ ->
            val t = v.text.toString().trim()
            wv.loadUrl(
                when {
                    t.startsWith("http") -> t
                    t.contains(".") && !t.contains(" ") -> "https://$t"
                    else -> "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(t, "UTF-8")
                }
            )
            true
        }
        col.addView(url, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
        col.addView(wv, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(col, FrameLayout.LayoutParams(-1, -1))
    }

    private fun buildNote(body: FrameLayout) {
        val sp = c.getSharedPreferences("catatan", Context.MODE_PRIVATE)
        val et = EditText(c).apply {
            hint = "Tulis catatan..."; setHintTextColor(T.SUB); setTextColor(T.TEXT)
            textSize = 15f; background = null
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setText(sp.getString("isi", ""))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { sp.edit().putString("isi", s.toString()).apply() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            })
        }
        body.addView(et, FrameLayout.LayoutParams(-1, -1))
    }

    fun remove() {
        if (removed) return
        removed = true
        runCatching { wm.removeView(root) }
        tab?.let { runCatching { wm.removeView(it) } }
        web?.destroy()
    }

    fun close() { remove(); onClose(this) }
}
