package com.northfield.coursebond.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.northfield.coursebond.data.ai.WallAssessmentResult
import com.northfield.coursebond.ui.AppAction
import com.northfield.coursebond.ui.CourseBondUiState
import com.northfield.coursebond.ui.theme.MetricSmallMonoStyle

@Composable
fun InspectorScreen(
    state: CourseBondUiState,
    onAppAction: (AppAction) -> Unit,
) {
    var wallLabel by rememberSaveable { mutableStateOf(state.activeWall.wallName) }
    val photoPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                onAppAction(AppAction.AssessPhoto(uri, wallLabel))
            }
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InspectorHeaderCard(
            isPro = state.isPro,
            isAssessing = state.isAssessingPhoto,
            wallLabel = wallLabel,
            onWallLabelChange = { wallLabel = it },
            onPickPhoto = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onSampleAssess = { onAppAction(AppAction.AssessPhoto(null, wallLabel)) },
            onUnlockPro = { onAppAction(AppAction.TogglePaywall(true)) },
        )

        state.latestAssessment?.let { result ->
            LatestAssessmentCard(result = result)
        }

        InspectionHistoryCard(state = state)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun InspectorHeaderCard(
    isPro: Boolean,
    isAssessing: Boolean,
    wallLabel: String,
    onWallLabelChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onSampleAssess: () -> Unit,
    onUnlockPro: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.inspector_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.inspector_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isPro) {
                Button(
                    onClick = onUnlockPro,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_unlock_inspector_pro"),
                ) {
                    Text(stringResource(R.string.action_unlock_pro))
                }
            } else {
                OutlinedTextField(
                    value = wallLabel,
                    onValueChange = onWallLabelChange,
                    label = { Text(stringResource(R.string.field_inspector_wall_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_inspector_label"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPickPhoto,
                        enabled = !isAssessing,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_pick_wall_photo"),
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                        Text(stringResource(R.string.action_pick_wall_photo))
                    }
                    OutlinedButton(
                        onClick = onSampleAssess,
                        enabled = !isAssessing,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_assess_sample_wall"),
                    ) {
                        Text(stringResource(R.string.action_sample_wall))
                    }
                }
                if (isAssessing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.inspector_analyzing),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestAssessmentCard(result: WallAssessmentResult) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().testTag("card_latest_assessment"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${result.wallLabel} · ${result.confidenceLabel}",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${result.bondPatternDetected} | ${result.unitDimensionDetected}",
                style = MetricSmallMonoStyle,
            )
            Text(
                text =
                    stringResource(
                        R.string.inspector_repointing_line,
                        result.repointingSeverity,
                        result.repointingBagsPer100SqFt,
                        result.recommendedMortarType,
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = result.structuralNotes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun InspectionHistoryCard(state: CourseBondUiState) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.inspector_history_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (state.inspections.isEmpty()) {
                Text(
                    text = stringResource(R.string.inspector_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.inspections.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(text = item.wallLabel, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text =
                                    "${item.bondPatternDetected} · ${item.recommendedMortarType} · " +
                                        "${item.repointingBagsPer100SqFt} bags/100sf",
                                style = MetricSmallMonoStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
