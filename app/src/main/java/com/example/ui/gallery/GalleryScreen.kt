package com.example.ui.gallery

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SitePhotoEntity
import com.example.model.TagCategory
import com.example.ui.camera.CameraEvent
import com.example.ui.camera.SiteStampViewModel
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object VideoThumbCache {
    val cache = LruCache<String, Bitmap>(24)
}

@Composable
fun GalleryScreen(
    viewModel: SiteStampViewModel,
    onBack: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
) {
    val allPhotos by viewModel.allPhotos.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTagKey by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importAndStampUri(uri)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportReportCsv(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CameraEvent.PhotoSaved -> snackbarHostState.showSnackbar(event.message)
                is CameraEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val filteredPhotos = remember(allPhotos, searchQuery, selectedTagKey) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val activeFilter = selectedTagKey?.lowercase(Locale.getDefault())
        allPhotos.filter { photo ->
            val matchesTag = when {
                activeFilter == null -> true
                activeFilter == "__video__" -> photo.mediaType == "VIDEO"
                activeFilter.startsWith("phase:") ->
                    photo.phaseTag.equals(activeFilter.removePrefix("phase:"), ignoreCase = true)
                activeFilter.startsWith("weather:") ->
                    photo.weatherTag.equals(activeFilter.removePrefix("weather:"), ignoreCase = true)
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                photo.projectName.lowercase(Locale.getDefault()).contains(q) ||
                photo.caption.lowercase(Locale.getDefault()).contains(q) ||
                photo.addressLine.lowercase(Locale.getDefault()).contains(q) ||
                photo.inspectorName.lowercase(Locale.getDefault()).contains(q) ||
                photo.phaseTag.lowercase(Locale.getDefault()).contains(q) ||
                photo.weatherTag.lowercase(Locale.getDefault()).contains(q) ||
                photo.mediaType.lowercase(Locale.getDefault()).contains(q)
            matchesTag && matchesQuery
        }
    }

    Scaffold(
        containerColor = AsphaltBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = ObsidianSurface,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("gallery_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Site Media Log",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        val videoCount = remember(allPhotos) { allPhotos.count { it.mediaType == "VIDEO" } }
                        val photoCount = allPhotos.size - videoCount
                        val summaryText = buildList {
                            if (photoCount > 0 || videoCount == 0) {
                                add("$photoCount ${if (photoCount == 1) "photo" else "photos"}")
                            }
                            if (videoCount > 0) {
                                add("$videoCount ${if (videoCount == 1) "video" else "videos"}")
                            }
                        }.joinToString(" • ")
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (allPhotos.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                csvExportLauncher.launch("sitestamp_report_$stamp.csv")
                            },
                            modifier = Modifier.testTag("export_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = "Export CSV report",
                                tint = SafetyAmber,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessing,
                        border = BorderStroke(1.dp, SafetyAmber.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .padding(end = 6.dp)
                            .testTag("import_photo_button"),
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = SafetyAmber,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.cd_import_photo),
                                tint = SafetyAmber,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Stamp",
                            style = MaterialTheme.typography.labelLarge.copy(color = SafetyAmber),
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
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            if (allPhotos.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search project, tag, cuaca, address…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SafetyAmber,
                        unfocusedBorderColor = SlateOutline,
                        focusedContainerColor = GraphiteCard,
                        unfocusedContainerColor = GraphiteCard,
                        cursorColor = SafetyAmber,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("gallery_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedTagKey == null,
                        onClick = { selectedTagKey = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafetyAmber.copy(alpha = 0.2f),
                            selectedLabelColor = SafetyAmber,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedTagKey == null,
                            borderColor = SlateOutline,
                            selectedBorderColor = SafetyAmber,
                        ),
                    )
                    if (allPhotos.any { it.mediaType == "VIDEO" }) {
                        val videoActive = selectedTagKey == "__video__"
                        FilterChip(
                            selected = videoActive,
                            onClick = { selectedTagKey = if (videoActive) null else "__video__" },
                            label = { Text("Video") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (videoActive) SafetyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafetyAmber.copy(alpha = 0.2f),
                                selectedLabelColor = SafetyAmber,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = videoActive,
                                borderColor = SlateOutline,
                                selectedBorderColor = SafetyAmber,
                            ),
                        )
                    }
                    allTags.forEach { tag ->
                        val key = if (tag.category == TagCategory.WEATHER.name) {
                            "weather:${tag.name}"
                        } else {
                            "phase:${tag.name}"
                        }
                        val active = selectedTagKey == key
                        val tagColor = Color(tag.colorHex)
                        FilterChip(
                            selected = active,
                            onClick = { selectedTagKey = if (active) null else key },
                            label = { Text(tag.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(tagColor),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tagColor.copy(alpha = 0.2f),
                                selectedLabelColor = Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = SlateOutline,
                                selectedBorderColor = tagColor,
                            ),
                        )
                    }
                }
            }

            if (allPhotos.isEmpty()) {
                EmptyGalleryState(
                    onOpenCamera = onBack,
                    onImportPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
            } else if (filteredPhotos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No photos match your filter.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredPhotos, key = { it.id }) { photo ->
                        PhotoGridCard(
                            photo = photo,
                            onClick = { onOpenPhoto(photo.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoGridCard(
    photo: SitePhotoEntity,
    onClick: () -> Unit,
) {
    val isVideo = photo.mediaType == "VIDEO"
    val hasPhase = photo.phaseTag.isNotBlank() && !photo.phaseTag.equals("NONE", ignoreCase = true)
    val phaseColor = Color(photo.phaseColorHex)
    val shortDate = remember(photo.timestampMillis) {
        SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()).format(Date(photo.timestampMillis))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GraphiteCard,
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("photo_card_${photo.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isVideo) {
                val context = LocalContext.current
                var thumb by remember(photo.uriString) {
                    mutableStateOf(VideoThumbCache.cache.get(photo.uriString))
                }
                LaunchedEffect(photo.uriString) {
                    if (thumb == null) {
                        val extracted = withContext(Dispatchers.IO) {
                            val retriever = MediaMetadataRetriever()
                            runCatching {
                                retriever.setDataSource(context, Uri.parse(photo.uriString))
                                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            }.getOrNull().also {
                                runCatching { retriever.release() }
                            }
                        }
                        if (extracted != null) {
                            VideoThumbCache.cache.put(photo.uriString, extracted)
                            thumb = extracted
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1F2833), Color(0xFF0E1319))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    thumb?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = photo.caption.ifBlank { photo.projectName.ifBlank { "Site video" } },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircle,
                            contentDescription = "Play video",
                            tint = SafetyAmber.copy(alpha = 0.96f),
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }
            } else {
                AsyncImage(
                    model = photo.uriString,
                    contentDescription = photo.caption.ifBlank { photo.projectName.ifBlank { "Site photo" } },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Bottom gradient info scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .padding(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = shortDate,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = SafetyAmber,
                        ),
                        maxLines = 1,
                    )
                    if (photo.projectName.isNotBlank() || photo.caption.isNotBlank()) {
                        Text(
                            text = photo.projectName.ifBlank { photo.caption },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (photo.weatherTag.isNotBlank()) {
                        Text(
                            text = photo.weatherTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.82f),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (hasPhase) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(phaseColor)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = photo.phaseTag.take(10).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = AsphaltBlack,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            }

            if (isVideo) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = formatGalleryDuration(photo.durationSeconds),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

private fun formatGalleryDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
private fun EmptyGalleryState(
    onOpenCamera: () -> Unit,
    onImportPhoto: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.img_site_empty),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(18.dp)),
        )
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.empty_gallery_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_gallery_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onImportPhoto,
                border = BorderStroke(1.dp, SlateOutline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_import_button"),
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.import_stamp_cta))
            }
            Button(
                onClick = onOpenCamera,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyAmber,
                    contentColor = AsphaltBlack,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_open_camera_button"),
            ) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.empty_gallery_cta))
            }
        }
    }
}
