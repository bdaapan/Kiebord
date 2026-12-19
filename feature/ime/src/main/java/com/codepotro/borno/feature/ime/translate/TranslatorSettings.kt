package com.codepotro.borno.feature.ime.translate

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * অনুবাদের সেটিংস: কোন ইঞ্জিন, কোন স্টাইল, ভাষা, মডেলের নাম ও API কী।
 * API কী ফোনের Android Keystore-এর চাবিতে এনক্রিপ্ট করে রাখা হয়; অনুবাদ সার্ভার ছাড়া কোথাও যায় না।
 */
object TranslatorSettings {

    // ---------- ইঞ্জিন ----------
    const val ENGINE_ONDEVICE = "ondevice"      // Google ML Kit (ডিফল্ট, অফলাইন)
    const val ENGINE_BERGAMOT = "bergamot"      // ভবিষ্যতে (এখনও চালু নয়)
    const val ENGINE_AUTO = "auto"
    const val ENGINE_GEMINI = "gemini"
    const val ENGINE_GTRANSLATE = "gtranslate"  // Google Cloud Translation API
    const val ENGINE_OPENAI = "openai"          // ChatGPT
    const val ENGINE_GROK = "grok"              // xAI Grok
    const val ENGINE_GROQ = "groq"

    // ---------- অনলাইন প্রোভাইডার (Auto-তে এই ক্রমে চেষ্টা হয়) ----------
    const val PROVIDER_GEMINI = "gemini"
    const val PROVIDER_GTRANSLATE = "gtranslate"
    const val PROVIDER_OPENAI = "openai"
    const val PROVIDER_GROK = "grok"
    const val PROVIDER_GROQ = "groq"

    val ALL_PROVIDERS: List<String> = listOf(
        PROVIDER_GEMINI, PROVIDER_GTRANSLATE, PROVIDER_OPENAI, PROVIDER_GROK, PROVIDER_GROQ
    )

    const val STYLE_IDIOMATIC = "idiomatic"
    const val STYLE_LITERAL = "literal"

    const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"
    const val DEFAULT_OPENAI_MODEL = "gpt-5-mini"
    const val DEFAULT_GROK_MODEL = "grok-4.7"
    const val DEFAULT_GROQ_MODEL = "openai/gpt-oss-20b"

    private const val PREFS = "kieboard_translator"
    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null

    /** যেকোনো জায়গা থেকে (সার্ভিস/সেটিংস) আগে একবার ডাকতে হয়; বারবার ডাকলে ক্ষতি নেই। */
    fun init(context: Context) {
        if (prefs == null) {
            appContext = context.applicationContext
            prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    private fun p(): SharedPreferences =
        prefs ?: throw IllegalStateException("TranslatorSettings.init(context) not called")

    var engine: String
        get() = p().getString("engine", ENGINE_ONDEVICE) ?: ENGINE_ONDEVICE
        set(value) { p().edit().putString("engine", value).apply() }

    var style: String
        get() = p().getString("style", STYLE_IDIOMATIC) ?: STYLE_IDIOMATIC
        set(value) { p().edit().putString("style", value).apply() }

    /** শেষবার বাছা ভাষা-জোড়া (ডিফল্ট: বাংলা → ইংরেজি) */
    var sourceLang: String
        get() = p().getString("source_lang", "bn")?.takeIf { TranslateLanguages.isValid(it) } ?: "bn"
        set(value) { p().edit().putString("source_lang", value).apply() }

    var targetLang: String
        get() = p().getString("target_lang", "en")?.takeIf { TranslateLanguages.isValid(it) } ?: "en"
        set(value) { p().edit().putString("target_lang", value).apply() }

    // ---------- মডেল ----------
    fun defaultModel(provider: String): String = when (provider) {
        PROVIDER_GEMINI -> DEFAULT_GEMINI_MODEL
        PROVIDER_OPENAI -> DEFAULT_OPENAI_MODEL
        PROVIDER_GROK -> DEFAULT_GROK_MODEL
        PROVIDER_GROQ -> DEFAULT_GROQ_MODEL
        else -> ""
    }

    fun model(provider: String): String {
        val saved = p().getString("model_$provider", null)
        return saved?.takeIf { it.isNotBlank() } ?: defaultModel(provider)
    }

    fun setModel(provider: String, value: String) {
        p().edit().putString("model_$provider", value.trim()).apply()
    }

    // ---------- নেটওয়ার্ক ----------
    /** ইন্টারনেট আছে কি না (Auto মোডে অনলাইন/অফলাইন বাছতে) */
    fun isOnline(): Boolean {
        val context = appContext ?: return false
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    // ---------- API কী (এনক্রিপ্টেড) ----------

    private fun prefKey(provider: String) = "keys_$provider"

    private fun readEncrypted(provider: String): MutableList<String> {
        val raw = p().getString(prefKey(provider), null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    private fun writeEncrypted(provider: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        p().edit().putString(prefKey(provider), arr.toString()).apply()
    }

    /** ডিক্রিপ্ট করা কী-র তালিকা (প্রথমটাই "Active"); ডিক্রিপ্ট না হওয়া কী বাদ যায়। */
    fun keys(provider: String): List<String> =
        readEncrypted(provider).mapNotNull { KeyVault.decrypt(it) }

    fun hasKeys(provider: String): Boolean = keys(provider).isNotEmpty()

    /** যেকোনো প্রোভাইডারের অন্তত একটা কী আছে কি না */
    fun anyKeys(): Boolean = ALL_PROVIDERS.any { hasKeys(it) }

    /** তালিকায় দেখানোর জন্য মুখোশ-পরা রূপ, যেমন ••••poWb */
    fun maskedKeys(provider: String): List<String> =
        keys(provider).map { "••••" + it.takeLast(4) }

    fun addKey(provider: String, key: String): Boolean {
        val clean = key.trim()
        if (clean.length < 10 || clean.any { it.isWhitespace() }) return false
        if (keys(provider).contains(clean)) return true
        val list = readEncrypted(provider)
        list.add(KeyVault.encrypt(clean))
        writeEncrypted(provider, list)
        return true
    }

    private fun validIndexes(provider: String): List<Int> {
        val decrypted = readEncrypted(provider).map { KeyVault.decrypt(it) }
        return decrypted.indices.filter { decrypted[it] != null }
    }

    fun removeKey(provider: String, index: Int) {
        val list = readEncrypted(provider)
        val target = validIndexes(provider).getOrNull(index) ?: return
        list.removeAt(target)
        writeEncrypted(provider, list)
    }

    /** পরে কাজ করা কী-টাকে সামনে এনে "Active" করে দেয় */
    fun moveToFront(provider: String, index: Int) {
        val list = readEncrypted(provider)
        val target = validIndexes(provider).getOrNull(index) ?: return
        if (target == 0) return
        val item = list.removeAt(target)
        list.add(0, item)
        writeEncrypted(provider, list)
    }
}

/** Android Keystore-এর AES-GCM চাবি দিয়ে ছোট লেখা এনক্রিপ্ট/ডিক্রিপ্ট */
internal object KeyVault {
    private const val ALIAS = "kieboard_translator_vault"
    private const val PROVIDER = "AndroidKeyStore"
    private const val TRANSFORM = "AES/GCM/NoPadding"

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + cipherText, Base64.NO_WRAP)
    }

    fun decrypt(token: String): String? = try {
        val raw = Base64.decode(token, Base64.NO_WRAP)
        val iv = raw.copyOfRange(0, 12)
        val cipherText = raw.copyOfRange(12, raw.size)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherText), Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }
}
