package com.codepotro.borno.feature.ime.translate

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * ইংরেজি <-> বাংলা অনুবাদ (Google ML Kit, ডিভাইসে চলে; প্রথমবার ভাষার ডাটা ডাউনলোড হয়)।
 *
 * কীভাবে কাজ করে: অনুবাদ চালু থাকলে প্রতি ~০.৩৫ সেকেন্ডে টেক্সট-ফিল্ডের লেখা দেখা হয়।
 * লেখা থেমে গেলে অনুবাদ হয়ে সাজেশন-বারের জায়গায় দেখায়; সেটাতে ট্যাপ করলে লেখাটা অনুবাদ দিয়ে বদলে যায়।
 */
object TranslateController {

    /** অনুবাদ মোড চালু আছে কি না */
    var active by mutableStateOf(false)
        private set

    /** সর্বশেষ অনুবাদের ফল */
    var resultText by mutableStateOf("")
        private set

    /** ফলের বদলে দেখানোর বার্তা (ডাউনলোড চলছে / ত্রুটি) */
    var message by mutableStateOf<String?>(null)
        private set

    /** "EN → বাংলা" বা "বাংলা → EN" */
    var directionLabel by mutableStateOf("EN → বাংলা")
        private set

    /** কার্সরের আগের লেখা (সার্ভিস সেট করে দেয়) */
    @Volatile
    var textProvider: (() -> String)? = null

    /** (মোছার অক্ষর সংখ্যা, নতুন লেখা) — সার্ভিস সেট করে দেয় */
    @Volatile
    var replaceHandler: ((Int, String) -> Unit)? = null

    /** ফোনেটিক টাইপিং চলছে কি না — চললে অনুবাদ বার লুকানো থাকে, যাতে সাজেশন বাছা যায় */
    @Volatile
    var isComposing: (() -> Boolean)? = null

    private val translators = HashMap<String, Translator>()
    private val readyModels = HashSet<String>()

    private var lastSeenRaw: String = ""
    private var lastTranslatedSource: String? = null
    private var appliedRaw: String = ""

    fun toggle() {
        if (active) stop() else start()
    }

    fun start() {
        resultText = ""
        message = null
        lastSeenRaw = ""
        lastTranslatedSource = null
        appliedRaw = ""
        active = true
    }

    fun stop() {
        active = false
        resultText = ""
        message = null
        lastSeenRaw = ""
        lastTranslatedSource = null
        appliedRaw = ""
    }

    fun isComposingNow(): Boolean = try {
        isComposing?.invoke() == true
    } catch (_: Exception) {
        false
    }

    /** সাজেশন-বারের অনুবাদে ট্যাপ করলে ডাকা হয়। */
    fun commitResult() {
        val result = resultText
        if (result.isBlank() || appliedRaw.isEmpty()) return
        val nowRaw = readRaw()
        // লেখা এর মধ্যে বদলে গেলে ভুল জিনিস মুছে ফেলা এড়াতে কিছু করি না
        if (nowRaw != appliedRaw) return
        replaceHandler?.invoke(appliedRaw.length, result)
        lastTranslatedSource = result.trim()
        lastSeenRaw = result
        appliedRaw = ""
        resultText = ""
        message = null
    }

    /** Compose-এর LaunchedEffect থেকে চালানো হয়; active বন্ধ হলে বাতিল হয়ে যায়। */
    suspend fun runLoop() {
        while (true) {
            delay(350)
            val raw = readRaw()
            val source = raw.trim()
            if (source.isEmpty()) {
                if (resultText.isNotEmpty() || message != null) {
                    resultText = ""
                    message = null
                }
                lastSeenRaw = raw
                lastTranslatedSource = null
                appliedRaw = ""
                continue
            }
            // লেখা অন্তত এক টিক স্থির থাকলে তবেই অনুবাদ
            if (raw != lastSeenRaw) {
                lastSeenRaw = raw
                continue
            }
            if (source == lastTranslatedSource) continue
            lastTranslatedSource = source
            translateNow(source, raw)
        }
    }

    private fun readRaw(): String = try {
        textProvider?.invoke().orEmpty()
    } catch (_: Exception) {
        ""
    }

    private suspend fun translateNow(source: String, raw: String) {
        val toBengali = !isMostlyBengali(source)
        val key = if (toBengali) "en-bn" else "bn-en"
        directionLabel = if (toBengali) "EN → বাংলা" else "বাংলা → EN"
        try {
            val translator = translatorFor(toBengali, key)
            if (key !in readyModels) {
                message = "প্রথমবার ভাষার ডাটা নামছে… (ইন্টারনেট লাগবে)"
                translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).awaitResult()
                readyModels.add(key)
            }
            val out = translator.translate(source).awaitResult()
            resultText = if (toBengali) BdStyle.normalize(out) else out
            appliedRaw = raw
            message = null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            resultText = ""
            appliedRaw = ""
            message = "অনুবাদ হয়নি — ইন্টারনেট সংযোগ দেখুন"
            // পুনরায় চেষ্টা করার আগে একটু থামি, যাতে বারবার নেটওয়ার্কে ধাক্কা না লাগে
            delay(3000)
            lastTranslatedSource = null
        }
    }

    private fun translatorFor(toBengali: Boolean, key: String): Translator =
        translators.getOrPut(key) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(if (toBengali) TranslateLanguage.ENGLISH else TranslateLanguage.BENGALI)
                    .setTargetLanguage(if (toBengali) TranslateLanguage.BENGALI else TranslateLanguage.ENGLISH)
                    .build()
            )
        }

    private fun isMostlyBengali(text: String): Boolean {
        var bengali = 0
        var latin = 0
        for (c in text) {
            when {
                c in '\u0980'..'\u09FF' -> bengali++
                c in 'a'..'z' || c in 'A'..'Z' -> latin++
            }
        }
        return bengali >= latin && bengali > 0
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { value -> if (cont.isActive) cont.resume(value) }
        addOnFailureListener { error -> if (cont.isActive) cont.resumeWithException(error) }
        addOnCanceledListener { cont.cancel() }
    }
}
