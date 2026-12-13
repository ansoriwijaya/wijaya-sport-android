package com.aia.personal

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("aia_local", MODE_PRIVATE) }
    private val executor=Executors.newSingleThreadExecutor()
    private lateinit var messages: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private lateinit var send: Button
    private var endpoint="https://api.openai.com/v1"
    private var model="gpt-4o-mini"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        endpoint=prefs.getString("endpoint",endpoint) ?: endpoint
        model=prefs.getString("model",model) ?: model
        buildUi(); restoreMessages()
        if(messages.childCount==0) addMessage("AIA","Halo! AIA punya chat lokal dan dapat memakai provider AI kompatibel setelah API endpoint, model, dan API key milikmu diatur. Penggunaan API dapat berbayar.")
    }
    private fun buildUi() {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,12,16,10); setBackgroundColor(Color.rgb(10,15,27)) }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply { text="AIA • PERSONAL AI"; textSize=20f; setTextColor(Color.WHITE) },LinearLayout.LayoutParams(0,-2,1f))
        header.addView(Button(this).apply { text="AI ⚙"; setOnClickListener { settings() } })
        root.addView(header)
        root.addView(TextView(this).apply { text="Chat pribadi · Riwayat tersimpan di perangkat"; textSize=12f; setTextColor(Color.LTGRAY); setPadding(2,4,2,10) })
        scroll=ScrollView(this); messages=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(2,4,2,12) }; scroll.addView(messages)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        input=EditText(this).apply { hint="Tulis pesan…"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); setBackgroundColor(Color.rgb(28,38,55)); setPadding(12,8,12,8) }
        row.addView(input,LinearLayout.LayoutParams(0,-2,1f))
        send=Button(this).apply { text="Kirim"; setOnClickListener { sendMessage() } }; row.addView(send)
        root.addView(row)
        root.addView(Button(this).apply { text="Memori lokal"; setOnClickListener { memoryDialog() } })
        setContentView(root)
    }
    private fun settings() {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,8,20,0) }
        val url=EditText(this).apply { hint="API base URL (mis. https://api.openai.com/v1)"; setText(endpoint) }
        val mdl=EditText(this).apply { hint="Nama model"; setText(model) }
        val key=EditText(this).apply { hint="API key (kosong = tidak mengubah)"; inputType= android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD }
        box.addView(url); box.addView(mdl); box.addView(key)
        AlertDialog.Builder(this).setTitle("Pengaturan koneksi AI").setMessage("Gunakan endpoint yang kompatibel dengan format OpenAI Chat Completions. API key dienkripsi memakai Android Keystore pada perangkat ini. Pemakaian provider dapat dikenai biaya.")
            .setView(box).setPositiveButton("Simpan") { _,_ ->
                endpoint=url.text.toString().trim().ifBlank { endpoint }; model=mdl.text.toString().trim().ifBlank { model }
                prefs.edit().putString("endpoint",endpoint).putString("model",model).apply()
                if(key.text.toString().isNotBlank()) AiGateway.saveKey(this,key.text.toString().trim())
                Toast.makeText(this,"Pengaturan tersimpan",Toast.LENGTH_SHORT).show()
            }.setNeutralButton("Hapus API key") { _,_ -> AiGateway.saveKey(this,""); Toast.makeText(this,"API key lokal dihapus",Toast.LENGTH_SHORT).show() }.setNegativeButton("Batal",null).show()
    }
    private fun sendMessage() {
        val text=input.text.toString().trim(); if(text.isEmpty()) return
        input.setText(""); addMessage("Kamu",text)
        when {
            text.startsWith("/ingat ",true) -> { val a=JSONArray(prefs.getString("memories","[]")); a.put(text.substringAfter(" ").trim()); prefs.edit().putString("memories",a.toString()).apply(); addMessage("AIA","Catatan disimpan lokal.") ; persistMessages() }
            text.equals("/memori",true) -> { val a=JSONArray(prefs.getString("memories","[]")); addMessage("AIA",if(a.length()==0)"Memori kosong." else (0 until a.length()).joinToString("\n"){ "• "+a.optString(it) }); persistMessages() }
            else -> requestAi()
        }
    }
    private fun requestAi() {
        if(!AiGateway.configured(this)) { addMessage("AIA","Belum ada API key. Tekan tombol AI ⚙ untuk mengatur koneksi. Chat lokal tetap tersimpan; tanpa model aktif aku tidak akan mengarang jawaban."); persistMessages(); return }
        send.isEnabled=false; send.text="…"
        val history=JSONArray()
        val memory=JSONArray(prefs.getString("memories","[]"))
        if(memory.length()>0) history.put(JSONObject().put("role","system").put("content","Catatan yang pengguna simpan secara eksplisit: "+(0 until memory.length()).joinToString("; "){memory.optString(it)}+". Gunakan hanya jika relevan."))
        for(i in 0 until messages.childCount) {
            val card=messages.getChildAt(i) as? LinearLayout ?: continue
            if(card.childCount<2) continue
            val who=(card.getChildAt(0) as TextView).text.toString()
            val body=(card.getChildAt(1) as TextView).text.toString()
            if(who=="Kamu") history.put(JSONObject().put("role","user").put("content",body))
            else if(who=="AIA" && !body.startsWith("Halo! AIA") && !body.startsWith("Belum ada API key") && !body.startsWith("Catatan disimpan")) history.put(JSONObject().put("role","assistant").put("content",body))
        }
        executor.execute {
            try { val answer=AiGateway.ask(this,endpoint,model,history); runOnUiThread { addMessage("AIA",answer); persistMessages(); send.isEnabled=true; send.text="Kirim" } }
            catch(e:Exception) { runOnUiThread { addMessage("AIA","Koneksi AI gagal: "+(e.message ?: "Kesalahan tidak diketahui")+". Periksa endpoint, model, API key, jaringan, dan kuota."); persistMessages(); send.isEnabled=true; send.text="Kirim" } }
        }
    }
    private fun memoryDialog() {
        val arr=JSONArray(prefs.getString("memories","[]")); val shown=if(arr.length()==0)"Belum ada catatan." else (0 until arr.length()).joinToString("\n\n"){ "• "+arr.optString(it) }
        AlertDialog.Builder(this).setTitle("Memori AIA").setMessage(shown).setPositiveButton("Tutup",null).setNeutralButton("Hapus semua"){_,_->prefs.edit().putString("memories","[]").apply(); addMessage("AIA","Memori lokal dihapus.");persistMessages()}.show()
    }
    private fun addMessage(who:String,body:String) {
        val card=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(13,9,13,9); setBackgroundColor(if(who=="Kamu")Color.rgb(31,48,72) else Color.rgb(22,30,44)) }
        card.addView(TextView(this).apply { text=who; textSize=12f; setTextColor(Color.rgb(107,190,255)) })
        card.addView(TextView(this).apply { text=body; textSize=15f; setTextColor(Color.WHITE); setPadding(0,5,0,0) })
        val lp=LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,0,0,10); messages.addView(card,lp); scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}
    }
    private fun persistMessages() {
        val arr=JSONArray()
        for(i in 0 until messages.childCount) { val c=messages.getChildAt(i) as? LinearLayout ?: continue; if(c.childCount>=2) arr.put(JSONObject().put("who",(c.getChildAt(0) as TextView).text.toString()).put("body",(c.getChildAt(1) as TextView).text.toString())) }
        prefs.edit().putString("history",arr.toString()).apply()
    }
    private fun restoreMessages() {
        val arr=JSONArray(prefs.getString("history","[]"))
        for(i in 0 until arr.length()) { val o=arr.optJSONObject(i) ?: continue; addMessage(o.optString("who","AIA"),o.optString("body","")) }
    }
    override fun onDestroy() { executor.shutdown(); super.onDestroy() }
}