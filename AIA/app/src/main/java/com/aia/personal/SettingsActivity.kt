package com.aia.personal

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("aia_local", MODE_PRIVATE) }
    private val navy = Color.rgb(8, 12, 23)
    private val card = Color.rgb(19, 27, 43)
    private val blue = Color.rgb(111, 151, 255)
    private val pale = Color.rgb(157, 172, 199)
    private lateinit var endpoint: EditText
    private lateinit var model: EditText
    private lateinit var apiKey: EditText
    private lateinit var status: TextView

    private fun rounded(color: Int, radius: Int = 16) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius * resources.displayMetrics.density
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 13f
        setTextColor(pale)
        setPadding(2, 16, 2, 7)
    }

    private fun field(hintText: String, value: String = "", type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(this).apply {
            hint = hintText
            setText(value)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(pale)
            inputType = type
            setPadding(15, 13, 15, 13)
            background = rounded(Color.rgb(31, 42, 62), 13)
        }

    private fun button(title: String, color: Int, action: () -> Unit) = Button(this).apply {
        text = title
        setTextColor(Color.WHITE)
        background = rounded(color, 14)
        setOnClickListener { action() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            setBackgroundColor(navy)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply {
            text = "Pengaturan AIA"
            textSize = 27f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
        })
        content.addView(TextView(this).apply {
            text = "Hubungkan penyedia AI pilihanmu."
            textSize = 14f
            setTextColor(pale)
            setPadding(0, 7, 0, 14)
        })
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 10, 16, 16)
            background = rounded(card, 20)
        }
        panel.addView(label("Alamat API"))
        endpoint = field("https://api.openai.com/v1", prefs.getString("endpoint", "https://api.openai.com/v1")!!)
        panel.addView(endpoint, LinearLayout.LayoutParams(-1, 54))
        panel.addView(label("Nama model"))
        model = field("gpt-4o-mini", prefs.getString("model", "gpt-4o-mini")!!)
        panel.addView(model, LinearLayout.LayoutParams(-1, 54))
        panel.addView(label("API Key"))
        apiKey = field("Tempel API Key di sini", "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        panel.addView(apiKey, LinearLayout.LayoutParams(-1, 54))
        panel.addView(TextView(this).apply {
            text = "API Key disimpan terenkripsi di perangkat. Jangan bagikan kepada siapa pun."
            textSize = 12f
            setTextColor(pale)
            setPadding(2, 10, 2, 4)
        })
        content.addView(panel)
        status = TextView(this).apply {
            text = "Kunci API tidak ditampilkan kembali demi keamanan."
            textSize = 12f
            setTextColor(pale)
            setPadding(4, 14, 4, 8)
        }
        content.addView(status)
        content.addView(button("Simpan pengaturan", blue) {
            val url = endpoint.text.toString().trim()
            val chosenModel = model.text.toString().trim()
            if (!url.startsWith("https://") || chosenModel.isBlank()) {
                status.text = "Alamat API harus diawali https:// dan nama model wajib diisi."
                return@button
            }
            prefs.edit().putString("endpoint", url.trimEnd('/')).putString("model", chosenModel).apply()
            val key = apiKey.text.toString().trim()
            if (key.isNotEmpty()) AiGateway.saveKey(this, key)
            status.text = if (key.isNotEmpty()) "Pengaturan dan API Key berhasil disimpan secara terenkripsi." else "Pengaturan disimpan. API Key yang lama tetap digunakan."
            apiKey.text.clear()
        }.also { it.isAllCaps = false }, LinearLayout.LayoutParams(-1, 54).apply { topMargin = 14 })
        content.addView(button("Hapus API Key dari perangkat", Color.rgb(105, 48, 59)) {
            AiGateway.saveKey(this, "")
            apiKey.text.clear()
            status.text = "API Key telah dihapus dari penyimpanan perangkat."
        }.also { it.isAllCaps = false }, LinearLayout.LayoutParams(-1, 54).apply { topMargin = 10 })
        content.addView(button("Kembali ke AIA", Color.rgb(35, 48, 72)) { finish() }.also { it.isAllCaps = false },
            LinearLayout.LayoutParams(-1, 54).apply { topMargin = 10 })
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }
}