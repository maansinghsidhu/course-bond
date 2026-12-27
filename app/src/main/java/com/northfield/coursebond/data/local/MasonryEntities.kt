package com.northfield.coursebond.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "project_walls")
data class ProjectWallEntity(
    @PrimaryKey val id: String,
    val projectName: String,
    val wallName: String,
    val unitTypeName: String,
    val bondPatternName: String,
    val wallLengthFt: Double,
    val wallHeightFt: Double,
    val jointSizeName: String,
    val mortarTypeName: String,
    val rebarSpacingName: String,
    val includeWireReinforcement: Boolean,
    val wasteOverridePercent: Double?,
    val openingsJson: String,
    val useCustomUnit: Boolean,
    val customUnitName: String,
    val customLengthIn: Double,
    val customHeightIn: Double,
    val customDepthIn: Double,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "custom_unit_presets")
data class CustomPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val lengthIn: Double,
    val heightIn: Double,
    val depthIn: Double,
    val defaultMortarTypeName: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_inspections")
data class AiInspectionEntity(
    @PrimaryKey val id: String,
    val wallLabel: String,
    val bondPatternDetected: String,
    val unitDimensionDetected: String,
    val mortarCondition: String,
    val recommendedMortarType: String,
    val repointingBagsPer100SqFt: Int,
    val structuralNotes: String,
    val isDemoFallback: Boolean,
    val createdAtEpochMs: Long,
)
