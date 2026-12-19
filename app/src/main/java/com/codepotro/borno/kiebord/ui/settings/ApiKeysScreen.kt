package com.codepotro.borno.kiebord.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.translate.CloudTranslator
import com.codepotro.borno.feature.ime.translate.TranslatorSettings
import kotlinx.coroutines.launch

private data class ProviderInfo(
    val id: String,
    val name: String,
    val blurb: String,
    val keyUrl: String,
    val keyButton: String = "Get API key",
    val extraButton: String? = null,
    val extraUrl: String? = null,
    val note: String,
    val models: List<String> = emptyList()
)

private val providers = listOf(
    ProviderInfo(
        id = TranslatorSettings.PROVIDER_GEMINI,
        name = "Gemini",
        blurb = "Google's AI model. Natural, idiomatic translation. Free tier available.",
        keyUrl = "https://aistudio.google.com/apikey",
        note = "On Google's free Gemini plan, the text you send may be used to improve Google products. " +
            "Use a paid plan or another engine for private text.",
        models = listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
    ),
    ProviderInfo(
        id = TranslatorSettings.PROVIDER_GTRANSLATE,
        name = "Google Translate",
        blurb = "Google Cloud Translation API. Fast, consistent machine translation. Needs a Google Cloud project with billing enabled.",
        keyUrl = "https://console.cloud.google.com/apis/credentials",
        keyButton = "Create API key",
        extraButton = "Enable Translation API",
        extraUrl = "https://console.cloud.google.com/apis/library/translate.googleapis.com",
        note = "Google's pricing page lists the first 500,000 characters per month as free, then pay-as-you-go. " +
            "Check Google Cloud's current terms and pricing before use."
    ),
    ProviderInfo(
        id = TranslatorSettings.PROVIDER_OPENAI,
        name = "ChatGPT",
        blurb = "OpenAI's models. High-quality natural translation. Paid API (needs billing credit).",
        keyUrl = "https://platform.openai.com/api-keys",
        note = "OpenAI API usage is billed per use. Check OpenAI's current data-usage terms for the API.",
        models = listOf("gpt-5-mini", "gpt-5.4-nano")
    ),
    ProviderInfo(
        id = TranslatorSettings.PROVIDER_GROK,
        name = "Grok",
        blurb = "xAI's Grok models. Natural translation. API credits may be required.",
        keyUrl = "https://console.x.ai",
        note = "xAI API usage may require credits. Check xAI's current terms for data usage.",
        models = listOf("grok-4.7", "grok-4")
    ),
    ProviderInfo(
        id = TranslatorSettings.PROVIDER_GROQ,
        name = "Groq",
        blurb = "Very fast open models with a generous free quota.",
        keyUrl = "https://console.groq.com/keys",
        note = "Groq doesn't retain inference data by default, apart from up to 30 days for reliability and abuse " +
            "monitoring (see Groq's data controls). Free-plan limits apply per organization, not per key.",
        models = listOf("openai/gpt-oss-20b", "openai/gpt-oss-120b")
    )
)

/** অনলাইন ইঞ্জিনের API কী পাওয়ার বাটন, কী যোগ/মোছা, মডেল বাছা ও পরীক্ষা। কী ফোনেই এনক্রিপ্ট হয়ে থাকে। */
@Composable
fun ApiKeysScreen() {
    val context = LocalContext.current
    TranslatorSettings.init(context)
    val colors = LocalSettingsColors.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    fun open(url: String) {
        try { uriHandler.openUri(url) } catch (_: Exception) { }
    }

    var selectedId by remember {
        mutableStateOf(
            providers.firstOrNull { TranslatorSettings.hasKeys(it.id) }?.id ?: TranslatorSettings.PROVIDER_GEMINI
        )
    }
    val info = providers.first { it.id == selectedId }
    var masked by remember { mutableStateOf(TranslatorSettings.maskedKeys(selectedId)) }
    var newKey by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var modelText by remember { mutableStateOf(TranslatorSettings.model(selectedId)) }
    var testing by remember { mutableStateOf(false) }

    fun select(id: String) {
        selectedId = id
        masked = TranslatorSettings.maskedKeys(id)
        modelText = TranslatorSettings.model(id)
        newKey = ""
        message = null
    }

    fun reloadKeys() {
        masked = TranslatorSettings.maskedKeys(selectedId)
        newKey = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "To use an online translation engine you need a free or paid API key from its provider. " +
                "Tap Get API key, sign in, create a key, copy it, then paste it below.",
            color = colors.textSecondary,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        SettingsCategoryHeader(title = "Get an API key")

        providers.forEach { provider ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(provider.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(provider.blurb, color = colors.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { open(provider.keyUrl) }) {
                        Text(provider.keyButton + " ↗")
                    }
                    if (provider.extraButton != null && provider.extraUrl != null) {
                        FilledTonalButton(onClick = { open(provider.extraUrl) }) {
                            Text(provider.extraButton + " ↗")
                        }
                    }
                }
            }
        }

        SettingsCategoryHeader(title = "Your keys (encrypted, on this phone only)")

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            providers.forEach { provider ->
                val selected = provider.id == selectedId
                Button(
                    onClick = { select(provider.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) colors.accent else colors.cardBackground,
                        contentColor = if (selected) colors.background else colors.textPrimary
                    )
                ) { Text(provider.name) }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (masked.isEmpty()) {
            Text("No ${info.name} key added yet.", color = colors.textSecondary, fontSize = 14.sp)
        }
        masked.forEachIndexed { index, shown ->
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${info.name} Key ${index + 1}  $shown",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (index == 0) Text("Active", color = colors.accent, fontSize = 13.sp)
                }
                OutlinedButton(onClick = {
                    TranslatorSettings.removeKey(selectedId, index)
                    reloadKeys()
                    message = null
                }) { Text("Remove") }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            if (masked.isEmpty()) "Add ${info.name} key" else "Add another ${info.name} key",
            color = colors.textPrimary
        )
        OutlinedTextField(
            value = newKey,
            onValueChange = { newKey = it },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            placeholder = { Text("Paste API key here") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = {
            if (TranslatorSettings.addKey(selectedId, newKey)) {
                reloadKeys()
                message = "Key added."
            } else {
                message = "That doesn't look like a valid key (no spaces, at least 10 characters)."
            }
        }) { Text("Add key") }

        if (info.models.isNotEmpty()) {
            SettingsCategoryHeader(title = "${info.name} model")
            info.models.forEach { choice ->
                TextButton(onClick = {
                    modelText = choice
                    TranslatorSettings.setModel(selectedId, choice)
                }) {
                    Text(
                        (if (modelText == choice) "● " else "○ ") + choice,
                        color = if (modelText == choice) colors.accent else colors.textPrimary
                    )
                }
            }
            Text("Custom model (optional)", color = colors.textSecondary, fontSize = 13.sp)
            OutlinedTextField(
                value = modelText,
                onValueChange = { modelText = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    TranslatorSettings.setModel(selectedId, modelText)
                    modelText = TranslatorSettings.model(selectedId)
                    message = "Model saved: $modelText"
                }) { Text("Save model") }
                OutlinedButton(onClick = {
                    val default = TranslatorSettings.defaultModel(selectedId)
                    TranslatorSettings.setModel(selectedId, default)
                    modelText = default
                    message = "Default model restored."
                }) { Text("Default") }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            enabled = !testing && masked.isNotEmpty(),
            onClick = {
                testing = true
                message = "Testing…"
                val id = selectedId
                scope.launch {
                    message = CloudTranslator.test(id)
                    testing = false
                    if (id == selectedId) masked = TranslatorSettings.maskedKeys(id)
                }
            }
        ) { Text("Test ${info.name}") }

        if (message != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(message.orEmpty(), color = colors.textPrimary, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(info.note, color = colors.textSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Without a key, translation uses the offline ML Kit engine.",
            color = colors.textSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
