package com.example.jendelaapung

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private lateinit var status: TextView
    private var apps: List<ResolveInfo> = emptyList()
    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread { refresh() } }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val pad = (12 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        root.addView(TextView(this).apply { text = "Jendela Apung"; textSize = 22f })
        status = TextView(this); root.addView(status)
        fun btn(t: String, f: () -> Unit) = root.addView(Button(this).apply {
            text = t; isAllCaps = false; setOnClickListener { f() }
        })
        btn("1. Beri izin Shizuku") { askShizuku() }
        btn("2. Aktifkan mode freeform") { enableFreeform() }
        btn("3. Izin tampil di atas aplikasi lain") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btn("Mini browser (tanpa Shizuku)") { mini("web") }
        btn("Catatan (tanpa Shizuku)") { mini("note") }
        root.addView(TextView(this).apply {
            text = "Ketuk aplikasi untuk membukanya sebagai jendela mengambang:"
            setPadding(0, pad, 0, pad / 2)
        })
        val list = ListView(this)
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(q, 0).sortedBy { it.loadLabel(pm).toString().lowercase() }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, apps.map { it.loadLabel(pm).toString() })
        list.setOnItemClickListener { _, _, pos, _ -> launchFree(apps[pos]) }

        Shizuku.addRequestPermissionResultListener(permListener)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        refresh()
    }

    override fun onResume() { super.onResume(); refresh() }
    override fun onDestroy() { Shizuku.removeRequestPermissionResultListener(permListener); super.onDestroy() }

    private fun refresh() {
        val sz = when {
            Sh.ready() -> "siap"
            runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> "jalan, belum diberi izin"
            else -> "belum jalan (buka aplikasi Shizuku dulu)"
        }
        val ov = if (Settings.canDrawOverlays(this)) "diizinkan" else "belum diizinkan"
        status.text = "Shizuku: $sz\nTampil di atas aplikasi lain: $ov"
    }

    private fun askShizuku() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            toast("Buka aplikasi Shizuku dan jalankan dulu"); return
        }
        Shizuku.requestPermission(1)
    }

    private fun enableFreeform() {
        if (!Sh.ready()) { toast("Shizuku belum siap"); return }
        bg("settings put global enable_freeform_support 1; " +
           "settings put global force_resizable_activities 1; " +
           "settings put global freeform_window_management 1") {
            toast("Selesai. Jika belum bisa, restart HP lalu coba lagi. $it")
        }
    }

    private fun launchFree(ri: ResolveInfo) {
        if (!Sh.ready()) { toast("Shizuku belum siap"); return }
        val ai = ri.activityInfo
        bg("am start -n ${ai.packageName}/${ai.name} --windowingMode 5") {
            if (it.contains("Error", true) || it.contains("Exception", true)) toast(it)
        }
    }

    private fun mini(kind: String) {
        if (!Settings.canDrawOverlays(this)) { toast("Beri izin tampil di atas aplikasi lain dulu"); return }
        startForegroundService(Intent(this, FloatService::class.java).putExtra("kind", kind))
    }

    private fun bg(cmd: String, done: (String) -> Unit) = Thread {
        val o = Sh.run(cmd); runOnUiThread { done(o) }
    }.start()

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
}
