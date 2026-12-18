package com.codepotro.borno.kiebord.ui.settings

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

/** Gemini ও Groq-এর API কী যোগ/মোছা, মডেল বাছা এবং পরীক্ষা করা। কী ফোনেই এনক্রিপ্ট হয়ে থাকে। */
@Composable
fun ApiKeysScreen() {
    val context = LocalContext.current
    TranslatorSettings.init(context)
    val colors = LocalSettingsColors.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(TranslatorSettings.PROVIDER_GROQ) }
    var masked by remember { mutableStateOf(TranslatorSettings.maskedKeys(provider)) }
    var newKey by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var modelText by remember { mutableStateOf(TranslatorSettings.model(provider)) }
    var testing by remember { mutableStateOf(false) }

    fun reload(newProvider: String = provider) {
        provider = newProvider
        masked = TranslatorSettings.maskedKeys(newProvider)
        modelText = TranslatorSettings.model(newProvider)
        newKey = ""
    }

    val providerName = CloudTranslator.label(provider)
    val isGemini = provider == TranslatorSettings.PROVIDER_GEMINI
    val keyLink = if (isGemini) "https://aistudio.google.com/apikey" else "https://console.groq.com/keys"
    val modelChoices = if (isGemini) {
        listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
    } else {
        listOf("openai/gpt-oss-20b", "openai/gpt-oss-120b")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "How to get a free API key:\n1. Open the link below and log in\n2. Tap Create API key\n" +
                "3. Copy it, paste here and tap Add key\n4. Tap the Test button",
            color = colors.textSecondary,
            fontSize = 14.sp,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                TranslatorSettings.PROVIDER_GROQ to "Groq key",
                TranslatorSettings.PROVIDER_GEMINI to "Gemini key"
            ).forEach { (value, label) ->
                val selected = provider == value
                Button(
                    onClick = { reload(value) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) colors.accent else colors.cardBackground,
                        contentColor = if (selected) colors.background else colors.textPrimary
                    )
                ) { Text(label) }
            }
        }

        TextButton(onClick = { try { uriHandler.openUri(keyLink) } catch (_: Exception) { } }) {
            Text("Get a free $providerName API key ↗", color = colors.accent)
        }

        SettingsCategoryHeader(title = "$providerName keys (encrypted, on this phone only)")

        if (masked.isEmpty()) {
            Text("No $providerName key added yet.", color = colors.textSecondary, fontSize = 14.sp)
        }
        masked.forEachIndexed { index, shown ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$providerName Key ${index + 1}  $shown",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (index == 0) Text("Active", color = colors.accent, fontSize = 13.sp)
                }
                OutlinedButton(onClick = {
                    TranslatorSettings.removeKey(provider, index)
                    reload()
                    message = null
                }) { Text("Remove") }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            if (masked.isEmpty()) "Add $providerName key" else "Add another $providerName key",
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
            if (TranslatorSettings.addKey(provider, newKey)) {
                reload()
                message = "Key added."
            } else {
                message = "That doesn't look like a valid key (no spaces, at least 10 characters)."
            }
        }) { Text("Add key") }

        SettingsCategoryHeader(title = "$providerName model")
        modelChoices.forEach { choice ->
            TextButton(onClick = {
                modelText = choice
                if (isGemini) TranslatorSettings.geminiModel = choice else TranslatorSettings.groqModel = choice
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
                if (isGemini) TranslatorSettings.geminiModel = modelText else TranslatorSettings.groqModel = modelText
                modelText = TranslatorSettings.model(provider)
                message = "Model saved: $modelText"
            }) { Text("Save model") }
            OutlinedButton(onClick = {
                val default = if (isGemini) TranslatorSettings.DEFAULT_GEMINI_MODEL else TranslatorSettings.DEFAULT_GROQ_MODEL
                if (isGemini) TranslatorSettings.geminiModel = default else TranslatorSettings.groqModel = default
                modelText = default
                message = "Default model restored."
            }) { Text("Default") }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            enabled = !testing && masked.isNotEmpty(),
            onClick = {
                testing = true
                message = "Testing…"
                scope.launch {
                    message = CloudTranslator.test(provider)
                    testing = false
                    masked = TranslatorSettings.maskedKeys(provider)
                }
            }
        ) { Text("Test $providerName") }

        if (message != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(message.orEmpty(), color = colors.textPrimary, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isGemini) {
                "Note: on Google's free Gemini plan, the text you send may be used to improve Google products. " +
                    "Use the paid plan or Groq for private text."
            } else {
                "Note: Groq doesn't retain inference data by default, apart from up to 30 days for reliability and " +
                    "abuse monitoring (see Groq's data controls). Free-plan limits apply per organization, not per key."
            },
            color = colors.textSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "These keys power the Translator's online mode. Without a key, translation uses the on-device mode.",
            color = colors.textSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
