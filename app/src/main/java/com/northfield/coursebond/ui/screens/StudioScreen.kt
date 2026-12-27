package com.northfield.coursebond.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.MasonryEstimate
import com.northfield.coursebond.domain.WallSpecification
import com.northfield.coursebond.ui.AppAction
import com.northfield.coursebond.ui.CourseBondUiState
import com.northfield.coursebond.ui.StudioDestination
import com.northfield.coursebond.ui.WallAction
import com.northfield.coursebond.ui.components.CourseElevationCanvasPanel
import com.northfield.coursebond.ui.theme.MetricMonoStyle
import com.northfield.coursebond.ui.theme.MetricSmallMonoStyle
import java.util.Locale

@Composable
fun StudioScreen(
    state: CourseBondUiState,
    onWallAction: (WallAction) -> Unit,
    onAppAction: (AppAction) -> Unit,
) {
    var showAddOpening by rememberSaveable { mutableStateOf(false) }
    var showNewWall by rememberSaveable { mutableStateOf(false) }

    if (state.walls.isEmpty()) {
        EmptyStudioState(
            onCreateFirstWall = { showNewWall = true },
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideSplit = maxWidth >= 600.dp
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isWideSplit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CourseElevationCanvasPanel(
                            spec = state.activeWall,
                            estimate = state.estimate,
                            selectedOpeningId = state.selectedOpeningId,
                            onSelectOpening = { onWallAction(WallAction.SelectOpening(it)) },
                            onStepCourses = { delta -> onWallAction(WallAction.StepCourses(delta)) },
                            modifier = Modifier.weight(1.25f),
                        )
                        LiveBatchSummaryCard(
                            spec = state.activeWall,
                            estimate = state.estimate,
                            onOpenSchedule = { onAppAction(AppAction.Navigate(StudioDestination.SCHEDULE)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    CourseElevationCanvasPanel(
                        spec = state.activeWall,
                        estimate = state.estimate,
                        selectedOpeningId = state.selectedOpeningId,
                        onSelectOpening = { onWallAction(WallAction.SelectOpening(it)) },
                        onStepCourses = { delta -> onWallAction(WallAction.StepCourses(delta)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KpiStripRow(spec = state.activeWall, estimate = state.estimate)
                }

                UnitAndBondDock(spec = state.activeWall, onWallAction = onWallAction)
                DimensionsAndJointDock(spec = state.activeWall, onWallAction = onWallAction)
                ReinforcementAndOpeningsDock(
                    spec = state.activeWall,
                    estimate = state.estimate,
                    selectedOpeningId = state.selectedOpeningId,
                    onOpenAddOpening = { showAddOpening = true },
                    onWallAction = onWallAction,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAddOpening) {
        AddOpeningDialog(
            maxLengthFt = state.activeWall.wallLengthFt,
            maxHeightFt = state.activeWall.wallHeightFt,
            onDismiss = { showAddOpening = false },
            onAdd = { onWallAction(it) },
        )
    }

    if (showNewWall) {
        NewWallDialog(
            onDismiss = { showNewWall = false },
            onCreate = { onWallAction(it) },
        )
    }
}

@Composable
private fun EmptyStudioState(onCreateFirstWall: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.empty_studio_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_studio_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onCreateFirstWall,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_create_first_wall"),
        ) {
            Text(stringResource(R.string.action_create_first_wall))
        }
    }
}

@Composable
private fun KpiStripRow(
    spec: WallSpecification,
    estimate: MasonryEstimate,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KpiTile(
            label = stringResource(R.string.kpi_units),
            value = "${estimate.totalUnitsToOrder}",
            sub =
                stringResource(
                    R.string.kpi_units_sub,
                    estimate.deductedUnits,
                    estimate.wasteUnits,
                ),
            tag = "kpi_total_units",
            modifier = Modifier.weight(1f),
        )
        KpiTile(
            label = stringResource(R.string.kpi_mortar_bags),
            value = "${estimate.premixed80LbBags}",
            sub = stringResource(R.string.kpi_mortar_sub, spec.mortarType.code, spec.mortarType.ratioDisplay),
            tag = "kpi_mortar_bags",
            modifier = Modifier.weight(1f),
        )
        KpiTile(
            label = stringResource(R.string.kpi_grout_yd),
            value = String.format(Locale.US, "%.2f", estimate.groutCuYd),
            sub = stringResource(R.string.kpi_grout_sub, estimate.groutedCellsCount),
            tag = "kpi_grout_yd",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    sub: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MetricMonoStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(tag),
            )
            Text(
                text = sub,
                style = MetricSmallMonoStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LiveBatchSummaryCard(
    spec: WallSpecification,
    estimate: MasonryEstimate,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.split_live_batch_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${estimate.totalUnitsToOrder} units (${estimate.coursesCount} courses)",
                style = MetricMonoStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("split_kpi_units"),
            )
            Text(
                text =
                    stringResource(
                        R.string.split_mortar_summary,
                        spec.mortarType.code,
                        spec.mortarType.ratioDisplay,
                        estimate.premixed80LbBags,
                        estimate.premixed70LbBags,
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.split_grout_wire_summary,
                        String.format(Locale.US, "%.2f", estimate.groutCuYd),
                        estimate.wire10FtRolls,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenSchedule,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_full_schedule"),
            ) {
                Text(stringResource(R.string.action_view_full_schedule))
            }
        }
    }
}
