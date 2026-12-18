package com.example.jendelaapung

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private lateinit var list: ListView
    private lateinit var stepsBox: LinearLayout
    private lateinit var bubbleBtn: TextView
    private var shown: List<AppItem> = emptyList()
    private var query = ""
    private fun dp(v: Int) = T.dp(this, v)

    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread { refresh() } }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(i: Int) = shown[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, cv: View?, p: ViewGroup?): View {
            val a = shown[i]
            val row = LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(18), dp(9), dp(18), dp(9))
            }
            row.addView(ImageView(this@MainActivity).apply { setImageDrawable(a.icon) }, LinearLayout.LayoutParams(dp(40), dp(40)))
            row.addView(
                T.tv(this@MainActivity, a.label, 15f, T.TEXT).apply { setPadding(dp(14), 0, 0, 0) },
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            if (a.pkg in AppRepo.pins(this@MainActivity)) row.addView(T.tv(this@MainActivity, "★", 14f, T.ACCENT))
            return row
        }
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        window.statusBarColor = T.BG
        window.navigationBarColor = T.BG

        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(30), dp(16), dp(10)) }
        top.addView(LogoView(this).apply { background = T.rr(context, T.SURFACE, 12) }, LinearLayout.LayoutParams(dp(46), dp(46)))
        val tx = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        tx.addView(T.tv(this, "Jendela Apung", 20f, T.TEXT, true))
        tx.addView(T.tv(this, "Aplikasi apa saja jadi jendela mengambang", 12f, T.SUB))
        top.addView(tx)
        header.addView(top)

        val c1 = card()
        c1.addView(T.tv(this, "PERSIAPAN", 11f, T.SUB, true))
        stepsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c1.addView(stepsBox)
        header.addView(c1, margin(6))

        val c2 = card()
        c2.addView(T.tv(this, "GELEMBUNG", 11f, T.SUB, true))
        c2.addView(T.tv(this, "Logo kecil di pinggir layar. Ketuk, pilih aplikasi, langsung jadi jendela mengambang.", 13f, T.TEXT).apply {
            setPadding(0, dp(6), 0, dp(12))
        })
        bubbleBtn = T.btn(this, "Aktifkan gelembung", true) { toggleBubble() }
        c2.addView(bubbleBtn, LinearLayout.LayoutParams(-1, -2))
        val chips = LinearLayout(this).apply { setPadding(0, dp(8), 0, 0) }
        chips.addView(T.btn(this, "Browser mini") { mini("web") }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        chips.addView(T.btn(this, "Catatan mini") { mini("note") }, LinearLayout.LayoutParams(0, -2, 1f))
        c2.addView(chips)
        header.addView(c2, margin(12))

        header.addView(T.tv(this, "APLIKASI", 11f, T.SUB, true).apply { setPadding(dp(20), dp(22), 0, dp(8)) })
        val search = EditText(this).apply {
            hint = "Cari aplikasi"; setHintTextColor(T.SUB); setTextColor(T.TEXT)
            textSize = 14f; isSingleLine = true
            background = T.rr(context, T.SURFACE, 12)
            setPadding(dp(14), dp(11), dp(14), dp(11))
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) { query = e.toString(); reload() }
            override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
        })
        header.addView(search, margin(0))
        header.addView(T.tv(this, "Tekan lama sebuah aplikasi untuk menyematkannya di atas.", 11f, T.SUB).apply {
            setPadding(dp(20), dp(8), dp(20), dp(8))
        })

        list = ListView(this).apply {
            setBackgroundColor(T.BG); divider = null
            addHeaderView(header, null, false)
            adapter = this@MainActivity.adapter
            setPadding(0, 0, 0, dp(24)); clipToPadding = false
        }
        list.setOnItemClickListener { _, _, pos, _ ->
            val i = pos - list.headerViewsCount
            if (i >= 0) open(shown[i])
        }
        list.setOnItemLongClickListener { _, _, pos, _ ->
            val i = pos - list.headerViewsCount
            if (i >= 0) {
                val on = AppRepo.toggle(this, shown[i].pkg)
                toast(if (on) "Disematkan" else "Sematan dilepas")
                reload()
            }
            true
        }
        setContentView(list)

        Thread { AppRepo.ensure(this); runOnUiThread { reload() } }.start()
        Shizuku.addRequestPermissionResultListener(permListener)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        refresh()
    }

    override fun onResume() { super.onResume(); refresh() }
    override fun onDestroy() { Shizuku.removeRequestPermissionResultListener(permListener); super.onDestroy() }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = T.rr(context, T.SURFACE, 16)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun margin(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(16), dp(top), dp(16), 0) }

    private fun step(t: String, ok: Boolean, act: String, f: () -> Unit): View = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(8), 0, dp(8))
        addView(T.tv(context, if (ok) "●" else "○", 14f, if (ok) T.ACCENT else T.SUB))
        addView(T.tv(context, t, 14f, T.TEXT).apply { setPadding(dp(10), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
        if (ok) addView(T.tv(context, "Siap", 12f, T.SUB))
        else addView(T.btn(context, act) { f() }.apply { setPadding(dp(12), dp(6), dp(12), dp(6)) })
    }

    private fun refresh() {
        stepsBox.removeAllViews()
        stepsBox.addView(step("Izin Shizuku", Sh.ready(), "Beri izin") { askShizuku() })
        val ff = runCatching {
            Settings.Global.getInt(contentResolver, "enable_freeform_support", 0) == 1 &&
                Settings.Global.getInt(contentResolver, "force_resizable_activities", 0) == 1
        }.getOrDefault(false)
        stepsBox.addView(step("Mode freeform aktif", ff, "Aktifkan") { enableFreeform() })
        stepsBox.addView(step("Tampil di atas aplikasi lain", Settings.canDrawOverlays(this), "Izinkan") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        bubbleBtn.text = if (FloatService.bubbleOn) "Matikan gelembung" else "Aktifkan gelembung"
    }

    private fun reload() { shown = AppRepo.list(this, query); adapter.notifyDataSetChanged() }

    private fun askShizuku() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) { toast("Buka aplikasi Shizuku dan jalankan dulu"); return }
        Shizuku.requestPermission(1)
    }

    private fun enableFreeform() {
        if (!Sh.ready()) { toast("Izin Shizuku belum siap"); return }
        Thread {
            val o = Sh.run(
                "settings put global enable_freeform_support 1; " +
                    "settings put global force_resizable_activities 1; " +
                    "settings put global freeform_window_management 1"
            )
            runOnUiThread { toast("Selesai. Jika belum bisa, restart HP. $o"); refresh() }
        }.start()
    }

    private fun toggleBubble() {
        if (FloatService.bubbleOn) {
            stopService(Intent(this, FloatService::class.java))
        } else {
            if (!Settings.canDrawOverlays(this)) { toast("Izinkan tampil di atas aplikasi lain dulu"); return }
            startForegroundService(Intent(this, FloatService::class.java).putExtra("cmd", "bubble"))
        }
        bubbleBtn.postDelayed({ refresh() }, 500)
    }

    private fun mini(kind: String) {
        if (!Settings.canDrawOverlays(this)) { toast("Izinkan tampil di atas aplikasi lain dulu"); return }
        startForegroundService(Intent(this, FloatService::class.java).putExtra("cmd", kind))
    }

    private fun open(a: AppItem) {
        if (!Sh.ready()) { toast("Izin Shizuku belum siap"); return }
        startForegroundService(
            Intent(this, FloatService::class.java).putExtra("cmd", "launch")
                .putExtra("pkg", a.pkg).putExtra("cls", a.cls).putExtra("label", a.label)
        )
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
}
