package com.isradari.app

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences("is_radari", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private lateinit var minPrice: EditText
    private lateinit var groupFilter: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) {
            status.text = if (notificationAccessEnabled()) "WhatsApp bildirim erişimi açık" else "WhatsApp bildirim erişimi kapalı"
            loadJobs()
        }
    }

    private fun render() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 26, 22, 18); setBackgroundColor(0xFF0B0B0D.toInt()) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply { text = "İŞ RADARI"; textSize = 27f; setTextColor(0xFFD6A84F.toInt()); gravity = Gravity.CENTER_VERTICAL }
        content.addView(title)
        content.addView(label("WhatsApp ilanlarını yakala, sana uygun işleri seç."))
        status = label("")
        status.setTextColor(0xFFB7B7BD.toInt())
        content.addView(status)
        val access = button("WhatsApp bildirim erişimini aç") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        content.addView(access)
        content.addView(label("Minimum iş ücreti (TL)"))
        minPrice = EditText(this).apply { setText(prefs.getInt("minPrice", 500).toString()); inputType = 2; setTextColor(-1); setHintTextColor(0xFF888888.toInt()); setHint("Örn. 500") }
        content.addView(minPrice)
        content.addView(label("Yalnızca bu grup adları (her satıra bir grup; boş = tüm gruplar)"))
        groupFilter = EditText(this).apply { setText(prefs.getString("groups", "").orEmpty()); minLines = 2; setTextColor(-1); setHint("Kurye işleri\nİstanbul motor") }
        content.addView(groupFilter)
        content.addView(button("Ayarları kaydet") {
            prefs.edit().putInt("minPrice", minPrice.text.toString().toIntOrNull() ?: 500).putString("groups", groupFilter.text.toString()).apply()
            Toast.makeText(this, "Ayarlar kaydedildi", Toast.LENGTH_SHORT).show()
            loadJobs()
        })
        content.addView(button("Konum izni ver") { requestLocation() })
        content.addView(button("WhatsApp'ı aç") {
            val launch = packageManager.getLaunchIntentForPackage("com.whatsapp")
            if (launch != null) startActivity(launch) else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/")))
        })
        content.addView(label("YAKALANAN İŞLER"))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        content.addView(button("Tüm kayıtları temizle") { prefs.edit().putString("jobs", "[]").apply(); loadJobs() })
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        status.text = if (notificationAccessEnabled()) "WhatsApp bildirim erişimi açık" else "WhatsApp bildirim erişimi kapalı"
        loadJobs()
    }

    private fun loadJobs() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val jobs = try { JSONArray(prefs.getString("jobs", "[]")) } catch (_: Exception) { JSONArray() }
        val minimum = prefs.getInt("minPrice", 500)
        var shown = 0
        for (i in 0 until jobs.length()) {
            val job = jobs.optJSONObject(i) ?: continue
            val price = job.optInt("price")
            if (price > 0 && price < minimum) continue
            list.addView(jobCard(job))
            shown++
        }
        if (shown == 0) list.addView(label("Henüz uygun ilan yok. WhatsApp bildirim erişimini açıp bir ilan bildirimi bekle."))
    }

    private fun jobCard(job: JSONObject): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFF1B1B20.toInt())
        }
        val from = job.optString("from").ifBlank { "Alış adresi mesajdan net çıkarılamadı" }
        val to = job.optString("to").ifBlank { "Teslim adresi mesajdan net çıkarılamadı" }
        val price = job.optInt("price")
        card.addView(label("${job.optString("type")}  •  ${job.optString("created")}"))
        card.addView(TextView(this).apply { text = "$from  →  $to"; textSize = 18f; setTextColor(-1) })
        card.addView(TextView(this).apply { text = if (price > 0) "$price TL" else "Ücret belirtilmemiş"; textSize = 22f; setTextColor(0xFFD6A84F.toInt()) })
        card.addView(label("Grup: ${job.optString("group")}"))
        card.addView(label(job.optString("raw")))
        card.addView(button("WhatsApp'a geç") {
            val launch = packageManager.getLaunchIntentForPackage("com.whatsapp")
            if (launch != null) startActivity(launch) else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/")))
        })
        val params = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }
        card.layoutParams = params
        return card
    }

    private fun requestLocation() {
        if (Build.VERSION.SDK_INT >= 23 && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 41)
        } else {
            val location = currentLocation()
            Toast.makeText(this, if (location != null) "Konum alındı" else "Konum henüz alınamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun currentLocation(): Location? {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) { null }
    }

    private fun notificationAccessEnabled(): Boolean {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.isNotificationListenerAccessGranted(android.content.ComponentName(this, JobNotificationListener::class.java))
    }

    private fun label(value: String) = TextView(this).apply { text = value; textSize = 14f; setTextColor(0xFFD0D0D4.toInt()); setPadding(0, 10, 0, 10) }
    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setTextColor(0xFF0B0B0D.toInt())
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFD6A84F.toInt()))
        setOnClickListener { action() }
    }
}
