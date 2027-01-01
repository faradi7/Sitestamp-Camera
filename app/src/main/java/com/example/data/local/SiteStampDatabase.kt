package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.TagCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [SitePhotoEntity::class, CaptionPresetEntity::class, SiteTagEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class SiteStampDatabase : RoomDatabase() {
    abstract fun sitePhotoDao(): SitePhotoDao
    abstract fun captionPresetDao(): CaptionPresetDao
    abstract fun siteTagDao(): SiteTagDao

    companion object {
        @Volatile
        private var INSTANCE: SiteStampDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE site_photos ADD COLUMN mediaType TEXT NOT NULL DEFAULT 'PHOTO'")
                db.execSQL("ALTER TABLE site_photos ADD COLUMN durationSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE site_photos ADD COLUMN weatherTag TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE site_photos ADD COLUMN phaseColorHex INTEGER NOT NULL DEFAULT 4294946848")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS site_tags (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        shortLabel TEXT NOT NULL,
                        category TEXT NOT NULL,
                        colorHex INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SiteStampDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SiteStampDatabase::class.java,
                    "sitestamp.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedPresetsCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val DEFAULT_TAGS = listOf(
            // Phase / Status tags (including Before & After)
            SiteTagEntity(name = "Inspection", shortLabel = "INSP", category = TagCategory.PHASE.name, colorHex = 0xFFFFB020),
            SiteTagEntity(name = "Progress", shortLabel = "PROG", category = TagCategory.PHASE.name, colorHex = 0xFF38BDF8),
            SiteTagEntity(name = "Before", shortLabel = "BFR", category = TagCategory.PHASE.name, colorHex = 0xFFF97316),
            SiteTagEntity(name = "After", shortLabel = "AFT", category = TagCategory.PHASE.name, colorHex = 0xFF10B981),
            SiteTagEntity(name = "Safety", shortLabel = "SAFE", category = TagCategory.PHASE.name, colorHex = 0xFF22C55E),
            SiteTagEntity(name = "Defect", shortLabel = "DFCT", category = TagCategory.PHASE.name, colorHex = 0xFFEF4444),
            SiteTagEntity(name = "Delivery", shortLabel = "DLVR", category = TagCategory.PHASE.name, colorHex = 0xFFA78BFA),
            SiteTagEntity(name = "Survey", shortLabel = "SRVY", category = TagCategory.PHASE.name, colorHex = 0xFF2DD4BF),
            // Weather / Cuaca tags
            SiteTagEntity(name = "Cerah", shortLabel = "CERAH", category = TagCategory.WEATHER.name, colorHex = 0xFFFACC15),
            SiteTagEntity(name = "Berawan", shortLabel = "BRWN", category = TagCategory.WEATHER.name, colorHex = 0xFF93C5FD),
            SiteTagEntity(name = "Mendung", shortLabel = "MNDG", category = TagCategory.WEATHER.name, colorHex = 0xFF94A3B8),
            SiteTagEntity(name = "Hujan", shortLabel = "HUJAN", category = TagCategory.WEATHER.name, colorHex = 0xFF38BDF8),
            SiteTagEntity(name = "Gerimis", shortLabel = "GRMS", category = TagCategory.WEATHER.name, colorHex = 0xFF60A5FA),
            SiteTagEntity(name = "Angin Kencang", shortLabel = "ANGIN", category = TagCategory.WEATHER.name, colorHex = 0xFF2DD4BF),
            SiteTagEntity(name = "Kabut", shortLabel = "KABUT", category = TagCategory.WEATHER.name, colorHex = 0xFFCBD5E1),
        )

        private val DEFAULT_PRESETS = listOf(
            CaptionPresetEntity(
                text = "Rebar spacing verified prior to pour",
                type = PresetType.CAPTION.name,
                phaseTag = "Inspection",
            ),
            CaptionPresetEntity(
                text = "Foundation formwork & grade check",
                type = PresetType.CAPTION.name,
                phaseTag = "Survey",
            ),
            CaptionPresetEntity(
                text = "Concrete slab pour — slump tested",
                type = PresetType.CAPTION.name,
                phaseTag = "Progress",
            ),
            CaptionPresetEntity(
                text = "Before work commencement",
                type = PresetType.CAPTION.name,
                phaseTag = "Before",
            ),
            CaptionPresetEntity(
                text = "After completion & cleanup",
                type = PresetType.CAPTION.name,
                phaseTag = "After",
            ),
            CaptionPresetEntity(
                text = "Scaffold & PPE safety walkthrough",
                type = PresetType.CAPTION.name,
                phaseTag = "Safety",
            ),
            CaptionPresetEntity(
                text = "Punchlist item — corrective action",
                type = PresetType.CAPTION.name,
                phaseTag = "Defect",
            ),
        )

        private class SeedPresetsCallback(
            private val appContext: Context,
        ) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val database = getInstance(appContext)
                    if (database.captionPresetDao().count() == 0) {
                        database.captionPresetDao().insertAll(DEFAULT_PRESETS)
                    }
                    if (database.siteTagDao().count() == 0) {
                        database.siteTagDao().insertAll(DEFAULT_TAGS)
                    }
                }
            }
        }
    }
}
