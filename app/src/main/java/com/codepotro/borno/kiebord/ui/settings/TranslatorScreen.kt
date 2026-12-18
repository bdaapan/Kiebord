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

/** অনুবাদ: ইঞ্জিন (অফলাইন / অটো / Gemini / Groq) ও স্টাইল (Idiomatic / Literal) বাছাই */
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

    fun pickEngine(value: String) {
        TranslatorSettings.engine = value
        engine = value
    }

    fun pickStyle(value: String) {
        TranslatorSettings.style = value
        style = value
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
            SettingsRadioOption(
                title = "On-device (ML Kit)",
                subtitle = "Offline — typing stays on this phone",
                selected = engine == TranslatorSettings.ENGINE_ONDEVICE,
                position = GroupPosition.TOP,
                onSelect = { pickEngine(TranslatorSettings.ENGINE_ONDEVICE) }
            )
            SettingsRadioOption(
                title = "Auto (recommended if you have a key)",
                subtitle = "Gemini/Groq first, then on-device. Needs at least one API key (Settings > API Keys)",
                selected = engine == TranslatorSettings.ENGINE_AUTO,
                position = GroupPosition.MIDDLE,
                onSelect = { pickEngine(TranslatorSettings.ENGINE_AUTO) }
            )
            SettingsRadioOption(
                title = "Gemini only",
                subtitle = "Usually the best Bangla quality. Only the translator box text is sent",
                selected = engine == TranslatorSettings.ENGINE_GEMINI,
                position = GroupPosition.MIDDLE,
                onSelect = { pickEngine(TranslatorSettings.ENGINE_GEMINI) }
            )
            SettingsRadioOption(
                title = "Groq only",
                subtitle = "Fast, generous free quota. Only the translator box text is sent",
                selected = engine == TranslatorSettings.ENGINE_GROQ,
                position = GroupPosition.BOTTOM,
                onSelect = { pickEngine(TranslatorSettings.ENGINE_GROQ) }
            )
        }

        SettingsCategoryHeader(title = "Translation Style (online engines)")

        SettingsGroup {
            SettingsRadioOption(
                title = "Idiomatic",
                subtitle = "Natural, sense-for-sense translation",
                selected = style == TranslatorSettings.STYLE_IDIOMATIC,
                position = GroupPosition.TOP,
                onSelect = { pickStyle(TranslatorSettings.STYLE_IDIOMATIC) }
            )
            SettingsRadioOption(
                title = "Literal",
                subtitle = "Close, word-for-word translation",
                selected = style == TranslatorSettings.STYLE_LITERAL,
                position = GroupPosition.BOTTOM,
                onSelect = { pickStyle(TranslatorSettings.STYLE_LITERAL) }
            )
        }

        SettingsCategoryHeader(title = "API Keys")

        SettingsGroup {
            SettingsNavigationItem(
                title = "API Keys",
                subtitle = "Gemini & Groq keys for online translation",
                icon = Icons.Outlined.Key,
                position = GroupPosition.ALONE,
                showChevron = true,
                onClick = onOpenApiKeys
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Online engines send only the text typed in the translator box to the chosen service " +
                "(never your normal typing or passwords). The on-device engine never sends anything. " +
                "Some free plans may use your text to improve their products — avoid translating private text with them.",
            color = colors.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
