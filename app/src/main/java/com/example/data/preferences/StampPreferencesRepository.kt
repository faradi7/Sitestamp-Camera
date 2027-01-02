package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectRatioOption
import com.example.model.CoordFormat
import com.example.model.DateFormatOption
import com.example.model.FlashModeOption
import com.example.model.LogoBacking
import com.example.model.LogoPosition
import com.example.model.MeasurementUnit
import com.example.model.PhaseTag
import com.example.model.SelfTimerOption
import com.example.model.StampConfig
import com.example.model.StampFontScale
import com.example.model.StampPosition
import com.example.model.StampStyle
import com.example.model.VideoQualityOption
import com.example.model.sanitizeFilePrefix
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.stampDataStore: DataStore<Preferences> by preferencesDataStore(name = "stamp_prefs")

class StampPreferencesRepository(private val context: Context) {

    private object Keys {
        val STYLE = stringPreferencesKey("style")
        val POSITION = stringPreferencesKey("position")
        val OPACITY = floatPreferencesKey("opacity")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val COORD_FORMAT = stringPreferencesKey("coord_format")
        val UNIT = stringPreferencesKey("unit")
        val SHOW_TIMEZONE = booleanPreferencesKey("show_timezone")
        val SHOW_TIMESTAMP = booleanPreferencesKey("show_timestamp")
        val SHOW_COORDS = booleanPreferencesKey("show_coords")
        val SHOW_ADDRESS = booleanPreferencesKey("show_address")
        val SHOW_ALTITUDE = booleanPreferencesKey("show_altitude")
        val SHOW_ACCURACY = booleanPreferencesKey("show_accuracy")
        val SHOW_COMPASS_DIAL = booleanPreferencesKey("show_compass_dial")
        val SHOW_HEADING_TEXT = booleanPreferencesKey("show_heading_text")
        val SHOW_PROJECT = booleanPreferencesKey("show_project")
        val SHOW_PHASE = booleanPreferencesKey("show_phase")
        val SHOW_INSPECTOR = booleanPreferencesKey("show_inspector")
        val SHOW_CAPTION = booleanPreferencesKey("show_caption")
        val SAVE_ORIGINAL = booleanPreferencesKey("save_original")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SHOW_LEVEL = booleanPreferencesKey("show_level")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val FLASH_MODE = stringPreferencesKey("flash_mode")
        val PROJECT_NAME = stringPreferencesKey("project_name")
        val CAPTION = stringPreferencesKey("caption")
        val INSPECTOR_NAME = stringPreferencesKey("inspector_name")
        val PHASE_TAG = stringPreferencesKey("phase_tag")
        val SHOW_LOGO = booleanPreferencesKey("show_logo")
        val CUSTOM_LOGO_PATH = stringPreferencesKey("custom_logo_path")
        val LOGO_POSITION = stringPreferencesKey("logo_position")
        val LOGO_SCALE = floatPreferencesKey("logo_scale")
        val LOGO_BACKING = stringPreferencesKey("logo_backing")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather_tag")
        val PHASE_TAG_NAME = stringPreferencesKey("phase_tag_name")
        val PHASE_TAG_SHORT = stringPreferencesKey("phase_tag_short")
        val PHASE_TAG_COLOR = longPreferencesKey("phase_tag_color")
        val WEATHER_TAG_NAME = stringPreferencesKey("weather_tag_name")
        val WEATHER_TAG_COLOR = longPreferencesKey("weather_tag_color")
        val BURN_VIDEO_STAMP = booleanPreferencesKey("burn_video_stamp")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val RECORD_VIDEO_AUDIO = booleanPreferencesKey("record_video_audio")
        val SELF_TIMER = stringPreferencesKey("self_timer")
        val FILE_PREFIX = stringPreferencesKey("file_prefix")
    }

    val configFlow: Flow<StampConfig> = context.stampDataStore.data.map { prefs ->
        StampConfig(
            style = prefs[Keys.STYLE].toEnumOrDefault(StampStyle.SITE_BAR),
            position = prefs[Keys.POSITION].toEnumOrDefault(StampPosition.BOTTOM),
            backingOpacity = prefs[Keys.OPACITY] ?: 0.78f,
            fontScale = prefs[Keys.FONT_SCALE].toEnumOrDefault(StampFontScale.STANDARD),
            dateFormat = prefs[Keys.DATE_FORMAT].toEnumOrDefault(DateFormatOption.SITE_LONG),
            coordFormat = prefs[Keys.COORD_FORMAT].toEnumOrDefault(CoordFormat.DECIMAL),
            unit = prefs[Keys.UNIT].toEnumOrDefault(MeasurementUnit.METRIC),
            showTimezone = prefs[Keys.SHOW_TIMEZONE] ?: true,
            showTimestamp = prefs[Keys.SHOW_TIMESTAMP] ?: true,
            showCoordinates = prefs[Keys.SHOW_COORDS] ?: true,
            showAddress = prefs[Keys.SHOW_ADDRESS] ?: true,
            showAltitude = prefs[Keys.SHOW_ALTITUDE] ?: true,
            showAccuracy = prefs[Keys.SHOW_ACCURACY] ?: true,
            showCompassDial = prefs[Keys.SHOW_COMPASS_DIAL] ?: true,
            showHeadingText = prefs[Keys.SHOW_HEADING_TEXT] ?: true,
            showProjectName = prefs[Keys.SHOW_PROJECT] ?: true,
            showPhaseTag = prefs[Keys.SHOW_PHASE] ?: true,
            showInspector = prefs[Keys.SHOW_INSPECTOR] ?: true,
            showCaption = prefs[Keys.SHOW_CAPTION] ?: true,
            saveOriginalCopy = prefs[Keys.SAVE_ORIGINAL] ?: false,
            showGrid = prefs[Keys.SHOW_GRID] ?: true,
            showLevelGauge = prefs[Keys.SHOW_LEVEL] ?: true,
            aspectRatio = prefs[Keys.ASPECT_RATIO].toEnumOrDefault(AspectRatioOption.FOUR_THREE),
            flashMode = prefs[Keys.FLASH_MODE].toEnumOrDefault(FlashModeOption.OFF),
            projectName = prefs[Keys.PROJECT_NAME] ?: "",
            caption = prefs[Keys.CAPTION] ?: "",
            inspectorName = prefs[Keys.INSPECTOR_NAME] ?: "",
            phaseTag = prefs[Keys.PHASE_TAG].toEnumOrDefault(PhaseTag.INSPECTION),
            showLogo = prefs[Keys.SHOW_LOGO] ?: true,
            customLogoPath = prefs[Keys.CUSTOM_LOGO_PATH] ?: "",
            logoPosition = prefs[Keys.LOGO_POSITION].toEnumOrDefault(LogoPosition.TOP_LEFT),
            logoScale = prefs[Keys.LOGO_SCALE] ?: 1.0f,
            logoBacking = prefs[Keys.LOGO_BACKING].toEnumOrDefault(LogoBacking.WHITE),
            showWeatherTag = prefs[Keys.SHOW_WEATHER] ?: true,
            phaseTagName = prefs[Keys.PHASE_TAG_NAME] ?: "Inspection",
            phaseTagShort = prefs[Keys.PHASE_TAG_SHORT] ?: "INSP",
            phaseTagColorHex = prefs[Keys.PHASE_TAG_COLOR] ?: 0xFFFFB020,
            weatherTagName = prefs[Keys.WEATHER_TAG_NAME] ?: "",
            weatherTagColorHex = prefs[Keys.WEATHER_TAG_COLOR] ?: 0xFF38BDF8,
            burnVideoStamp = prefs[Keys.BURN_VIDEO_STAMP] ?: true,
            videoQuality = prefs[Keys.VIDEO_QUALITY].toEnumOrDefault(VideoQualityOption.HD),
            recordVideoAudio = prefs[Keys.RECORD_VIDEO_AUDIO] ?: true,
            selfTimer = prefs[Keys.SELF_TIMER].toEnumOrDefault(SelfTimerOption.OFF),
            filePrefix = prefs[Keys.FILE_PREFIX] ?: "SITESTAMP",
        )
    }

    suspend fun updateConfig(transform: (StampConfig) -> StampConfig) {
        context.stampDataStore.edit { prefs ->
            val current = StampConfig(
                style = prefs[Keys.STYLE].toEnumOrDefault(StampStyle.SITE_BAR),
                position = prefs[Keys.POSITION].toEnumOrDefault(StampPosition.BOTTOM),
                backingOpacity = prefs[Keys.OPACITY] ?: 0.78f,
                fontScale = prefs[Keys.FONT_SCALE].toEnumOrDefault(StampFontScale.STANDARD),
                dateFormat = prefs[Keys.DATE_FORMAT].toEnumOrDefault(DateFormatOption.SITE_LONG),
                coordFormat = prefs[Keys.COORD_FORMAT].toEnumOrDefault(CoordFormat.DECIMAL),
                unit = prefs[Keys.UNIT].toEnumOrDefault(MeasurementUnit.METRIC),
                showTimezone = prefs[Keys.SHOW_TIMEZONE] ?: true,
                showTimestamp = prefs[Keys.SHOW_TIMESTAMP] ?: true,
                showCoordinates = prefs[Keys.SHOW_COORDS] ?: true,
                showAddress = prefs[Keys.SHOW_ADDRESS] ?: true,
                showAltitude = prefs[Keys.SHOW_ALTITUDE] ?: true,
                showAccuracy = prefs[Keys.SHOW_ACCURACY] ?: true,
                showCompassDial = prefs[Keys.SHOW_COMPASS_DIAL] ?: true,
                showHeadingText = prefs[Keys.SHOW_HEADING_TEXT] ?: true,
                showProjectName = prefs[Keys.SHOW_PROJECT] ?: true,
                showPhaseTag = prefs[Keys.SHOW_PHASE] ?: true,
                showInspector = prefs[Keys.SHOW_INSPECTOR] ?: true,
                showCaption = prefs[Keys.SHOW_CAPTION] ?: true,
                saveOriginalCopy = prefs[Keys.SAVE_ORIGINAL] ?: false,
                showGrid = prefs[Keys.SHOW_GRID] ?: true,
                showLevelGauge = prefs[Keys.SHOW_LEVEL] ?: true,
                aspectRatio = prefs[Keys.ASPECT_RATIO].toEnumOrDefault(AspectRatioOption.FOUR_THREE),
                flashMode = prefs[Keys.FLASH_MODE].toEnumOrDefault(FlashModeOption.OFF),
                projectName = prefs[Keys.PROJECT_NAME] ?: "",
                caption = prefs[Keys.CAPTION] ?: "",
                inspectorName = prefs[Keys.INSPECTOR_NAME] ?: "",
                phaseTag = prefs[Keys.PHASE_TAG].toEnumOrDefault(PhaseTag.INSPECTION),
                showLogo = prefs[Keys.SHOW_LOGO] ?: true,
                customLogoPath = prefs[Keys.CUSTOM_LOGO_PATH] ?: "",
                logoPosition = prefs[Keys.LOGO_POSITION].toEnumOrDefault(LogoPosition.TOP_LEFT),
                logoScale = prefs[Keys.LOGO_SCALE] ?: 1.0f,
                logoBacking = prefs[Keys.LOGO_BACKING].toEnumOrDefault(LogoBacking.WHITE),
                showWeatherTag = prefs[Keys.SHOW_WEATHER] ?: true,
                phaseTagName = prefs[Keys.PHASE_TAG_NAME] ?: "Inspection",
                phaseTagShort = prefs[Keys.PHASE_TAG_SHORT] ?: "INSP",
                phaseTagColorHex = prefs[Keys.PHASE_TAG_COLOR] ?: 0xFFFFB020,
                weatherTagName = prefs[Keys.WEATHER_TAG_NAME] ?: "",
                weatherTagColorHex = prefs[Keys.WEATHER_TAG_COLOR] ?: 0xFF38BDF8,
                burnVideoStamp = prefs[Keys.BURN_VIDEO_STAMP] ?: true,
                videoQuality = prefs[Keys.VIDEO_QUALITY].toEnumOrDefault(VideoQualityOption.HD),
                recordVideoAudio = prefs[Keys.RECORD_VIDEO_AUDIO] ?: true,
                selfTimer = prefs[Keys.SELF_TIMER].toEnumOrDefault(SelfTimerOption.OFF),
                filePrefix = prefs[Keys.FILE_PREFIX] ?: "SITESTAMP",
            )
            val next = transform(current)
            prefs[Keys.STYLE] = next.style.name
            prefs[Keys.POSITION] = next.position.name
            prefs[Keys.OPACITY] = next.backingOpacity.coerceIn(0f, 0.95f)
            prefs[Keys.FONT_SCALE] = next.fontScale.name
            prefs[Keys.DATE_FORMAT] = next.dateFormat.name
            prefs[Keys.COORD_FORMAT] = next.coordFormat.name
            prefs[Keys.UNIT] = next.unit.name
            prefs[Keys.SHOW_TIMEZONE] = next.showTimezone
            prefs[Keys.SHOW_TIMESTAMP] = next.showTimestamp
            prefs[Keys.SHOW_COORDS] = next.showCoordinates
            prefs[Keys.SHOW_ADDRESS] = next.showAddress
            prefs[Keys.SHOW_ALTITUDE] = next.showAltitude
            prefs[Keys.SHOW_ACCURACY] = next.showAccuracy
            prefs[Keys.SHOW_COMPASS_DIAL] = next.showCompassDial
            prefs[Keys.SHOW_HEADING_TEXT] = next.showHeadingText
            prefs[Keys.SHOW_PROJECT] = next.showProjectName
            prefs[Keys.SHOW_PHASE] = next.showPhaseTag
            prefs[Keys.SHOW_INSPECTOR] = next.showInspector
            prefs[Keys.SHOW_CAPTION] = next.showCaption
            prefs[Keys.SAVE_ORIGINAL] = next.saveOriginalCopy
            prefs[Keys.SHOW_GRID] = next.showGrid
            prefs[Keys.SHOW_LEVEL] = next.showLevelGauge
            prefs[Keys.ASPECT_RATIO] = next.aspectRatio.name
            prefs[Keys.FLASH_MODE] = next.flashMode.name
            prefs[Keys.PROJECT_NAME] = next.projectName
            prefs[Keys.CAPTION] = next.caption
            prefs[Keys.INSPECTOR_NAME] = next.inspectorName
            prefs[Keys.PHASE_TAG] = next.phaseTag.name
            prefs[Keys.SHOW_LOGO] = next.showLogo
            prefs[Keys.CUSTOM_LOGO_PATH] = next.customLogoPath
            prefs[Keys.LOGO_POSITION] = next.logoPosition.name
            prefs[Keys.LOGO_SCALE] = next.logoScale.coerceIn(0.6f, 1.6f)
            prefs[Keys.LOGO_BACKING] = next.logoBacking.name
            prefs[Keys.SHOW_WEATHER] = next.showWeatherTag
            prefs[Keys.PHASE_TAG_NAME] = next.phaseTagName
            prefs[Keys.PHASE_TAG_SHORT] = next.phaseTagShort
            prefs[Keys.PHASE_TAG_COLOR] = next.phaseTagColorHex
            prefs[Keys.WEATHER_TAG_NAME] = next.weatherTagName
            prefs[Keys.WEATHER_TAG_COLOR] = next.weatherTagColorHex
            prefs[Keys.BURN_VIDEO_STAMP] = next.burnVideoStamp
            prefs[Keys.VIDEO_QUALITY] = next.videoQuality.name
            prefs[Keys.RECORD_VIDEO_AUDIO] = next.recordVideoAudio
            prefs[Keys.SELF_TIMER] = next.selfTimer.name
            prefs[Keys.FILE_PREFIX] = sanitizeFilePrefix(next.filePrefix)
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this == null) return default
        return runCatching { enumValueOf<T>(this) }.getOrDefault(default)
    }
}
