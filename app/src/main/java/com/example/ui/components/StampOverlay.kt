package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LocationStatus
import com.example.model.LogoPosition
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampStyle
import com.example.model.TelemetryState
import com.example.model.formatAccuracy
import com.example.model.formatAltitude
import com.example.model.formatBearing
import com.example.model.formatCoordinates
import com.example.model.formatTimestamp
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

data class OverlayBadge(
    val shortLabel: String,
    val color: Color,
)

@Composable
fun StampOverlay(
    config: StampConfig,
    telemetry: TelemetryState,
    modifier: Modifier = Modifier,
) {
    val scale = config.fontScale.multiplier
    val loc = telemetry.location
    val hasLock = loc.status == LocationStatus.LOCKED

    val phase = if (config.showPhaseTag && config.phaseTagName.isNotBlank()) {
        OverlayBadge(
            shortLabel = config.phaseTagShort.ifBlank {
                config.phaseTagName.take(5).uppercase(Locale.getDefault())
            },
            color = Color(config.phaseTagColorHex),
        )
    } else null
    val weather = if (config.showWeatherTag && config.weatherTagName.isNotBlank()) {
        OverlayBadge(
            shortLabel = config.weatherTagName.uppercase(Locale.getDefault()),
            color = Color(config.weatherTagColorHex),
        )
    } else null
    val project = if (config.showProjectName && config.projectName.isNotBlank()) config.projectName.trim() else null
    val ts = if (config.showTimestamp) {
        formatTimestamp(telemetry.epochMillis, config.dateFormat, config.showTimezone)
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

    val metaParts = buildList {
        if (config.showAltitude && hasLock && loc.altitudeMeters != null) {
            add("ALT ${formatAltitude(loc.altitudeMeters, config.unit)}")
        }
        if (config.showAccuracy && hasLock && loc.accuracyMeters != null) {
            add("ACC ${formatAccuracy(loc.accuracyMeters, config.unit)}")
        }
        if (config.showHeadingText && telemetry.compass.isAvailable) {
            add("BRG ${formatBearing(telemetry.compass.azimuthDegrees)}")
        }
    }
    val metaLine = metaParts.takeIf { it.isNotEmpty() }?.joinToString("  •  ")
    val addr = if (config.showAddress && hasLock && loc.addressLine.isNotBlank()) loc.addressLine else null
    val caption = if (config.showCaption && config.caption.isNotBlank()) config.caption.trim() else null
    val inspector = if (config.showInspector && config.inspectorName.isNotBlank()) {
        "BY ${config.inspectorName.trim()}"
    } else null
    val showDial = config.showCompassDial && telemetry.compass.isAvailable

    val hasAny = phase != null || weather != null || project != null || ts != null || coords != null ||
        metaLine != null || addr != null || caption != null || inspector != null || showDial
    if (!hasAny) return

    when (config.style) {
        StampStyle.SITE_BAR -> SiteBarOverlay(
            config = config,
            phase = phase,
            weather = weather,
            project = project,
            timestamp = ts,
            coords = coords,
            metaLine = metaLine,
            address = addr,
            caption = caption,
            inspector = inspector,
            showDial = showDial,
            azimuth = telemetry.compass.azimuthDegrees,
            scale = scale,
            modifier = modifier,
        )
        StampStyle.BLUEPRINT -> BlueprintOverlay(
            config = config,
            phase = phase,
            weather = weather,
            project = project,
            timestamp = ts,
            coords = coords,
            metaLine = metaLine,
            address = addr,
            caption = caption,
            inspector = inspector,
            showDial = showDial,
            azimuth = telemetry.compass.azimuthDegrees,
            scale = scale,
            modifier = modifier,
        )
        StampStyle.MINIMAL -> MinimalOverlay(
            config = config,
            phase = phase,
            weather = weather,
            project = project,
            timestamp = ts,
            coords = coords,
            metaLine = metaLine,
            address = addr,
            caption = caption,
            inspector = inspector,
            showDial = showDial,
            azimuth = telemetry.compass.azimuthDegrees,
            scale = scale,
            modifier = modifier,
        )
    }
}

@Composable
private fun SiteBarOverlay(
    config: StampConfig,
    phase: OverlayBadge?,
    weather: OverlayBadge?,
    project: String?,
    timestamp: String?,
    coords: String?,
    metaLine: String?,
    address: String?,
    caption: String?,
    inspector: String?,
    showDial: Boolean,
    azimuth: Float,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val accent = phase?.color ?: SafetyAmber
    val shape = RoundedCornerShape(8.dp)
    val bgColor = Color(0xFF0C0F14).copy(alpha = config.backingOpacity.coerceIn(0f, 0.96f))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(bgColor)
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = (config.backingOpacity * 0.28f).coerceIn(0f, 0.3f)),
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accent),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (config.showLogo && config.logoPosition == LogoPosition.STAMP_HEADER) {
                StampLogoBadge(
                    config = config,
                    baseHeight = 22.dp,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            if (phase != null || weather != null || project != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (phase != null) {
                        TagMiniBadge(badge = phase, scale = scale)
                    }
                    if (weather != null) {
                        WeatherMiniBadge(badge = weather, scale = scale)
                    }
                    if (project != null) {
                        Text(
                            text = project,
                            style = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (12f * scale).sp,
                                color = Color.White,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            timestamp?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (11f * scale).sp,
                        color = SafetyAmber,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            coords?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (10f * scale).sp,
                        color = Color.White,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            metaLine?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = (8.8f * scale).sp,
                        color = Color(0xFFCBD5E1),
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            address?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = (9.5f * scale).sp,
                        color = Color(0xFFE2E8F0),
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            caption?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (10.5f * scale).sp,
                        color = Color.White,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            inspector?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (8.5f * scale).sp,
                        color = Color(0xFF94A3B8),
                    ),
                    maxLines = 1,
                )
            }
        }
        if (showDial) {
            MiniCompassDial(
                azimuthDegrees = azimuth,
                size = (52f * scale.coerceAtMost(1.1f)).dp,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
    }
}

@Composable
private fun BlueprintOverlay(
    config: StampConfig,
    phase: OverlayBadge?,
    weather: OverlayBadge?,
    project: String?,
    timestamp: String?,
    coords: String?,
    metaLine: String?,
    address: String?,
    caption: String?,
    inspector: String?,
    showDial: Boolean,
    azimuth: Float,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val bgColor = Color(0xFF0A0E14).copy(alpha = config.backingOpacity.coerceIn(0f, 0.96f))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .background(bgColor)
                .border(1.dp, SafetyAmber.copy(alpha = 0.72f))
                .drawBehind {
                    val t = 8.dp.toPx()
                    val stroke = 2.2.dp.toPx()
                    drawLine(SafetyAmber, Offset(0f, 0f), Offset(t, 0f), stroke)
                    drawLine(SafetyAmber, Offset(0f, 0f), Offset(0f, t), stroke)
                    drawLine(SafetyAmber, Offset(size.width - t, size.height), Offset(size.width, size.height), stroke)
                    drawLine(SafetyAmber, Offset(size.width, size.height - t), Offset(size.width, size.height), stroke)
                }
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (config.showLogo && config.logoPosition == LogoPosition.STAMP_HEADER) {
                StampLogoBadge(
                    config = config,
                    baseHeight = 20.dp,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            if (phase != null || weather != null || project != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (phase != null) {
                        TagMiniBadge(badge = phase, scale = scale, sharpCorners = true)
                    }
                    if (weather != null) {
                        WeatherMiniBadge(badge = weather, scale = scale, sharpCorners = true)
                    }
                    if (project != null) {
                        Text(
                            text = project,
                            style = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (11.5f * scale).sp,
                                color = Color.White,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(SafetyAmber.copy(alpha = 0.45f)),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    timestamp?.let { BlueprintRow("TIME", it, scale) }
                    coords?.let { BlueprintRow("GPS", it, scale) }
                    metaLine?.let { BlueprintRow("TELE", it, scale) }
                    address?.let { BlueprintRow("ADDR", it, scale, maxLines = 2) }
                    caption?.let { BlueprintRow("NOTE", it, scale, maxLines = 2) }
                    inspector?.let { BlueprintRow("CREW", it, scale) }
                }
                if (showDial) {
                    MiniCompassDial(
                        azimuthDegrees = azimuth,
                        size = (44f * scale.coerceAtMost(1.08f)).dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BlueprintRow(
    key: String,
    value: String,
    scale: Float,
    maxLines: Int = 1,
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = key,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (8.2f * scale).sp,
                color = SafetyAmber,
                letterSpacing = 0.5.sp,
            ),
            modifier = Modifier.width(34.dp),
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = (9.2f * scale).sp,
                color = Color.White,
                fontFeatureSettings = "tnum",
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MinimalOverlay(
    config: StampConfig,
    phase: OverlayBadge?,
    weather: OverlayBadge?,
    project: String?,
    timestamp: String?,
    coords: String?,
    metaLine: String?,
    address: String?,
    caption: String?,
    inspector: String?,
    showDial: Boolean,
    azimuth: Float,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val shadow = Shadow(
        color = Color.Black.copy(alpha = 0.9f),
        offset = Offset(0f, 2f),
        blurRadius = 6f,
    )
    val scrimColors = if (config.position == StampPosition.BOTTOM) {
        listOf(Color.Transparent, Color.Black.copy(alpha = (config.backingOpacity * 0.72f).coerceIn(0f, 0.75f)))
    } else {
        listOf(Color.Black.copy(alpha = (config.backingOpacity * 0.72f).coerceIn(0f, 0.75f)), Color.Transparent)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(scrimColors))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (config.showLogo && config.logoPosition == LogoPosition.STAMP_HEADER) {
                StampLogoBadge(
                    config = config,
                    baseHeight = 22.dp,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            if (phase != null || weather != null || project != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (phase != null) {
                        TagMiniBadge(badge = phase, scale = scale)
                    }
                    if (weather != null) {
                        WeatherMiniBadge(badge = weather, scale = scale)
                    }
                    if (project != null) {
                        Text(
                            text = project,
                            style = TextStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (12.5f * scale).sp,
                                color = Color.White,
                                shadow = shadow,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            timestamp?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (11.5f * scale).sp,
                        color = SafetyAmber,
                        shadow = shadow,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
            coords?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (10f * scale).sp,
                        color = Color.White,
                        shadow = shadow,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
            metaLine?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (9f * scale).sp,
                        color = Color(0xFFE2E8F0),
                        shadow = shadow,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            address?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = (9.5f * scale).sp,
                        color = Color(0xFFF1F5F9),
                        shadow = shadow,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            caption?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (11f * scale).sp,
                        color = Color.White,
                        shadow = shadow,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            inspector?.let {
                Text(
                    text = it,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (8.5f * scale).sp,
                        color = Color(0xFFCBD5E1),
                        shadow = shadow,
                    ),
                    maxLines = 1,
                )
            }
        }
        if (showDial) {
            MiniCompassDial(
                azimuthDegrees = azimuth,
                size = (48f * scale.coerceAtMost(1.1f)).dp,
            )
        }
    }
}

@Composable
private fun TagMiniBadge(
    badge: OverlayBadge,
    scale: Float,
    sharpCorners: Boolean = false,
) {
    val shape = if (sharpCorners) RoundedCornerShape(0.dp) else RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(badge.color)
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = badge.shortLabel,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (8.2f * scale).sp,
                color = Color(0xFF111317),
                letterSpacing = 0.5.sp,
            ),
        )
    }
}

@Composable
private fun WeatherMiniBadge(
    badge: OverlayBadge,
    scale: Float,
    sharpCorners: Boolean = false,
) {
    val shape = if (sharpCorners) RoundedCornerShape(0.dp) else RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(badge.color.copy(alpha = 0.22f))
            .border(0.75.dp, badge.color, shape)
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = badge.shortLabel,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (7.8f * scale).sp,
                color = badge.color,
                letterSpacing = 0.4.sp,
            ),
        )
    }
}
