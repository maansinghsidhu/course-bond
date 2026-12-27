package com.northfield.coursebond.domain

import kotlinx.serialization.Serializable

@Serializable
enum class MasonryUnitType(
    val displayKey: String,
    val actualLengthIn: Double,
    val actualHeightIn: Double,
    val actualDepthIn: Double,
    val isCmu: Boolean,
    val coreVolumeCuInPerUnit: Double,
    val label: String,
) {
    MODULAR_BRICK(
        displayKey = "modular_brick",
        actualLengthIn = 7.625,
        actualHeightIn = 2.25,
        actualDepthIn = 3.625,
        isCmu = false,
        coreVolumeCuInPerUnit = 0.0,
        label = "Modular Brick (7-5/8×2-1/4×3-5/8\")",
    ),
    STANDARD_BRICK(
        displayKey = "standard_brick",
        actualLengthIn = 8.0,
        actualHeightIn = 2.25,
        actualDepthIn = 3.625,
        isCmu = false,
        coreVolumeCuInPerUnit = 0.0,
        label = "Standard Brick (8×2-1/4×3-5/8\")",
    ),
    QUEEN_BRICK(
        displayKey = "queen_brick",
        actualLengthIn = 7.625,
        actualHeightIn = 2.75,
        actualDepthIn = 2.75,
        isCmu = false,
        coreVolumeCuInPerUnit = 0.0,
        label = "Queen Brick (7-5/8×2-3/4×2-3/4\")",
    ),
    KING_BRICK(
        displayKey = "king_brick",
        actualLengthIn = 9.625,
        actualHeightIn = 2.625,
        actualDepthIn = 2.75,
        isCmu = false,
        coreVolumeCuInPerUnit = 0.0,
        label = "King Brick (9-5/8×2-5/8×2-3/4\")",
    ),
    CMU_4(
        displayKey = "cmu_4",
        actualLengthIn = 15.625,
        actualHeightIn = 7.625,
        actualDepthIn = 3.625,
        isCmu = true,
        coreVolumeCuInPerUnit = 115.0,
        label = "4\" CMU Block (15-5/8×7-5/8×3-5/8\")",
    ),
    CMU_6(
        displayKey = "cmu_6",
        actualLengthIn = 15.625,
        actualHeightIn = 7.625,
        actualDepthIn = 5.625,
        isCmu = true,
        coreVolumeCuInPerUnit = 210.0,
        label = "6\" CMU Block (15-5/8×7-5/8×5-5/8\")",
    ),
    CMU_8(
        displayKey = "cmu_8",
        actualLengthIn = 15.625,
        actualHeightIn = 7.625,
        actualDepthIn = 7.625,
        isCmu = true,
        coreVolumeCuInPerUnit = 315.0,
        label = "8\" CMU Block (15-5/8×7-5/8×7-5/8\")",
    ),
    CMU_12(
        displayKey = "cmu_12",
        actualLengthIn = 15.625,
        actualHeightIn = 7.625,
        actualDepthIn = 11.625,
        isCmu = true,
        coreVolumeCuInPerUnit = 495.0,
        label = "12\" CMU Block (15-5/8×7-5/8×11-5/8\")",
    ),
}

@Serializable
enum class BondPattern(val defaultWastePercent: Double, val shortLabel: String) {
    RUNNING(defaultWastePercent = 5.0, shortLabel = "Running"),
    STACK(defaultWastePercent = 3.0, shortLabel = "Stack"),
    FLEMISH(defaultWastePercent = 8.0, shortLabel = "Flemish"),
}

@Serializable
enum class MortarJointSize(val inches: Double, val label: String) {
    QUARTER_INCH(0.25, "1/4\""),
    THREE_EIGHTHS(0.375, "3/8\""),
    HALF_INCH(0.50, "1/2\""),
}

@Serializable
enum class MortarType(
    val code: String,
    val psi: Int,
    val portlandParts: Double,
    val limeParts: Double,
    val sandParts: Double,
    val ratioDisplay: String,
    val recommendedUse: String,
) {
    TYPE_M(
        code = "M",
        psi = 2500,
        portlandParts = 1.0,
        limeParts = 0.25,
        sandParts = 3.0,
        ratioDisplay = "1 : 0.25 : 3",
        recommendedUse = "Below grade, foundations, retaining walls",
    ),
    TYPE_S(
        code = "S",
        psi = 1800,
        portlandParts = 1.0,
        limeParts = 0.5,
        sandParts = 4.5,
        ratioDisplay = "1 : 0.5 : 4.5",
        recommendedUse = "Exterior structural walls, CMU, pavers",
    ),
    TYPE_N(
        code = "N",
        psi = 750,
        portlandParts = 1.0,
        limeParts = 1.0,
        sandParts = 6.0,
        ratioDisplay = "1 : 1 : 6",
        recommendedUse = "General above-grade brick veneer & chimneys",
    ),
    TYPE_O(
        code = "O",
        psi = 350,
        portlandParts = 1.0,
        limeParts = 2.0,
        sandParts = 9.0,
        ratioDisplay = "1 : 2 : 9",
        recommendedUse = "Interior non-load-bearing & historic repointing",
    ),
}

@Serializable
enum class RebarGroutSpacing(val spacingInches: Int?, val label: String) {
    NONE(null, "Unreinforced"),
    OC_48(48, "48\" O.C."),
    OC_32(32, "32\" O.C."),
    OC_24(24, "24\" O.C."),
    OC_16(16, "16\" O.C."),
    SOLID(8, "Solid Grout"),
}

@Serializable
enum class LintelType(val label: String) {
    STEEL_ANGLE("Steel Angle"),
    PRECAST_CONCRETE("Precast Concrete"),
    BOND_BEAM_CMU("CMU Bond Beam"),
}

@Serializable
enum class OpeningKind(val label: String) {
    WINDOW("Window"),
    DOOR("Door"),
}

@Serializable
data class WallOpening(
    val id: String,
    val label: String,
    val kind: OpeningKind = OpeningKind.WINDOW,
    val offsetFromLeftFt: Double = 4.0,
    val sillHeightFt: Double = 3.0,
    val widthFt: Double = 3.0,
    val heightFt: Double = 4.0,
    val lintelBearingIn: Int = 6,
    val lintelType: LintelType = LintelType.STEEL_ANGLE,
)

@Serializable
data class WallSpecification(
    val id: String = "default-wall",
    val projectName: String = "North Warehouse Elevation",
    val wallName: String = "South Facade",
    val unitType: MasonryUnitType = MasonryUnitType.CMU_8,
    val bondPattern: BondPattern = BondPattern.RUNNING,
    val wallLengthFt: Double = 24.0,
    val wallHeightFt: Double = 10.0,
    val jointSize: MortarJointSize = MortarJointSize.THREE_EIGHTHS,
    val mortarType: MortarType = MortarType.TYPE_S,
    val rebarSpacing: RebarGroutSpacing = RebarGroutSpacing.OC_32,
    val includeWireReinforcement: Boolean = true,
    val wasteOverridePercent: Double? = null,
    val openings: List<WallOpening> = emptyList(),
    val useCustomUnit: Boolean = false,
    val customUnitName: String = "Regional Oversize Brick",
    val customLengthIn: Double = 8.0,
    val customHeightIn: Double = 2.75,
    val customDepthIn: Double = 3.625,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class OpeningLintelSchedule(
    val openingId: String,
    val label: String,
    val clearSpanIn: Double,
    val bearingEachSideIn: Int,
    val totalLintelLengthIn: Double,
    val lintelSpec: String,
    val deductedUnits: Int,
    val cutCourses: Int,
)

@Serializable
data class MortarMatrixRow(
    val mortarType: MortarType,
    val bags80Lb: Int,
    val bags70Lb: Int,
    val portlandBags94Lb: Int,
    val limeBags50Lb: Int,
    val sandCuYd: Double,
)

@Serializable
data class MasonryEstimate(
    val grossWallAreaSqFt: Double,
    val openingsAreaSqFt: Double,
    val netWallAreaSqFt: Double,
    val coursesCount: Int,
    val unitsPerCourse: Int,
    val courseHeightIn: Double,
    val unitPitchIn: Double,
    val grossUnits: Int,
    val deductedUnits: Int,
    val netUnitsBeforeWaste: Int,
    val wastePercentApplied: Double,
    val wasteUnits: Int,
    val totalUnitsToOrder: Int,
    val halfUnitsEstimate: Int,
    val mortarCuFt: Double,
    val premixed70LbBags: Int,
    val premixed80LbBags: Int,
    val bulkPortlandBags94Lb: Int,
    val bulkHydratedLimeBags50Lb: Int,
    val bulkMasonSandCuYd: Double,
    val bulkSandTons: Double,
    val groutedCellsCount: Int,
    val groutCuFt: Double,
    val groutCuYd: Double,
    val groutBags80Lb: Int,
    val wireReinforcementCourses: Int,
    val wireLinearFt: Double,
    val wire10FtRolls: Int,
    val lintelSchedules: List<OpeningLintelSchedule>,
    val mortarComparison: List<MortarMatrixRow>,
)

@Serializable
data class BidCostConfig(
    val unitCostUsd: Double = 2.65,
    val mortarBagCostUsd: Double = 7.95,
    val groutCuYdCostUsd: Double = 175.0,
    val wireRollCostUsd: Double = 11.50,
    val lintelPerFtCostUsd: Double = 18.0,
    val laborPerSqFtUsd: Double = 14.50,
    val scaffoldFlatUsd: Double = 450.0,
    val taxPercent: Double = 7.0,
    val companyName: String = "Northfield Masonry Co.",
    val clientName: String = "Site General Contractor",
    val notes: String = "Includes 3/8\" concave tooled joints, steel lintel bearings, and core-fill grout.",
)

@Serializable
data class MasonryBidSummary(
    val unitsCostUsd: Double,
    val mortarCostUsd: Double,
    val groutCostUsd: Double,
    val wireCostUsd: Double,
    val lintelsCostUsd: Double,
    val materialsSubtotalUsd: Double,
    val laborCostUsd: Double,
    val scaffoldCostUsd: Double,
    val taxUsd: Double,
    val grandTotalUsd: Double,
)
