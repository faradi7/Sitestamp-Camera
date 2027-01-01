package com.example.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SiteTagEntity
import com.example.model.TagCategory
import com.example.ui.camera.CameraEvent
import com.example.ui.camera.SiteStampViewModel
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HazardRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TAG_SWATCH_COLORS = listOf(
    0xFFFFB020L, // Safety Amber
    0xFF38BDF8L, // Sky Blue
    0xFF10B981L, // Emerald
    0xFFF97316L, // Orange (Before)
    0xFFEF4444L, // Hazard Red
    0xFFA78BFAL, // Lavender
    0xFFFACC15L, // Sun Yellow (Cerah)
    0xFF94A3B8L, // Overcast Slate (Mendung)
)

@Composable
fun TagsManagerScreen(
    viewModel: SiteStampViewModel,
    onBack: () -> Unit,
) {
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<TagCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportTags(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importTags(uri)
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

    val filteredTags = remember(allTags, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        allTags.filter { tag ->
            val matchesCat = selectedCategory == null || tag.category == selectedCategory!!.name
            val matchesQuery = q.isEmpty() ||
                tag.name.lowercase(Locale.getDefault()).contains(q) ||
                tag.shortLabel.lowercase(Locale.getDefault()).contains(q) ||
                tag.category.lowercase(Locale.getDefault()).contains(q)
            matchesCat && matchesQuery
        }
    }

    Scaffold(
        containerColor = AsphaltBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = SafetyAmber,
                contentColor = AsphaltBlack,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("add_tag_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add new tag")
            }
        },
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
                        modifier = Modifier.testTag("tags_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage Tags",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "${allTags.size} tags (Status & Cuaca)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                        modifier = Modifier.testTag("import_tags_button"),
                    ) {
                        Icon(
                            Icons.Outlined.FileUpload,
                            contentDescription = stringResource(R.string.cd_import_tags),
                            tint = SafetyAmber,
                        )
                    }
                    IconButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("sitestamp_tags_$stamp.json")
                        },
                        modifier = Modifier.testTag("export_tags_button"),
                    ) {
                        Icon(
                            Icons.Outlined.FileDownload,
                            contentDescription = stringResource(R.string.cd_export_tags),
                            tint = SafetyAmber,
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
            // Search & Import/Export action bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari tags (mis. before, cerah, hujan)…") },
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
                    .testTag("tags_search_input"),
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
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Semua (${allTags.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SafetyAmber.copy(alpha = 0.2f),
                        selectedLabelColor = SafetyAmber,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedCategory == null,
                        borderColor = SlateOutline,
                        selectedBorderColor = SafetyAmber,
                    ),
                )
                TagCategory.entries.forEach { cat ->
                    val count = allTags.count { it.category == cat.name }
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = if (selected) null else cat },
                        label = { Text("${cat.label} ($count)") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (cat == TagCategory.WEATHER) Icons.Outlined.Cloud else Icons.Outlined.Label,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafetyAmber.copy(alpha = 0.2f),
                            selectedLabelColor = SafetyAmber,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = SlateOutline,
                            selectedBorderColor = SafetyAmber,
                        ),
                    )
                }
            }

            // Explicit Import / Export buttons row for quick discovery
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    border = BorderStroke(1.dp, SlateOutline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tags_import_btn"),
                ) {
                    Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import JSON")
                }
                OutlinedButton(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportLauncher.launch("sitestamp_tags_$stamp.json")
                    },
                    border = BorderStroke(1.dp, SafetyAmber.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyAmber),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tags_export_btn"),
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON")
                }
            }

            if (filteredTags.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Tidak ada tag yang cocok.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredTags, key = { it.id }) { tag ->
                        TagListItem(
                            tag = tag,
                            onDelete = { viewModel.deleteTag(tag.id) },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTagDialog(
            initialCategory = selectedCategory ?: TagCategory.PHASE,
            onDismiss = { showAddDialog = false },
            onAdd = { name, shortCode, category, colorHex ->
                viewModel.addTag(name, shortCode, category, colorHex)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun TagListItem(
    tag: SiteTagEntity,
    onDelete: () -> Unit,
) {
    val isWeather = tag.category == TagCategory.WEATHER.name
    val tagColor = Color(tag.colorHex)

    Surface(
        color = GraphiteCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tag_item_${tag.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isWeather) tagColor.copy(alpha = 0.22f) else tagColor)
                    .border(
                        width = if (isWeather) 1.dp else 0.dp,
                        color = if (isWeather) tagColor else Color.Transparent,
                        shape = RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = tag.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isWeather) tagColor else AsphaltBlack,
                    ),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                )
                Text(
                    text = if (isWeather) "Cuaca" else "Status / Phase",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_tag_${tag.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete tag ${tag.name}",
                    tint = HazardRed.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun AddTagDialog(
    initialCategory: TagCategory,
    onDismiss: () -> Unit,
    onAdd: (name: String, shortCode: String, category: TagCategory, colorHex: Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var shortCode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    var selectedColor by remember {
        mutableLongStateOf(
            if (initialCategory == TagCategory.WEATHER) 0xFF38BDF8L else 0xFFFFB020L
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Tambah Tag Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagCategory.entries.forEach { cat ->
                        val active = category == cat
                        FilterChip(
                            selected = active,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SafetyAmber.copy(alpha = 0.2f),
                                selectedLabelColor = SafetyAmber,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = SlateOutline,
                                selectedBorderColor = SafetyAmber,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Tag") },
                    placeholder = { Text(if (category == TagCategory.WEATHER) "mis. Badai, Terik" else "mis. Before, After, Bongkar") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_tag_name_input"),
                )

                OutlinedTextField(
                    value = shortCode,
                    onValueChange = { shortCode = it.take(8) },
                    label = { Text("Kode Pendek (Opsional)") },
                    placeholder = { Text(name.take(5).uppercase(Locale.getDefault()).ifBlank { "BFR" }) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_tag_short_input"),
                )

                Text(
                    text = "WARNA BADGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TAG_SWATCH_COLORS.forEach { hex ->
                        val selected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else SlateOutline,
                                    shape = CircleShape,
                                )
                                .clickable { selectedColor = hex },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, shortCode, category, selectedColor) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyAmber,
                    contentColor = AsphaltBlack,
                ),
                modifier = Modifier.testTag("confirm_add_tag_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
