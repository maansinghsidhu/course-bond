package com.northfield.coursebond.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.ExportFormatter
import com.northfield.coursebond.domain.MasonryEstimate
import com.northfield.coursebond.domain.WallSpecification
import com.northfield.coursebond.ui.AppAction
import com.northfield.coursebond.ui.CourseBondUiState
import com.northfield.coursebond.ui.theme.MetricMonoStyle
import com.northfield.coursebond.ui.theme.MetricSmallMonoStyle
import java.io.File
import java.util.Locale

@Composable
fun ScheduleScreen(
    state: CourseBondUiState,
    onAppAction: (AppAction) -> Unit,
) {
    val context = LocalContext.current
    val spec = state.activeWall
    val est = state.estimate

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BatchQuantitiesCard(spec = spec, estimate = est)
        ReinforcementScheduleCard(spec = spec, estimate = est)
        YardOrderExportCard(
            onCopyText = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText("CourseBond Order", ExportFormatter.toYardOrderText(spec, est)),
                )
            },
            onShareCsv = {
                shareTextFile(
                    context = context,
                    fileName = "CourseBond_YardOrder.csv",
                    mimeType = "text/csv",
                    content = ExportFormatter.toYardOrderCsv(spec, est),
                )
            },
            onShareJson = {
                shareTextFile(
                    context = context,
                    fileName = "CourseBond_WallSpec.json",
                    mimeType = "application/json",
                    content = ExportFormatter.encodeWallSpecJson(spec),
                )
            },
        )
        MortarMatrixCard(state = state, onUnlockPro = { onAppAction(AppAction.TogglePaywall(true)) })
        ProBidBuilderCard(
            state = state,
            onAppAction = onAppAction,
            onSharePdf = { file -> shareBinaryFile(context, file, "application/pdf") },
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun BatchQuantitiesCard(
    spec: WallSpecification,
    estimate: MasonryEstimate,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = stringResource(R.string.schedule_batch_title), style = MaterialTheme.typography.titleMedium)
            ScheduleLine(
                label = stringResource(R.string.schedule_units_order),
                value = "${estimate.totalUnitsToOrder} pcs (${estimate.halfUnitsEstimate} half)",
                tag = "val_schedule_units",
            )
            ScheduleLine(
                label = stringResource(R.string.schedule_premixed_80),
                value = "${estimate.premixed80LbBags} bags",
                tag = "val_schedule_80lb",
            )
            ScheduleLine(
                label = stringResource(R.string.schedule_premixed_70),
                value = "${estimate.premixed70LbBags} bags",
                tag = "val_schedule_70lb",
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text =
                    stringResource(
                        R.string.schedule_bulk_ratio_header,
                        spec.mortarType.code,
                        spec.mortarType.ratioDisplay,
                    ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            ScheduleLine(
                label = stringResource(R.string.schedule_portland_lime),
                value = "${estimate.bulkPortlandBags94Lb} Portland / ${estimate.bulkHydratedLimeBags50Lb} Lime",
                tag = "val_schedule_portland",
            )
            ScheduleLine(
                label = stringResource(R.string.schedule_mason_sand),
                value =
                    "${String.format(Locale.US, "%.2f", estimate.bulkMasonSandCuYd)} yd³ " +
                        "(${String.format(Locale.US, "%.2f", estimate.bulkSandTons)} t)",
                tag = "val_schedule_sand",
            )
        }
    }
}

@Composable
private fun ReinforcementScheduleCard(
    spec: WallSpecification,
    estimate: MasonryEstimate,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.schedule_reinforcement_title),
                style = MaterialTheme.typography.titleMedium,
            )
            ScheduleLine(
                label = stringResource(R.string.schedule_grout_volume, spec.rebarSpacing.label),
                value =
                    "${String.format(Locale.US, "%.2f", estimate.groutCuYd)} yd³ " +
                        "(${estimate.groutBags80Lb} bags)",
                tag = "val_schedule_grout",
            )
            ScheduleLine(
                label = stringResource(R.string.schedule_wire_rolls),
                value = "${estimate.wire10FtRolls} rolls (${estimate.wireReinforcementCourses} courses)",
                tag = "val_schedule_wire",
            )
            if (estimate.lintelSchedules.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                estimate.lintelSchedules.forEach { lintel ->
                    ScheduleLine(
                        label = lintel.label,
                        value = "${lintel.lintelSpec} (${lintel.bearingEachSideIn}\" brg)",
                        tag = "val_lintel_${lintel.openingId}",
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YardOrderExportCard(
    onCopyText: () -> Unit,
    onShareCsv: () -> Unit,
    onShareJson: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(R.string.schedule_export_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCopyText,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_copy_yard_order"),
                ) {
                    Text(stringResource(R.string.action_copy_order))
                }
                OutlinedButton(
                    onClick = onShareCsv,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_csv"),
                ) {
                    Text(stringResource(R.string.action_export_csv))
                }
                OutlinedButton(
                    onClick = onShareJson,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_json"),
                ) {
                    Text(stringResource(R.string.action_export_json))
                }
            }
        }
    }
}

@Composable
private fun MortarMatrixCard(
    state: CourseBondUiState,
    onUnlockPro: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.schedule_mortar_matrix_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (!state.isPro) {
                Text(
                    text = stringResource(R.string.pro_matrix_locked_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onUnlockPro,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_unlock_matrix_pro"),
                ) {
                    Text(stringResource(R.string.action_unlock_pro))
                }
            } else {
                state.estimate.mortarComparison.forEach { row ->
                    val sandTxt = String.format(Locale.US, "%.2f", row.sandCuYd)
                    val ratioTxt = row.mortarType.ratioDisplay
                    ScheduleLine(
                        label = "Type ${row.mortarType.code} (${row.mortarType.psi} PSI · $ratioTxt)",
                        value = "${row.portlandBags94Lb}P / ${row.limeBags50Lb}L / ${sandTxt}yd³",
                        tag = "matrix_row_${row.mortarType.name}",
                    )
                }
            }
        }
    }
}

@Composable
private fun ProBidBuilderCard(
    state: CourseBondUiState,
    onAppAction: (AppAction) -> Unit,
    onSharePdf: (File) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(R.string.schedule_pro_bid_title), style = MaterialTheme.typography.titleMedium)
            if (!state.isPro) {
                Text(
                    text = stringResource(R.string.pro_bid_locked_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onAppAction(AppAction.TogglePaywall(true)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_unlock_bid_pro"),
                ) {
                    Text(stringResource(R.string.action_unlock_pro))
                }
            } else {
                ProBidFormContent(state = state, onAppAction = onAppAction, onSharePdf = onSharePdf)
            }
        }
    }
}

@Composable
private fun ProBidFormContent(
    state: CourseBondUiState,
    onAppAction: (AppAction) -> Unit,
    onSharePdf: (File) -> Unit,
) {
    val cfg = state.bidCostConfig
    var clientName by remember(cfg.clientName) { mutableStateOf(cfg.clientName) }
    var laborText by remember(cfg.laborPerSqFtUsd) { mutableStateOf(cfg.laborPerSqFtUsd.toString()) }
    var scaffoldText by remember(cfg.scaffoldFlatUsd) { mutableStateOf(cfg.scaffoldFlatUsd.toString()) }

    OutlinedTextField(
        value = clientName,
        onValueChange = { next ->
            clientName = next
            onAppAction(AppAction.UpdateBidConfig(cfg.copy(clientName = next)))
        },
        label = { Text(stringResource(R.string.field_client_name)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_bid_client"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = laborText,
            onValueChange = { next ->
                laborText = next
                next.toDoubleOrNull()?.let { v ->
                    onAppAction(AppAction.UpdateBidConfig(cfg.copy(laborPerSqFtUsd = v)))
                }
            },
            label = { Text(stringResource(R.string.field_labor_rate)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_bid_labor"),
        )
        OutlinedTextField(
            value = scaffoldText,
            onValueChange = { next ->
                scaffoldText = next
                next.toDoubleOrNull()?.let { v ->
                    onAppAction(AppAction.UpdateBidConfig(cfg.copy(scaffoldFlatUsd = v)))
                }
            },
            label = { Text(stringResource(R.string.field_scaffold_fee)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_bid_scaffold"),
        )
    }
    Text(
        text =
            stringResource(
                R.string.bid_total_proposal,
                String.format(Locale.US, "$%,.2f", state.bidSummary.grandTotalUsd),
            ),
        style = MetricMonoStyle,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("val_bid_total"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { onAppAction(AppAction.GenerateBidPdf) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_generate_bid_pdf"),
        ) {
            Text(stringResource(R.string.action_generate_pdf_bid))
        }
        state.generatedPdfFile?.let { file ->
            OutlinedButton(
                onClick = { onSharePdf(file) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_share_bid_pdf"),
            ) {
                Text(stringResource(R.string.action_share_pdf))
            }
        }
    }
}

@Composable
private fun ScheduleLine(
    label: String,
    value: String,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
            text = value,
            style = MetricSmallMonoStyle,
            modifier = Modifier.testTag(tag),
        )
    }
}

private fun shareTextFile(
    context: Context,
    fileName: String,
    mimeType: String,
    content: String,
) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val out = File(dir, fileName)
    out.writeText(content)
    shareBinaryFile(context, out, mimeType)
}

private fun shareBinaryFile(
    context: Context,
    file: File,
    mimeType: String,
) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    context.startActivity(Intent.createChooser(intent, file.name))
}
