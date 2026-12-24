package com.isradari.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JobNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return
        val extras = sbn.notification.extras ?: return
        val group = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = buildList {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.let(::add)
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.let(::add)
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            lines?.forEach { add(it.toString()) }
        }.distinct().joinToString("\n").trim()
        if (text.isBlank() || text == "This message was deleted") return
        val prefs = getSharedPreferences("is_radari", MODE_PRIVATE)
        val allowed = prefs.getString("groups", "").orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (allowed.isNotEmpty() && allowed.none { group.contains(it, true) }) return
        val job = JobParser.parse(group, text) ?: return
        val key = "jobs"
        val old = try { JSONArray(prefs.getString(key, "[]")) } catch (_: Exception) { JSONArray() }
        val combined = JSONArray()
        combined.put(job)
        for (i in 0 until old.length()) {
            val item = old.optJSONObject(i) ?: continue
            if (item.optString("raw") != text) combined.put(item)
        }
        prefs.edit().putString(key, combined.toString()).apply()
    }
}

object JobParser {
    fun parse(group: String, raw: String): JSONObject? {
        val priceRegex = Regex("""(?i)(\\d[\\d.,]*)\\s*(?:₺|TL|TRY)""")
        val priceMatch = priceRegex.find(raw)
        val price = priceMatch?.groupValues?.get(1)?.replace(".", "")?.replace(",", ".")?.toDoubleOrNull()?.toInt() ?: 0
        val route = Regex("""(?i)([\\p{L}İıŞşĞğÜüÖöÇç .-]{2,30}?)\\s*(?:'dan|'den|'tan|'ten|dan|den|tan|ten)\\s+([\\p{L}İıŞşĞğÜüÖöÇç .-]{2,30}?)\\s*(?:'a|'e|'ya|'ye|'na|'ne)""").find(raw)
        val from = route?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val to = route?.groupValues?.getOrNull(2)?.trim().orEmpty()
        val type = when {
            raw.contains("koli", true) || raw.contains("paket", true) -> "Koli / Paket"
            raw.contains("evrak", true) || raw.contains("dosya", true) -> "Evrak"
            raw.contains("eczane", true) || raw.contains("ilaç", true) -> "Eczane"
            else -> "Diğer gönderi"
        }
        val looksLikeJob = price > 0 || raw.contains("kurye", true) || raw.contains("teslim", true) || raw.contains("gönderi", true) || raw.contains("koli", true)
        if (!looksLikeJob) return null
        return JSONObject().apply {
            put("id", System.currentTimeMillis().toString())
            put("group", group)
            put("raw", raw.take(1200))
            put("from", from)
            put("to", to)
            put("type", type)
            put("price", price)
            put("created", SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date()))
        }
    }
}
