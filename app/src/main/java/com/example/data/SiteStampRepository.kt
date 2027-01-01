package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.CaptionPresetEntity
import com.example.data.local.PresetType
import com.example.data.local.SitePhotoEntity
import com.example.data.local.SiteStampDatabase
import com.example.data.preferences.StampPreferencesRepository
import com.example.model.StampConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SiteStampRepository(
    private val context: Context,
    private val database: SiteStampDatabase,
    val preferences: StampPreferencesRepository,
) {
    private val photoDao = database.sitePhotoDao()
    private val presetDao = database.captionPresetDao()

    val stampConfig: Flow<StampConfig> = preferences.configFlow
    val allPhotos: Flow<List<SitePhotoEntity>> = photoDao.observeAll()
    val latestPhoto: Flow<SitePhotoEntity?> = photoDao.observeLatest()
    val captionPresets: Flow<List<CaptionPresetEntity>> =
        presetDao.observeByType(PresetType.CAPTION.name)
    val projectPresets: Flow<List<CaptionPresetEntity>> =
        presetDao.observeByType(PresetType.PROJECT.name)

    fun observePhoto(id: Long): Flow<SitePhotoEntity?> = photoDao.observeById(id)

    suspend fun savePhotoRecord(entity: SitePhotoEntity): Long = photoDao.insert(entity)

    suspend fun deletePhoto(entity: SitePhotoEntity) {
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(entity.uriString)
                context.contentResolver.delete(uri, null, null)
            }
            photoDao.deleteById(entity.id)
        }
    }

    suspend fun addPreset(text: String, type: PresetType, phaseTag: String = "NONE") {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        presetDao.insert(
            CaptionPresetEntity(
                text = cleaned,
                type = type.name,
                phaseTag = phaseTag,
            )
        )
    }

    suspend fun deletePreset(id: Long) = presetDao.deleteById(id)
}
