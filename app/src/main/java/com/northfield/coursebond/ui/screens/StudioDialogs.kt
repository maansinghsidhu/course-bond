package com.northfield.coursebond.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.LintelType
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.domain.OpeningKind
import com.northfield.coursebond.ui.WallAction

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddOpeningDialog(
    maxLengthFt: Double,
    maxHeightFt: Double,
    onDismiss: () -> Unit,
    onAdd: (WallAction.AddOpening) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(OpeningKind.WINDOW) }
    var widthText by remember { mutableStateOf("4.0") }
    var heightText by remember { mutableStateOf("3.5") }
    var sillText by remember { mutableStateOf("3.0") }
    var offsetText by remember { mutableStateOf("4.0") }
    var bearingIn by remember { mutableIntStateOf(6) }
    var lintelType by remember { mutableStateOf(LintelType.STEEL_ANGLE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_add_opening_title),
                modifier = Modifier.semantics { testTagsAsResourceId = true },
            )
        },
        text = {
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
                            selected = kind == k,
                            onClick = {
                                kind = k
                                if (k == OpeningKind.DOOR) sillText = "0.0"
                            },
                            label = { Text(k.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("chip_opening_${k.name}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.field_opening_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_opening_label"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it },
                        label = { Text(stringResource(R.string.field_width_ft)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_opening_width"),
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text(stringResource(R.string.field_height_ft)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_opening_height"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sillText,
                        onValueChange = { sillText = it },
                        enabled = kind != OpeningKind.DOOR,
                        label = { Text(stringResource(R.string.field_sill_ft)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_opening_sill"),
                    )
                    OutlinedTextField(
                        value = offsetText,
                        onValueChange = { offsetText = it },
                        label = { Text(stringResource(R.string.field_offset_ft)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_opening_offset"),
                    )
                }
                Text(text = stringResource(R.string.field_lintel_bearing))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 8).forEach { inches ->
                        FilterChip(
                            selected = bearingIn == inches,
                            onClick = { bearingIn = inches },
                            label = { Text("${inches}\"") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("chip_bearing_$inches"),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LintelType.entries.forEach { lt ->
                        FilterChip(
                            selected = lintelType == lt,
                            onClick = { lintelType = lt },
                            label = { Text(lt.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("chip_lintel_${lt.name}"),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = (widthText.toDoubleOrNull() ?: 3.0).coerceIn(0.5, maxLengthFt)
                    val h = (heightText.toDoubleOrNull() ?: 3.5).coerceIn(0.5, maxHeightFt)
                    val sill = (sillText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, maxHeightFt)
                    val off = (offsetText.toDoubleOrNull() ?: 2.0).coerceIn(0.0, maxLengthFt)
                    onAdd(
                        WallAction.AddOpening(
                            label = label.ifBlank { "${kind.label} ${w}x${h}" },
                            kind = kind,
                            widthFt = w,
                            heightFt = h,
                            sillFt = sill,
                            offsetFt = off,
                            bearingIn = bearingIn,
                            lintelType = lintelType,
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
    )
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun NewWallDialog(
    onDismiss: () -> Unit,
    onCreate: (WallAction.CreateWall) -> Unit,
) {
    var projectName by remember { mutableStateOf("") }
    var wallName by remember { mutableStateOf("") }
    var unitType by remember { mutableStateOf(MasonryUnitType.CMU_8) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_new_wall_title),
                modifier = Modifier.semantics { testTagsAsResourceId = true },
            )
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .semantics { testTagsAsResourceId = true },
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
        },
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
    )
}
