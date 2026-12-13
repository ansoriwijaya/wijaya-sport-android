package com.aia.personal

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("aia_local", MODE_PRIVATE) }
    private lateinit var messages: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        restoreMessages()
        if (messages.childCount == 0) addMessage("AIA", "Halo! Chat dasar dan memori lokal aktif. Mesin AI generatif belum terhubung; aku tidak akan berpura-pura menjawab dengan model AI.")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18,18,18,12); setBackgroundColor(Color.rgb(10,15,27)) }
        root.addView(TextView(this).apply { text="AIA • PERSONAL ASSISTANT"; textSize=22f; setTextColor(Color.WHITE); setPadding(4,8,4,14) })
        root.addView(TextView(this).apply { text="Privat di perangkat · Fondasi lokal"; textSize=12f; setTextColor(Color.rgb(145,164,190)); setPadding(4,0,4,12) })
        scroll = ScrollView(this)
        messages = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(2,4,2,12) }
        scroll.addView(messages)
        root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        input = EditText(this).apply { hint="Tulis pesan atau /ingat ..."; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); setBackgroundColor(Color.rgb(28,38,55)); setPadding(14,10,14,10) }
        row.addView(input, LinearLayout.LayoutParams(0,-2,1f))
        row.addView(Button(this).apply { text="Kirim"; setOnClickListener { sendMessage() } })
        root.addView(row)
        root.addView(Button(this).apply {
            text="Lihat Memori"
            setOnClickListener {
                val arr=JSONArray(prefs.getString("memories","[]"))
                val shown=if(arr.length()==0) "Belum ada memori tersimpan." else (0 until arr.length()).joinToString("\\n\\n") { "• "+arr.optString(it) }
                AlertDialog.Builder(this@MainActivity).setTitle("Memori lokal AIA").setMessage(shown)
                    .setPositiveButton("Tutup",null)
                    .setNeutralButton("Hapus semua") { _,_ -> prefs.edit().putString("memories","[]").apply(); addMessage("AIA","Memori lokal dihapus."); persistMessages() }.show()
            }
        })
        setContentView(root)
    }

    private fun sendMessage() {
        val text=input.text.toString().trim()
        if(text.isEmpty()) return
        input.setText(""); addMessage("Kamu",text)
        when {
            text.startsWith("/ingat ",true) -> {
                val note=text.substringAfter(" ").trim()
                if(note.isNotEmpty()) {
                    val arr=JSONArray(prefs.getString("memories","[]")); arr.put(note); prefs.edit().putString("memories",arr.toString()).apply()
                    addMessage("AIA","Catatan tersimpan lokal: “$note”. Kelola lewat tombol Lihat Memori.")
                } else addMessage("AIA","Format: /ingat hal yang ingin disimpan")
            }
            text.equals("/memori",true) -> {
                val arr=JSONArray(prefs.getString("memories","[]"))
                addMessage("AIA",if(arr.length()==0) "Memori masih kosong." else (0 until arr.length()).joinToString("\\n") { "• "+arr.optString(it) })
            }
            text.equals("/bantuan",true) -> addMessage("AIA","Perintah: /ingat isi catatan, /memori. AI generatif, suara, TTS dan overlay gaming masuk tahap pengembangan selanjutnya.")
            else -> addMessage("AIA","Pesan tersimpan di riwayat lokal. AI generatif belum terpasang pada build ini. Coba /bantuan atau /ingat ...")
        }
        persistMessages()
    }

    private fun addMessage(who:String, body:String) {
        val card=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(14,10,14,10); setBackgroundColor(if(who=="Kamu") Color.rgb(31,48,72) else Color.rgb(22,30,44)) }
        card.addView(TextView(this).apply { text=who; textSize=12f; setTextColor(Color.rgb(107,190,255)) })
        card.addView(TextView(this).apply { text=body; textSize=15f; setTextColor(Color.WHITE); setPadding(0,5,0,0) })
        val lp=LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,0,0,12); messages.addView(card,lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun persistMessages() {
        val arr=JSONArray()
        for(i in 0 until messages.childCount) {
            val card=messages.getChildAt(i) as? LinearLayout ?: continue
            if(card.childCount<2) continue
            arr.put(JSONObject().put("who",(card.getChildAt(0) as TextView).text.toString()).put("body",(card.getChildAt(1) as TextView).text.toString()))
        }
        prefs.edit().putString("history",arr.toString()).apply()
    }

    private fun restoreMessages() {
        val arr=JSONArray(prefs.getString("history","[]"))
        for(i in 0 until arr.length()) {
            val item=arr.optJSONObject(i) ?: continue
            addMessage(item.optString("who","AIA"),item.optString("body",""))
        }
    }
}
