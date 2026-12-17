package com.example.jendelaapung

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

/** Satu jendela mengambang: bisa digeser (judul), diubah ukuran (pojok kanan bawah), dilipat, ditutup. */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
class FloatWindow(private val c: Context, kind: String, private val onClose: (FloatWindow) -> Unit) {
    private val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private fun dp(v: Int) = (v * c.resources.displayMetrics.density).toInt()
    private val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
    private val lp = WindowManager.LayoutParams(
        dp(300), dp(400), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = dp(30); y = dp(120)
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
    }
    private var web: WebView? = null
    private var removed = false

    init {
        val bar = LinearLayout(c).apply { setBackgroundColor(Color.parseColor("#1f9d55")); gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(c).apply {
            text = if (kind == "web") "Browser" else "Catatan"
            setTextColor(Color.WHITE); setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val body = FrameLayout(c)
        fun tb(t: String, f: () -> Unit) = Button(c).apply {
            text = t; setTextColor(Color.WHITE); setBackgroundColor(Color.TRANSPARENT); setOnClickListener { f() }
        }
        bar.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(tb("–") {
            val hide = body.visibility == View.VISIBLE
            body.visibility = if (hide) View.GONE else View.VISIBLE
            lp.height = if (hide) -2 else dp(400); wm.updateViewLayout(root, lp)
        }, LinearLayout.LayoutParams(dp(48), dp(40)))
        bar.addView(tb("×") { close() }, LinearLayout.LayoutParams(dp(48), dp(40)))
        root.addView(bar, LinearLayout.LayoutParams(-1, -2))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        // geser jendela lewat bilah judul
        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0
        title.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = lp.x; sy = lp.y }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx + (e.rawX - dx).toInt(); lp.y = sy + (e.rawY - dy).toInt()
                    wm.updateViewLayout(root, lp)
                }
            }
            true
        }

        if (kind == "web") buildWeb(body) else buildNote(body)

        // pegangan ubah ukuran
        val grip = TextView(c).apply { text = "◢"; setTextColor(Color.GRAY); gravity = Gravity.END; setPadding(0, 0, dp(6), 0) }
        var w0 = 0; var h0 = 0
        grip.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; w0 = lp.width; h0 = lp.height }
                MotionEvent.ACTION_MOVE -> {
                    lp.width = maxOf(dp(200), w0 + (e.rawX - dx).toInt())
                    lp.height = maxOf(dp(160), h0 + (e.rawY - dy).toInt())
                    wm.updateViewLayout(root, lp)
                }
            }
            true
        }
        root.addView(grip, LinearLayout.LayoutParams(-1, dp(28)))
        wm.addView(root, lp)
    }

    private fun buildWeb(body: FrameLayout) {
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val url = EditText(c).apply {
            hint = "Cari atau ketik alamat"; isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_GO
        }
        val wv = WebView(c).apply {
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            webViewClient = WebViewClient()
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
        col.addView(url, LinearLayout.LayoutParams(-1, -2))
        col.addView(wv, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(col, FrameLayout.LayoutParams(-1, -1))
    }

    private fun buildNote(body: FrameLayout) {
        val sp = c.getSharedPreferences("catatan", Context.MODE_PRIVATE)
        val et = EditText(c).apply {
            hint = "Tulis catatan..."; gravity = Gravity.TOP or Gravity.START
            setText(sp.getString("isi", ""))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { sp.edit().putString("isi", s.toString()).apply() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        body.addView(et, FrameLayout.LayoutParams(-1, -1))
    }

    fun remove() {
        if (removed) return
        removed = true
        web?.destroy()
        runCatching { wm.removeView(root) }
    }

    fun close() { remove(); onClose(this) }
}
