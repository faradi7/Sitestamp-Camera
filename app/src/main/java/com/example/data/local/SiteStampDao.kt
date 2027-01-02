package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SitePhotoDao {
    @Query("SELECT * FROM site_photos ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<SitePhotoEntity>>

    @Query("SELECT * FROM site_photos WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<SitePhotoEntity?>

    @Query("SELECT * FROM site_photos ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatest(): Flow<SitePhotoEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: SitePhotoEntity): Long

    @Query("DELETE FROM site_photos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        UPDATE site_photos
        SET projectName = :projectName,
            caption = :caption,
            inspectorName = :inspectorName,
            phaseTag = :phaseTag,
            phaseColorHex = :phaseColorHex,
            weatherTag = :weatherTag
        WHERE id = :id
        """
    )
    suspend fun updateMetadata(
        id: Long,
        projectName: String,
        caption: String,
        inspectorName: String,
        phaseTag: String,
        phaseColorHex: Long,
        weatherTag: String,
    )

    @Delete
    suspend fun delete(photo: SitePhotoEntity)
}

@Dao
interface CaptionPresetDao {
    @Query("SELECT * FROM caption_presets WHERE type = :type ORDER BY createdAt DESC")
    fun observeByType(type: String): Flow<List<CaptionPresetEntity>>

    @Query("SELECT * FROM caption_presets ORDER BY type ASC, createdAt DESC")
    fun observeAll(): Flow<List<CaptionPresetEntity>>

    @Query("SELECT COUNT(*) FROM caption_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: CaptionPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(presets: List<CaptionPresetEntity>)

    @Query("DELETE FROM caption_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SiteTagDao {
    @Query("SELECT * FROM site_tags ORDER BY category ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<SiteTagEntity>>

    @Query("SELECT * FROM site_tags ORDER BY category ASC, name COLLATE NOCASE ASC")
    suspend fun getAllSnapshot(): List<SiteTagEntity>

    @Query("SELECT COUNT(*) FROM site_tags")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: SiteTagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tags: List<SiteTagEntity>)

    @Query("DELETE FROM site_tags WHERE id = :id")
    suspend fun deleteById(id: Long)
}
