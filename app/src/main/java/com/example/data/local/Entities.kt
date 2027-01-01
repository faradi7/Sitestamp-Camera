package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "site_photos")
data class SitePhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uriString: String,
    val displayName: String,
    val timestampMillis: Long,
    val latitude: Double?,
    val longitude: Double?,
    val altitudeMeters: Double?,
    val accuracyMeters: Float?,
    val azimuthDegrees: Float?,
    val addressLine: String,
    val projectName: String,
    val caption: String,
    val inspectorName: String,
    val phaseTag: String,
    val stampStyle: String,
    val widthPx: Int,
    val heightPx: Int,
)

enum class PresetType {
    CAPTION,
    PROJECT,
}

@Entity(tableName = "caption_presets")
data class CaptionPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val type: String, // PresetType.name
    val phaseTag: String = "NONE",
    val createdAt: Long = System.currentTimeMillis(),
)
