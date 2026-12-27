package com.northfield.coursebond.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.LintelType
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.domain.OpeningKind
import com.northfield.coursebond.ui.WallAction

private data class OpeningFormState(
    val label: String = "",
    val kind: OpeningKind = OpeningKind.WINDOW,
    val widthText: String = "4.0",
    val heightText: String = "3.5",
    val sillText: String = "3.0",
    val offsetText: String = "4.0",
    val bearingIn: Int = 6,
    val lintelType: LintelType = LintelType.STEEL_ANGLE,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun StudioDialogShell(
    title: String,
    onDismiss: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    body: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .semantics { testTagsAsResourceId = true },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).heightIn(max = 620.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = title, style = MaterialTheme.typography.headlineSmall)
                    Box(modifier = Modifier.weight(1f, fill = false)) {
                        body()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        dismissButton()
                        Spacer(modifier = Modifier.widthIn(min = 8.dp))
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
fun AddOpeningDialog(
    maxLengthFt: Double,
    maxHeightFt: Double,
    onDismiss: () -> Unit,
    onAdd: (WallAction.AddOpening) -> Unit,
) {
    var form by remember { mutableStateOf(OpeningFormState()) }

    StudioDialogShell(
        title = stringResource(R.string.dialog_add_opening_title),
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val w = (form.widthText.toDoubleOrNull() ?: 3.0).coerceIn(0.5, maxLengthFt)
                    val h = (form.heightText.toDoubleOrNull() ?: 3.5).coerceIn(0.5, maxHeightFt)
                    val sill = (form.sillText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, maxHeightFt)
                    val off = (form.offsetText.toDoubleOrNull() ?: 2.0).coerceIn(0.0, maxLengthFt)
                    onAdd(
                        WallAction.AddOpening(
                            label = form.label.ifBlank { "${form.kind.label} ${w}x$h" },
                            kind = form.kind,
                            widthFt = w,
                            heightFt = h,
                            sillFt = sill,
                            offsetFt = off,
                            bearingIn = form.bearingIn,
                            lintelType = form.lintelType,
                        ),
                    )
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_save_opening"),
            ) {
                Text(stringResource(R.string.action_add_opening))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_cancel_opening"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        AddOpeningFormBody(form = form, onChange = { form = it })
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun AddOpeningFormBody(
    form: OpeningFormState,
    onChange: (OpeningFormState) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .semantics { testTagsAsResourceId = true },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OpeningKind.entries.forEach { k ->
                FilterChip(
                    selected = form.kind == k,
                    onClick = {
                        onChange(form.copy(kind = k, sillText = if (k == OpeningKind.DOOR) "0.0" else form.sillText))
                    },
                    label = { Text(k.label) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("chip_opening_${k.name}"),
                )
            }
        }
        OutlinedTextField(
            value = form.label,
            onValueChange = { onChange(form.copy(label = it)) },
            label = { Text(stringResource(R.string.field_opening_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_opening_label"),
        )
        OpeningDimensionFields(form = form, onChange = onChange)
        Text(text = stringResource(R.string.field_lintel_bearing))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(4, 6, 8).forEach { inches ->
                FilterChip(
                    selected = form.bearingIn == inches,
                    onClick = { onChange(form.copy(bearingIn = inches)) },
                    label = { Text("${inches}\"") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("chip_bearing_$inches"),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LintelType.entries.forEach { lt ->
                FilterChip(
                    selected = form.lintelType == lt,
                    onClick = { onChange(form.copy(lintelType = lt)) },
                    label = { Text(lt.label) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("chip_lintel_${lt.name}"),
                )
            }
        }
    }
}

@Composable
private fun OpeningDimensionFields(
    form: OpeningFormState,
    onChange: (OpeningFormState) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.widthText,
            onValueChange = { onChange(form.copy(widthText = it)) },
            label = { Text(stringResource(R.string.field_width_ft)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_opening_width"),
        )
        OutlinedTextField(
            value = form.heightText,
            onValueChange = { onChange(form.copy(heightText = it)) },
            label = { Text(stringResource(R.string.field_height_ft)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_opening_height"),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.sillText,
            onValueChange = { onChange(form.copy(sillText = it)) },
            enabled = form.kind != OpeningKind.DOOR,
            label = { Text(stringResource(R.string.field_sill_ft)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_opening_sill"),
        )
        OutlinedTextField(
            value = form.offsetText,
            onValueChange = { onChange(form.copy(offsetText = it)) },
            label = { Text(stringResource(R.string.field_offset_ft)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_opening_offset"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewWallDialog(
    onDismiss: () -> Unit,
    onCreate: (WallAction.CreateWall) -> Unit,
) {
    var projectName by remember { mutableStateOf("") }
    var wallName by remember { mutableStateOf("") }
    var unitType by remember { mutableStateOf(MasonryUnitType.CMU_8) }

    StudioDialogShell(
        title = stringResource(R.string.dialog_new_wall_title),
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onCreate(WallAction.CreateWall(projectName, wallName, unitType))
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_confirm_new_wall"),
            ) {
                Text(stringResource(R.string.action_create_wall))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                label = { Text(stringResource(R.string.field_project_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_new_project_name"),
            )
            OutlinedTextField(
                value = wallName,
                onValueChange = { wallName = it },
                label = { Text(stringResource(R.string.field_wall_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_new_wall_name"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    MasonryUnitType.MODULAR_BRICK,
                    MasonryUnitType.STANDARD_BRICK,
                    MasonryUnitType.CMU_8,
                    MasonryUnitType.CMU_12,
                ).forEach { unit ->
                    FilterChip(
                        selected = unitType == unit,
                        onClick = { unitType = unit },
                        label = { Text(unit.name.replace('_', ' ')) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}
