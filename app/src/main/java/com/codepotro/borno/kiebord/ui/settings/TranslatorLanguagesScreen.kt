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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codepotro.borno.feature.ime.translate.OnDeviceModels
import com.codepotro.borno.feature.ime.translate.TranslateLanguages
import kotlinx.coroutines.launch

/** অফলাইন অনুবাদের ভাষার প্যাক (বাংলা, ইংরেজি): নামানো বা মুছে ফেলা। */
@Composable
fun TranslatorLanguagesScreen() {
    val colors = LocalSettingsColors.current
    val scope = rememberCoroutineScope()

    // ভাষার কোড -> ডাউনলোড আছে কি না (null = এখনও জানা হয়নি)
    var downloaded by remember { mutableStateOf<Map<String, Boolean?>>(emptyMap()) }
    var busy by remember { mutableStateOf<Set<String>>(emptySet()) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        val result = HashMap<String, Boolean?>()
        for ((code, _) in OnDeviceModels.languages) {
            result[code] = try { OnDeviceModels.isDownloaded(code) } catch (_: Exception) { null }
        }
        downloaded = result
    }

    LaunchedEffect(Unit) { refresh() }

    val count = downloaded.values.count { it == true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            "$count of ${OnDeviceModels.languages.size} downloaded • about ${count * 30} MB",
            color = colors.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Offline translator packs, about 30 MB each. Download one here before you need it, or delete one " +
                "to free space — a deleted pack downloads again automatically when you translate.",
            color = colors.textSecondary,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(16.dp))

        for ((code, name) in OnDeviceModels.languages) {
            val state = downloaded[code]
            val working = code in busy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "$name  •  ${TranslateLanguages.nameBn(code)}",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        when {
                            working -> "Working…"
                            state == true -> "Downloaded • offline ready"
                            state == false -> "Not downloaded • about 30 MB"
                            else -> "Checking…"
                        },
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
                if (state == true) {
                    OutlinedButton(enabled = !working, onClick = {
                        busy = busy + code
                        scope.launch {
                            try {
                                OnDeviceModels.delete(code)
                                message = null
                            } catch (e: Exception) {
                                message = "Delete failed: ${e.message}"
                            }
                            refresh()
                            busy = busy - code
                        }
                    }) { Text("Delete") }
                } else if (state == false) {
                    Button(enabled = !working, onClick = {
                        busy = busy + code
                        message = "Downloading $name… (internet needed)"
                        scope.launch {
                            try {
                                OnDeviceModels.download(code)
                                message = null
                            } catch (e: Exception) {
                                message = "Download failed: ${e.message}"
                            }
                            refresh()
                            busy = busy - code
                        }
                    }) { Text("Get") }
                }
            }
        }

        if (message != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(message.orEmpty(), color = colors.textPrimary, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Bergamot language packs will appear here when the Bergamot engine is added.",
            color = colors.textSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}
