package com.example.jendelaapung

import android.content.Context
import android.os.Handler

object Launcher {
    /** Buka aplikasi sebagai jendela freeform, lalu atur ukuran jadi pop-up di tengah layar. */
    fun open(c: Context, pkg: String, cls: String, h: Handler, onTask: (Int) -> Unit, onErr: (String) -> Unit) {
        Thread {
            val dm = c.resources.displayMetrics
            val out = Sh.run("am start -n $pkg/$cls --windowingMode 5")
            if (out.startsWith("Gagal") || out.contains("Error", true) || out.contains("Exception", true)) {
                h.post { onErr(out.take(160)) }
                return@Thread
            }
            var id = -1
            for (i in 0 until 8) {
                Thread.sleep(450)
                id = findTask(pkg)
                if (id > 0) break
            }
            if (id > 0) {
                val w = dm.widthPixels; val hh = dm.heightPixels
                Sh.run("am task resize $id ${w * 14 / 100} ${hh * 18 / 100} ${w * 86 / 100} ${hh * 64 / 100}")
            }
            h.post { onTask(id) }
        }.start()
    }

    fun findTask(pkg: String): Int {
        val o = Sh.run("dumpsys activity activities | grep -E 'Task(Record)?\\{.*$pkg'")
        val ls = o.lines().filter { it.contains("#") }
        val l = ls.lastOrNull { it.contains("freeform") } ?: ls.lastOrNull() ?: return -1
        return Regex("#(\\d+)").find(l)?.groupValues?.get(1)?.toInt() ?: -1
    }
}
