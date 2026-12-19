package com.codepotro.borno.kiebord.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.translate.TranslatorSettings

private data class EngineOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val selectable: Boolean = true
)

private val engineOptions = listOf(
    EngineOption(
        TranslatorSettings.ENGINE_ONDEVICE,
        "Google ML Kit (default)",
        "Offline, free — typing stays on this phone"
    ),
    EngineOption(
        TranslatorSettings.ENGINE_BERGAMOT,
        "Bergamot (free, offline)",
        "Coming soon — Mozilla's open-source offline engine",
        selectable = false
    ),
    EngineOption(
        TranslatorSettings.ENGINE_AUTO,
        "Auto",
        "Online engine when internet is available, otherwise ML Kit. Needs at least one API key"
    ),
    EngineOption(
        TranslatorSettings.ENGINE_GEMINI,
        "Gemini",
        "AI model — natural, idiomatic translation"
    ),
    EngineOption(
        TranslatorSettings.ENGINE_GTRANSLATE,
        "Google Translate API",
        "Fast, consistent machine translation"
    ),
    EngineOption(
        TranslatorSettings.ENGINE_OPENAI,
        "ChatGPT (OpenAI)",
        "AI model — natural, idiomatic translation"
    ),
    EngineOption(
        TranslatorSettings.ENGINE_GROK,
        "Grok (xAI)",
        "AI model — natural, idiomatic translation"
    ),
    EngineOption(
        TranslatorSettings.ENGINE_GROQ,
        "Groq",
        "Very fast open models, generous free quota"
    )
)

/** অনুবাদ: ইঞ্জিন বাছাই, স্টাইল (Idiomatic / Literal), ভাষার প্যাক ও API কী-র পাতায় যাওয়া */
@Composable
fun TranslatorScreen(
    onOpenLanguages: () -> Unit,
    onOpenApiKeys: () -> Unit
) {
    val context = LocalContext.current
    TranslatorSettings.init(context)
    val colors = LocalSettingsColors.current

    var engine by remember { mutableStateOf(TranslatorSettings.engine) }
    var style by remember { mutableStateOf(TranslatorSettings.style) }

    val needsKeyWarning = when (engine) {
        TranslatorSettings.ENGINE_AUTO -> !TranslatorSettings.anyKeys()
        TranslatorSettings.ENGINE_ONDEVICE, TranslatorSettings.ENGINE_BERGAMOT -> false
        else -> !TranslatorSettings.hasKeys(engine)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        SettingsGroup {
            SettingsNavigationItem(
                title = "Downloaded Languages",
                subtitle = "Offline translator packs — download or delete",
                icon = Icons.Outlined.Language,
                position = GroupPosition.ALONE,
                showChevron = true,
                onClick = onOpenLanguages
            )
        }

        SettingsCategoryHeader(title = "Translator Engine")

        SettingsGroup {
            engineOptions.forEachIndexed { index, option ->
                SettingsRadioOption(
                    title = option.title,
                    subtitle = option.subtitle,
                    selected = engine == option.id,
                    position = when (index) {
                        0 -> GroupPosition.TOP
                        engineOptions.lastIndex -> GroupPosition.BOTTOM
                        else -> GroupPosition.MIDDLE
                    },
                    onSelect = {
                        if (option.selectable) {
                            TranslatorSettings.engine = option.id
                            engine = option.id
                        }
                    }
                )
            }
        }

        if (needsKeyWarning) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "⚠ This engine needs an API key. Add one in API Keys, otherwise translation will fail" +
                    (if (engine == TranslatorSettings.ENGINE_AUTO) " (Auto falls back to ML Kit)." else "."),
                color = colors.accent,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        SettingsCategoryHeader(title = "Translation Style (AI engines)")

        SettingsGroup {
            SettingsRadioOption(
                title = "Idiomatic",
                subtitle = "Natural, sense-for-sense translation",
                selected = style == TranslatorSettings.STYLE_IDIOMATIC,
                position = GroupPosition.TOP,
                onSelect = {
                    TranslatorSettings.style = TranslatorSettings.STYLE_IDIOMATIC
                    style = TranslatorSettings.STYLE_IDIOMATIC
                }
            )
            SettingsRadioOption(
                title = "Literal",
                subtitle = "Close, word-for-word translation",
                selected = style == TranslatorSettings.STYLE_LITERAL,
                position = GroupPosition.BOTTOM,
                onSelect = {
                    TranslatorSettings.style = TranslatorSettings.STYLE_LITERAL
                    style = TranslatorSettings.STYLE_LITERAL
                }
            )
        }

        SettingsCategoryHeader(title = "API Keys")

        SettingsGroup {
            SettingsNavigationItem(
                title = "API Keys",
                subtitle = "Get and manage keys for online engines",
                icon = Icons.Outlined.Key,
                position = GroupPosition.ALONE,
                showChevron = true,
                onClick = onOpenApiKeys
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Online engines send only the text typed in the translator box to the chosen service " +
                "(never your normal typing or passwords). ML Kit never sends anything. " +
                "Some free plans may use your text to improve their products — avoid translating private text with them.",
            color = colors.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
