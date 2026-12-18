package com.example.jendelaapung

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*

/** Kartu pilihan aplikasi yang muncul saat logo diketuk. */
@SuppressLint("ClickableViewAccessibility")
class Panel(
    private val c: Context, private val wm: WindowManager,
    private val onPick: (AppItem) -> Unit, private val onMini: (String) -> Unit, private val onClose: () -> Unit
) {
    private val dm = c.resources.displayMetrics
    private var items: List<AppItem> = AppRepo.list(c, "")
    private var closed = false
    private val root = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = T.rr(c, T.SURFACE, 18, T.S2)
        val p = T.dp(c, 12); setPadding(p, p, p, p)
    }
    private val grid = GridView(c).apply {
        numColumns = 4
        verticalSpacing = T.dp(c, 6)
        setSelector(ColorDrawable(Color.TRANSPARENT))
    }
    private val adapter = object : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(i: Int) = items[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, cv: View?, p: ViewGroup?): View {
            val a = items[i]
            val pinned = a.pkg in AppRepo.pins(c)
            val l = LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, T.dp(c, 6), 0, T.dp(c, 6))
            }
            l.addView(ImageView(c).apply { setImageDrawable(a.icon) }, LinearLayout.LayoutParams(T.dp(c, 44), T.dp(c, 44)))
            l.addView(
                T.tv(c, (if (pinned) "★ " else "") + a.label, 11f, T.TEXT).apply {
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
                }, LinearLayout.LayoutParams(-1, -2)
            )
            return l
        }
    }
    private val lp = T.lp(
        minOf(dm.widthPixels - T.dp(c, 20), T.dp(c, 340)),
        minOf(T.dp(c, 460), dm.heightPixels * 60 / 100),
        T.NTM or T.WO
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        y = T.dp(c, 56)
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
    }

    fun show() { runCatching { wm.addView(root, lp) } }

    fun close() {
        if (closed) return
        closed = true
        runCatching { wm.removeView(root) }
        onClose()
    }

    init {
        val head = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(T.tv(c, "Buka sebagai jendela", 15f, T.TEXT, true), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(T.tv(c, "×", 22f, T.SUB).apply {
            setPadding(T.dp(c, 10), 0, T.dp(c, 4), 0)
            setOnClickListener { close() }
        })
        root.addView(head)

        val chips = LinearLayout(c).apply { setPadding(0, T.dp(c, 8), 0, T.dp(c, 8)) }
        chips.addView(T.btn(c, "Browser") { onMini("web"); close() }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = T.dp(c, 6) })
        chips.addView(T.btn(c, "Catatan") { onMini("note"); close() }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(chips)

        val q = EditText(c).apply {
            hint = "Cari aplikasi"; setHintTextColor(T.SUB); setTextColor(T.TEXT)
            textSize = 14f; isSingleLine = true
            background = T.rr(c, T.S2, 10)
            setPadding(T.dp(c, 12), T.dp(c, 8), T.dp(c, 12), T.dp(c, 8))
        }
        q.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                items = AppRepo.list(c, s.toString()); adapter.notifyDataSetChanged()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
        })
        root.addView(q, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = T.dp(c, 8) })

        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, i, _ -> val a = items[i]; close(); onPick(a) }
        grid.setOnItemLongClickListener { _, _, i, _ ->
            val on = AppRepo.toggle(c, items[i].pkg)
            items = AppRepo.list(c, q.text.toString()); adapter.notifyDataSetChanged()
            Toast.makeText(c, if (on) "Disematkan" else "Sematan dilepas", Toast.LENGTH_SHORT).show()
            true
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        root.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_OUTSIDE) close(); false }
    }
}
