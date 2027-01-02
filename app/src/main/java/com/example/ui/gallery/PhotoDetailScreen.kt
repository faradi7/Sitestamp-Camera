package com.example.ui.gallery

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.DateFormatOption
import com.example.model.TagCategory
import com.example.model.buildMapGeoUri
import com.example.model.formatAccuracy
import com.example.model.formatAltitude
import com.example.model.formatBearing
import com.example.model.formatCoordinates
import com.example.model.formatTimestamp
import com.example.ui.camera.SiteStampViewModel
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HazardRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline
import kotlinx.coroutines.launch

@Composable
fun PhotoDetailScreen(
    photoId: Long,
    viewModel: SiteStampViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val config by viewModel.stampConfig.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val photo by viewModel.repository.observePhoto(photoId)
        .collectAsStateWithLifecycle(initialValue = null)

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Scaffold(
        containerColor = AsphaltBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = ObsidianSurface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    val isVideoTop = photo?.mediaType == "VIDEO"
                    Text(
                        text = if (isVideoTop) "Video Inspection" else "Photo Inspection",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    photo?.let { item ->
                        val isVideo = item.mediaType == "VIDEO"
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_metadata_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit metadata",
                                tint = SafetyAmber,
                            )
                        }
                        IconButton(
                            onClick = {
                                val uri = Uri.parse(item.uriString)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = if (isVideo) "video/mp4" else "image/jpeg"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        buildString {
                                            if (item.projectName.isNotBlank()) appendLine(item.projectName)
                                            if (item.caption.isNotBlank()) appendLine(item.caption)
                                            if (item.weatherTag.isNotBlank()) appendLine("Cuaca: ${item.weatherTag}")
                                            appendLine(
                                                formatTimestamp(
                                                    item.timestampMillis,
                                                    DateFormatOption.SITE_LONG,
                                                    true,
                                                )
                                            )
                                            if (item.latitude != null && item.longitude != null) {
                                                appendLine(
                                                    formatCoordinates(item.latitude, item.longitude, config.coordFormat)
                                                )
                                            }
                                            if (item.addressLine.isNotBlank()) append(item.addressLine)
                                        }.trim(),
                                    )
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            if (isVideo) "Share Site Video" else "Share Site Photo",
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.testTag("share_photo_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.cd_share_photo),
                            )
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("delete_photo_button"),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_photo),
                                tint = HazardRed,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val item = photo
        if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Photo not found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val isVideo = item.mediaType == "VIDEO"
            val hasPhase = item.phaseTag.isNotBlank() && !item.phaseTag.equals("NONE", ignoreCase = true)
            val phaseColor = Color(item.phaseColorHex)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (isVideo) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val initialUri = Uri.parse(item.uriString)
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    tag = initialUri
                                    setVideoURI(initialUri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        seekTo(1)
                                    }
                                }
                            },
                            update = { vv ->
                                val targetUri = Uri.parse(item.uriString)
                                if (vv.tag != targetUri) {
                                    vv.tag = targetUri
                                    vv.setVideoURI(targetUri)
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("detail_video_player"),
                        )
                    }
                } else {
                    // Pinch-to-zoom image frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .background(Color.Black)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = nextScale
                                    offset = if (nextScale > 1f) {
                                        Offset(
                                            (offset.x + pan.x).coerceIn(-600f, 600f),
                                            (offset.y + pan.y).coerceIn(-600f, 600f),
                                        )
                                    } else {
                                        Offset.Zero
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = item.uriString,
                            contentDescription = item.caption.ifBlank { "Stamped site photo" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )
                    }
                }

                // Metadata card
                Surface(
                    color = GraphiteCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "CAPTURE METADATA",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafetyAmber,
                            )
                            if (hasPhase) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(phaseColor)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = item.phaseTag.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = AsphaltBlack,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }

                        MetaRow(
                            icon = Icons.Outlined.Schedule,
                            label = "Timestamp",
                            value = formatTimestamp(item.timestampMillis, config.dateFormat, true),
                            mono = true,
                        )

                        if (isVideo) {
                            MetaRow(
                                icon = Icons.Outlined.Timer,
                                label = "Video Duration",
                                value = String.format(
                                    java.util.Locale.US,
                                    "%02d:%02d",
                                    (item.durationSeconds.coerceAtLeast(0)) / 60,
                                    (item.durationSeconds.coerceAtLeast(0)) % 60,
                                ),
                                mono = true,
                            )
                        }

                        if (item.weatherTag.isNotBlank()) {
                            MetaRow(
                                icon = Icons.Outlined.WbSunny,
                                label = "Cuaca / Weather",
                                value = item.weatherTag,
                            )
                        }

                        if (item.latitude != null && item.longitude != null) {
                            val coordStr = formatCoordinates(item.latitude, item.longitude, config.coordFormat)
                            val extra = buildList {
                                item.altitudeMeters?.let { add("Alt ${formatAltitude(it, config.unit)}") }
                                item.accuracyMeters?.let { add("Acc ${formatAccuracy(it, config.unit)}") }
                            }.joinToString(" • ")

                            MetaRow(
                                icon = Icons.Outlined.LocationOn,
                                label = "GPS Coordinates",
                                value = if (extra.isNotBlank()) "$coordStr\n$extra" else coordStr,
                                mono = true,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(
                                            ClipData.newPlainText("GPS Coordinates", coordStr)
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Coordinates copied")
                                        }
                                    },
                                    border = BorderStroke(1.dp, SlateOutline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("copy_coords_button"),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy GPS", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val geo = buildMapGeoUri(
                                            item.latitude,
                                            item.longitude,
                                            item.projectName.ifBlank { item.caption },
                                        )
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(geo)))
                                        }
                                    },
                                    border = BorderStroke(1.dp, SafetyAmber.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_maps_button"),
                                ) {
                                    Icon(
                                        Icons.Outlined.Map,
                                        contentDescription = null,
                                        tint = SafetyAmber,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Open Map",
                                        style = MaterialTheme.typography.labelLarge.copy(color = SafetyAmber),
                                    )
                                }
                            }
                        }

                        item.azimuthDegrees?.let { az ->
                            MetaRow(
                                icon = Icons.Outlined.Explore,
                                label = "Compass Bearing",
                                value = formatBearing(az),
                                mono = true,
                            )
                        }

                        if (item.addressLine.isNotBlank()) {
                            MetaRow(
                                icon = Icons.Outlined.LocationOn,
                                label = "Site Address",
                                value = item.addressLine,
                            )
                        }

                        if (item.projectName.isNotBlank() || item.caption.isNotBlank() || item.inspectorName.isNotBlank()) {
                            HorizontalDivider(color = SlateOutline)
                        }

                        if (item.projectName.isNotBlank()) {
                            MetaRow(
                                icon = Icons.Outlined.Business,
                                label = "Project",
                                value = item.projectName,
                            )
                        }
                        if (item.caption.isNotBlank()) {
                            MetaRow(
                                icon = Icons.Outlined.EditNote,
                                label = "Caption / Note",
                                value = item.caption,
                            )
                        }
                        if (item.inspectorName.isNotBlank()) {
                            MetaRow(
                                icon = Icons.Outlined.Badge,
                                label = "Inspector / Crew",
                                value = item.inspectorName,
                            )
                        }

                        val sizeSuffix = if (item.widthPx > 0 && item.heightPx > 0) {
                            "  •  ${item.widthPx}×${item.heightPx}px"
                        } else {
                            ""
                        }
                        Text(
                            text = "${item.displayName}$sizeSuffix",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            if (showEditDialog) {
                var editProject by remember(item.id) { mutableStateOf(item.projectName) }
                var editCaption by remember(item.id) { mutableStateOf(item.caption) }
                var editInspector by remember(item.id) { mutableStateOf(item.inspectorName) }
                var editPhase by remember(item.id) { mutableStateOf(item.phaseTag) }
                var editPhaseColor by remember(item.id) { mutableLongStateOf(item.phaseColorHex) }
                var editWeather by remember(item.id) { mutableStateOf(item.weatherTag) }

                val phaseTags = remember(allTags) { allTags.filter { it.category == TagCategory.PHASE.name } }
                val weatherTags = remember(allTags) { allTags.filter { it.category == TagCategory.WEATHER.name } }

                AlertDialog(
                    onDismissRequest = { showEditDialog = false },
                    containerColor = ObsidianSurface,
                    title = { Text("Edit Site Metadata") },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = editProject,
                                onValueChange = { editProject = it },
                                label = { Text("Project / Site") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SafetyAmber,
                                    unfocusedBorderColor = SlateOutline,
                                    focusedLabelColor = SafetyAmber,
                                    cursorColor = SafetyAmber,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = editCaption,
                                onValueChange = { editCaption = it },
                                label = { Text("Caption / Field Note") },
                                minLines = 2,
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SafetyAmber,
                                    unfocusedBorderColor = SlateOutline,
                                    focusedLabelColor = SafetyAmber,
                                    cursorColor = SafetyAmber,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = editInspector,
                                onValueChange = { editInspector = it },
                                label = { Text("Inspector / Crew") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SafetyAmber,
                                    unfocusedBorderColor = SlateOutline,
                                    focusedLabelColor = SafetyAmber,
                                    cursorColor = SafetyAmber,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "STATUS / PHASE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = editPhase.isBlank() || editPhase.equals("NONE", ignoreCase = true),
                                    onClick = { editPhase = "" },
                                    label = { Text("None") },
                                )
                                phaseTags.forEach { tag ->
                                    val selected = editPhase.equals(tag.name, ignoreCase = true)
                                    val c = Color(tag.colorHex)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            editPhase = tag.name
                                            editPhaseColor = tag.colorHex
                                        },
                                        label = { Text(tag.name) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(c),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = c.copy(alpha = 0.24f),
                                            selectedLabelColor = Color.White,
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = "CUACA / WEATHER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = editWeather.isBlank(),
                                    onClick = { editWeather = "" },
                                    label = { Text("None") },
                                )
                                weatherTags.forEach { tag ->
                                    val selected = editWeather.equals(tag.name, ignoreCase = true)
                                    val c = Color(tag.colorHex)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { editWeather = tag.name },
                                        label = { Text(tag.name) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(c),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = c.copy(alpha = 0.24f),
                                            selectedLabelColor = Color.White,
                                        ),
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showEditDialog = false
                                viewModel.updatePhotoMetadata(
                                    id = item.id,
                                    projectName = editProject,
                                    caption = editCaption,
                                    inspectorName = editInspector,
                                    phaseTag = editPhase,
                                    phaseColorHex = editPhaseColor,
                                    weatherTag = editWeather,
                                )
                                scope.launch {
                                    snackbarHostState.showSnackbar("Metadata updated")
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = SafetyAmber),
                        ) {
                            Text("Save")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showEditDialog = false }) {
                            Text("Cancel")
                        }
                    },
                )
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    containerColor = ObsidianSurface,
                    title = { Text(if (isVideo) "Delete Video?" else "Delete Photo?") },
                    text = {
                        Text(
                            if (isVideo) {
                                "This removes the recorded video from SiteStamp and your device gallery."
                            } else {
                                "This removes the stamped photo from SiteStamp and your device gallery."
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteDialog = false
                                viewModel.deletePhoto(item) { onBack() }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = HazardRed),
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Cancel")
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MetaRow(
    icon: ImageVector,
    label: String,
    value: String,
    mono: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SafetyAmber,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = if (mono) {
                    MaterialTheme.typography.labelMedium.copy(color = Color.White)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(color = Color.White)
                },
            )
        }
    }
}
