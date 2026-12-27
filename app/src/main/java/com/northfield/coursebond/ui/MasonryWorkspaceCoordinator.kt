package com.northfield.coursebond.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.net.Uri
import androidx.glance.appwidget.updateAll
import com.northfield.coursebond.widget.CourseBatchGlanceWidget
import com.northfield.coursebond.widget.CourseBatchWidgetReceiver
import com.northfield.coursebond.data.ai.WallAssessmentResult
import com.northfield.coursebond.data.ai.WallInspectionRepository
import com.northfield.coursebond.data.billing.EntitlementRepository
import com.northfield.coursebond.data.export.PdfBidGenerator
import com.northfield.coursebond.data.local.AiInspectionEntity
import com.northfield.coursebond.data.local.AppPreferencesStore
import com.northfield.coursebond.data.local.CourseBondDatabase
import com.northfield.coursebond.data.local.CustomPresetEntity
import com.northfield.coursebond.data.local.WallMappers
import com.northfield.coursebond.data.sync.CloudSyncRepository
import com.northfield.coursebond.domain.BondPattern
import com.northfield.coursebond.domain.ExportFormatter
import com.northfield.coursebond.domain.MasonryCalculator
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.domain.MortarJointSize
import com.northfield.coursebond.domain.MortarType
import com.northfield.coursebond.domain.OpeningKind
import com.northfield.coursebond.domain.RebarGroutSpacing
import com.northfield.coursebond.domain.WallOpening
import com.northfield.coursebond.domain.WallSpecification
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.UUID
import kotlin.math.round

internal object WallTransformHelper {
    fun buildOpening(action: WallAction.AddOpening): WallOpening =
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

    fun applyCourseStep(
        wall: WallSpecification,
        estimateCourseCount: Int,
        courseHeightIn: Double,
        deltaCourses: Int,
    ): WallSpecification {
        val targetCourses = (estimateCourseCount + deltaCourses).coerceIn(2, 120)
        val newHeightFt = ((targetCourses * courseHeightIn) / 12.0).coerceIn(1.5, 60.0)
        return wall.copy(wallHeightFt = round(newHeightFt * 100.0) / 100.0)
    }

    fun applyPresetToWall(
        wall: WallSpecification,
        preset: CustomPresetEntity,
    ): WallSpecification {
        val mortar = runCatching { MortarType.valueOf(preset.defaultMortarTypeName) }.getOrDefault(MortarType.TYPE_S)
        return wall.copy(
            useCustomUnit = true,
            customUnitName = preset.name,
            customLengthIn = preset.lengthIn,
            customHeightIn = preset.heightIn,
            customDepthIn = preset.depthIn,
            mortarType = mortar,
        )
    }
}

internal class MasonryWorkspaceCoordinator(private val app: Application) {
    private val db = CourseBondDatabase.getInstance(app)
    val dao = db.masonryDao()
    val prefsStore = AppPreferencesStore(app)
    val entitlementRepo = EntitlementRepository(app, prefsStore)
    val inspectionRepo = WallInspectionRepository(app)
    val cloudSyncRepo = CloudSyncRepository(app)
    private val pdfGenerator = PdfBidGenerator(app)

    suspend fun seedInitialWallIfEmpty() {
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
            refreshWidget(starter)
        }
    }

    suspend fun selectWall(wallId: String) {
        prefsStore.setActiveWallId(wallId)
        dao.getWallById(wallId)?.let { refreshWidget(WallMappers.toDomain(it)) }
    }

    suspend fun createWall(action: WallAction.CreateWall): WallSpecification {
        val newId = "wall-${UUID.randomUUID().toString().take(8)}"
        val created =
            WallSpecification(
                id = newId,
                projectName = action.projectName.trim().ifBlank { "New Masonry Project" },
                wallName = action.wallName.trim().ifBlank { "Wall Elevation" },
                unitType = action.unitType,
                rebarSpacing = if (action.unitType.isCmu) RebarGroutSpacing.OC_32 else RebarGroutSpacing.NONE,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        dao.upsertWall(WallMappers.toEntity(created))
        prefsStore.setActiveWallId(newId)
        refreshWidget(created)
        return created
    }

    suspend fun deleteWall(wallId: String) {
        dao.deleteWall(wallId)
        val remaining = dao.observeWalls().first()
        prefsStore.setActiveWallId(remaining.firstOrNull()?.id ?: "")
        remaining.firstOrNull()?.let { refreshWidget(WallMappers.toDomain(it)) }
    }

    suspend fun saveUpdatedWall(
        current: WallSpecification,
        isEmptyVault: Boolean,
        transform: (WallSpecification) -> WallSpecification,
    ) {
        val updated = transform(current).copy(updatedAtEpochMs = System.currentTimeMillis())
        dao.upsertWall(WallMappers.toEntity(updated))
        if (isEmptyVault) prefsStore.setActiveWallId(updated.id)
        refreshWidget(updated)
    }

    suspend fun savePreset(action: WallAction.SavePreset): CustomPresetEntity {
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
        return preset
    }

    suspend fun importJson(rawBytes: ByteArray): Result<WallSpecification> {
        return ExportFormatter.decodeWallSpecJson(rawBytes).mapCatching { spec ->
            val imported =
                spec.copy(
                    id = "wall-${UUID.randomUUID().toString().take(8)}",
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            dao.upsertWall(WallMappers.toEntity(imported))
            prefsStore.setActiveWallId(imported.id)
            refreshWidget(imported)
            imported
        }
    }

    suspend fun generatePdf(state: CourseBondUiState): Result<File> =
        runCatching {
            pdfGenerator.generateMasonryBidPdf(
                spec = state.activeWall,
                estimate = state.estimate,
                costConfig = state.bidCostConfig,
                bidSummary = state.bidSummary,
            )
        }

    suspend fun assessAndSavePhoto(
        uri: Uri?,
        wallLabel: String,
    ): Result<WallAssessmentResult> {
        return inspectionRepo.assessWallPhoto(uri, wallLabel).onSuccess { assessment ->
            dao.upsertInspection(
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
                ),
            )
        }
    }

    private suspend fun refreshWidget(spec: WallSpecification) {
        val est = MasonryCalculator.calculate(spec)
        val unitShort = if (spec.unitType.isCmu) "blk" else "brk"
        prefsStore.updateWidgetState(
            title = spec.wallName,
            summary = "${est.totalUnitsToOrder} $unitShort · ${est.premixed80LbBags} bags (80lb)",
            ratio = "Type ${spec.mortarType.code} · ${spec.mortarType.ratioDisplay}",
        )
        runCatching {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, CourseBatchWidgetReceiver::class.java))
            if (ids.isNotEmpty()) {
                CourseBatchGlanceWidget().updateAll(app)
            }
        }
    }
}
