package com.northfield.coursebond.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.ExportFormatter
import com.northfield.coursebond.domain.WallSpecification
import com.northfield.coursebond.ui.AppAction
import com.northfield.coursebond.ui.CourseBondUiState
import com.northfield.coursebond.ui.WallAction
import com.northfield.coursebond.ui.theme.MetricSmallMonoStyle
import java.io.ByteArrayOutputStream
import java.io.InputStream

@Composable
fun ProjectsScreen(
    state: CourseBondUiState,
    onWallAction: (WallAction) -> Unit,
    onAppAction: (AppAction) -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var showNewWall by rememberSaveable { mutableStateOf(false) }

    val jsonImporter =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                val bounded =
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            readBoundedImportBytes(stream, ExportFormatter.MAX_IMPORT_BYTES)
                        }
                    }.getOrNull()
                if (bounded != null) {
                    onWallAction(WallAction.ImportJson(bounded))
                }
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
        ProjectVaultCard(
            state = state,
            onNewWall = { showNewWall = true },
            onImportJson = { jsonImporter.launch(arrayOf("application/json", "text/plain")) },
            onWallAction = onWallAction,
        )
        CustomPresetsCard(
            state = state,
            onWallAction = onWallAction,
            onUnlockPro = { onAppAction(AppAction.TogglePaywall(true)) },
        )
        CloudSyncCard(
            state = state,
            onSignIn = { activity?.let { onAppAction(AppAction.SignInGoogle(it)) } },
            onSignOut = { onAppAction(AppAction.SignOut) },
            onSyncNow = { onAppAction(AppAction.SyncCloud) },
            onUnlockPro = { onAppAction(AppAction.TogglePaywall(true)) },
        )
        SettingsCard(
            state = state,
            onAppAction = onAppAction,
            onOpenPrivacy = {
                val url = "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#course-bond"
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            },
        )
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showNewWall) {
        NewWallDialog(onDismiss = { showNewWall = false }, onCreate = { onWallAction(it) })
    }
}

@Composable
private fun ProjectVaultCard(
    state: CourseBondUiState,
    onNewWall: () -> Unit,
    onImportJson: () -> Unit,
    onWallAction: (WallAction) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.projects_vault_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onImportJson,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_import_json"),
                    ) {
                        Text(stringResource(R.string.action_import_json))
                    }
                    Button(
                        onClick = onNewWall,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_new_wall"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(stringResource(R.string.action_new_wall))
                    }
                }
            }
            if (state.walls.isEmpty()) {
                Text(
                    text = stringResource(R.string.projects_vault_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.walls.forEach { wall ->
                    WallVaultRow(
                        wall = wall,
                        isSelected = wall.id == state.activeWall.id,
                        onSelect = { onWallAction(WallAction.SelectWall(wall.id)) },
                        onDelete = { onWallAction(WallAction.DeleteWall(wall.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WallVaultRow(
    wall: WallSpecification,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(12.dp),
        color =
            if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        modifier = Modifier.fillMaxWidth().testTag("wall_item_${wall.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "${wall.projectName} · ${wall.wallName}", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = "${wall.wallLengthFt}×${wall.wallHeightFt} ft · ${wall.unitType.label}",
                    style = MetricSmallMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_delete_wall_${wall.id}"),
            ) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_wall))
            }
        }
    }
}

@Composable
private fun CustomPresetsCard(
    state: CourseBondUiState,
    onWallAction: (WallAction) -> Unit,
    onUnlockPro: () -> Unit,
) {
    var presetName by remember { mutableStateOf("") }
    var lengthText by remember { mutableStateOf("8.5") }
    var heightText by remember { mutableStateOf("2.625") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = stringResource(R.string.presets_title), style = MaterialTheme.typography.titleMedium)
            if (!state.isPro) {
                Text(
                    text = stringResource(R.string.presets_locked_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onUnlockPro,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_unlock_presets_pro"),
                ) {
                    Text(stringResource(R.string.action_unlock_pro))
                }
            } else {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text(stringResource(R.string.field_preset_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_preset_name"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lengthText,
                        onValueChange = { lengthText = it },
                        label = { Text(stringResource(R.string.field_preset_len_in)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text(stringResource(R.string.field_preset_height_in)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            onWallAction(
                                WallAction.SavePreset(
                                    name = presetName,
                                    lengthIn = lengthText.toDoubleOrNull() ?: 8.0,
                                    heightIn = heightText.toDoubleOrNull() ?: 2.625,
                                    depthIn = 3.625,
                                    mortarType = state.activeWall.mortarType,
                                ),
                            )
                            presetName = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_save_preset"),
                    ) {
                        Text(stringResource(R.string.action_save_preset))
                    }
                }
                state.customPresets.forEach { preset ->
                    OutlinedButton(
                        onClick = { onWallAction(WallAction.ApplyPreset(preset)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("${preset.name} (${preset.lengthIn}×${preset.heightIn}\")")
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudSyncCard(
    state: CourseBondUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onUnlockPro: () -> Unit,
) {
    val sync = state.cloudSyncState
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.projects_cloud_sync_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    if (sync.isSignedIn) {
                        stringResource(R.string.cloud_signed_in_as, sync.userEmail ?: "Member")
                    } else {
                        stringResource(R.string.cloud_sync_subtitle)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!state.isPro) {
                Button(
                    onClick = onUnlockPro,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_unlock_sync_pro"),
                ) {
                    Text(stringResource(R.string.action_unlock_pro))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!sync.isSignedIn) {
                        Button(
                            onClick = onSignIn,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_google_sign_in"),
                        ) {
                            Text(stringResource(R.string.action_google_sign_in))
                        }
                    } else {
                        Button(
                            onClick = onSyncNow,
                            enabled = !sync.isSyncing,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_sync_now"),
                        ) {
                            Text(stringResource(R.string.action_sync_now))
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sign_out"),
                        ) {
                            Text(stringResource(R.string.action_sign_out))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    state: CourseBondUiState,
    onAppAction: (AppAction) -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_dynamic_color),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.dynamicColorEnabled,
                    onCheckedChange = { onAppAction(AppAction.ToggleDynamicColor(it)) },
                    modifier = Modifier.testTag("switch_dynamic_color"),
                )
            }
            if (state.billingState.isDebugBuild) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.debug_pro_preview_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.debug_pro_preview_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.billingState.debugPreviewEnabled,
                        onCheckedChange = { onAppAction(AppAction.ToggleDebugPro(it)) },
                        modifier = Modifier.testTag("switch_debug_pro_preview"),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAppAction(AppAction.TogglePaywall(true)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_open_paywall"),
                ) {
                    val labelRes = if (state.isPro) R.string.action_pro_active else R.string.action_upgrade_pro
                    Text(stringResource(labelRes))
                }
                OutlinedButton(
                    onClick = onOpenPrivacy,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_privacy_policy"),
                ) {
                    Text(stringResource(R.string.action_privacy_policy))
                }
            }
        }
    }
}

private fun readBoundedImportBytes(
    stream: InputStream,
    maxBytes: Int,
): ByteArray? {
    val buffer = ByteArray(8192)
    val out = ByteArrayOutputStream()
    var total = 0
    while (true) {
        val read = stream.read(buffer)
        if (read <= 0) break
        total += read
        if (total > maxBytes) return null
        out.write(buffer, 0, read)
    }
    return out.toByteArray().takeIf { it.isNotEmpty() }
}
