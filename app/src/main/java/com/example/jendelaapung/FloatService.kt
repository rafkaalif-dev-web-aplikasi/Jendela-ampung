package com.example.jendelaapung

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

class FloatService : Service() {
    private val wins = mutableListOf<FloatWindow>()
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        startFg()
        i?.getStringExtra("kind")?.let { k ->
            val w = FloatWindow(this, k) { wins.remove(it); if (wins.isEmpty()) stopSelf() }
            wins.add(w)
        }
        return START_NOT_STICKY
    }

    private fun startFg() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("float", "Jendela apung", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "float")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Jendela Apung aktif")
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    override fun onDestroy() {
        wins.toList().forEach { it.remove() }
        wins.clear()
        super.onDestroy()
    }
}
