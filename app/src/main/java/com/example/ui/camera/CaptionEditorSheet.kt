package com.example.ui.camera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CaptionPresetEntity
import com.example.data.local.SiteTagEntity
import com.example.model.StampConfig
import com.example.model.TagCategory
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptionEditorSheet(
    config: StampConfig,
    captionPresets: List<CaptionPresetEntity>,
    projectPresets: List<CaptionPresetEntity>,
    allTags: List<SiteTagEntity>,
    onDismiss: () -> Unit,
    onManageTags: () -> Unit,
    onApply: (
        project: String,
        caption: String,
        inspector: String,
        phaseName: String,
        phaseShort: String,
        phaseColorHex: Long,
        weatherName: String,
        weatherColorHex: Long,
    ) -> Unit,
    onSaveCaptionPreset: (text: String, phaseName: String) -> Unit,
    onSaveProjectPreset: (text: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var project by remember(config.projectName) { mutableStateOf(config.projectName) }
    var caption by remember(config.caption) { mutableStateOf(config.caption) }
    var inspector by remember(config.inspectorName) { mutableStateOf(config.inspectorName) }
    var phaseName by remember(config.phaseTagName) { mutableStateOf(config.phaseTagName) }
    var phaseShort by remember(config.phaseTagShort) { mutableStateOf(config.phaseTagShort) }
    var phaseColorHex by remember(config.phaseTagColorHex) { mutableLongStateOf(config.phaseTagColorHex) }
    var weatherName by remember(config.weatherTagName) { mutableStateOf(config.weatherTagName) }
    var weatherColorHex by remember(config.weatherTagColorHex) { mutableLongStateOf(config.weatherTagColorHex) }
    var tagSearch by remember { mutableStateOf("") }

    val q = tagSearch.trim().lowercase(Locale.getDefault())
    val phaseTags = remember(allTags, q) {
        allTags.filter {
            it.category == TagCategory.PHASE.name &&
                (q.isEmpty() || it.name.lowercase(Locale.getDefault()).contains(q) ||
                    it.shortLabel.lowercase(Locale.getDefault()).contains(q))
        }
    }
    val weatherTags = remember(allTags, q) {
        allTags.filter {
            it.category == TagCategory.WEATHER.name &&
                (q.isEmpty() || it.name.lowercase(Locale.getDefault()).contains(q) ||
                    it.shortLabel.lowercase(Locale.getDefault()).contains(q))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SlateOutline),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Field Stamp Caption & Tags",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Burns directly onto your next photo & video",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_caption_sheet"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            // Search tags + manage tags shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = tagSearch,
                    onValueChange = { tagSearch = it },
                    placeholder = { Text("Cari tags (before, cerah, hujan…)") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (tagSearch.isNotEmpty()) {
                            IconButton(onClick = { tagSearch = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = fieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("caption_tag_search_input"),
                )
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onManageTags()
                    },
                    border = BorderStroke(1.dp, SafetyAmber.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyAmber),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("open_manage_tags_button"),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Manage tags", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tags")
                }
            }

            // Phase / Status tags
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Label, contentDescription = null, tint = SafetyAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = "STATUS / PHASE TAG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = phaseName.isBlank(),
                        onClick = {
                            phaseName = ""
                            phaseShort = ""
                        },
                        label = { Text("None") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SlateOutline,
                            selectedLabelColor = Color.White,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = phaseName.isBlank(),
                            borderColor = SlateOutline,
                            selectedBorderColor = Color.White.copy(alpha = 0.5f),
                        ),
                    )
                    phaseTags.forEach { tag ->
                        val selected = phaseName.equals(tag.name, ignoreCase = true)
                        val c = Color(tag.colorHex)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                phaseName = tag.name
                                phaseShort = tag.shortLabel
                                phaseColorHex = tag.colorHex
                            },
                            label = { Text(tag.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateOutline,
                                selectedBorderColor = c,
                            ),
                        )
                    }
                }
            }

            // Weather / Cuaca tags
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.Cloud, contentDescription = null, tint = SafetyAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = "CUACA / WEATHER TAG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = weatherName.isBlank(),
                        onClick = { weatherName = "" },
                        label = { Text("None") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SlateOutline,
                            selectedLabelColor = Color.White,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = weatherName.isBlank(),
                            borderColor = SlateOutline,
                            selectedBorderColor = Color.White.copy(alpha = 0.5f),
                        ),
                    )
                    weatherTags.forEach { tag ->
                        val selected = weatherName.equals(tag.name, ignoreCase = true)
                        val c = Color(tag.colorHex)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                weatherName = tag.name
                                weatherColorHex = tag.colorHex
                            },
                            label = { Text(tag.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateOutline,
                                selectedBorderColor = c,
                            ),
                        )
                    }
                }
            }

            // Project / Site name
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = project,
                    onValueChange = { project = it },
                    label = { Text("Project / Site Name") },
                    placeholder = { Text("e.g. Harbor Tower — Level 4 East") },
                    leadingIcon = { Icon(Icons.Outlined.Business, contentDescription = null) },
                    trailingIcon = {
                        if (project.isNotBlank()) {
                            IconButton(
                                onClick = { onSaveProjectPreset(project) },
                                modifier = Modifier.testTag("save_project_preset_btn"),
                            ) {
                                Icon(
                                    Icons.Outlined.AddCircleOutline,
                                    contentDescription = "Save project preset",
                                    tint = SafetyAmber,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = fieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_name_input"),
                )
                if (projectPresets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        projectPresets.forEach { preset ->
                            Surface(
                                color = GraphiteCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { project = preset.text },
                            ) {
                                Text(
                                    text = preset.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Custom Caption / Field Note
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Custom Caption / Note") },
                    placeholder = { Text("e.g. Rebar spacing checked at grid B-4") },
                    leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                    trailingIcon = {
                        if (caption.isNotBlank()) {
                            IconButton(
                                onClick = { onSaveCaptionPreset(caption, phaseName.ifBlank { "NONE" }) },
                                modifier = Modifier.testTag("save_caption_preset_btn"),
                            ) {
                                Icon(
                                    Icons.Outlined.AddCircleOutline,
                                    contentDescription = "Save caption template",
                                    tint = SafetyAmber,
                                )
                            }
                        }
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("caption_input"),
                )

                if (captionPresets.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "QUICK TEMPLATES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (caption.isNotBlank()) {
                            TextButton(onClick = { caption = "" }) {
                                Text("Clear", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        captionPresets.forEach { preset ->
                            Surface(
                                color = GraphiteCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (caption == preset.text) SafetyAmber else SlateOutline,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        caption = preset.text
                                        val match = allTags.firstOrNull {
                                            it.name.equals(preset.phaseTag, ignoreCase = true)
                                        }
                                        if (match != null) {
                                            phaseName = match.name
                                            phaseShort = match.shortLabel
                                            phaseColorHex = match.colorHex
                                        }
                                    },
                            ) {
                                Text(
                                    text = preset.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Inspector / Recorded By
            OutlinedTextField(
                value = inspector,
                onValueChange = { inspector = it },
                label = { Text("Inspector / Crew (Optional)") },
                placeholder = { Text("e.g. J. Ramirez • PE #4092") },
                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                singleLine = true,
                colors = fieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_input"),
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        project = ""
                        caption = ""
                        inspector = ""
                        phaseName = ""
                        phaseShort = ""
                        weatherName = ""
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("reset_fields_button"),
                ) {
                    Text("Clear All", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        onApply(
                            project,
                            caption,
                            inspector,
                            phaseName,
                            phaseShort,
                            phaseColorHex,
                            weatherName,
                            weatherColorHex,
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyAmber,
                        contentColor = AsphaltBlack,
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(52.dp)
                        .testTag("apply_caption_button"),
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Apply Stamp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SafetyAmber,
    unfocusedBorderColor = SlateOutline,
    focusedLabelColor = SafetyAmber,
    cursorColor = SafetyAmber,
    focusedContainerColor = GraphiteCard,
    unfocusedContainerColor = GraphiteCard,
)
