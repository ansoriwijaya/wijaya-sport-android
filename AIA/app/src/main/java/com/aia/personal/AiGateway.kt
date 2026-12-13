package com.aia.personal

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object AiGateway {
    private const val PREFS = "aia_local"
    private const val KEY_ALIAS = "AIA_API_KEY_AES"
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return gen.generateKey()
    }
    fun saveKey(activity: android.app.Activity, raw: String) {
        if (raw.isBlank()) { activity.getSharedPreferences(PREFS,0).edit().remove("api_key_enc").apply(); return }
        val cipher=Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE,key())
        val encrypted=cipher.doFinal(raw.toByteArray(Charsets.UTF_8))
        val packed=cipher.iv+encrypted
        activity.getSharedPreferences(PREFS,0).edit().putString("api_key_enc",Base64.encodeToString(packed,Base64.NO_WRAP)).apply()
    }
    private fun readKey(activity: android.app.Activity): String {
        val packed=Base64.decode(activity.getSharedPreferences(PREFS,0).getString("api_key_enc",""),Base64.NO_WRAP)
        require(packed.size>12) { "API key belum diatur. Buka Pengaturan AI." }
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,packed.copyOfRange(0,12)))
        return String(cipher.doFinal(packed.copyOfRange(12,packed.size)),Charsets.UTF_8)
    }
    fun configured(activity: android.app.Activity)=activity.getSharedPreferences(PREFS,0).getString("api_key_enc","").orEmpty().isNotBlank()
    fun ask(activity: android.app.Activity, endpoint: String, model: String, history: JSONArray): String {
        val apiKey=readKey(activity)
        val url=if(endpoint.trimEnd('/').endsWith("/chat/completions")) endpoint else endpoint.trimEnd('/')+"/chat/completions"
        val payload=JSONObject().put("model",model).put("messages",history).put("temperature",0.7)
        val conn=(URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod="POST"; connectTimeout=20000; readTimeout=60000; doOutput=true
            setRequestProperty("Authorization","Bearer $apiKey")
            setRequestProperty("Content-Type","application/json")
        }
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code=conn.responseCode
            val stream=if(code in 200..299) conn.inputStream else conn.errorStream
            val text=stream.bufferedReader().use { it.readText() }
            if(code !in 200..299) throw IllegalStateException("Provider HTTP $code: "+text.take(500))
            return JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        } finally { conn.disconnect() }
    }
}