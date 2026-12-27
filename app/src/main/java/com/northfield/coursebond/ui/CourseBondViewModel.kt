package com.northfield.coursebond.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.coursebond.data.ai.WallAssessmentResult
import com.northfield.coursebond.data.ai.WallInspectionRepository
import com.northfield.coursebond.data.billing.AppTier
import com.northfield.coursebond.data.billing.BillingPlan
import com.northfield.coursebond.data.billing.BillingUiState
import com.northfield.coursebond.data.billing.EntitlementRepository
import com.northfield.coursebond.data.export.PdfBidGenerator
import com.northfield.coursebond.data.local.AiInspectionEntity
import com.northfield.coursebond.data.local.AppPreferencesStore
import com.northfield.coursebond.data.local.CourseBondDatabase
import com.northfield.coursebond.data.local.CustomPresetEntity
import com.northfield.coursebond.data.local.UserPreferences
import com.northfield.coursebond.data.local.WallMappers
import com.northfield.coursebond.data.sync.CloudSyncRepository
import com.northfield.coursebond.data.sync.CloudSyncState
import com.northfield.coursebond.domain.BidCostConfig
import com.northfield.coursebond.domain.BondPattern
import com.northfield.coursebond.domain.ExportFormatter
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
import com.northfield.coursebond.widget.CourseBatchGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.round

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
    private val db = CourseBondDatabase.getInstance(application)
    private val dao = db.masonryDao()
    private val prefsStore = AppPreferencesStore(application)
    private val entitlementRepo = EntitlementRepository(application, prefsStore)
    private val inspectionRepo = WallInspectionRepository(application)
    private val cloudSyncRepo = CloudSyncRepository(application)
    private val pdfGenerator = PdfBidGenerator(application)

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
            dao.observeWalls(),
            dao.observePresets(),
            dao.observeInspections(),
            prefsStore.preferencesFlow,
        ) { wallEntities, presets, inspections, prefs ->
            DomainBundle(
                walls = wallEntities.map(WallMappers::toDomain),
                presets = presets,
                inspections = inspections,
                prefs = prefs,
            )
        }

    val uiState: StateFlow<CourseBondUiState> =
        combine(
            domainFlow,
            entitlementRepo.state,
            cloudSyncRepo.state,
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
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CourseBondUiState(),
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            seedInitialWallIfEmpty()
            localUiState.update { it.copy(isInitialized = true) }
        }
    }

    fun onResume() {
        entitlementRepo.refreshEntitlements()
        cloudSyncRepo.refreshAuthState()
    }

    fun onWallAction(action: WallAction) {
        when (action) {
            is WallAction.SelectWall -> handleSelectWall(action.wallId)
            is WallAction.CreateWall -> handleCreateWall(action)
            is WallAction.DeleteWall -> handleDeleteWall(action.wallId)
            is WallAction.SetUnitType ->
                updateActiveWall {
                    it.copy(
                        unitType = action.unitType,
                        useCustomUnit = false,
                        rebarSpacing = if (action.unitType.isCmu) it.rebarSpacing else RebarGroutSpacing.NONE,
                    )
                }
            is WallAction.SetBondPattern -> updateActiveWall { it.copy(bondPattern = action.bondPattern) }
            is WallAction.SetDimensions ->
                updateActiveWall {
                    it.copy(
                        wallLengthFt = action.lengthFt.coerceIn(2.0, 250.0),
                        wallHeightFt = action.heightFt.coerceIn(2.0, 60.0),
                    )
                }
            is WallAction.StepCourses -> handleStepCourses(action.deltaCourses)
            is WallAction.SetMortar ->
                updateActiveWall { it.copy(jointSize = action.jointSize, mortarType = action.mortarType) }
            is WallAction.SetReinforcement ->
                updateActiveWall {
                    it.copy(rebarSpacing = action.rebarSpacing, includeWireReinforcement = action.includeWire)
                }
            is WallAction.AddOpening -> handleAddOpening(action)
            is WallAction.RemoveOpening -> {
                updateActiveWall { w -> w.copy(openings = w.openings.filterNot { it.id == action.openingId }) }
                localUiState.update {
                    if (it.selectedOpeningId == action.openingId) it.copy(selectedOpeningId = null) else it
                }
            }
            is WallAction.ApplyPreset -> handleApplyPreset(action.preset)
            is WallAction.SavePreset -> handleSavePreset(action)
            is WallAction.SelectOpening -> localUiState.update { it.copy(selectedOpeningId = action.opening?.id) }
            is WallAction.ImportJson -> handleImportJson(action.rawBytes)
        }
    }

    fun onAppAction(action: AppAction) {
        when (action) {
            is AppAction.Navigate -> localUiState.update { it.copy(destination = action.destination) }
            is AppAction.TogglePaywall -> localUiState.update { it.copy(showPaywallSheet = action.show) }
            is AppAction.ToggleDynamicColor -> viewModelScope.launch { prefsStore.setDynamicColor(action.enabled) }
            is AppAction.ToggleDebugPro -> viewModelScope.launch { entitlementRepo.setDebugProPreview(action.enabled) }
            is AppAction.UpdateBidConfig -> viewModelScope.launch { prefsStore.saveBidCostConfig(action.config) }
            AppAction.GenerateBidPdf -> handleGeneratePdf()
            AppAction.ClearPdf -> localUiState.update { it.copy(generatedPdfFile = null) }
            is AppAction.AssessPhoto -> handleAssessPhoto(action.uri, action.wallLabel)
            is AppAction.LaunchPurchase -> entitlementRepo.launchPurchase(action.activity, action.plan)
            AppAction.RestorePurchases -> entitlementRepo.restorePurchases()
            is AppAction.SignInGoogle -> handleSignIn(action.activity)
            AppAction.SignOut -> cloudSyncRepo.signOut()
            AppAction.SyncCloud -> handleSyncCloud()
            AppAction.RetryLoad -> {
                viewModelScope.launch(Dispatchers.IO) {
                    localUiState.update { it.copy(errorMessage = null, isInitialized = false) }
                    seedInitialWallIfEmpty()
                    localUiState.update { it.copy(isInitialized = true) }
                }
            }
            AppAction.ClearMessages -> {
                localUiState.update { it.copy(toastMessage = null, errorMessage = null) }
                entitlementRepo.clearStatusMessage()
                cloudSyncRepo.clearStatusMessage()
            }
        }
    }

    private fun handleSelectWall(wallId: String) {
        viewModelScope.launch {
            prefsStore.setActiveWallId(wallId)
            dao.getWallById(wallId)?.let { updateWidget(WallMappers.toDomain(it)) }
        }
    }

    private fun handleCreateWall(action: WallAction.CreateWall) {
        viewModelScope.launch(Dispatchers.IO) {
            val newId = "wall-${UUID.randomUUID().toString().take(8)}"
            val created =
                WallSpecification(
                    id = newId,
                    projectName = action.projectName.trim().ifBlank { "New Masonry Project" },
                    wallName = action.wallName.trim().ifBlank { "Wall ${uiState.value.walls.size + 1}" },
                    unitType = action.unitType,
                    rebarSpacing = if (action.unitType.isCmu) RebarGroutSpacing.OC_32 else RebarGroutSpacing.NONE,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            dao.upsertWall(WallMappers.toEntity(created))
            prefsStore.setActiveWallId(newId)
            updateWidget(created)
            localUiState.update {
                it.copy(
                    destination = StudioDestination.STUDIO,
                    selectedOpeningId = null,
                    toastMessage = created.wallName,
                )
            }
        }
    }

    private fun handleDeleteWall(wallId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteWall(wallId)
            val remaining = dao.observeWalls().first()
            val nextId = remaining.firstOrNull()?.id ?: ""
            prefsStore.setActiveWallId(nextId)
            remaining.firstOrNull()?.let { updateWidget(WallMappers.toDomain(it)) }
        }
    }

    private fun handleStepCourses(deltaCourses: Int) {
        val estimate = uiState.value.estimate
        val targetCourses = (estimate.coursesCount + deltaCourses).coerceIn(2, 120)
        val newHeightFt = ((targetCourses * estimate.courseHeightIn) / 12.0).coerceIn(1.5, 60.0)
        updateActiveWall { it.copy(wallHeightFt = round(newHeightFt * 100.0) / 100.0) }
    }

    private fun handleAddOpening(action: WallAction.AddOpening) {
        val opening =
            WallOpening(
                id = "open-${UUID.randomUUID().toString().take(6)}",
                label = action.label.trim().ifBlank { action.kind.label },
                kind = action.kind,
                offsetFromLeftFt = action.offsetFt,
                sillHeightFt = if (action.kind == OpeningKind.DOOR) 0.0 else action.sillFt,
                widthFt = action.widthFt,
                heightFt = action.heightFt,
                lintelBearingIn = action.bearingIn.coerceIn(4, 8),
                lintelType = action.lintelType,
            )
        updateActiveWall { it.copy(openings = it.openings + opening) }
        localUiState.update { it.copy(selectedOpeningId = opening.id) }
    }

    private fun handleApplyPreset(preset: CustomPresetEntity) {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        val mortar = runCatching { MortarType.valueOf(preset.defaultMortarTypeName) }.getOrDefault(MortarType.TYPE_S)
        updateActiveWall {
            it.copy(
                useCustomUnit = true,
                customUnitName = preset.name,
                customLengthIn = preset.lengthIn,
                customHeightIn = preset.heightIn,
                customDepthIn = preset.depthIn,
                mortarType = mortar,
            )
        }
        localUiState.update { it.copy(destination = StudioDestination.STUDIO) }
    }

    private fun handleSavePreset(action: WallAction.SavePreset) {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val preset =
                CustomPresetEntity(
                    id = "preset-${UUID.randomUUID().toString().take(8)}",
                    name = action.name.trim().ifBlank { "Regional Unit" },
                    lengthIn = action.lengthIn.coerceIn(3.0, 24.0),
                    heightIn = action.heightIn.coerceIn(1.5, 16.0),
                    depthIn = action.depthIn.coerceIn(2.0, 16.0),
                    defaultMortarTypeName = action.mortarType.name,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            dao.upsertPreset(preset)
            localUiState.update { it.copy(toastMessage = preset.name) }
        }
    }

    private fun handleImportJson(rawBytes: ByteArray) {
        ExportFormatter.decodeWallSpecJson(rawBytes).onSuccess { spec ->
            viewModelScope.launch(Dispatchers.IO) {
                val imported =
                    spec.copy(
                        id = "wall-${UUID.randomUUID().toString().take(8)}",
                        updatedAtEpochMs = System.currentTimeMillis(),
                    )
                dao.upsertWall(WallMappers.toEntity(imported))
                prefsStore.setActiveWallId(imported.id)
                updateWidget(imported)
                localUiState.update { it.copy(toastMessage = imported.wallName) }
            }
        }.onFailure { err ->
            localUiState.update { it.copy(errorMessage = err.message ?: "Invalid wall JSON") }
        }
    }

    private fun handleGeneratePdf() {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch {
            val snap = uiState.value
            runCatching {
                pdfGenerator.generateMasonryBidPdf(
                    spec = snap.activeWall,
                    estimate = snap.estimate,
                    costConfig = snap.bidCostConfig,
                    bidSummary = snap.bidSummary,
                )
            }.onSuccess { pdfFile ->
                localUiState.update { it.copy(generatedPdfFile = pdfFile, toastMessage = pdfFile.name) }
            }.onFailure { err ->
                localUiState.update { it.copy(errorMessage = err.message ?: "Unable to generate PDF") }
            }
        }
    }

    private fun handleAssessPhoto(
        uri: Uri?,
        wallLabel: String,
    ) {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch {
            localUiState.update { it.copy(isAssessingPhoto = true, errorMessage = null) }
            inspectionRepo.assessWallPhoto(uri, wallLabel).onSuccess { assessment ->
                val entity =
                    AiInspectionEntity(
                        id = "insp-${UUID.randomUUID().toString().take(8)}",
                        wallLabel = assessment.wallLabel,
                        bondPatternDetected = assessment.bondPatternDetected,
                        unitDimensionDetected = assessment.unitDimensionDetected,
                        mortarCondition = assessment.mortarCondition,
                        recommendedMortarType = assessment.recommendedMortarType,
                        repointingBagsPer100SqFt = assessment.repointingBagsPer100SqFt,
                        structuralNotes = assessment.structuralNotes,
                        isDemoFallback = assessment.isDemoFallback,
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                viewModelScope.launch(Dispatchers.IO) { dao.upsertInspection(entity) }
                localUiState.update { it.copy(isAssessingPhoto = false, latestAssessment = assessment) }
            }.onFailure { err ->
                localUiState.update {
                    it.copy(isAssessingPhoto = false, errorMessage = err.message ?: "Assessment failed")
                }
            }
        }
    }

    private fun handleSignIn(activity: Activity) {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch { cloudSyncRepo.signInWithGoogle(activity) }
    }

    private fun handleSyncCloud() {
        if (!uiState.value.isPro) {
            localUiState.update { it.copy(showPaywallSheet = true) }
            return
        }
        viewModelScope.launch {
            val snap = uiState.value
            cloudSyncRepo.syncToFirestore(snap.walls, snap.customPresets, snap.inspections)
        }
    }

    private fun updateActiveWall(transform: (WallSpecification) -> WallSpecification) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = uiState.value.activeWall
            val updated = transform(current).copy(updatedAtEpochMs = System.currentTimeMillis())
            dao.upsertWall(WallMappers.toEntity(updated))
            if (uiState.value.walls.isEmpty()) {
                prefsStore.setActiveWallId(updated.id)
            }
            updateWidget(updated)
        }
    }

    private suspend fun seedInitialWallIfEmpty() {
        if (dao.observeWalls().first().isEmpty()) {
            val starter =
                WallSpecification(
                    id = "default-wall",
                    projectName = "North Warehouse",
                    wallName = "South Facade",
                    unitType = MasonryUnitType.CMU_8,
                    bondPattern = BondPattern.RUNNING,
                    wallLengthFt = 24.0,
                    wallHeightFt = 10.0,
                    jointSize = MortarJointSize.THREE_EIGHTHS,
                    mortarType = MortarType.TYPE_S,
                    rebarSpacing = RebarGroutSpacing.OC_32,
                    includeWireReinforcement = true,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            dao.upsertWall(WallMappers.toEntity(starter))
            prefsStore.setActiveWallId(starter.id)
            updateWidget(starter)
        }
    }

    private suspend fun updateWidget(spec: WallSpecification) {
        val est = MasonryCalculator.calculate(spec)
        val unitShort = if (spec.unitType.isCmu) "blk" else "brk"
        prefsStore.updateWidgetState(
            title = spec.wallName,
            summary = "${est.totalUnitsToOrder} $unitShort · ${est.premixed80LbBags} bags (80lb)",
            ratio = "Type ${spec.mortarType.code} · ${spec.mortarType.ratioDisplay}",
        )
        runCatching { CourseBatchGlanceWidget().updateAll(getApplication()) }
    }
}
