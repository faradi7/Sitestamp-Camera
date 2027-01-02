package com.example.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class StampStyle(val label: String, val subtitle: String) {
    SITE_BAR("Site Bar", "Full-width amber rail & compass"),
    BLUEPRINT("Blueprint", "Compact grid telemetry badge"),
    MINIMAL("Minimal", "Clean floating typography"),
}

enum class StampPosition(val label: String) {
    BOTTOM("Bottom"),
    TOP("Top"),
}

enum class LogoPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    STAMP_HEADER("In Stamp"),
}

enum class LogoBacking(val label: String) {
    WHITE("White"),
    DARK("Dark"),
    TRANSPARENT("None"),
}

enum class CoordFormat(val label: String) {
    DECIMAL("Decimal"),
    DMS("DMS"),
    COMPACT("Compact"),
}

enum class DateFormatOption(val label: String, val pattern: String) {
    ISO("ISO 24h", "yyyy-MM-dd HH:mm:ss"),
    SITE_LONG("Site Long", "dd MMM yyyy • hh:mm:ss a"),
    US_SLASH("MM/DD/YY", "MM/dd/yyyy HH:mm:ss"),
    DAY_TIME("Day & Date", "EEE, MMM d yyyy HH:mm"),
}

enum class MeasurementUnit(val label: String) {
    METRIC("Metric (m)"),
    IMPERIAL("Imperial (ft)"),
}

enum class StampFontScale(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.88f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.18f),
}

enum class AspectRatioOption(val label: String, val ratio: Float) {
    FOUR_THREE("4:3", 3f / 4f),
    SIXTEEN_NINE("16:9", 9f / 16f),
    ONE_ONE("1:1", 1f),
    FULL("Full", 0f),
}

enum class CaptureMode(val label: String) {
    PHOTO("PHOTO"),
    VIDEO("VIDEO"),
}

enum class TagCategory(val label: String) {
    PHASE("Status / Phase"),
    WEATHER("Cuaca"),
}

enum class FlashModeOption(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
}

enum class VideoQualityOption(val label: String, val shortLabel: String) {
    SD("SD 480p", "480p"),
    HD("HD 720p", "720p"),
    FHD("FHD 1080p", "1080p"),
}

enum class SelfTimerOption(val label: String, val seconds: Int) {
    OFF("Off", 0),
    THREE("3s", 3),
    FIVE("5s", 5),
}

enum class PhaseTag(val label: String, val shortLabel: String, val colorHex: Long) {
    NONE("None", "NONE", 0xFF64748B),
    INSPECTION("Inspection", "INSP", 0xFFFFB020),
    PROGRESS("Progress", "PROG", 0xFF38BDF8),
    SAFETY("Safety", "SAFE", 0xFF10B981),
    DEFECT("Defect", "DFCT", 0xFFEF4444),
    DELIVERY("Delivery", "DLVR", 0xFFA78BFA),
    SURVEY("Survey", "SRVY", 0xFF2DD4BF);

    val color: Color get() = Color(colorHex)
}

enum class LocationStatus {
    NO_PERMISSION,
    SEARCHING,
    LOCKED,
    UNAVAILABLE,
}

data class LocationFix(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val addressLine: String = "",
    val timestampMillis: Long = 0L,
    val status: LocationStatus = LocationStatus.SEARCHING,
)

data class CompassReading(
    val azimuthDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val isAvailable: Boolean = false,
) {
    val normalizedAzimuth: Int
        get() = ((azimuthDegrees % 360f) + 360f).toInt() % 360

    val cardinalDirection: String
        get() = formatCardinal(azimuthDegrees)
}

data class TelemetryState(
    val epochMillis: Long = System.currentTimeMillis(),
    val location: LocationFix = LocationFix(),
    val compass: CompassReading = CompassReading(),
)

data class StampConfig(
    val style: StampStyle = StampStyle.SITE_BAR,
    val position: StampPosition = StampPosition.BOTTOM,
    val backingOpacity: Float = 0.78f,
    val fontScale: StampFontScale = StampFontScale.STANDARD,
    val dateFormat: DateFormatOption = DateFormatOption.SITE_LONG,
    val coordFormat: CoordFormat = CoordFormat.DECIMAL,
    val unit: MeasurementUnit = MeasurementUnit.METRIC,
    val showTimezone: Boolean = true,
    val showTimestamp: Boolean = true,
    val showCoordinates: Boolean = true,
    val showAddress: Boolean = true,
    val showAltitude: Boolean = true,
    val showAccuracy: Boolean = true,
    val showCompassDial: Boolean = true,
    val showHeadingText: Boolean = true,
    val showProjectName: Boolean = true,
    val showPhaseTag: Boolean = true,
    val showInspector: Boolean = true,
    val showCaption: Boolean = true,
    val saveOriginalCopy: Boolean = false,
    val showGrid: Boolean = true,
    val showLevelGauge: Boolean = true,
    val aspectRatio: AspectRatioOption = AspectRatioOption.FOUR_THREE,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val projectName: String = "",
    val caption: String = "",
    val inspectorName: String = "",
    val phaseTag: PhaseTag = PhaseTag.INSPECTION,
    val showLogo: Boolean = true,
    val customLogoPath: String = "",
    val logoPosition: LogoPosition = LogoPosition.TOP_LEFT,
    val logoScale: Float = 1.0f,
    val logoBacking: LogoBacking = LogoBacking.WHITE,
    val showWeatherTag: Boolean = true,
    val phaseTagName: String = "Inspection",
    val phaseTagShort: String = "INSP",
    val phaseTagColorHex: Long = 0xFFFFB020,
    val weatherTagName: String = "",
    val weatherTagColorHex: Long = 0xFF38BDF8,
    val burnVideoStamp: Boolean = true,
    val videoQuality: VideoQualityOption = VideoQualityOption.HD,
    val recordVideoAudio: Boolean = true,
    val selfTimer: SelfTimerOption = SelfTimerOption.OFF,
    val filePrefix: String = "SITESTAMP",
)

data class CapturedStampInfo(
    val uriString: String,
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
    val phaseTag: PhaseTag,
    val stampStyle: StampStyle,
)

fun formatCardinal(degrees: Float): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val norm = ((degrees % 360f) + 360f) % 360f
    val idx = ((norm + 22.5f) / 45f).toInt() % 8
    return dirs[idx]
}

fun formatBearing(azimuth: Float): String {
    val norm = ((azimuth % 360f) + 360f).roundToInt() % 360
    return String.format(Locale.US, "%03d° %s", norm, formatCardinal(azimuth))
}

fun formatTimestamp(millis: Long, option: DateFormatOption, includeTimezone: Boolean): String {
    val sdf = SimpleDateFormat(option.pattern, Locale.getDefault())
    val base = sdf.format(Date(millis))
    if (!includeTimezone) return base
    val tz = TimeZone.getDefault()
    val offsetMs = tz.getOffset(millis)
    val totalMin = offsetMs / 60_000
    val sign = if (totalMin >= 0) "+" else "-"
    val hours = abs(totalMin) / 60
    val mins = abs(totalMin) % 60
    val tzStr = if (mins == 0) {
        String.format(Locale.US, "UTC%s%d", sign, hours)
    } else {
        String.format(Locale.US, "UTC%s%d:%02d", sign, hours, mins)
    }
    return "$base $tzStr"
}

fun formatCoordinates(lat: Double, lon: Double, format: CoordFormat): String {
    return when (format) {
        CoordFormat.DECIMAL -> {
            String.format(Locale.US, "%.6f, %.6f", lat, lon)
        }
        CoordFormat.COMPACT -> {
            val latDir = if (lat >= 0) "N" else "S"
            val lonDir = if (lon >= 0) "E" else "W"
            String.format(Locale.US, "%.5f°%s  %.5f°%s", abs(lat), latDir, abs(lon), lonDir)
        }
        CoordFormat.DMS -> {
            "${toDms(lat, true)}  ${toDms(lon, false)}"
        }
    }
}

private fun toDms(value: Double, isLat: Boolean): String {
    val dir = if (isLat) {
        if (value >= 0) "N" else "S"
    } else {
        if (value >= 0) "E" else "W"
    }
    val absVal = abs(value)
    val deg = floor(absVal).toInt()
    val minFloat = (absVal - deg) * 60.0
    val min = floor(minFloat).toInt()
    val sec = (minFloat - min) * 60.0
    return String.format(Locale.US, "%d°%02d'%04.1f\"%s", deg, min, sec, dir)
}

fun formatAltitude(meters: Double, unit: MeasurementUnit): String {
    return when (unit) {
        MeasurementUnit.METRIC -> String.format(Locale.US, "%.1fm", meters)
        MeasurementUnit.IMPERIAL -> String.format(Locale.US, "%.0fft", meters * 3.28084)
    }
}

fun formatAccuracy(meters: Float, unit: MeasurementUnit): String {
    return when (unit) {
        MeasurementUnit.METRIC -> String.format(Locale.US, "±%.1fm", meters)
        MeasurementUnit.IMPERIAL -> String.format(Locale.US, "±%.0fft", meters * 3.28084f)
    }
}

fun buildMapGeoUri(lat: Double, lon: Double, label: String): String {
    val encoded = android.net.Uri.encode(label.ifBlank { "Site Photo" })
    return String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)", lat, lon, lat, lon, encoded)
}

fun sanitizeFilePrefix(raw: String): String {
    val cleaned = raw.trim()
        .uppercase(Locale.US)
        .replace(Regex("[^A-Z0-9_-]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_', '-')
        .take(24)
    return cleaned.ifBlank { "SITESTAMP" }
}
