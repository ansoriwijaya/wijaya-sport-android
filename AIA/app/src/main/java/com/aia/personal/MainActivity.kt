package com.aia.personal

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("aia_local", MODE_PRIVATE) }
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var messages: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private lateinit var send: ImageButton
    private lateinit var status: TextView
    private lateinit var empty: LinearLayout
    private var endpoint = "https://api.openai.com/v1"
    private var model = "gpt-4o-mini"
    private var localMode = false
    private val bg = Color.rgb(13, 17, 25)
    private val panel = Color.rgb(23, 29, 40)
    private val accent = Color.rgb(116, 164, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        endpoint = prefs.getString("endpoint", endpoint) ?: endpoint
        model = prefs.getString("model", model) ?: model
        localMode = prefs.getBoolean("local_mode", false)
        buildUi()
        restoreMessages()
        updateStatus()
        if (messages.childCount == 0) {
            showWelcome()
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)); setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("AIA", 25f, Color.WHITE, true))
        brand.addView(text("PERSONAL ASSISTANT", 10f, Color.LTGRAY))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val settings = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_preferences); contentDescription = "Pengaturan"
            setBackgroundColor(Color.TRANSPARENT); setColorFilter(Color.WHITE)
            setOnClickListener { settings() }
        }
        header.addView(settings, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(header)
        status = text("", 12f, Color.LTGRAY).apply { setPadding(0, dp(5), 0, dp(12)) }
        root.addView(status)
        scroll = ScrollView(this).apply { clipToPadding = false; setFillViewport(true) }
        val stack = FrameLayout(this)
        messages = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(4), 0, dp(12)) }
        stack.addView(messages, FrameLayout.LayoutParams(-1, -2))
        empty = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(18), dp(24), dp(18), dp(24))
        }
        empty.addView(text("Halo, Ansori 👋", 25f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
        empty.addView(text("Ada yang bisa AIA bantu hari ini?", 15f, Color.LTGRAY).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(22)) })
        val suggestions = listOf("Bantu saya merencanakan hari" , "Jelaskan sesuatu dengan sederhana", "Bantu kembangkan proyek AIA")
        suggestions.forEach { prompt ->
            val chip = Button(this).apply {
                text = prompt; textSize = 12f; setAllCaps(false)
                setOnClickListener { input.setText(prompt); input.setSelection(input.text.length); input.requestFocus() }
            }
            empty.addView(chip, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
        stack.addView(empty, FrameLayout.LayoutParams(-1, -1))
        scroll.addView(stack)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(5), dp(5), dp(5)); setBackgroundColor(panel)
        }
        input = EditText(this).apply {
            hint = "Tanyakan apa saja…"; textSize = 16f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.TRANSPARENT); setPadding(dp(10), dp(8), dp(8), dp(8))
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, action, _ -> if(action == EditorInfo.IME_ACTION_SEND) { sendMessage(); true } else false }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        send = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_send); contentDescription = "Kirim pesan"
            setBackgroundColor(accent); setColorFilter(Color.WHITE)
            setOnClickListener { sendMessage() }
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(48), dp(48)))
        val cp = LinearLayout.LayoutParams(-1, -2); cp.topMargin = dp(10)
        root.addView(composer, cp)
        root.addView(text("Percakapan disimpan di perangkat", 11f, Color.GRAY).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0) })
        setContentView(root)
    }

    private fun showWelcome() { empty.visibility = View.VISIBLE }
    private fun updateStatus() {
        status.text = if (localMode) "MODE LOKAL • catatan & riwayat tersedia • model offline belum dipasang"
        else if (AiGateway.configured(this)) "ONLINE • $model" else "BELUM TERHUBUNG • atur provider AI melalui ⚙"
    }

    private fun settings() {
        val options = arrayOf("Koneksi & model AI", "Memori otomatis", "Hapus riwayat chat")
        AlertDialog.Builder(this).setTitle("Pengaturan AIA").setItems(options) { _, which ->
            when(which) { 0 -> connectionDialog(); 1 -> memoryDialog(); 2 -> clearHistory() }
        }.show()
    }

    private fun connectionDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val mode = CheckBox(this).apply { text = "Mode lokal (tanpa API)"; setTextColor(Color.WHITE); isChecked = localMode }
        val url = EditText(this).apply { hint = "API base URL"; setText(endpoint) }
        val mdl = EditText(this).apply { hint = "Model ID"; setText(model) }
        val key = EditText(this).apply { hint = "API key provider (disimpan terenkripsi)"; inputType = 129; }
        box.addView(mode); box.addView(url); box.addView(mdl); box.addView(key)
        AlertDialog.Builder(this).setTitle("Koneksi AI")
            .setMessage("Chat generatif membutuhkan provider online dan API key (dapat berbiaya). Model offline belum dibundel dalam versi ini.")
            .setView(box).setPositiveButton("Simpan") { _, _ ->
                localMode = mode.isChecked; endpoint = url.text.toString().trim().ifBlank { endpoint }; model = mdl.text.toString().trim().ifBlank { model }
                prefs.edit().putBoolean("local_mode", localMode).putString("endpoint", endpoint).putString("model", model).apply()
                if (key.text.isNotBlank()) AiGateway.saveKey(this, key.text.toString().trim())
                updateStatus(); Toast.makeText(this, "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
            }.setNeutralButton("Hapus API key") { _, _ -> AiGateway.saveKey(this, ""); updateStatus() }
            .setNegativeButton("Batal", null).show()
    }

    private fun memoryDialog() {
        val arr = JSONArray(prefs.getString("memories", "[]"))
        val body = if(arr.length() == 0) "Belum ada memori yang terdeteksi. AIA menyimpan preferensi non-sensitif yang kamu ungkapkan secara eksplisit, misalnya ‘ingat bahwa saya suka…’." else
            (0 until arr.length()).joinToString("\n\n") { "• " + arr.optString(it) }
        AlertDialog.Builder(this).setTitle("Memori tersimpan otomatis").setMessage(body)
            .setPositiveButton("Tutup", null)
            .setNeutralButton("Hapus semua") { _, _ -> prefs.edit().putString("memories", "[]").apply(); Toast.makeText(this, "Memori dihapus", Toast.LENGTH_SHORT).show() }.show()
    }

    private fun clearHistory() {
        AlertDialog.Builder(this).setMessage("Hapus semua percakapan di perangkat? Memori personal tidak ikut terhapus.")
            .setPositiveButton("Hapus") { _, _ -> messages.removeAllViews(); prefs.edit().remove("history").apply(); empty.visibility=View.VISIBLE }
            .setNegativeButton("Batal", null).show()
    }

    private fun captureMemory(userText: String) {
        val lower = userText.lowercase()
        val triggers = listOf("ingat bahwa", "ingat ya", "saya suka", "aku suka", "preferensi saya", "nama saya", "proyek saya")
        if (triggers.none { lower.contains(it) }) return
        val candidate = userText.trim().take(240)
        if (candidate.length < 8 || lower.contains("password") || lower.contains("kata sandi") || lower.contains("api key")) return
        val arr = JSONArray(prefs.getString("memories", "[]"))
        if ((0 until arr.length()).any { arr.optString(it).equals(candidate, true) }) return
        arr.put(candidate)
        prefs.edit().putString("memories", arr.toString()).apply()
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        input.setText(""); empty.visibility = View.GONE
        addMessage("Kamu", message); captureMemory(message)
        persistMessages()
        if (message.equals("/memori", true)) { memoryDialog(); return }
        if (localMode) { addMessage("AIA", "Mode lokal aktif. Riwayat dan memori tersimpan di perangkat, tetapi model generatif offline belum terpasang. Aktifkan koneksi provider AI di pengaturan untuk chat AI."); persistMessages(); return }
        if (!AiGateway.configured(this)) { addMessage("AIA", "AIA belum tersambung ke provider AI. Buka ⚙ → Koneksi & model AI untuk mengatur endpoint, model, dan API key."); persistMessages(); return }
        requestAi()
    }

    private fun requestAi() {
        send.isEnabled = false
        val history = JSONArray()
        val mem = JSONArray(prefs.getString("memories", "[]"))
        val memoryPrompt = if(mem.length()>0) "Memori preferensi yang pengguna nyatakan: " + (0 until mem.length()).joinToString("; ") { mem.optString(it) } else ""
        history.put(JSONObject().put("role","system").put("content","Kamu AIA, asisten personal berbahasa Indonesia. Jujur, hangat, ringkas, jangan mengarang kemampuan. $memoryPrompt"))
        val arr = JSONArray(prefs.getString("history", "[]"))
        for(i in 0 until arr.length()) {
            val o=arr.optJSONObject(i) ?: continue
            val who=o.optString("who"); val body=o.optString("body")
            if(who=="Kamu") history.put(JSONObject().put("role","user").put("content",body))
            if(who=="AIA" && !body.startsWith("AIA belum tersambung") && !body.startsWith("Mode lokal aktif")) history.put(JSONObject().put("role","assistant").put("content",body))
        }
        executor.execute {
            try {
                val answer=AiGateway.ask(this, endpoint, model, history)
                runOnUiThread { addMessage("AIA",answer); persistMessages(); send.isEnabled=true }
            } catch(e:Exception) {
                runOnUiThread { addMessage("AIA","Koneksi gagal: ${e.message ?: "error"}. Periksa jaringan, endpoint, model, API key, atau kuota."); persistMessages(); send.isEnabled=true }
            }
        }
    }

    private fun addMessage(who: String, body: String) {
        empty.visibility = View.GONE
        val bubble = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(14),dp(10),dp(14),dp(10)); setBackgroundColor(if(who=="Kamu") Color.rgb(42,62,91) else panel) }
        bubble.addView(text(if(who=="Kamu") "KAMU" else "AIA", 10f, if(who=="Kamu") Color.rgb(180,205,255) else accent, true))
        bubble.addView(text(body, 15f, Color.WHITE).apply { setPadding(0,dp(5),0,0) })
        val holder=LinearLayout(this).apply { gravity=if(who=="Kamu") Gravity.END else Gravity.START }
        holder.addView(bubble, LinearLayout.LayoutParams(-1,-2))
        val lp=LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,0,0,dp(10)); messages.addView(holder,lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun persistMessages() {
        val arr=JSONArray()
        for(i in 0 until messages.childCount) {
            val holder=messages.getChildAt(i) as? LinearLayout ?: continue
            val bubble=holder.getChildAt(0) as? LinearLayout ?: continue
            if(bubble.childCount>=2) {
                val who=(bubble.getChildAt(0) as TextView).text.toString()
                val body=(bubble.getChildAt(1) as TextView).text.toString()
                arr.put(JSONObject().put("who",if(who=="KAMU") "Kamu" else "AIA").put("body",body))
            }
        }
        prefs.edit().putString("history",arr.toString()).apply()
    }

    private fun restoreMessages() {
        val arr=JSONArray(prefs.getString("history","[]"))
        for(i in 0 until arr.length()) { val o=arr.optJSONObject(i) ?: continue; addMessage(o.optString("who","AIA"),o.optString("body","")) }
        empty.visibility=if(arr.length()==0) View.VISIBLE else View.GONE
    }

    override fun onDestroy() { executor.shutdown(); super.onDestroy() }
}
