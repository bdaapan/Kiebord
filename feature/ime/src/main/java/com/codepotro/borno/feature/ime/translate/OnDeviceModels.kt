package com.codepotro.borno.feature.ime.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel

/** অফলাইন অনুবাদের ভাষার প্যাক (বাংলা ও ইংরেজি) নামানো/মোছা/দেখার জন্য। */
object OnDeviceModels {

    /** (ভাষার কোড, দেখানোর নাম) */
    val languages: List<Pair<String, String>> = listOf(
        TranslateLanguage.BENGALI to "Bangla",
        TranslateLanguage.ENGLISH to "English"
    )

    private fun model(code: String) = TranslateRemoteModel.Builder(code).build()

    suspend fun isDownloaded(code: String): Boolean =
        RemoteModelManager.getInstance().isModelDownloaded(model(code)).awaitTask()

    suspend fun download(code: String) {
        RemoteModelManager.getInstance()
            .download(model(code), DownloadConditions.Builder().build())
            .awaitTask()
    }

    suspend fun delete(code: String) {
        RemoteModelManager.getInstance().deleteDownloadedModel(model(code)).awaitTask()
        TranslateController.invalidateReadyModels()
    }
}
