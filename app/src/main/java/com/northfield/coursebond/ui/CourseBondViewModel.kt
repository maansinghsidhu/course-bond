package com.northfield.coursebond.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.coursebond.data.ai.WallAssessmentResult
import com.northfield.coursebond.data.billing.AppTier
import com.northfield.coursebond.data.billing.BillingPlan
import com.northfield.coursebond.data.billing.BillingUiState
import com.northfield.coursebond.data.local.AiInspectionEntity
import com.northfield.coursebond.data.local.CustomPresetEntity
import com.northfield.coursebond.data.local.UserPreferences
import com.northfield.coursebond.data.local.WallMappers
import com.northfield.coursebond.data.sync.CloudSyncState
import com.northfield.coursebond.domain.BidCostConfig
import com.northfield.coursebond.domain.BondPattern
import com.northfield.coursebond.domain.LintelType
import com.northfield.coursebond.domain.MasonryBidSummary
import com.northfield.coursebond.domain.MasonryCalculator
import com.northfield.coursebond.domain.MasonryEstimate
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.domain.MortarJointSize
import com.northfield.coursebond.domain.MortarType
import com.northfield.coursebond.domain.OpeningKind
import com.northfield.coursebond.domain.RebarGroutSpacing
import com.northfield.coursebond.domain.WallOpening
import com.northfield.coursebond.domain.WallSpecification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class StudioDestination {
    STUDIO,
    SCHEDULE,
    INSPECTOR,
    PROJECTS,
}

sealed interface WallAction {
    data class SelectWall(val wallId: String) : WallAction

    data class CreateWall(
        val projectName: String,
        val wallName: String,
        val unitType: MasonryUnitType = MasonryUnitType.CMU_8,
    ) : WallAction

    data class DeleteWall(val wallId: String) : WallAction

    data class SetUnitType(val unitType: MasonryUnitType) : WallAction

    data class SetBondPattern(val bondPattern: BondPattern) : WallAction

    data class SetDimensions(val lengthFt: Double, val heightFt: Double) : WallAction

    data class StepCourses(val deltaCourses: Int) : WallAction

    data class SetMortar(val jointSize: MortarJointSize, val mortarType: MortarType) : WallAction

    data class SetReinforcement(val rebarSpacing: RebarGroutSpacing, val includeWire: Boolean) : WallAction

    data class AddOpening(
        val label: String,
        val kind: OpeningKind,
        val widthFt: Double,
        val heightFt: Double,
        val sillFt: Double,
        val offsetFt: Double,
        val bearingIn: Int,
        val lintelType: LintelType,
    ) : WallAction

    data class RemoveOpening(val openingId: String) : WallAction

    data class ApplyPreset(val preset: CustomPresetEntity) : WallAction

    data class SavePreset(
        val name: String,
        val lengthIn: Double,
        val heightIn: Double,
        val depthIn: Double,
        val mortarType: MortarType,
    ) : WallAction

    data class SelectOpening(val opening: WallOpening?) : WallAction

    data class ImportJson(val rawBytes: ByteArray) : WallAction
}

sealed interface AppAction {
    data class Navigate(val destination: StudioDestination) : AppAction

    data class TogglePaywall(val show: Boolean) : AppAction

    data class ToggleDynamicColor(val enabled: Boolean) : AppAction

    data class ToggleDebugPro(val enabled: Boolean) : AppAction

    data class UpdateBidConfig(val config: BidCostConfig) : AppAction

    data object GenerateBidPdf : AppAction

    data object ClearPdf : AppAction

    data class AssessPhoto(val uri: Uri?, val wallLabel: String) : AppAction

    data class LaunchPurchase(val activity: Activity, val plan: BillingPlan) : AppAction

    data object RestorePurchases : AppAction

    data class SignInGoogle(val activity: Activity) : AppAction

    data object SignOut : AppAction

    data object SyncCloud : AppAction

    data object RetryLoad : AppAction

    data object ClearMessages : AppAction
}

data class CourseBondUiState(
    val isLoading: Boolean = true,
    val destination: StudioDestination = StudioDestination.STUDIO,
    val walls: List<WallSpecification> = emptyList(),
    val activeWall: WallSpecification = WallSpecification(),
    val estimate: MasonryEstimate = MasonryCalculator.calculate(WallSpecification()),
    val bidCostConfig: BidCostConfig = BidCostConfig(),
    val bidSummary: MasonryBidSummary =
        MasonryCalculator.calculateBid(MasonryCalculator.calculate(WallSpecification()), BidCostConfig()),
    val customPresets: List<CustomPresetEntity> = emptyList(),
    val inspections: List<AiInspectionEntity> = emptyList(),
    val latestAssessment: WallAssessmentResult? = null,
    val isAssessingPhoto: Boolean = false,
    val selectedOpeningId: String? = null,
    val dynamicColorEnabled: Boolean = false,
    val billingState: BillingUiState = BillingUiState(),
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val showPaywallSheet: Boolean = false,
    val generatedPdfFile: File? = null,
    val toastMessage: String? = null,
    val errorMessage: String? = null,
) {
    val isPro: Boolean
        get() = billingState.tier == AppTier.PRO
}

class CourseBondViewModel(application: Application) : AndroidViewModel(application) {
    private val coordinator = MasonryWorkspaceCoordinator(application)
    private val localUiState = MutableStateFlow(LocalInteractionState())

    private data class LocalInteractionState(
        val isInitialized: Boolean = false,
        val destination: StudioDestination = StudioDestination.STUDIO,
        val selectedOpeningId: String? = null,
        val latestAssessment: WallAssessmentResult? = null,
        val isAssessingPhoto: Boolean = false,
        val showPaywallSheet: Boolean = false,
        val generatedPdfFile: File? = null,
        val toastMessage: String? = null,
        val errorMessage: String? = null,
    )

    private data class DomainBundle(
        val walls: List<WallSpecification>,
        val presets: List<CustomPresetEntity>,
        val inspections: List<AiInspectionEntity>,
        val prefs: UserPreferences,
    )

    private val domainFlow =
        combine(
            coordinator.dao.observeWalls(),
            coordinator.dao.observePresets(),
            coordinator.dao.observeInspections(),
            coordinator.prefsStore.preferencesFlow,
        ) { wallEntities, presets, inspections, prefs ->
            DomainBundle(wallEntities.map(WallMappers::toDomain), presets, inspections, prefs)
        }

    val uiState: StateFlow<CourseBondUiState> =
        combine(
            domainFlow,
            coordinator.entitlementRepo.state,
            coordinator.cloudSyncRepo.state,
            localUiState,
        ) { domain, billing, sync, local ->
            val activeWall =
                domain.walls.firstOrNull { it.id == domain.prefs.activeWallId }
                    ?: domain.walls.firstOrNull()
                    ?: WallSpecification()
            val estimate = MasonryCalculator.calculate(activeWall)
            val bidSummary = MasonryCalculator.calculateBid(estimate, domain.prefs.bidCostConfig)
            CourseBondUiState(
                isLoading = !local.isInitialized,
                destination = local.destination,
                walls = domain.walls,
                activeWall = activeWall,
                estimate = estimate,
                bidCostConfig = domain.prefs.bidCostConfig,
                bidSummary = bidSummary,
                customPresets = domain.presets,
                inspections = domain.inspections,
                latestAssessment = local.latestAssessment,
                isAssessingPhoto = local.isAssessingPhoto,
                selectedOpeningId = local.selectedOpeningId,
                dynamicColorEnabled = domain.prefs.dynamicColorEnabled,
                billingState = billing,
                cloudSyncState = sync,
                showPaywallSheet = local.showPaywallSheet,
                generatedPdfFile = local.generatedPdfFile,
                toastMessage = local.toastMessage ?: billing.statusMessage ?: sync.statusMessage,
                errorMessage = local.errorMessage,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourseBondUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.seedInitialWallIfEmpty()
            localUiState.update { it.copy(isInitialized = true) }
        }
    }

    fun onResume() {
        coordinator.entitlementRepo.refreshEntitlements()
        coordinator.cloudSyncRepo.refreshAuthState()
    }

    fun onWallAction(action: WallAction) {
        when (action) {
            is WallAction.SelectWall, is WallAction.CreateWall,
            is WallAction.DeleteWall, is WallAction.ImportJson,
            -> handleVaultAction(action)
            is WallAction.ApplyPreset, is WallAction.SavePreset -> handlePresetAction(action)
            is WallAction.SelectOpening -> localUiState.update { it.copy(selectedOpeningId = action.opening?.id) }
            else -> handleWallEditAction(action)
        }
    }

    fun onAppAction(action: AppAction) {
        when (action) {
            is AppAction.Navigate -> localUiState.update { it.copy(destination = action.destination) }
            is AppAction.TogglePaywall -> localUiState.update { it.copy(showPaywallSheet = action.show) }
            is AppAction.ToggleDynamicColor ->
                viewModelScope.launch { coordinator.prefsStore.setDynamicColor(action.enabled) }
            is AppAction.ToggleDebugPro ->
                viewModelScope.launch { coordinator.entitlementRepo.setDebugProPreview(action.enabled) }
            is AppAction.UpdateBidConfig ->
                viewModelScope.launch { coordinator.prefsStore.saveBidCostConfig(action.config) }
            AppAction.ClearPdf -> localUiState.update { it.copy(generatedPdfFile = null) }
            AppAction.ClearMessages -> {
                localUiState.update { it.copy(toastMessage = null, errorMessage = null) }
                coordinator.entitlementRepo.clearStatusMessage()
                coordinator.cloudSyncRepo.clearStatusMessage()
            }
            AppAction.RetryLoad ->
                viewModelScope.launch(Dispatchers.IO) {
                    localUiState.update { it.copy(errorMessage = null, isInitialized = false) }
                    coordinator.seedInitialWallIfEmpty()
                    localUiState.update { it.copy(isInitialized = true) }
                }
            else -> handleProOrBillingAction(action)
        }
    }

    private fun handleVaultAction(action: WallAction) {
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                is WallAction.SelectWall -> coordinator.selectWall(action.wallId)
                is WallAction.CreateWall -> {
                    val created = coordinator.createWall(action)
                    localUiState.update {
                        it.copy(
                            destination = StudioDestination.STUDIO,
                            selectedOpeningId = null,
                            toastMessage = created.wallName,
                        )
                    }
                }
                is WallAction.DeleteWall -> coordinator.deleteWall(action.wallId)
                is WallAction.ImportJson ->
                    coordinator.importJson(action.rawBytes)
                        .onSuccess { w -> localUiState.update { it.copy(toastMessage = w.wallName) } }
                        .onFailure { e -> localUiState.update { it.copy(errorMessage = e.message) } }
                else -> Unit
            }
        }
    }

    private fun handlePresetAction(action: WallAction) {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                is WallAction.ApplyPreset -> {
                    val snap = uiState.value
                    coordinator.saveUpdatedWall(snap.activeWall, snap.walls.isEmpty()) { wall ->
                        WallTransformHelper.applyPresetToWall(wall, action.preset)
                    }
                    localUiState.update { it.copy(destination = StudioDestination.STUDIO) }
                }
                is WallAction.SavePreset -> {
                    val preset = coordinator.savePreset(action)
                    localUiState.update { it.copy(toastMessage = preset.name) }
                }
                else -> Unit
            }
        }
    }

    private fun handleWallEditAction(action: WallAction) {
        val snap = uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.saveUpdatedWall(snap.activeWall, snap.walls.isEmpty()) { wall ->
                when (action) {
                    is WallAction.SetUnitType ->
                        wall.copy(
                            unitType = action.unitType,
                            useCustomUnit = false,
                            rebarSpacing = if (action.unitType.isCmu) wall.rebarSpacing else RebarGroutSpacing.NONE,
                        )
                    is WallAction.SetBondPattern -> wall.copy(bondPattern = action.bondPattern)
                    is WallAction.SetDimensions ->
                        wall.copy(
                            wallLengthFt = action.lengthFt.coerceIn(2.0, 250.0),
                            wallHeightFt = action.heightFt.coerceIn(2.0, 60.0),
                        )
                    is WallAction.StepCourses ->
                        WallTransformHelper.applyCourseStep(
                            wall,
                            snap.estimate.coursesCount,
                            snap.estimate.courseHeightIn,
                            action.deltaCourses,
                        )
                    is WallAction.SetMortar ->
                        wall.copy(jointSize = action.jointSize, mortarType = action.mortarType)
                    is WallAction.SetReinforcement ->
                        wall.copy(rebarSpacing = action.rebarSpacing, includeWireReinforcement = action.includeWire)
                    is WallAction.AddOpening -> {
                        val opening = WallTransformHelper.buildOpening(action)
                        localUiState.update { it.copy(selectedOpeningId = opening.id) }
                        wall.copy(openings = wall.openings + opening)
                    }
                    is WallAction.RemoveOpening -> {
                        localUiState.update {
                            if (it.selectedOpeningId == action.openingId) it.copy(selectedOpeningId = null) else it
                        }
                        wall.copy(openings = wall.openings.filterNot { it.id == action.openingId })
                    }
                    else -> wall
                }
            }
        }
    }

    private fun handleProOrBillingAction(action: AppAction) {
        when (action) {
            is AppAction.LaunchPurchase -> coordinator.entitlementRepo.launchPurchase(action.activity, action.plan)
            AppAction.RestorePurchases -> coordinator.entitlementRepo.restorePurchases()
            AppAction.SignOut -> coordinator.cloudSyncRepo.signOut()
            AppAction.GenerateBidPdf -> runIfPro {
                viewModelScope.launch {
                    coordinator.generatePdf(uiState.value)
                        .onSuccess { file ->
                            localUiState.update { it.copy(generatedPdfFile = file, toastMessage = file.name) }
                        }
                        .onFailure { e -> localUiState.update { it.copy(errorMessage = e.message) } }
                }
            }
            is AppAction.AssessPhoto -> runIfPro {
                viewModelScope.launch {
                    localUiState.update { it.copy(isAssessingPhoto = true, errorMessage = null) }
                    coordinator.assessAndSavePhoto(action.uri, action.wallLabel)
                        .onSuccess { res ->
                            localUiState.update { it.copy(isAssessingPhoto = false, latestAssessment = res) }
                        }
                        .onFailure { e ->
                            localUiState.update { it.copy(isAssessingPhoto = false, errorMessage = e.message) }
                        }
                }
            }
            is AppAction.SignInGoogle -> runIfPro {
                viewModelScope.launch { coordinator.cloudSyncRepo.signInWithGoogle(action.activity) }
            }
            AppAction.SyncCloud -> runIfPro {
                val snap = uiState.value
                viewModelScope.launch {
                    coordinator.cloudSyncRepo.syncToFirestore(snap.walls, snap.customPresets, snap.inspections)
                }
            }
            else -> Unit
        }
    }

    private inline fun runIfPro(block: () -> Unit) {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
        } else {
            block()
        }
    }
}
