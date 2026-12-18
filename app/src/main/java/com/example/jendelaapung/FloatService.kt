package com.example.jendelaapung

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast

class FloatService : Service() {
    companion object {
        @Volatile var running = false
        @Volatile var bubbleOn = false
    }

    private lateinit var wm: WindowManager
    private lateinit var docks: TaskDock
    private val h = Handler(Looper.getMainLooper())
    private var bubble: Bubble? = null
    private var panel: Panel? = null
    private val minis = mutableListOf<FloatWindow>()

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        docks = TaskDock(this, wm, h) { idle() }
        Thread { AppRepo.ensure(this) }.start()
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        startFg()
        val it2 = i ?: return START_NOT_STICKY
        when (val cmd = it2.getStringExtra("cmd")) {
            "stop" -> stopSelf()
            "bubble" -> showBubble()
            "web", "note" -> mini(cmd)
            "launch" -> launch(it2.getStringExtra("pkg") ?: "", it2.getStringExtra("cls") ?: "", it2.getStringExtra("label") ?: "")
        }
        return START_NOT_STICKY
    }

    private fun showBubble() {
        if (bubble != null) return
        if (!Settings.canDrawOverlays(this)) { toast("Beri izin tampil di atas aplikasi lain dulu"); idle(); return }
        bubble = Bubble(this, wm) { openPanel(it) }.also { it.show() }
        bubbleOn = true
    }

    private fun openPanel(b: Bubble) {
        if (panel != null) return
        b.reveal()
        panel = Panel(this, wm, b.isLeft(), b.y(), b.size, { launch(it.pkg, it.cls, it.label) }, { mini(it) }, { panel = null; bubble?.dock() })
            .also { it.show() }
    }

    private fun mini(kind: String?) {
        if (kind == null) return
        if (!Settings.canDrawOverlays(this)) { toast("Beri izin tampil di atas aplikasi lain dulu"); idle(); return }
        minis.add(FloatWindow(this, wm, kind) { minis.remove(it); idle() })
    }

    private fun launch(pkg: String, cls: String, label: String) {
        if (!Sh.ready()) { toast("Shizuku belum siap"); idle(); return }
        Launcher.open(this, pkg, cls, h, { id -> if (id > 0) docks.add(id, label) else idle() }, { toast(it); idle() })
    }

    private fun idle() {
        if (bubble == null && minis.isEmpty() && docks.isEmpty()) stopSelf()
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    private fun startFg() {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("float", "Jendela apung", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(
            this, 1, Intent(this, FloatService::class.java).putExtra("cmd", "stop"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(this, "float")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Jendela Apung aktif")
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", stop)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    override fun onDestroy() {
        running = false; bubbleOn = false
        bubble?.remove(); bubble = null
        panel?.close()
        minis.toList().forEach { it.remove() }
        minis.clear()
        docks.restoreAll()
        super.onDestroy()
    }
}
