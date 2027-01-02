package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.CaptionPresetEntity
import com.example.data.local.PresetType
import com.example.data.local.SitePhotoEntity
import com.example.data.local.SiteStampDatabase
import com.example.data.local.SiteTagEntity
import com.example.data.preferences.StampPreferencesRepository
import com.example.model.DateFormatOption
import com.example.model.StampConfig
import com.example.model.TagCategory
import com.example.model.formatBearing
import com.example.model.formatTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class SiteStampRepository(
    private val context: Context,
    private val database: SiteStampDatabase,
    val preferences: StampPreferencesRepository,
) {
    private val photoDao = database.sitePhotoDao()
    private val presetDao = database.captionPresetDao()
    private val tagDao = database.siteTagDao()

    val stampConfig: Flow<StampConfig> = preferences.configFlow
    val allPhotos: Flow<List<SitePhotoEntity>> = photoDao.observeAll()
    val latestPhoto: Flow<SitePhotoEntity?> = photoDao.observeLatest()
    val captionPresets: Flow<List<CaptionPresetEntity>> =
        presetDao.observeByType(PresetType.CAPTION.name)
    val projectPresets: Flow<List<CaptionPresetEntity>> =
        presetDao.observeByType(PresetType.PROJECT.name)
    val allTags: Flow<List<SiteTagEntity>> = tagDao.observeAll()

    fun observePhoto(id: Long): Flow<SitePhotoEntity?> = photoDao.observeById(id)

    suspend fun ensureDefaultTagsSeeded() {
        withContext(Dispatchers.IO) {
            if (tagDao.count() == 0) {
                tagDao.insertAll(SiteStampDatabase.DEFAULT_TAGS)
            }
        }
    }

    suspend fun savePhotoRecord(entity: SitePhotoEntity): Long = photoDao.insert(entity)

    suspend fun updatePhotoMetadata(
        id: Long,
        projectName: String,
        caption: String,
        inspectorName: String,
        phaseTag: String,
        phaseColorHex: Long,
        weatherTag: String,
    ) {
        photoDao.updateMetadata(
            id = id,
            projectName = projectName.trim(),
            caption = caption.trim(),
            inspectorName = inspectorName.trim(),
            phaseTag = phaseTag.trim(),
            phaseColorHex = phaseColorHex,
            weatherTag = weatherTag.trim(),
        )
    }

    suspend fun deletePhoto(entity: SitePhotoEntity) {
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(entity.uriString)
                context.contentResolver.delete(uri, null, null)
            }
            photoDao.deleteById(entity.id)
        }
    }

    suspend fun exportReportCsvToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val photos = photoDao.observeAll().first()
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Indonesian text and degree symbols cleanly
        sb.append('\uFEFF')
        sb.appendLine(
            "Timestamp,Type,DurationSec,FileName,Project,PhaseTag,WeatherTag,Caption,Inspector,Latitude,Longitude,AltitudeM,AccuracyM,Bearing,Address"
        )
        for (p in photos) {
            val cols = listOf(
                formatTimestamp(p.timestampMillis, DateFormatOption.ISO, true),
                p.mediaType,
                if (p.mediaType == "VIDEO") p.durationSeconds.toString() else "",
                p.displayName,
                p.projectName,
                p.phaseTag,
                p.weatherTag,
                p.caption,
                p.inspectorName,
                p.latitude?.let { String.format(Locale.US, "%.6f", it) } ?: "",
                p.longitude?.let { String.format(Locale.US, "%.6f", it) } ?: "",
                p.altitudeMeters?.let { String.format(Locale.US, "%.1f", it) } ?: "",
                p.accuracyMeters?.let { String.format(Locale.US, "%.1f", it) } ?: "",
                p.azimuthDegrees?.let { formatBearing(it) } ?: "",
                p.addressLine,
            )
            sb.appendLine(cols.joinToString(",") { csvEscape(it) })
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        } ?: error("Cannot write CSV report")
        photos.size
    }

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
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

    suspend fun addTag(
        name: String,
        shortLabel: String,
        category: TagCategory,
        colorHex: Long,
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false
        val cleanShort = shortLabel.trim().uppercase(Locale.getDefault())
            .ifBlank { cleanName.take(5).uppercase(Locale.getDefault()) }
            .take(8)
        val existing = tagDao.getAllSnapshot()
        if (existing.any { it.category == category.name && it.name.equals(cleanName, ignoreCase = true) }) {
            return false
        }
        tagDao.insert(
            SiteTagEntity(
                name = cleanName,
                shortLabel = cleanShort,
                category = category.name,
                colorHex = colorHex,
            )
        )
        return true
    }

    suspend fun deleteTag(id: Long) = tagDao.deleteById(id)

    suspend fun exportTagsToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val tags = tagDao.getAllSnapshot()
        val array = JSONArray()
        for (tag in tags) {
            array.put(
                JSONObject().apply {
                    put("name", tag.name)
                    put("shortLabel", tag.shortLabel)
                    put("category", tag.category)
                    put("colorHex", String.format(Locale.US, "#%08X", tag.colorHex))
                }
            )
        }
        val root = JSONObject().apply {
            put("app", "SiteStamp")
            put("version", 1)
            put("tags", array)
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("Cannot write export file")
        tags.size
    }

    suspend fun importTagsFromUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Cannot read import file")

        val array = when {
            raw.trimStart().startsWith("{") -> JSONObject(raw).getJSONArray("tags")
            raw.trimStart().startsWith("[") -> JSONArray(raw)
            else -> error("Invalid JSON tags format")
        }

        val existing = tagDao.getAllSnapshot()
        val existingKeys = existing.map { "${it.category}:${it.name.lowercase(Locale.getDefault())}" }.toMutableSet()
        val toInsert = mutableListOf<SiteTagEntity>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isEmpty()) continue
            val rawCat = obj.optString("category", TagCategory.PHASE.name).uppercase(Locale.getDefault())
            val category = if (rawCat == TagCategory.WEATHER.name) TagCategory.WEATHER.name else TagCategory.PHASE.name
            val key = "$category:${name.lowercase(Locale.getDefault())}"
            if (key in existingKeys) continue
            existingKeys.add(key)

            val shortLabel = obj.optString("shortLabel")
                .trim()
                .uppercase(Locale.getDefault())
                .ifBlank { name.take(5).uppercase(Locale.getDefault()) }
                .take(8)

            val colorHex = parseColorHex(
                obj.optString("colorHex", if (category == TagCategory.WEATHER.name) "#FF38BDF8" else "#FFFFB020")
            )
            toInsert.add(
                SiteTagEntity(
                    name = name,
                    shortLabel = shortLabel,
                    category = category,
                    colorHex = colorHex,
                )
            )
        }

        if (toInsert.isNotEmpty()) {
            tagDao.insertAll(toInsert)
        }
        toInsert.size
    }

    private fun parseColorHex(raw: String): Long {
        val cleaned = raw.trim().removePrefix("#")
        return runCatching {
            when (cleaned.length) {
                6 -> ("FF$cleaned").toLong(16)
                8 -> cleaned.toLong(16)
                else -> 0xFFFFB020L
            }
        }.getOrDefault(0xFFFFB020L)
    }
}
