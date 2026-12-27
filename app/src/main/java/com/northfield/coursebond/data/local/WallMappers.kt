package com.northfield.coursebond.data.local

import com.northfield.coursebond.domain.BondPattern
import com.northfield.coursebond.domain.MasonryUnitType
import com.northfield.coursebond.domain.MortarJointSize
import com.northfield.coursebond.domain.MortarType
import com.northfield.coursebond.domain.RebarGroutSpacing
import com.northfield.coursebond.domain.WallOpening
import com.northfield.coursebond.domain.WallSpecification
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object WallMappers {
    private val json = Json { ignoreUnknownKeys = true }

    fun toDomain(entity: ProjectWallEntity): WallSpecification {
        val openings =
            runCatching {
                json.decodeFromString<List<WallOpening>>(entity.openingsJson)
            }.getOrDefault(emptyList())
        return WallSpecification(
            id = entity.id,
            projectName = entity.projectName,
            wallName = entity.wallName,
            unitType = enumOrDefault(entity.unitTypeName, MasonryUnitType.CMU_8),
            bondPattern = enumOrDefault(entity.bondPatternName, BondPattern.RUNNING),
            wallLengthFt = entity.wallLengthFt,
            wallHeightFt = entity.wallHeightFt,
            jointSize = enumOrDefault(entity.jointSizeName, MortarJointSize.THREE_EIGHTHS),
            mortarType = enumOrDefault(entity.mortarTypeName, MortarType.TYPE_S),
            rebarSpacing = enumOrDefault(entity.rebarSpacingName, RebarGroutSpacing.OC_32),
            includeWireReinforcement = entity.includeWireReinforcement,
            wasteOverridePercent = entity.wasteOverridePercent,
            openings = openings,
            useCustomUnit = entity.useCustomUnit,
            customUnitName = entity.customUnitName,
            customLengthIn = entity.customLengthIn,
            customHeightIn = entity.customHeightIn,
            customDepthIn = entity.customDepthIn,
            updatedAtEpochMs = entity.updatedAtEpochMs,
        )
    }

    fun toEntity(spec: WallSpecification): ProjectWallEntity {
        return ProjectWallEntity(
            id = spec.id,
            projectName = spec.projectName,
            wallName = spec.wallName,
            unitTypeName = spec.unitType.name,
            bondPatternName = spec.bondPattern.name,
            wallLengthFt = spec.wallLengthFt,
            wallHeightFt = spec.wallHeightFt,
            jointSizeName = spec.jointSize.name,
            mortarTypeName = spec.mortarType.name,
            rebarSpacingName = spec.rebarSpacing.name,
            includeWireReinforcement = spec.includeWireReinforcement,
            wasteOverridePercent = spec.wasteOverridePercent,
            openingsJson = json.encodeToString(spec.openings),
            useCustomUnit = spec.useCustomUnit,
            customUnitName = spec.customUnitName,
            customLengthIn = spec.customLengthIn,
            customHeightIn = spec.customHeightIn,
            customDepthIn = spec.customDepthIn,
            updatedAtEpochMs = spec.updatedAtEpochMs,
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(
        raw: String,
        fallback: T,
    ): T {
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
