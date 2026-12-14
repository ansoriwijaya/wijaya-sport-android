package com.aia.personal

import androidx.activity.ComponentActivity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

class AuthActivity : ComponentActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var message: TextView
    private lateinit var loginButton: Button
    private lateinit var registerButton: Button
    private lateinit var googleButton: Button
    private val navy = Color.rgb(8, 12, 23)
    private val card = Color.rgb(19, 27, 43)
    private val blue = Color.rgb(111, 151, 255)
    private val pale = Color.rgb(157, 172, 199)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            openApp()
            return
        }
        buildScreen()
    }

    private fun rounded(color: Int, radius: Int = 18) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius * resources.displayMetrics.density
    }

    // Replace the platform's default light rectangular Button styling with AIA's dark UI.
    private fun styleAuthButton(button: Button, color: Int) {
        val pad = (16 * resources.displayMetrics.density).toInt()
        button.isAllCaps = false
        button.setTextColor(Color.WHITE)
        button.typeface = Typeface.DEFAULT_BOLD
        button.background = rounded(color, 14)
        button.minHeight = 0
        button.minimumHeight = 0
        button.minWidth = 0
        button.minimumWidth = 0
        button.setPadding(pad, 0, pad, 0)
        button.gravity = Gravity.CENTER
        button.stateListAnimator = null
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(26, 36, 26, 24)
            setBackgroundColor(navy)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        // Fill the viewport so the complete branding + login form is centered.
        scroll.addView(content, android.widget.FrameLayout.LayoutParams(-1, -1))
        val logoShape = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(91, 117, 255), Color.rgb(155, 91, 255))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke((2 * resources.displayMetrics.density).toInt(), Color.rgb(185, 197, 255))
        }
        val logo = TextView(this).apply {
            text = "✦"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            background = logoShape
            elevation = (8 * resources.displayMetrics.density)
        }
        content.addView(logo, LinearLayout.LayoutParams(78, 78).apply { gravity = Gravity.CENTER; bottomMargin = 10 })
        content.addView(TextView(this).apply {
            text = "AIA"
            textSize = 19f
            letterSpacing = 0.20f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(198, 204, 255))
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })
        content.addView(TextView(this).apply {
            text = "Selamat datang di AIA"
            textSize = 27f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        })
        content.addView(TextView(this).apply {
            text = "Asisten personalmu, selalu siap menemani."
            textSize = 14f
            setTextColor(pale)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 20, 18, 18)
            background = rounded(card, 22)
        }
        email = EditText(this).apply {
            hint = "Alamat email"
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(pale)
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setPadding(16, 14, 16, 14)
            background = rounded(Color.rgb(31, 42, 62), 14)
        }
        password = EditText(this).apply {
            hint = "Kata sandi"
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(pale)
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(16, 14, 16, 14)
            background = rounded(Color.rgb(31, 42, 62), 14)
        }
        form.addView(email, LinearLayout.LayoutParams(-1, 56))
        form.addView(password, LinearLayout.LayoutParams(-1, 56).apply { topMargin = 12 })
        loginButton = Button(this).apply {
            text = "Masuk"
            styleAuthButton(this, blue)
            setOnClickListener { signIn() }
        }
        registerButton = Button(this).apply {
            text = "Buat akun baru"
            styleAuthButton(this, Color.rgb(48, 65, 94))
            setOnClickListener { register() }
        }
        googleButton = Button(this).apply {
            text = "Lanjutkan dengan Google"
            styleAuthButton(this, Color.rgb(48, 65, 94))
            setOnClickListener { signInGoogle() }
        }
        form.addView(loginButton, LinearLayout.LayoutParams(-1, 52).apply { topMargin = 18 })
        form.addView(registerButton, LinearLayout.LayoutParams(-1, 52).apply { topMargin = 8 })
        form.addView(googleButton, LinearLayout.LayoutParams(-1, 52).apply { topMargin = 8 })
        form.addView(TextView(this).apply {
            text = "Lupa kata sandi?"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(177, 199, 255))
            setPadding(0, 18, 0, 8)
            setOnClickListener { resetPassword() }
        }, LinearLayout.LayoutParams(-1, -2))
        content.addView(form)
        message = TextView(this).apply {
            text = "Akunmu diamankan oleh Firebase Authentication."
            textSize = 12f
            setTextColor(pale)
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 0)
        }
        content.addView(message)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        val webClientId = resources.getIdentifier("default_web_client_id", "string", packageName)
        if (webClientId == 0) {
            googleButton.isEnabled = false
            googleButton.text = "Google — menunggu konfigurasi OAuth"
            message.text = "Login email siap. Login Google akan aktif setelah file Firebase terbaru ditambahkan."
        }
    }

    private fun setBusy(busy: Boolean) {
        loginButton.isEnabled = !busy
        registerButton.isEnabled = !busy
        googleButton.isEnabled = !busy && resources.getIdentifier("default_web_client_id", "string", packageName) != 0
        message.text = if (busy) "Mohon tunggu…" else message.text
    }

    private fun credentials(): Pair<String, String>? {
        val mail = email.text.toString().trim()
        val pass = password.text.toString()
        if (mail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
            message.text = "Masukkan alamat email yang valid."
            return null
        }
        if (pass.length < 6) {
            message.text = "Kata sandi minimal 6 karakter."
            return null
        }
        return mail to pass
    }

    private fun signIn() {
        val pair = credentials() ?: return
        setBusy(true)
        auth.signInWithEmailAndPassword(pair.first, pair.second).addOnCompleteListener(this) { task ->
            setBusy(false)
            if (task.isSuccessful) {
                val user = auth.currentUser
                if (user?.isEmailVerified == true) openApp()
                else {
                    user?.sendEmailVerification()?.addOnCompleteListener { sent ->
                        auth.signOut()
                        message.text = if (sent.isSuccessful) "Email belum diverifikasi. Tautan verifikasi baru telah dikirim; periksa Inbox dan Spam." else "Email belum diverifikasi. Pengiriman ulang gagal; periksa koneksi lalu coba masuk lagi."
                    } ?: run {
                        auth.signOut()
                        message.text = "Email belum diverifikasi. Masuk kembali untuk meminta tautan verifikasi."
                    }
                }
            } else message.text = task.exception?.localizedMessage ?: "Tidak dapat masuk. Periksa email dan kata sandi."
        }
    }

    private fun register() {
        val pair = credentials() ?: return
        setBusy(true)
        auth.createUserWithEmailAndPassword(pair.first, pair.second).addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                auth.currentUser?.sendEmailVerification()?.addOnCompleteListener { verificationTask ->
                    // Always sign out after registration; verification is required before entering AIA.
                    auth.signOut()
                    setBusy(false)
                    message.text = if (verificationTask.isSuccessful) {
                        "Akun berhasil dibuat dan email verifikasi dikirim. Periksa Inbox/Spam, verifikasi, lalu masuk."
                    } else {
                        val reason = verificationTask.exception?.localizedMessage
                        "Akun berhasil dibuat, tetapi email verifikasi tidak terkirim. \\${reason ?: "Periksa koneksi, lalu tekan Masuk untuk mencoba kirim ulang."}"
                    }
                } ?: run {
                    auth.signOut()
                    setBusy(false)
                    message.text = "Akun berhasil dibuat, tetapi Firebase tidak menemukan sesi untuk mengirim verifikasi. Coba Masuk untuk mengirim ulang."
                }
            } else {
                setBusy(false)
                message.text = task.exception?.localizedMessage ?: "Pendaftaran gagal."
            }
        }
    }

    private fun resetPassword() {
        val mail = email.text.toString().trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
            message.text = "Isi alamat email terlebih dahulu untuk reset kata sandi."
            return
        }
        auth.sendPasswordResetEmail(mail).addOnCompleteListener(this) { task ->
            message.text = if (task.isSuccessful) "Tautan reset kata sandi dikirim ke email." else (task.exception?.localizedMessage ?: "Gagal mengirim tautan reset.")
        }
    }

    private fun signInGoogle() {
        val id = resources.getIdentifier("default_web_client_id", "string", packageName)
        if (id == 0) {
            message.text = "Konfigurasi OAuth Google belum ada di google-services.json."
            return
        }
        setBusy(true)
        lifecycleScope.launch {
            try {
                val option = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(getString(id))
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = CredentialManager.create(this@AuthActivity).getCredential(this@AuthActivity, request)
                val credential = result.credential
                if (credential is androidx.credentials.CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val firebaseCredential = GoogleAuthProvider.getCredential(token, null)
                    auth.signInWithCredential(firebaseCredential).addOnCompleteListener(this@AuthActivity) { task ->
                        setBusy(false)
                        if (task.isSuccessful) openApp()
                        else message.text = task.exception?.localizedMessage ?: "Login Google gagal."
                    }
                } else {
                    setBusy(false)
                    message.text = "Jenis kredensial Google tidak dikenali."
                }
            } catch (e: Exception) {
                setBusy(false)
                val detail = e.localizedMessage.orEmpty()
                message.text = if (detail.contains("No credentials available", ignoreCase = true) || detail.contains("NoCredential", ignoreCase = true)) {
                    "Google belum memberikan kredensial ke AIA. Pastikan provider Google aktif di Firebase Authentication, OAuth Web Client ID tersedia, SHA-1/SHA-256 aplikasi terdaftar, Google Play Services diperbarui, dan akun Google sudah masuk di HP. Coba lagi setelah itu."
                } else if (detail.contains("developer", ignoreCase = true) || detail.contains("10", ignoreCase = true)) {
                    "Konfigurasi OAuth aplikasi tidak cocok. Periksa SHA-1/SHA-256 sertifikat debug/release dan package com.aia.personal di Firebase Project Settings."
                } else {
                    detail.ifBlank { "Login Google dibatalkan atau gagal." }
                }
            }
        }
    }

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
