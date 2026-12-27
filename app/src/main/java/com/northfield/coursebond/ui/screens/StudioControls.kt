package com.northfield.coursebond.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.BondPattern
import com.northfield.coursebond.domain.MasonryEstimate
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.domain.MortarJointSize
import com.northfield.coursebond.domain.MortarType
import com.northfield.coursebond.domain.RebarGroutSpacing
import com.northfield.coursebond.domain.WallSpecification
import com.northfield.coursebond.ui.WallAction
import com.northfield.coursebond.ui.theme.MetricSmallMonoStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitAndBondDock(
    spec: WallSpecification,
    onWallAction: (WallAction) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.section_unit_and_bond),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MasonryUnitType.entries.forEach { unit ->
                    val shortName =
                        when (unit) {
                            MasonryUnitType.MODULAR_BRICK -> stringResource(R.string.unit_modular_brick)
                            MasonryUnitType.STANDARD_BRICK -> stringResource(R.string.unit_standard_brick)
                            MasonryUnitType.QUEEN_BRICK -> stringResource(R.string.unit_queen_brick)
                            MasonryUnitType.KING_BRICK -> stringResource(R.string.unit_king_brick)
                            MasonryUnitType.CMU_4 -> stringResource(R.string.unit_cmu_4)
                            MasonryUnitType.CMU_6 -> stringResource(R.string.unit_cmu_6)
                            MasonryUnitType.CMU_8 -> stringResource(R.string.unit_cmu_8)
                            MasonryUnitType.CMU_12 -> stringResource(R.string.unit_cmu_12)
                        }
                    FilterChip(
                        selected = !spec.useCustomUnit && spec.unitType == unit,
                        onClick = { onWallAction(WallAction.SetUnitType(unit)) },
                        label = { Text(shortName) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chip_unit_${unit.name}"),
                    )
                }
            }
            Text(
                text = stringResource(R.string.label_bond_pattern),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BondPattern.entries.forEach { pattern ->
                    val labelRes =
                        when (pattern) {
                            BondPattern.RUNNING -> R.string.bond_running
                            BondPattern.STACK -> R.string.bond_stack
                            BondPattern.FLEMISH -> R.string.bond_flemish
                        }
                    FilterChip(
                        selected = spec.bondPattern == pattern,
                        onClick = { onWallAction(WallAction.SetBondPattern(pattern)) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chip_bond_${pattern.name}"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DimensionsAndJointDock(
    spec: WallSpecification,
    onWallAction: (WallAction) -> Unit,
) {
    var lenText by remember(spec.id, spec.wallLengthFt) { mutableStateOf(spec.wallLengthFt.toString()) }
    var heightText by remember(spec.id, spec.wallHeightFt) { mutableStateOf(spec.wallHeightFt.toString()) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.section_wall_dimensions),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = lenText,
                    onValueChange = { raw ->
                        lenText = raw
                        raw.toDoubleOrNull()?.let { len ->
                            onWallAction(WallAction.SetDimensions(len, spec.wallHeightFt))
                        }
                    },
                    label = { Text(stringResource(R.string.field_wall_length_ft)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_wall_length"),
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { raw ->
                        heightText = raw
                        raw.toDoubleOrNull()?.let { h ->
                            onWallAction(WallAction.SetDimensions(spec.wallLengthFt, h))
                        }
                    },
                    label = { Text(stringResource(R.string.field_wall_height_ft)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_wall_height"),
                )
            }
            Text(
                text = stringResource(R.string.label_mortar_joint_and_type),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MortarJointSize.entries.forEach { joint ->
                    FilterChip(
                        selected = spec.jointSize == joint,
                        onClick = { onWallAction(WallAction.SetMortar(joint, spec.mortarType)) },
                        label = { Text(joint.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chip_joint_${joint.name}"),
                    )
                }
                MortarType.entries.forEach { type ->
                    FilterChip(
                        selected = spec.mortarType == type,
                        onClick = { onWallAction(WallAction.SetMortar(spec.jointSize, type)) },
                        label = { Text("Type ${type.code}") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("chip_mortar_${type.name}"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReinforcementAndOpeningsDock(
    spec: WallSpecification,
    estimate: MasonryEstimate,
    selectedOpeningId: String?,
    onOpenAddOpening: () -> Unit,
    onWallAction: (WallAction) -> Unit,
) {
    val isCmu = if (spec.useCustomUnit) spec.customHeightIn >= 5.0 else spec.unitType.isCmu

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.section_reinforcement_openings),
                style = MaterialTheme.typography.titleMedium,
            )
            if (isCmu) {
                Text(
                    text = stringResource(R.string.label_rebar_grout_spacing),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RebarGroutSpacing.entries.forEach { spacing ->
                        FilterChip(
                            selected = spec.rebarSpacing == spacing,
                            onClick = {
                                onWallAction(WallAction.SetReinforcement(spacing, spec.includeWireReinforcement))
                            },
                            label = { Text(spacing.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("chip_rebar_${spacing.name}"),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_ladder_wire_toggle),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = spec.includeWireReinforcement,
                    onCheckedChange = { checked ->
                        onWallAction(WallAction.SetReinforcement(spec.rebarSpacing, checked))
                    },
                    modifier = Modifier.testTag("switch_wire_reinforcement"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_openings_count, spec.openings.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                Button(
                    onClick = onOpenAddOpening,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_add_opening"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    Text(stringResource(R.string.action_add_opening))
                }
            }

            estimate.lintelSchedules.forEach { lintel ->
                val isSelected = lintel.openingId == selectedOpeningId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = lintel.label, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text =
                                    stringResource(
                                        R.string.opening_lintel_line,
                                        lintel.lintelSpec,
                                        lintel.bearingEachSideIn,
                                        lintel.deductedUnits,
                                    ),
                                style = MetricSmallMonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onWallAction(WallAction.RemoveOpening(lintel.openingId)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_remove_opening_${lintel.openingId}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.cd_remove_opening),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
