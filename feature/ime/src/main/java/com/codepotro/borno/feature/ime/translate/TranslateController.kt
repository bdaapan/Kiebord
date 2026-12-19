package com.codepotro.borno.feature.ime.translate

import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Gboard-ধাঁচের অনুবাদ: টুলবারের Translate বাটনে চাপলে কীবোর্ডের ওপরে একটা আলাদা লেখার বক্স আসে।
 * বক্সে যা টাইপ করবেন সেটা অনুবাদ হয়ে ফোনের আসল লেখার ঘরে বসে যায়।
 * এন্টার/✓ চাপলে অনুবাদটা পাকা হয় ও বক্স খালি হয়; বক্স খালি থাকলে এন্টার আসল ঘরের কাজই করে (যেমন পাঠানো)।
 *
 * ভাষা: ১৬টি ভাষার যেকোনো জোড়া। ইঞ্জিন সেটিংস থেকে: Google ML Kit (অফলাইন, ডিফল্ট), Auto,
 * Gemini, Google Translate API, ChatGPT, Grok, Groq।
 */
object TranslateController {

    /** অনুবাদ প্যানেল খোলা আছে কি না */
    var panelOpen by mutableStateOf(false)
        private set

    /** অনুবাদ বক্সের লেখা ও কার্সর (UI দেখানোর জন্য) */
    var inputText by mutableStateOf("")
        private set
    var inputCursor by mutableStateOf(0)
        private set

    /** উৎস ও গন্তব্য ভাষার কোড (যেমন "bn", "en") */
    var sourceLang by mutableStateOf("bn")
        private set
    var targetLang by mutableStateOf("en")
        private set

    /** ভাষা-বাছাইয়ের তালিকা কোনটার জন্য খোলা: 0 = বন্ধ, 1 = উৎস, 2 = গন্তব্য */
    var pickerOpen by mutableIntStateOf(0)
        private set

    /** ডাউনলোড চলছে / ত্রুটির বার্তা */
    var status by mutableStateOf<String?>(null)
        private set

    /** শেষ অনুবাদ কোন ইঞ্জিন করেছে ("Gemini" / "Groq" / "অফলাইন" ...) */
    var engineLabel by mutableStateOf("")
        private set

    /** আসল (অ্যাপের) InputConnection — সার্ভিস সেট করে দেয় */
    @Volatile
    var realConnection: (() -> InputConnection?)? = null

    /** কানেকশন বদলের আগে চলমান কম্পোজিং রিসেট করার জন্য — সার্ভিস সেট করে দেয় */
    @Volatile
    var onBeforeSwitch: (() -> Unit)? = null

    private val virtual = VirtualTextConnection(
        onChanged = { syncUi() },
        onAction = { code -> handleAction(code) }
    )

    /** সার্ভিসের getCurrentInputConnection() এটাই ফেরত দেয় যখন প্যানেল খোলা */
    val virtualConnection: InputConnection
        get() = virtual

    private val translators = HashMap<String, Translator>()
    private val readyModels = HashSet<String>()

    private var lastSeen: String = ""
    private var lastTranslated: String? = null
    private var appliedSource: String? = null

    /** ভাষার প্যাক মুছে ফেলার পর ডাকা হয়, যাতে পরের অনুবাদে আবার ডাউনলোড চেক হয়। */
    fun invalidateReadyModels() {
        readyModels.clear()
    }

    private fun syncUi() {
        inputText = virtual.text
        inputCursor = virtual.cursor
    }

    fun togglePanel() {
        if (panelOpen) closePanel() else openPanel()
    }

    fun openPanel() {
        try { onBeforeSwitch?.invoke() } catch (_: Exception) { }
        virtual.clear()
        status = null
        pickerOpen = 0
        lastSeen = ""
        lastTranslated = null
        appliedSource = null
        // শেষবার বাছা ভাষা-জোড়া ফিরিয়ে আনি
        try {
            sourceLang = TranslatorSettings.sourceLang
            targetLang = TranslatorSettings.targetLang
        } catch (_: Exception) {
        }
        panelOpen = true
    }

    fun closePanel() {
        try { onBeforeSwitch?.invoke() } catch (_: Exception) { }
        try { realConnection?.invoke()?.finishComposingText() } catch (_: Exception) { }
        panelOpen = false
        pickerOpen = 0
        virtual.clear()
        status = null
        lastSeen = ""
        lastTranslated = null
        appliedSource = null
    }

    private fun languagesChanged() {
        lastTranslated = null
        appliedSource = null
        status = null
        engineLabel = ""
        try {
            TranslatorSettings.sourceLang = sourceLang
            TranslatorSettings.targetLang = targetLang
        } catch (_: Exception) {
        }
    }

    /** ভাষা উল্টে দেয়; বক্সের লেখা থাকে, নতুন দিকে আবার অনুবাদ হয়। */
    fun swapLanguages() {
        val s = sourceLang
        sourceLang = targetLang
        targetLang = s
        pickerOpen = 0
        languagesChanged()
    }

    /** ভাষা-বাছাইয়ের তালিকা খোলা/বন্ধ: which = 1 (উৎস) বা 2 (গন্তব্য) */
    fun togglePicker(which: Int) {
        pickerOpen = if (pickerOpen == which) 0 else which
    }

    /** তালিকা থেকে ভাষা বাছা; উৎস ও গন্তব্য এক হয়ে গেলে দুটো অদলবদল হয়। */
    fun pickLanguage(code: String) {
        when (pickerOpen) {
            1 -> if (code == targetLang) {
                targetLang = sourceLang
                sourceLang = code
            } else {
                sourceLang = code
            }
            2 -> if (code == sourceLang) {
                sourceLang = targetLang
                targetLang = code
            } else {
                targetLang = code
            }
        }
        pickerOpen = 0
        languagesChanged()
    }

    /** প্যানেল খোলা থাকাকালীন LaunchedEffect থেকে চলে; প্যানেল বন্ধ হলে বাতিল হয়। */
    suspend fun runLoop() {
        while (true) {
            delay(250)
            val raw = virtual.text
            // লেখা অন্তত এক টিক স্থির থাকলে তবেই অনুবাদ
            if (raw != lastSeen) {
                lastSeen = raw
                continue
            }
            val source = raw.trim()
            if (source.isEmpty()) {
                if (lastTranslated != null || appliedSource != null) {
                    clearReal()
                    lastTranslated = null
                    appliedSource = null
                    status = null
                    engineLabel = ""
                }
                continue
            }
            if (source == lastTranslated) continue
            lastTranslated = source
            translateNow(source, raw)
        }
    }

    private suspend fun translateNow(source: String, raw: String) {
        val src = sourceLang
        val tgt = targetLang
        try {
            val (text, label) = translateWithEngines(source, src, tgt)
            val result = if (tgt == "bn") BdStyle.normalize(text) else text
            status = null
            engineLabel = label
            // অনুবাদের মধ্যে ইউজার আরও লিখে ফেললে বা ভাষা বদলালে পুরনো ফল বসাই না
            if (virtual.text == raw && src == sourceLang && tgt == targetLang) {
                realConnection?.invoke()?.setComposingText(result, 1)
                appliedSource = source
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val reason = (e.message ?: "").replace('\n', ' ').take(110)
            status = "অনুবাদ হয়নি [${e.javaClass.simpleName}] $reason"
            engineLabel = ""
            appliedSource = null
            delay(3000)
            lastTranslated = null
        }
    }

    /** সেটিংস অনুযায়ী ইঞ্জিন বেছে অনুবাদ করে; (অনুবাদ, ইঞ্জিনের নাম) ফেরত দেয়। */
    private suspend fun translateWithEngines(source: String, src: String, tgt: String): Pair<String, String> {
        val literal = TranslatorSettings.style == TranslatorSettings.STYLE_LITERAL
        when (val engine = TranslatorSettings.engine) {
            TranslatorSettings.ENGINE_GEMINI,
            TranslatorSettings.ENGINE_GTRANSLATE,
            TranslatorSettings.ENGINE_OPENAI,
            TranslatorSettings.ENGINE_GROK,
            TranslatorSettings.ENGINE_GROQ ->
                // ইঞ্জিনের নাম আর প্রোভাইডারের নাম একই রাখা হয়েছে
                return cloud(engine, source, src, tgt, literal)
            TranslatorSettings.ENGINE_AUTO -> {
                // ইন্টারনেট থাকলে: কী-ওয়ালা অনলাইন ইঞ্জিনগুলো ক্রমে চেষ্টা; না থাকলে বা সব ব্যর্থ হলে অফলাইন
                if (TranslatorSettings.isOnline()) {
                    for (provider in TranslatorSettings.ALL_PROVIDERS) {
                        if (!TranslatorSettings.hasKeys(provider)) continue
                        try {
                            return cloud(provider, source, src, tgt, literal)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // পরের ইঞ্জিন চেষ্টা
                        }
                    }
                }
                return translateOnDevice(source, src, tgt) to "অফলাইন"
            }
            else -> return translateOnDevice(source, src, tgt) to "অফলাইন"
        }
    }

    private suspend fun cloud(
        provider: String,
        source: String,
        src: String,
        tgt: String,
        literal: Boolean
    ): Pair<String, String> {
        val out = CloudTranslator.translate(provider, source, src, tgt, literal)
        return out to CloudTranslator.label(provider)
    }

    private suspend fun translateOnDevice(source: String, src: String, tgt: String): String {
        val key = "$src-$tgt"
        val translator = translators.getOrPut(key) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(src)
                    .setTargetLanguage(tgt)
                    .build()
            )
        }
        if (key !in readyModels) {
            status = "প্রথমবার ভাষার ডাটা নামছে… (ইন্টারনেট লাগবে)"
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).awaitResult()
            readyModels.add(key)
        }
        return translator.translate(source).awaitResult()
    }

    private fun clearReal() {
        try {
            realConnection?.invoke()?.setComposingText("", 1)
        } catch (_: Exception) {
        }
    }

    /** এন্টার / ✓ চাপলে */
    private fun handleAction(code: Int) {
        val real = try { realConnection?.invoke() } catch (_: Exception) { null }
        val source = virtual.text.trim()
        if (source.isNotEmpty()) {
            // অনুবাদ বসে গেলে পাকা করে বক্স খালি করি; না বসলে (এখনও অনুবাদ চলছে) কিছু করি না
            if (appliedSource == source) {
                try { real?.finishComposingText() } catch (_: Exception) { }
                virtual.clear()
                lastSeen = ""
                lastTranslated = null
                appliedSource = null
                status = null
            }
            return
        }
        // বক্স খালি: আসল ঘরের অ্যাকশন (পাঠানো/সার্চ/নতুন লাইন)
        if (real == null) return
        try {
            if (code >= 0) {
                real.performEditorAction(code)
            } else {
                real.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                real.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { value -> if (cont.isActive) cont.resume(value) }
        addOnFailureListener { error -> if (cont.isActive) cont.resumeWithException(error) }
        addOnCanceledListener { cont.cancel() }
    }
}
