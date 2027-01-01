package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [SitePhotoEntity::class, CaptionPresetEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SiteStampDatabase : RoomDatabase() {
    abstract fun sitePhotoDao(): SitePhotoDao
    abstract fun captionPresetDao(): CaptionPresetDao

    companion object {
        @Volatile
        private var INSTANCE: SiteStampDatabase? = null

        fun getInstance(context: Context): SiteStampDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SiteStampDatabase::class.java,
                    "sitestamp.db",
                )
                    .addCallback(SeedPresetsCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val DEFAULT_PRESETS = listOf(
            CaptionPresetEntity(
                text = "Rebar spacing verified prior to pour",
                type = PresetType.CAPTION.name,
                phaseTag = "INSPECTION",
            ),
            CaptionPresetEntity(
                text = "Foundation formwork & grade check",
                type = PresetType.CAPTION.name,
                phaseTag = "SURVEY",
            ),
            CaptionPresetEntity(
                text = "Concrete slab pour — slump tested",
                type = PresetType.CAPTION.name,
                phaseTag = "PROGRESS",
            ),
            CaptionPresetEntity(
                text = "MEP rough-in clearance inspection",
                type = PresetType.CAPTION.name,
                phaseTag = "INSPECTION",
            ),
            CaptionPresetEntity(
                text = "Scaffold & PPE safety walkthrough",
                type = PresetType.CAPTION.name,
                phaseTag = "SAFETY",
            ),
            CaptionPresetEntity(
                text = "Material delivery staged on site",
                type = PresetType.CAPTION.name,
                phaseTag = "DELIVERY",
            ),
            CaptionPresetEntity(
                text = "Punchlist item — corrective action",
                type = PresetType.CAPTION.name,
                phaseTag = "DEFECT",
            ),
        )

        private class SeedPresetsCallback(
            private val appContext: Context,
        ) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val dao = getInstance(appContext).captionPresetDao()
                    if (dao.count() == 0) {
                        dao.insertAll(DEFAULT_PRESETS)
                    }
                }
            }
        }
    }
}
