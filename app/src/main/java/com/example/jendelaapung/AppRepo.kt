package com.example.jendelaapung

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

class AppItem(val label: String, val pkg: String, val cls: String, val icon: Drawable)

object AppRepo {
    private var all: List<AppItem> = emptyList()

    @Synchronized
    fun ensure(c: Context) {
        if (all.isNotEmpty()) return
        val pm = c.packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        all = pm.queryIntentActivities(q, 0)
            .filter { it.activityInfo.packageName != c.packageName }
            .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.activityInfo.name, it.loadIcon(pm)) }
            .sortedBy { it.label.lowercase() }
    }

    fun pins(c: Context): Set<String> =
        c.getSharedPreferences("pref", 0).getStringSet("pins", emptySet()) ?: emptySet()

    fun toggle(c: Context, pkg: String): Boolean {
        val s = pins(c).toMutableSet()
        val added = if (s.contains(pkg)) { s.remove(pkg); false } else { s.add(pkg); true }
        c.getSharedPreferences("pref", 0).edit().putStringSet("pins", s).apply()
        return added
    }

    /** Aplikasi yang disematkan tampil paling atas. */
    fun list(c: Context, q: String): List<AppItem> {
        ensure(c)
        val p = pins(c)
        val f = all.filter { q.isBlank() || it.label.contains(q, true) }
        return f.filter { it.pkg in p } + f.filter { it.pkg !in p }
    }
}
