package com.codepotro.borno.feature.ime.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel

/** অফলাইন অনুবাদের ভাষার প্যাক (বাংলা ও ইংরেজি) নামানো/মোছা/দেখার জন্য। */
object OnDeviceModels {

    /** (ভাষার কোড, ইংরেজি নাম) — সমর্থিত ১৬টি ভাষা */
    val languages: List<Pair<String, String>> =
        TranslateLanguages.all.map { it.code to it.nameEn }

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
