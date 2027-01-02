package com.example.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CoordFormat
import com.example.model.DateFormatOption
import com.example.model.LogoBacking
import com.example.model.LogoPosition
import com.example.model.MeasurementUnit
import com.example.model.SelfTimerOption
import com.example.model.StampFontScale
import com.example.model.StampPosition
import com.example.model.StampStyle
import com.example.model.VideoQualityOption
import com.example.model.formatTimestamp
import com.example.model.sanitizeFilePrefix
import com.example.ui.camera.SiteStampViewModel
import com.example.ui.components.StampLogoBadge
import com.example.ui.components.StampOverlay
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HazardRed
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline
import kotlin.math.roundToInt

@Composable
fun StampSettingsScreen(
    viewModel: SiteStampViewModel,
    onBack: () -> Unit,
    onOpenTags: () -> Unit,
) {
    val config by viewModel.stampConfig.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetryState.collectAsStateWithLifecycle()
    val captionPresets by viewModel.captionPresets.collectAsStateWithLifecycle()
    val projectPresets by viewModel.projectPresets.collectAsStateWithLifecycle()
    var previewOpacity by remember(config.backingOpacity) { mutableFloatStateOf(config.backingOpacity) }
    var previewLogoScale by remember(config.logoScale) { mutableFloatStateOf(config.logoScale) }
    var prefixDraft by remember(config.filePrefix) { mutableStateOf(config.filePrefix) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomLogo(uri)
        }
    }

    Scaffold(
        containerColor = AsphaltBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = ObsidianSurface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Column {
                        Text(
                            text = "Stamp Setup",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Customize layout, coordinates, and fields",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val previewConfig = config.copy(
                backingOpacity = previewOpacity,
                logoScale = previewLogoScale,
            )

            // LIVE PREVIEW CANVAS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1F2833), Color(0xFF0E1319))
                        )
                    ),
            ) {
                // Subtle drafting grid background
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 24.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }

                StampOverlay(
                    config = previewConfig,
                    telemetry = telemetry,
                    modifier = Modifier.align(
                        if (config.position == StampPosition.BOTTOM) {
                            Alignment.BottomCenter
                        } else {
                            Alignment.TopCenter
                        }
                    ),
                )

                if (previewConfig.showLogo && previewConfig.logoPosition != LogoPosition.STAMP_HEADER) {
                    val logoAlign = when {
                        previewConfig.logoPosition == LogoPosition.TOP_LEFT && previewConfig.position == StampPosition.BOTTOM -> Alignment.TopStart
                        previewConfig.logoPosition == LogoPosition.TOP_RIGHT && previewConfig.position == StampPosition.BOTTOM -> Alignment.TopEnd
                        previewConfig.logoPosition == LogoPosition.TOP_LEFT -> Alignment.BottomStart
                        else -> Alignment.BottomEnd
                    }
                    StampLogoBadge(
                        config = previewConfig,
                        baseHeight = 24.dp,
                        modifier = Modifier
                            .align(logoAlign)
                            .padding(10.dp),
                    )
                }

                val labelAlign = when {
                    config.position == StampPosition.BOTTOM && previewConfig.showLogo && previewConfig.logoPosition == LogoPosition.TOP_LEFT -> Alignment.TopEnd
                    config.position == StampPosition.BOTTOM -> Alignment.TopStart
                    previewConfig.showLogo && previewConfig.logoPosition == LogoPosition.TOP_LEFT -> Alignment.BottomEnd
                    else -> Alignment.BottomStart
                }
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(color = SafetyAmber.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(labelAlign)
                        .padding(12.dp),
                )
            }

            // COMPANY LOGO
            SectionCard(title = "COMPANY LOGO") {
                ToggleRow(
                    title = "Show Logo",
                    subtitle = if (config.customLogoPath.isNotBlank()) "Using custom uploaded logo" else "Default: PLN Enjiniring",
                    checked = config.showLogo,
                ) { v ->
                    viewModel.updateConfig { it.copy(showLogo = v) }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) {
                        StampLogoBadge(
                            config = previewConfig.copy(showLogo = true, logoScale = 0.9f),
                            baseHeight = 28.dp,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                logoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, SafetyAmber.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("choose_custom_logo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Custom Logo")
                        }
                        if (config.customLogoPath.isNotBlank()) {
                            OutlinedButton(
                                onClick = { viewModel.resetCustomLogoToDefault() },
                                border = BorderStroke(1.dp, SlateOutline),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reset_default_logo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset Default")
                            }
                        }
                    }
                }

                if (config.showLogo) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Position", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LogoPosition.entries.forEach { pos ->
                                val selected = config.logoPosition == pos
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.updateConfig { it.copy(logoPosition = pos) } },
                                    label = { Text(pos.label) },
                                    colors = chipColors(),
                                    border = chipBorder(selected),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Backdrop", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LogoBacking.entries.forEach { back ->
                                val selected = config.logoBacking == back
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.updateConfig { it.copy(logoBacking = back) } },
                                    label = { Text(back.label) },
                                    colors = chipColors(),
                                    border = chipBorder(selected),
                                )
                            }
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Logo Size", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${(previewLogoScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(color = SafetyAmber),
                            )
                        }
                        Slider(
                            value = previewLogoScale,
                            onValueChange = { previewLogoScale = it },
                            onValueChangeFinished = {
                                viewModel.updateConfig { it.copy(logoScale = previewLogoScale) }
                            },
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(
                                thumbColor = SafetyAmber,
                                activeTrackColor = SafetyAmber,
                            ),
                            modifier = Modifier.testTag("logo_size_slider"),
                        )
                    }
                }
            }

            // STAMP STYLE
            SectionCard(title = "WATERMARK STYLE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StampStyle.entries.forEach { style ->
                        val selected = config.style == style
                        Surface(
                            color = if (selected) SafetyAmber.copy(alpha = 0.16f) else ObsidianSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (selected) SafetyAmber else SlateOutline),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.updateConfig { it.copy(style = style) } }
                                .testTag("style_option_${style.name.lowercase()}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (selected) SafetyAmber else Color.White,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Position + Font Scale
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Position", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StampPosition.entries.forEach { pos ->
                            val selected = config.position == pos
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateConfig { it.copy(position = pos) } },
                                label = { Text(pos.label) },
                                colors = chipColors(),
                                border = chipBorder(selected),
                            )
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Backing Opacity", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${(previewOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(color = SafetyAmber),
                        )
                    }
                    Slider(
                        value = previewOpacity,
                        onValueChange = { previewOpacity = it },
                        onValueChangeFinished = {
                            viewModel.updateConfig { it.copy(backingOpacity = previewOpacity) }
                        },
                        valueRange = 0f..0.95f,
                        colors = SliderDefaults.colors(
                            thumbColor = SafetyAmber,
                            activeTrackColor = SafetyAmber,
                        ),
                        modifier = Modifier.testTag("opacity_slider"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Text Size", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StampFontScale.entries.forEach { fs ->
                            val selected = config.fontScale == fs
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateConfig { it.copy(fontScale = fs) } },
                                label = { Text(fs.label) },
                                colors = chipColors(),
                                border = chipBorder(selected),
                            )
                        }
                    }
                }
            }

            // FORMATS
            SectionCard(title = "FORMATS & UNITS") {
                Text(
                    text = "Date Format",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DateFormatOption.entries.forEach { fmt ->
                        val selected = config.dateFormat == fmt
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateConfig { it.copy(dateFormat = fmt) } },
                            label = { Text(fmt.label) },
                            colors = chipColors(),
                            border = chipBorder(selected),
                        )
                    }
                }
                Text(
                    text = formatTimestamp(telemetry.epochMillis, config.dateFormat, config.showTimezone),
                    style = MaterialTheme.typography.labelMedium,
                    color = SafetyAmber,
                )

                HorizontalDivider(color = SlateOutline)

                Text("Coordinate Format", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoordFormat.entries.forEach { fmt ->
                        val selected = config.coordFormat == fmt
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateConfig { it.copy(coordFormat = fmt) } },
                            label = { Text(fmt.label) },
                            colors = chipColors(),
                            border = chipBorder(selected),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Elevation & Accuracy", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MeasurementUnit.entries.forEach { u ->
                            val selected = config.unit == u
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateConfig { it.copy(unit = u) } },
                                label = { Text(u.label) },
                                colors = chipColors(),
                                border = chipBorder(selected),
                            )
                        }
                    }
                }
            }

            // VISIBLE STAMP FIELDS
            SectionCard(title = "STAMP FIELDS") {
                ToggleRow("Timestamp", "Date & time burned onto photo", config.showTimestamp) { v ->
                    viewModel.updateConfig { it.copy(showTimestamp = v) }
                }
                ToggleRow("Timezone Offset", "Append UTC offset to timestamp", config.showTimezone) { v ->
                    viewModel.updateConfig { it.copy(showTimezone = v) }
                }
                ToggleRow("GPS Coordinates", "Latitude and longitude fix", config.showCoordinates) { v ->
                    viewModel.updateConfig { it.copy(showCoordinates = v) }
                }
                ToggleRow("Site Address", "Reverse-geocoded street address", config.showAddress) { v ->
                    viewModel.updateConfig { it.copy(showAddress = v) }
                }
                ToggleRow("Altitude", "Elevation from GPS receiver", config.showAltitude) { v ->
                    viewModel.updateConfig { it.copy(showAltitude = v) }
                }
                ToggleRow("GPS Accuracy", "Estimated horizontal radius (±m/ft)", config.showAccuracy) { v ->
                    viewModel.updateConfig { it.copy(showAccuracy = v) }
                }
                ToggleRow("Compass Rose Dial", "Visual rotating north needle", config.showCompassDial) { v ->
                    viewModel.updateConfig { it.copy(showCompassDial = v) }
                }
                ToggleRow("Bearing Degrees", "Numeric azimuth & cardinal (e.g. 042° NE)", config.showHeadingText) { v ->
                    viewModel.updateConfig { it.copy(showHeadingText = v) }
                }
                ToggleRow("Project Name", "Header site or job identifier", config.showProjectName) { v ->
                    viewModel.updateConfig { it.copy(showProjectName = v) }
                }
                ToggleRow("Phase Tag Badge", "Inspection, Progress, Before, After, Safety…", config.showPhaseTag) { v ->
                    viewModel.updateConfig { it.copy(showPhaseTag = v) }
                }
                ToggleRow("Weather / Cuaca Tag", "Show weather condition badge on stamp", config.showWeatherTag) { v ->
                    viewModel.updateConfig { it.copy(showWeatherTag = v) }
                }
                ToggleRow("Custom Caption", "Field note or observation text", config.showCaption) { v ->
                    viewModel.updateConfig { it.copy(showCaption = v) }
                }
                ToggleRow("Inspector / Crew", "Recorded-by attribution line", config.showInspector) { v ->
                    viewModel.updateConfig { it.copy(showInspector = v) }
                }
            }

            // TAGS & CUACA MANAGER
            SectionCard(title = "TAGS & CUACA") {
                Text(
                    text = "Add or remove custom status tags (Before, After, etc.) and weather tags (Cerah, Hujan, Mendung), search them, or import/export as JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenTags,
                    border = BorderStroke(1.dp, SafetyAmber.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_tags_manager_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalOffer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manage Tags — Import / Export")
                }
            }

            // FIELD & VIDEO OPTIONS
            SectionCard(title = "FIELD & VIDEO") {
                ToggleRow(
                    title = "Burn Stamp on Video",
                    subtitle = "Embeds live timestamp, GPS, compass & caption onto MP4",
                    checked = config.burnVideoStamp,
                ) { v ->
                    viewModel.updateConfig { it.copy(burnVideoStamp = v) }
                }
                ToggleRow(
                    title = "Record Video Audio",
                    subtitle = "Capture microphone audio by default when recording",
                    checked = config.recordVideoAudio,
                ) { v ->
                    viewModel.updateConfig { it.copy(recordVideoAudio = v) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Video Quality", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VideoQualityOption.entries.forEach { q ->
                            val selected = config.videoQuality == q
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateConfig { it.copy(videoQuality = q) } },
                                label = { Text(q.shortLabel) },
                                colors = chipColors(),
                                border = chipBorder(selected),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Self-Timer", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelfTimerOption.entries.forEach { opt ->
                            val selected = config.selfTimer == opt
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateConfig { it.copy(selfTimer = opt) } },
                                label = { Text(opt.label) },
                                colors = chipColors(),
                                border = chipBorder(selected),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = prefixDraft,
                    onValueChange = { raw ->
                        prefixDraft = raw.take(24)
                    },
                    label = { Text("File Name Prefix") },
                    placeholder = { Text("SITESTAMP") },
                    supportingText = {
                        Text(
                            text = "Preview: ${sanitizeFilePrefix(prefixDraft)}_20270101_120000_STAMP.jpg",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (prefixDraft != config.filePrefix) {
                            OutlinedButton(
                                onClick = {
                                    val clean = sanitizeFilePrefix(prefixDraft)
                                    prefixDraft = clean
                                    viewModel.updateConfig { it.copy(filePrefix = clean) }
                                },
                                border = BorderStroke(1.dp, SafetyAmber),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyAmber),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("save_prefix_button"),
                            ) {
                                Text("Save")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SafetyAmber,
                        unfocusedBorderColor = SlateOutline,
                        focusedLabelColor = SafetyAmber,
                        cursorColor = SafetyAmber,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("file_prefix_input"),
                )
            }

            // CAMERA OPTIONS
            SectionCard(title = "CAMERA & STORAGE") {
                ToggleRow("Composition Grid", "Rule-of-thirds and center crosshair", config.showGrid) { v ->
                    viewModel.updateConfig { it.copy(showGrid = v) }
                }
                ToggleRow("Horizon Level Gauge", "Live tilt bar from motion sensor", config.showLevelGauge) { v ->
                    viewModel.updateConfig { it.copy(showLevelGauge = v) }
                }
                ToggleRow("Save Original Copy", "Also keep an unstamped JPEG in Pictures", config.saveOriginalCopy) { v ->
                    viewModel.updateConfig { it.copy(saveOriginalCopy = v) }
                }
            }

            // SAVED PRESETS
            if (projectPresets.isNotEmpty() || captionPresets.isNotEmpty()) {
                SectionCard(title = "SAVED TEMPLATES") {
                    (projectPresets + captionPresets).forEach { preset ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = preset.type,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deletePreset(preset.id) },
                                modifier = Modifier.testTag("delete_preset_${preset.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete template",
                                    tint = HazardRed.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        color = GraphiteCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = SafetyAmber,
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AsphaltBlack,
                checkedTrackColor = SafetyAmber,
                uncheckedBorderColor = SlateOutline,
            ),
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = SafetyAmber.copy(alpha = 0.2f),
    selectedLabelColor = SafetyAmber,
)

@Composable
private fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = SlateOutline,
    selectedBorderColor = SafetyAmber,
)
