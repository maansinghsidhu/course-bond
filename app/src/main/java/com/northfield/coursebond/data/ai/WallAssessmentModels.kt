package com.northfield.coursebond.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class WallAssessmentResult(
    val wallLabel: String = "Existing Brick Wall",
    val bondPatternDetected: String = "Running Bond",
    val unitDimensionDetected: String = "Modular Brick (7-5/8 × 2-1/4 × 3-5/8\")",
    val mortarCondition: String = "Moderate weathering (3/8\" concave joint)",
    val repointingSeverity: String = "Moderate",
    val estimatedJointDepthIn: Double = 0.625,
    val recommendedMortarType: String = "Type N (1 : 1 : 6)",
    val repointingBagsPer100SqFt: Int = 5,
    val structuralNotes: String =
        "Rake deteriorated mortar back 5/8\" minimum before tuckpointing. Match Type N lime-rich blend.",
    val confidenceLabel: String = "Field Calibration",
    val isDemoFallback: Boolean = false,
)
