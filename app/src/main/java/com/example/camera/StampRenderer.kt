package com.example.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.LocationStatus
import com.example.model.LogoBacking
import com.example.model.LogoPosition
import com.example.model.PhaseTag
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampStyle
import com.example.model.TelemetryState
import com.example.model.formatAccuracy
import com.example.model.formatAltitude
import com.example.model.formatBearing
import com.example.model.formatCoordinates
import com.example.model.formatTimestamp
import com.example.model.sanitizeFilePrefix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class SavedPhotoResult(
    val uri: Uri,
    val displayName: String,
    val widthPx: Int,
    val heightPx: Int,
)

class StampRenderer(private val context: Context) {

    private val monoTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }
    private val displayTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
    }
    private val bodyTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
    }

    private val cacheLock = Any()
    private var cachedLogoPath: String? = null
    private var cachedLogoBitmap: Bitmap? = null

    private var cachedOverlayBitmap: Bitmap? = null
    private var cachedOverlayKey: String? = null
    private val overlayBlitPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun drawVideoFrameOverlay(
        targetCanvas: Canvas,
        bufferWidth: Int,
        bufferHeight: Int,
        cropRect: Rect,
        rotationDegrees: Int,
        isMirroring: Boolean,
        config: StampConfig,
        telemetry: TelemetryState,
        timestampMillis: Long,
    ) {
        targetCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        if (bufferWidth <= 0 || bufferHeight <= 0) return

        val safeCrop = if (cropRect.width() > 0 && cropRect.height() > 0) {
            Rect(
                cropRect.left.coerceIn(0, bufferWidth),
                cropRect.top.coerceIn(0, bufferHeight),
                cropRect.right.coerceIn(0, bufferWidth),
                cropRect.bottom.coerceIn(0, bufferHeight),
            )
        } else {
            Rect(0, 0, bufferWidth, bufferHeight)
        }
        if (safeCrop.width() <= 0 || safeCrop.height() <= 0) return

        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        val swapDims = normalizedRot == 90 || normalizedRot == 270
        val uprightW = if (swapDims) safeCrop.height() else safeCrop.width()
        val uprightH = if (swapDims) safeCrop.width() else safeCrop.height()
        if (uprightW < 32 || uprightH < 32) return

        val secTick = timestampMillis / 1000L
        val azInt = if (telemetry.compass.isAvailable) {
            ((telemetry.compass.azimuthDegrees % 360f) + 360f).roundToInt() % 360
        } else -1
        val loc = telemetry.location
        val key = buildString {
            append(uprightW).append('x').append(uprightH).append('|')
            append(secTick).append('|')
            append(azInt).append('|')
            append(loc.status.ordinal).append('|')
            append(String.format(Locale.US, "%.6f,%.6f", loc.latitude, loc.longitude)).append('|')
            append(loc.altitudeMeters?.roundToInt() ?: "n").append('|')
            append(loc.accuracyMeters?.roundToInt() ?: "n").append('|')
            append(loc.addressLine).append('|')
            append(config.style.ordinal).append('|')
            append(config.position.ordinal).append('|')
            append((config.backingOpacity * 100).roundToInt()).append('|')
            append(config.fontScale.ordinal).append('|')
            append(config.dateFormat.ordinal).append('|')
            append(config.coordFormat.ordinal).append('|')
            append(config.unit.ordinal).append('|')
            append(config.showTimezone).append(config.showTimestamp).append(config.showCoordinates)
            append(config.showAddress).append(config.showAltitude).append(config.showAccuracy)
            append(config.showCompassDial).append(config.showHeadingText).append(config.showProjectName)
            append(config.showPhaseTag).append(config.showWeatherTag).append(config.showCaption)
            append(config.showInspector).append(config.showLogo).append('|')
            append(config.projectName).append('|')
            append(config.caption).append('|')
            append(config.inspectorName).append('|')
            append(config.phaseTagName).append('|').append(config.phaseTagShort).append('|').append(config.phaseTagColorHex).append('|')
            append(config.weatherTagName).append('|').append(config.weatherTagColorHex).append('|')
            append(config.customLogoPath).append('|').append(config.logoPosition.ordinal).append('|')
            append((config.logoScale * 100).roundToInt()).append('|').append(config.logoBacking.ordinal)
        }

        synchronized(cacheLock) {
            var overlayBmp = cachedOverlayBitmap
            if (overlayBmp == null || overlayBmp.isRecycled || overlayBmp.width != uprightW || overlayBmp.height != uprightH) {
                overlayBmp?.recycle()
                overlayBmp = Bitmap.createBitmap(uprightW, uprightH, Bitmap.Config.ARGB_8888)
                cachedOverlayBitmap = overlayBmp
                cachedOverlayKey = null
            }

            if (cachedOverlayKey != key) {
                val bmpCanvas = Canvas(overlayBmp)
                bmpCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                drawStampOverlay(bmpCanvas, uprightW, uprightH, config, telemetry, timestampMillis)
                cachedOverlayKey = key
            }

            targetCanvas.save()
            targetCanvas.translate(safeCrop.exactCenterX(), safeCrop.exactCenterY())
            if (normalizedRot != 0) {
                targetCanvas.rotate(-normalizedRot.toFloat())
            }
            if (isMirroring) {
                targetCanvas.scale(-1f, 1f)
            }
            targetCanvas.translate(-uprightW / 2f, -uprightH / 2f)
            targetCanvas.drawBitmap(overlayBmp, 0f, 0f, overlayBlitPaint)
            targetCanvas.restore()
        }
    }

    fun releaseOverlayCache() {
        synchronized(cacheLock) {
            cachedOverlayBitmap?.recycle()
            cachedOverlayBitmap = null
            cachedOverlayKey = null
        }
    }

    suspend fun renderAndSave(
        source: Bitmap,
        config: StampConfig,
        telemetry: TelemetryState,
        timestampMillis: Long,
        mirrorHorizontally: Boolean = false,
        rotationDegrees: Int = 0,
    ): SavedPhotoResult = withContext(Dispatchers.Default) {
        val oriented = orientAndCrop(source, rotationDegrees, mirrorHorizontally, config.aspectRatio.ratio)

        if (config.saveOriginalCopy) {
            saveBitmapToMediaStore(
                bitmap = oriented,
                suffix = "ORIG",
                timestampMillis = timestampMillis,
                filePrefix = config.filePrefix,
            )
        }

        val stamped = oriented.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(stamped)
        drawStampOverlay(canvas, stamped.width, stamped.height, config, telemetry, timestampMillis)

        if (oriented !== source) {
            oriented.recycle()
        }

        saveBitmapToMediaStore(
            bitmap = stamped,
            suffix = "STAMP",
            timestampMillis = timestampMillis,
            filePrefix = config.filePrefix,
        ).also {
            stamped.recycle()
        }
    }

    fun decodeWithExif(uri: Uri, maxDimension: Int = 2400): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        val largest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (largest / sampleSize > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return decoded
        }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun orientAndCrop(
        src: Bitmap,
        rotationDegrees: Int,
        mirror: Boolean,
        targetAspect: Float,
    ): Bitmap {
        val matrix = Matrix()
        if (rotationDegrees != 0) matrix.postRotate(rotationDegrees.toFloat())
        if (mirror) matrix.postScale(-1f, 1f)

        val rotated = if (rotationDegrees != 0 || mirror) {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        } else {
            src
        }

        if (targetAspect <= 0f) {
            return rotated
        }
        val w = rotated.width
        val h = rotated.height
        val currentAspect = w.toFloat() / h.toFloat()
        // Only crop if aspect ratio differs meaningfully (> 5%)
        val desired = if (w > h) 1f / targetAspect else targetAspect
        if (kotlin.math.abs(currentAspect - desired) < 0.05f) {
            return rotated
        }
        val cropW: Int
        val cropH: Int
        if (currentAspect > desired) {
            cropH = h
            cropW = (h * desired).roundToInt().coerceIn(1, w)
        } else {
            cropW = w
            cropH = (w / desired).roundToInt().coerceIn(1, h)
        }
        val startX = (w - cropW) / 2
        val startY = (h - cropH) / 2
        val cropped = Bitmap.createBitmap(rotated, startX, startY, cropW, cropH)
        if (rotated !== src && rotated !== cropped) rotated.recycle()
        return cropped
    }

    private fun drawStampOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        config: StampConfig,
        telemetry: TelemetryState,
        timestampMillis: Long,
    ) {
        val unit = min(width, height) / 1000f * config.fontScale.multiplier
        val pad = min(width, height) * 0.032f
        val innerPad = min(width, height) * 0.026f

        val lines = buildStampDataLines(config, telemetry, timestampMillis)
        val hasAnyContent = lines.timestamp != null || lines.coords != null ||
            lines.address != null || lines.metaRow != null ||
            lines.project != null || lines.caption != null || lines.showDial

        val logoBitmap = if (config.showLogo) loadLogoBitmap(config.customLogoPath) else null

        val stampRect = if (hasAnyContent) {
            when (config.style) {
                StampStyle.SITE_BAR -> drawSiteBar(
                    canvas, width, height, pad, innerPad, unit, config, telemetry, lines
                )
                StampStyle.BLUEPRINT -> drawBlueprintCard(
                    canvas, width, height, pad, innerPad, unit, config, telemetry, lines
                )
                StampStyle.MINIMAL -> drawMinimalOverlay(
                    canvas, width, height, pad, unit, config, telemetry, lines
                )
            }
        } else null

        if (logoBitmap != null && !logoBitmap.isRecycled) {
            drawLogoBadgeCanvas(
                canvas = canvas,
                bitmap = logoBitmap,
                width = width,
                height = height,
                pad = pad,
                unit = unit,
                config = config,
                stampRect = stampRect,
            )
        }
    }

    private fun loadLogoBitmap(customPath: String): Bitmap? {
        synchronized(cacheLock) {
            val existing = cachedLogoBitmap
            if (cachedLogoPath == customPath && existing != null && !existing.isRecycled) {
                return existing
            }
            val decoded = if (customPath.isNotBlank()) {
                val file = File(customPath)
                if (file.exists()) {
                    runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                } else null
            } else {
                null
            } ?: runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.logo_plne_default)
            }.getOrNull()

            if (existing != null && existing !== decoded && !existing.isRecycled) {
                existing.recycle()
            }
            cachedLogoPath = customPath
            cachedLogoBitmap = decoded
            return decoded
        }
    }

    private fun drawLogoBadgeCanvas(
        canvas: Canvas,
        bitmap: Bitmap,
        width: Int,
        height: Int,
        pad: Float,
        unit: Float,
        config: StampConfig,
        stampRect: RectF?,
    ) {
        val baseH = min(width, height) * 0.068f
        val targetH = (baseH * config.logoScale.coerceIn(0.6f, 1.6f)).coerceAtLeast(24f)
        val aspect = if (bitmap.height > 0) bitmap.width.toFloat() / bitmap.height.toFloat() else 2.5f
        val maxW = width * 0.44f
        val drawW = (targetH * aspect).coerceAtMost(maxW)
        val drawH = drawW / aspect

        val padH = if (config.logoBacking == LogoBacking.TRANSPARENT) 0f else 14f * unit
        val padV = if (config.logoBacking == LogoBacking.TRANSPARENT) 0f else 8f * unit
        val badgeW = drawW + padH * 2f
        val badgeH = drawH + padV * 2f

        val atTop = config.position == StampPosition.BOTTOM
        val left = when (config.logoPosition) {
            LogoPosition.TOP_RIGHT -> width - pad - badgeW
            LogoPosition.TOP_LEFT -> pad
            LogoPosition.STAMP_HEADER -> stampRect?.left ?: pad
        }
        val gap = 12f * unit
        val top = when {
            config.logoPosition == LogoPosition.STAMP_HEADER && stampRect != null -> {
                if (config.position == StampPosition.BOTTOM) {
                    (stampRect.top - gap - badgeH).coerceAtLeast(pad)
                } else {
                    (stampRect.bottom + gap).coerceAtMost(height - pad - badgeH)
                }
            }
            atTop -> pad
            else -> height - pad - badgeH
        }

        val badgeRect = RectF(left, top, left + badgeW, top + badgeH)
        val corner = 12f * unit

        val bgColor = when (config.logoBacking) {
            LogoBacking.WHITE -> Color.argb(232, 255, 255, 255)
            LogoBacking.DARK -> Color.argb(200, 12, 15, 20)
            LogoBacking.TRANSPARENT -> Color.TRANSPARENT
        }
        if (bgColor != Color.TRANSPARENT) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
            canvas.drawRoundRect(badgeRect, corner, corner, bgPaint)
        }

        val dstRect = RectF(left + padH, top + padV, left + padH + drawW, top + padV + drawH)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, null, dstRect, imgPaint)
    }

    private data class TagBadgeData(
        val shortLabel: String,
        val colorHex: Long,
    )

    private data class StampLines(
        val phaseBadge: TagBadgeData?,
        val weatherBadge: TagBadgeData?,
        val project: String?,
        val timestamp: String?,
        val coords: String?,
        val metaRow: String?,
        val address: String?,
        val caption: String?,
        val inspector: String?,
        val showDial: Boolean,
        val azimuth: Float,
        val bearingText: String?,
    )

    private fun buildStampDataLines(
        config: StampConfig,
        telemetry: TelemetryState,
        timestampMillis: Long,
    ): StampLines {
        val loc = telemetry.location
        val hasLock = loc.status == LocationStatus.LOCKED
        val phase = if (config.showPhaseTag && config.phaseTagName.isNotBlank()) {
            TagBadgeData(
                shortLabel = config.phaseTagShort.ifBlank { config.phaseTagName.take(5).uppercase(Locale.getDefault()) },
                colorHex = config.phaseTagColorHex,
            )
        } else null
        val weather = if (config.showWeatherTag && config.weatherTagName.isNotBlank()) {
            TagBadgeData(
                shortLabel = config.weatherTagName.uppercase(Locale.getDefault()),
                colorHex = config.weatherTagColorHex,
            )
        } else null
        val project = if (config.showProjectName && config.projectName.isNotBlank()) config.projectName.trim() else null
        val ts = if (config.showTimestamp) {
            formatTimestamp(timestampMillis, config.dateFormat, config.showTimezone)
        } else null
        val coords = if (config.showCoordinates && hasLock) {
            formatCoordinates(loc.latitude, loc.longitude, config.coordFormat)
        } else if (config.showCoordinates) {
            when (loc.status) {
                LocationStatus.NO_PERMISSION -> "GPS: PERMISSION OFF"
                LocationStatus.UNAVAILABLE -> "GPS: NO FIX"
                else -> "GPS: ACQUIRING..."
            }
        } else null

        val metaParts = mutableListOf<String>()
        if (config.showAltitude && hasLock && loc.altitudeMeters != null) {
            metaParts.add("ALT ${formatAltitude(loc.altitudeMeters, config.unit)}")
        }
        if (config.showAccuracy && hasLock && loc.accuracyMeters != null) {
            metaParts.add("ACC ${formatAccuracy(loc.accuracyMeters, config.unit)}")
        }
        val bearingText = if (config.showHeadingText && telemetry.compass.isAvailable) {
            formatBearing(telemetry.compass.azimuthDegrees)
        } else null
        if (bearingText != null) {
            metaParts.add("BRG $bearingText")
        }

        val addr = if (config.showAddress && hasLock && loc.addressLine.isNotBlank()) {
            loc.addressLine.trim()
        } else null
        val caption = if (config.showCaption && config.caption.isNotBlank()) config.caption.trim() else null
        val inspector = if (config.showInspector && config.inspectorName.isNotBlank()) {
            "BY ${config.inspectorName.trim()}"
        } else null

        return StampLines(
            phaseBadge = phase,
            weatherBadge = weather,
            project = project,
            timestamp = ts,
            coords = coords,
            metaRow = metaParts.takeIf { it.isNotEmpty() }?.joinToString("  •  "),
            address = addr,
            caption = caption,
            inspector = inspector,
            showDial = config.showCompassDial && telemetry.compass.isAvailable,
            azimuth = telemetry.compass.azimuthDegrees,
            bearingText = bearingText,
        )
    }

    private fun drawSiteBar(
        canvas: Canvas,
        width: Int,
        height: Int,
        pad: Float,
        innerPad: Float,
        unit: Float,
        config: StampConfig,
        telemetry: TelemetryState,
        lines: StampLines,
    ): RectF {
        val barMargin = pad
        val barWidth = width - barMargin * 2f
        val accentWidth = (9f * unit).coerceAtLeast(4f)
        val dialSize = if (lines.showDial) 118f * unit else 0f
        val dialReserve = if (lines.showDial) dialSize + innerPad * 0.9f else 0f
        val textStart = barMargin + accentWidth + innerPad
        val textWidth = (barWidth - accentWidth - innerPad * 2f - dialReserve).toInt().coerceAtLeast(100)

        val blocks = buildMeasuredBlocks(lines, textWidth, unit, boldColor = Color.WHITE)
        val contentHeight = blocks.sumOf { it.height + it.gapAfter.toDouble() }.toFloat()
        val barHeight = maxOf(contentHeight + innerPad * 1.8f, if (lines.showDial) dialSize + innerPad * 1.8f else 0f)
        val top = if (config.position == StampPosition.BOTTOM) {
            height - barMargin - barHeight
        } else {
            barMargin
        }
        val barRect = RectF(barMargin, top, width - barMargin, top + barHeight)
        val radius = 14f * unit

        val bgAlpha = (config.backingOpacity * 255).roundToInt().coerceIn(0, 245)
        if (bgAlpha > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(bgAlpha, 12, 15, 20)
            }
            canvas.drawRoundRect(barRect, radius, radius, bgPaint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * unit
                color = Color.argb((bgAlpha * 0.55f).roundToInt(), 255, 255, 255)
            }
            canvas.drawRoundRect(barRect, radius, radius, strokePaint)
        }

        // Left amber/phase accent stripe
        val accentColor = lines.phaseBadge?.let {
            Color.argb(255, ((it.colorHex shr 16) and 0xFF).toInt(), ((it.colorHex shr 8) and 0xFF).toInt(), (it.colorHex and 0xFF).toInt())
        } ?: Color.rgb(255, 176, 32)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val accentPath = Path().apply {
            addRoundRect(
                RectF(barRect.left, barRect.top, barRect.left + accentWidth, barRect.bottom),
                floatArrayOf(radius, radius, 0f, 0f, 0f, 0f, radius, radius),
                Path.Direction.CW,
            )
        }
        canvas.drawPath(accentPath, accentPaint)

        // Draw text blocks vertically centered
        var y = barRect.top + (barHeight - contentHeight) / 2f
        for (block in blocks) {
            block.draw(canvas, textStart, y)
            y += block.height + block.gapAfter
        }

        // Draw compass dial on right side
        if (lines.showDial) {
            val cx = barRect.right - innerPad - dialSize / 2f
            val cy = barRect.top + barHeight / 2f
            drawCompassDialCanvas(
                canvas = canvas,
                cx = cx,
                cy = cy,
                radius = dialSize / 2f,
                azimuthDegrees = telemetry.compass.azimuthDegrees,
                unit = unit,
            )
        }
        return barRect
    }

    private fun drawBlueprintCard(
        canvas: Canvas,
        width: Int,
        height: Int,
        pad: Float,
        innerPad: Float,
        unit: Float,
        config: StampConfig,
        telemetry: TelemetryState,
        lines: StampLines,
    ): RectF {
        val cardWidth = (width * 0.72f).coerceAtMost(width - pad * 2f)
        val textWidth = (cardWidth - innerPad * 2f).toInt().coerceAtLeast(100)
        val dialSize = if (lines.showDial) 92f * unit else 0f

        val kvPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            textSize = 23f * unit
            color = Color.WHITE
            setShadowLayer(2f * unit, 0f, 1f * unit, Color.argb(140, 0, 0, 0))
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            textSize = 18f * unit
            color = Color.rgb(255, 176, 32)
            letterSpacing = 0.08f
        }
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTypeface
            textSize = 29f * unit
            color = Color.WHITE
        }

        val rows = mutableListOf<Pair<String, String>>()
        lines.timestamp?.let { rows.add("TIME" to it) }
        lines.coords?.let { rows.add("GPS " to it) }
        lines.metaRow?.let { rows.add("TELE" to it) }
        lines.address?.let { rows.add("ADDR" to it) }
        lines.caption?.let { rows.add("NOTE" to it) }
        lines.inspector?.let { rows.add("CREW" to it) }

        val labelColW = 74f * unit
        val valueW = (textWidth - labelColW - if (lines.showDial) dialSize + innerPad * 0.6f else 0f)
            .toInt().coerceAtLeast(80)

        val rowLayouts = rows.map { (k, v) ->
            val layout = StaticLayout.Builder.obtain(v, 0, v.length, kvPaint, valueW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f * unit, 1.05f)
                .build()
            k to layout
        }

        val hasHeader = lines.project != null || lines.phaseBadge != null || lines.weatherBadge != null
        val headerHeight = if (hasHeader) 42f * unit else 0f
        val rowsHeight = rowLayouts.sumOf { (it.second.height + 8f * unit).toDouble() }.toFloat()
        val cardHeight = maxOf(
            headerHeight + rowsHeight + innerPad * 1.9f,
            if (lines.showDial) headerHeight + dialSize + innerPad * 2f else 0f,
        )

        val top = if (config.position == StampPosition.BOTTOM) {
            height - pad - cardHeight
        } else {
            pad
        }
        val cardRect = RectF(pad, top, pad + cardWidth, top + cardHeight)

        val bgAlpha = (config.backingOpacity * 255).roundToInt().coerceIn(0, 245)
        if (bgAlpha > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(bgAlpha, 10, 14, 20)
            }
            canvas.drawRect(cardRect, bgPaint)
        }

        // Crisp blueprint hairline border + amber corner ticks
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * unit
            color = Color.argb(190, 255, 176, 32)
        }
        canvas.drawRect(cardRect, borderPaint)

        val tickLen = 20f * unit
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 4.5f * unit
            color = Color.rgb(255, 176, 32)
        }
        canvas.drawLine(cardRect.left, cardRect.top, cardRect.left + tickLen, cardRect.top, tickPaint)
        canvas.drawLine(cardRect.left, cardRect.top, cardRect.left, cardRect.top + tickLen, tickPaint)
        canvas.drawLine(cardRect.right - tickLen, cardRect.bottom, cardRect.right, cardRect.bottom, tickPaint)
        canvas.drawLine(cardRect.right, cardRect.bottom - tickLen, cardRect.right, cardRect.bottom, tickPaint)

        var y = cardRect.top + innerPad * 0.85f
        if (hasHeader) {
            var hx = cardRect.left + innerPad
            lines.phaseBadge?.let { tag ->
                val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = monoTypeface
                    textSize = 18f * unit
                    color = Color.rgb(17, 19, 23)
                }
                val tagText = tag.shortLabel
                val tw = tagPaint.measureText(tagText)
                val badgeRect = RectF(hx, y, hx + tw + 18f * unit, y + 28f * unit)
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(
                        ((tag.colorHex shr 16) and 0xFF).toInt(),
                        ((tag.colorHex shr 8) and 0xFF).toInt(),
                        (tag.colorHex and 0xFF).toInt(),
                    )
                }
                canvas.drawRect(badgeRect, badgePaint)
                canvas.drawText(tagText, badgeRect.left + 9f * unit, badgeRect.top + 20f * unit, tagPaint)
                hx = badgeRect.right + 10f * unit
            }
            lines.weatherBadge?.let { wTag ->
                val wPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = monoTypeface
                    textSize = 16f * unit
                    color = Color.rgb(
                        ((wTag.colorHex shr 16) and 0xFF).toInt(),
                        ((wTag.colorHex shr 8) and 0xFF).toInt(),
                        (wTag.colorHex and 0xFF).toInt(),
                    )
                }
                val wText = wTag.shortLabel
                val tw = wPaint.measureText(wText)
                val badgeRect = RectF(hx, y + 1f * unit, hx + tw + 16f * unit, y + 27f * unit)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(
                        52,
                        ((wTag.colorHex shr 16) and 0xFF).toInt(),
                        ((wTag.colorHex shr 8) and 0xFF).toInt(),
                        (wTag.colorHex and 0xFF).toInt(),
                    )
                }
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f * unit
                    color = wPaint.color
                }
                canvas.drawRect(badgeRect, bg)
                canvas.drawRect(badgeRect, stroke)
                canvas.drawText(wText, badgeRect.left + 8f * unit, badgeRect.top + 19f * unit, wPaint)
                hx = badgeRect.right + 10f * unit
            }
            lines.project?.let { proj ->
                canvas.drawText(proj.take(36), hx, y + 24f * unit, headerPaint)
            }
            y += headerHeight
            val divPaint = Paint().apply {
                color = Color.argb(110, 255, 176, 32)
                strokeWidth = 1.5f * unit
            }
            canvas.drawLine(cardRect.left + innerPad, y - 10f * unit, cardRect.right - innerPad, y - 10f * unit, divPaint)
        }

        val rowsStartY = y
        for ((key, layout) in rowLayouts) {
            canvas.drawText(key, cardRect.left + innerPad, y + 21f * unit, labelPaint)
            canvas.save()
            canvas.translate(cardRect.left + innerPad + labelColW, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 8f * unit
        }

        if (lines.showDial) {
            val cx = cardRect.right - innerPad - dialSize / 2f
            val cy = rowsStartY + dialSize / 2f + 4f * unit
            drawCompassDialCanvas(
                canvas = canvas,
                cx = cx,
                cy = cy,
                radius = dialSize / 2f,
                azimuthDegrees = telemetry.compass.azimuthDegrees,
                unit = unit,
            )
        }
        return cardRect
    }

    private fun drawMinimalOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        pad: Float,
        unit: Float,
        config: StampConfig,
        telemetry: TelemetryState,
        lines: StampLines,
    ): RectF {
        val dialSize = if (lines.showDial) 104f * unit else 0f
        val dialReserve = if (lines.showDial) dialSize + pad * 0.8f else 0f
        val textWidth = (width - pad * 2f - dialReserve).toInt().coerceAtLeast(100)
        val blocks = buildMeasuredBlocks(lines, textWidth, unit, boldColor = Color.WHITE, strongShadow = true)
        val contentHeight = blocks.sumOf { it.height + it.gapAfter.toDouble() }.toFloat()

        // Subtle atmospheric gradient scrim behind floating text for sunlight legibility
        val scrimHeight = maxOf(contentHeight, dialSize) + pad * 2.5f
        val scrimTop = if (config.position == StampPosition.BOTTOM) height - scrimHeight else 0f
        val scrimBottom = if (config.position == StampPosition.BOTTOM) height.toFloat() else scrimHeight
        val scrimAlpha = (config.backingOpacity * 170).roundToInt().coerceIn(0, 190)
        if (scrimAlpha > 0) {
            val colors = if (config.position == StampPosition.BOTTOM) {
                intArrayOf(Color.TRANSPARENT, Color.argb(scrimAlpha, 0, 0, 0))
            } else {
                intArrayOf(Color.argb(scrimAlpha, 0, 0, 0), Color.TRANSPARENT)
            }
            val gradPaint = Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, scrimTop, 0f, scrimBottom,
                    colors, null, android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, scrimTop, width.toFloat(), scrimBottom, gradPaint)
        }

        val startY = if (config.position == StampPosition.BOTTOM) {
            height - pad - contentHeight
        } else {
            pad
        }
        var y = startY
        for (block in blocks) {
            block.draw(canvas, pad, y)
            y += block.height + block.gapAfter
        }

        if (lines.showDial) {
            val cx = width - pad - dialSize / 2f
            val cy = if (config.position == StampPosition.BOTTOM) {
                height - pad - dialSize / 2f
            } else {
                pad + dialSize / 2f
            }
            drawCompassDialCanvas(
                canvas = canvas,
                cx = cx,
                cy = cy,
                radius = dialSize / 2f,
                azimuthDegrees = telemetry.compass.azimuthDegrees,
                unit = unit,
            )
        }
        return RectF(pad, startY, width - pad, startY + maxOf(contentHeight, dialSize))
    }

    private class DrawBlock(
        val height: Float,
        val gapAfter: Float,
        val draw: (Canvas, Float, Float) -> Unit,
    )

    private fun buildMeasuredBlocks(
        lines: StampLines,
        maxWidth: Int,
        unit: Float,
        boldColor: Int,
        strongShadow: Boolean = false,
    ): List<DrawBlock> {
        val shadowRadius = if (strongShadow) 6f * unit else 3f * unit
        val shadowAlpha = if (strongShadow) 220 else 150
        val shadowColor = Color.argb(shadowAlpha, 0, 0, 0)

        val blocks = mutableListOf<DrawBlock>()

        // Header line: phase badge + weather badge + project name
        if (lines.phaseBadge != null || lines.weatherBadge != null || lines.project != null) {
            val tag = lines.phaseBadge
            val wTag = lines.weatherBadge
            val proj = lines.project
            val projPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayTypeface
                textSize = 31f * unit
                color = boldColor
                setShadowLayer(shadowRadius, 0f, 1.5f * unit, shadowColor)
            }
            val tagTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoTypeface
                textSize = 18f * unit
                color = Color.rgb(17, 19, 23)
            }
            val blockHeight = 36f * unit
            blocks.add(
                DrawBlock(height = blockHeight, gapAfter = 8f * unit) { canvas, x, y ->
                    var curX = x
                    if (tag != null) {
                        val label = tag.shortLabel
                        val tw = tagTextPaint.measureText(label)
                        val rect = RectF(curX, y + 3f * unit, curX + tw + 18f * unit, y + blockHeight - 3f * unit)
                        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(
                                ((tag.colorHex shr 16) and 0xFF).toInt(),
                                ((tag.colorHex shr 8) and 0xFF).toInt(),
                                (tag.colorHex and 0xFF).toInt(),
                            )
                        }
                        canvas.drawRoundRect(rect, 5f * unit, 5f * unit, bg)
                        canvas.drawText(label, rect.left + 9f * unit, rect.top + 21f * unit, tagTextPaint)
                        curX = rect.right + 10f * unit
                    }
                    if (wTag != null) {
                        val wColor = Color.rgb(
                            ((wTag.colorHex shr 16) and 0xFF).toInt(),
                            ((wTag.colorHex shr 8) and 0xFF).toInt(),
                            (wTag.colorHex and 0xFF).toInt(),
                        )
                        val wPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = monoTypeface
                            textSize = 17f * unit
                            color = wColor
                        }
                        val wLabel = wTag.shortLabel
                        val tw = wPaint.measureText(wLabel)
                        val rect = RectF(curX, y + 3f * unit, curX + tw + 16f * unit, y + blockHeight - 3f * unit)
                        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(58, Color.red(wColor), Color.green(wColor), Color.blue(wColor))
                        }
                        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f * unit
                            color = wColor
                        }
                        canvas.drawRoundRect(rect, 5f * unit, 5f * unit, bg)
                        canvas.drawRoundRect(rect, 5f * unit, 5f * unit, stroke)
                        canvas.drawText(wLabel, rect.left + 8f * unit, rect.top + 21f * unit, wPaint)
                        curX = rect.right + 12f * unit
                    }
                    if (proj != null) {
                        canvas.drawText(proj.take(36), curX, y + 28f * unit, projPaint)
                    }
                }
            )
        }

        // Timestamp line
        lines.timestamp?.let { ts ->
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoTypeface
                textSize = 28f * unit
                color = Color.rgb(255, 176, 32)
                setShadowLayer(shadowRadius, 0f, 1.5f * unit, shadowColor)
            }
            val layout = StaticLayout.Builder.obtain(ts, 0, ts.length, p, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            blocks.add(
                DrawBlock(layout.height.toFloat(), 5f * unit) { c, x, y ->
                    c.save(); c.translate(x, y); layout.draw(c); c.restore()
                }
            )
        }

        // GPS coords line
        lines.coords?.let { coords ->
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoTypeface
                textSize = 24f * unit
                color = boldColor
                setShadowLayer(shadowRadius, 0f, 1.5f * unit, shadowColor)
            }
            val layout = StaticLayout.Builder.obtain(coords, 0, coords.length, p, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            blocks.add(
                DrawBlock(layout.height.toFloat(), 4f * unit) { c, x, y ->
                    c.save(); c.translate(x, y); layout.draw(c); c.restore()
                }
            )
        }

        // Altitude / Accuracy / Bearing line
        lines.metaRow?.let { meta ->
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoTypeface
                textSize = 21f * unit
                color = Color.rgb(203, 213, 225)
                setShadowLayer(shadowRadius, 0f, 1.5f * unit, shadowColor)
            }
            val layout = StaticLayout.Builder.obtain(meta, 0, meta.length, p, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            blocks.add(
                DrawBlock(layout.height.toFloat(), 5f * unit) { c, x, y ->
                    c.save(); c.translate(x, y); layout.draw(c); c.restore()
                }
            )
        }

        // Address
        lines.address?.let { addr ->
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyTypeface
                textSize = 22f * unit
                color = Color.rgb(226, 232, 240)
                setShadowLayer(shadowRadius, 0f, 1.5f * unit, shadowColor)
            }
            val layout = StaticLayout.Builder.obtain(addr, 0, addr.length, p, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            blocks.add(
                DrawBlock(layout.height.toFloat(), 6f * unit) { c, x, y ->
                    c.save(); c.translate(x, y); layout.draw(c); c.restore()
                }
            )
        }

        // Custom Caption
        lines.caption?.let { cap ->
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyTypeface
                textSize = 25f * unit
                color = Color.WHITE
                setShadowLayer(shadowRadius, 0f, 1.5f * unit, shadowColor)
            }
            val layout = StaticLayout.Builder.obtain(cap, 0, cap.length, p, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f * unit, 1.1f)
                .build()
            blocks.add(
                DrawBlock(layout.height.toFloat(), 4f * unit) { c, x, y ->
                    c.save(); c.translate(x, y); layout.draw(c); c.restore()
                }
            )
        }

        // Inspector line
        lines.inspector?.let { insp ->
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = monoTypeface
                textSize = 19f * unit
                color = Color.rgb(148, 163, 184)
                setShadowLayer(shadowRadius, 0f, 1f * unit, shadowColor)
            }
            val layout = StaticLayout.Builder.obtain(insp, 0, insp.length, p, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            blocks.add(
                DrawBlock(layout.height.toFloat(), 0f) { c, x, y ->
                    c.save(); c.translate(x, y); layout.draw(c); c.restore()
                }
            )
        }

        return blocks
    }

    private fun drawCompassDialCanvas(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        azimuthDegrees: Float,
        unit: Float,
    ) {
        val strokeW = radius * 0.28f
        val midR = radius - strokeW / 2f
        val innerR = radius - strokeW

        // Subtle translucent open center matching reference aesthetics while keeping contrast
        val innerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(72, 0, 0, 0)
        }
        canvas.drawCircle(cx, cy, innerR, innerFillPaint)

        // Thick matte gray circular ring (#868686) sampled from user's reference image
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            color = Color.rgb(0x86, 0x86, 0x86)
        }
        canvas.drawCircle(cx, cy, midR, ringPaint)

        // Subtle hairline outer rim for crisp separation
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (1.1f * unit).coerceAtLeast(1f)
            color = Color.argb(55, 255, 255, 255)
        }
        canvas.drawCircle(cx, cy, radius, rimPaint)

        // Fixed elongated cyan triangle pointer (#2FA6C8) pointing UP toward heading
        val needleTipY = cy - innerR + 3f * unit
        val needleBaseY = cy + innerR * 0.18f
        val needleHalfW = innerR * 0.19f
        val needlePath = Path().apply {
            moveTo(cx, needleTipY)
            lineTo(cx - needleHalfW, needleBaseY)
            lineTo(cx + needleHalfW, needleBaseY)
            close()
        }
        val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0x2F, 0xA6, 0xC8)
        }
        canvas.drawPath(needlePath, needlePaint)

        // Upright degree readout tucked below the cyan triangle base
        val norm = ((azimuthDegrees % 360f) + 360f).roundToInt() % 360
        val degPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            textSize = (radius * 0.30f).coerceAtLeast(10f)
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            setShadowLayer(2f * unit, 0f, 1f * unit, Color.argb(180, 0, 0, 0))
        }
        val degMetrics = degPaint.fontMetrics
        val degCenterY = needleBaseY + (cy + innerR - needleBaseY) * 0.45f
        val degBaseline = degCenterY - (degMetrics.ascent + degMetrics.descent) / 2f
        canvas.drawText(String.format(Locale.US, "%03d°", norm), cx, degBaseline, degPaint)

        // Upright bold white cardinal letters (N, E, S, W) orbiting smoothly along the gray ring
        val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayTypeface
            textSize = (strokeW * 1.02f).coerceAtLeast(10f)
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val lm = letterPaint.fontMetrics
        val baselineOffset = -(lm.ascent + lm.descent) / 2f

        val cardinals = arrayOf(
            "N" to 0f,
            "E" to 90f,
            "S" to 180f,
            "W" to 270f,
        )
        for ((letter, angleDeg) in cardinals) {
            val rad = (angleDeg - azimuthDegrees) * PI / 180.0
            val lx = cx + (sin(rad) * midR).toFloat()
            val ly = cy - (cos(rad) * midR).toFloat() + baselineOffset
            canvas.drawText(letter, lx, ly, letterPaint)
        }
    }

    private fun saveBitmapToMediaStore(
        bitmap: Bitmap,
        suffix: String,
        timestampMillis: Long,
        filePrefix: String = "SITESTAMP",
    ): SavedPhotoResult {
        val safePrefix = sanitizeFilePrefix(filePrefix)
        val dateTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
        val fileName = "${safePrefix}_${dateTag}_$suffix.jpg"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SiteStamp")
                put(MediaStore.Images.Media.DATE_TAKEN, timestampMillis)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create MediaStore record")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            } ?: error("Failed to open output stream for stamped photo")

            val publish = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publish, null, null)
            return SavedPhotoResult(uri, fileName, bitmap.width, bitmap.height)
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "SiteStamp",
            ).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            return SavedPhotoResult(Uri.fromFile(file), fileName, bitmap.width, bitmap.height)
        }
    }
}
