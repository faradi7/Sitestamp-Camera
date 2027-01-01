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
import androidx.compose.material.icons.outlined.EditNote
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CaptionPresetEntity
import com.example.model.PhaseTag
import com.example.model.StampConfig
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptionEditorSheet(
    config: StampConfig,
    captionPresets: List<CaptionPresetEntity>,
    projectPresets: List<CaptionPresetEntity>,
    onDismiss: () -> Unit,
    onApply: (project: String, caption: String, inspector: String, phase: PhaseTag) -> Unit,
    onSaveCaptionPreset: (text: String, phase: PhaseTag) -> Unit,
    onSaveProjectPreset: (text: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var project by remember(config.projectName) { mutableStateOf(config.projectName) }
    var caption by remember(config.caption) { mutableStateOf(config.caption) }
    var inspector by remember(config.inspectorName) { mutableStateOf(config.inspectorName) }
    var phase by remember(config.phaseTag) { mutableStateOf(config.phaseTag) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Field Stamp Caption",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Burns directly onto your next photo",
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

            // Phase tag picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PHASE TAG",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PhaseTag.entries.forEach { tag ->
                        val selected = phase == tag
                        FilterChip(
                            selected = selected,
                            onClick = { phase = tag },
                            label = {
                                Text(
                                    text = tag.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            leadingIcon = if (tag != PhaseTag.NONE) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(tag.color),
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tag.color.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateOutline,
                                selectedBorderColor = tag.color,
                            ),
                            modifier = Modifier.testTag("phase_chip_${tag.name.lowercase()}"),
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
                                onClick = { onSaveCaptionPreset(caption, phase) },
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
                            TextButton(
                                onClick = { caption = "" },
                                modifier = Modifier.testTag("clear_caption_btn"),
                            ) {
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
                            val tag = runCatching { PhaseTag.valueOf(preset.phaseTag) }
                                .getOrDefault(PhaseTag.NONE)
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
                                        if (tag != PhaseTag.NONE) phase = tag
                                    }
                                    .testTag("preset_chip_${preset.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (tag != PhaseTag.NONE) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(tag.color),
                                        )
                                    }
                                    Text(
                                        text = preset.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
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
                        phase = PhaseTag.NONE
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
                        onApply(project, caption, inspector, phase)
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
