package com.northfield.coursebond.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.coursebond.R
import com.northfield.coursebond.ui.components.CourseBondPaywallSheet
import com.northfield.coursebond.ui.screens.InspectorScreen
import com.northfield.coursebond.ui.screens.ProjectsScreen
import com.northfield.coursebond.ui.screens.ScheduleScreen
import com.northfield.coursebond.ui.screens.StudioScreen
import com.northfield.coursebond.ui.theme.CourseBondTheme

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CourseBondApp(
    state: CourseBondUiState,
    onWallAction: (WallAction) -> Unit,
    onAppAction: (AppAction) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onAppAction(AppAction.ClearMessages)
        }
    }

    CourseBondTheme(dynamicColor = state.dynamicColorEnabled) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true },
        ) {
            val useRail = maxWidth >= 600.dp
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    StudioTopBar(
                        state = state,
                        onOpenPaywall = { onAppAction(AppAction.TogglePaywall(true)) },
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        StudioBottomNav(
                            current = state.destination,
                            onSelect = { onAppAction(AppAction.Navigate(it)) },
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                ) {
                    if (useRail) {
                        StudioSideRail(
                            current = state.destination,
                            onSelect = { onAppAction(AppAction.Navigate(it)) },
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        MainContentRouter(
                            state = state,
                            onWallAction = onWallAction,
                            onAppAction = onAppAction,
                        )
                    }
                }
            }

            if (state.showPaywallSheet) {
                CourseBondPaywallSheet(
                    billingState = state.billingState,
                    onDismiss = { onAppAction(AppAction.TogglePaywall(false)) },
                    onPurchase = { act, plan -> onAppAction(AppAction.LaunchPurchase(act, plan)) },
                    onRestore = { onAppAction(AppAction.RestorePurchases) },
                    onToggleDebugPreview = { enabled -> onAppAction(AppAction.ToggleDebugPro(enabled)) },
                )
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    state: CourseBondUiState,
    onOpenPaywall: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${state.activeWall.projectName} · ${state.activeWall.wallName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AssistChip(
                onClick = onOpenPaywall,
                label = {
                    Text(
                        if (state.isPro) {
                            stringResource(R.string.badge_pro)
                        } else {
                            stringResource(R.string.badge_free)
                        },
                    )
                },
                modifier = Modifier.testTag("btn_header_tier_pill"),
            )
        }
    }
}

@Composable
private fun MainContentRouter(
    state: CourseBondUiState,
    onWallAction: (WallAction) -> Unit,
    onAppAction: (AppAction) -> Unit,
) {
    when {
        state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.testTag("loading_indicator"))
            }
        }
        state.errorMessage != null -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = state.errorMessage, style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = { onAppAction(AppAction.RetryLoad) }) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }
        }
        else -> {
            when (state.destination) {
                StudioDestination.STUDIO -> StudioScreen(state, onWallAction, onAppAction)
                StudioDestination.SCHEDULE -> ScheduleScreen(state, onAppAction)
                StudioDestination.INSPECTOR -> InspectorScreen(state, onAppAction)
                StudioDestination.PROJECTS -> ProjectsScreen(state, onWallAction, onAppAction)
            }
        }
    }
}

@Composable
private fun StudioBottomNav(
    current: StudioDestination,
    onSelect: (StudioDestination) -> Unit,
) {
    NavigationBar {
        navItems().forEach { (dest, labelRes, icon) ->
            val label = stringResource(labelRes)
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag("nav_${dest.name}"),
            )
        }
    }
}

@Composable
private fun StudioSideRail(
    current: StudioDestination,
    onSelect: (StudioDestination) -> Unit,
) {
    NavigationRail {
        navItems().forEach { (dest, labelRes, icon) ->
            val label = stringResource(labelRes)
            NavigationRailItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag("rail_${dest.name}"),
            )
        }
    }
}

private fun navItems(): List<Triple<StudioDestination, Int, ImageVector>> =
    listOf(
        Triple(StudioDestination.STUDIO, R.string.nav_studio, Icons.Default.Architecture),
        Triple(StudioDestination.SCHEDULE, R.string.nav_schedule, Icons.Default.Calculate),
        Triple(StudioDestination.INSPECTOR, R.string.nav_inspector, Icons.Default.CameraAlt),
        Triple(StudioDestination.PROJECTS, R.string.nav_projects, Icons.Default.FolderCopy),
    )
