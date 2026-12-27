package com.northfield.coursebond.domain

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object MasonryCalculator {
    private const val INCHES_PER_FOOT = 12.0
    private const val CU_IN_PER_CU_FT = 1728.0
    private const val CU_FT_PER_CU_YD = 27.0
    private const val MORTAR_BAG_70_CU_FT = 0.55
    private const val MORTAR_BAG_80_CU_FT = 0.60
    private const val GROUT_BAG_80_CU_FT = 0.65
    private const val PORTLAND_BAG_CU_FT = 1.0
    private const val LIME_BAG_CU_FT = 1.25
    private const val SAND_TONS_PER_CU_YD = 1.35
    private const val MORTAR_WASTE_FACTOR = 1.12
    private const val GROUT_WASTE_FACTOR = 1.08
    private const val WIRE_ROLL_LENGTH_FT = 10.0

    fun calculate(spec: WallSpecification): MasonryEstimate {
        val safeLengthFt = spec.wallLengthFt.coerceIn(1.0, 500.0)
        val safeHeightFt = spec.wallHeightFt.coerceIn(1.0, 120.0)
        val jointIn = spec.jointSize.inches

        val unitLenIn = if (spec.useCustomUnit) spec.customLengthIn.coerceIn(3.0, 24.0) else spec.unitType.actualLengthIn
        val unitHeightIn =
            if (spec.useCustomUnit) spec.customHeightIn.coerceIn(1.5, 16.0) else spec.unitType.actualHeightIn
        val unitDepthIn =
            if (spec.useCustomUnit) spec.customDepthIn.coerceIn(2.0, 16.0) else spec.unitType.actualDepthIn
        val isCmu = if (spec.useCustomUnit) unitHeightIn >= 5.0 else spec.unitType.isCmu
        val coreVolCuIn =
            if (spec.useCustomUnit) {
                if (isCmu) unitLenIn * unitHeightIn * unitDepthIn * 0.35 else 0.0
            } else {
                spec.unitType.coreVolumeCuInPerUnit
            }

        val courseHeightIn = unitHeightIn + jointIn
        val unitPitchIn = unitLenIn + jointIn

        val wallLenIn = safeLengthFt * INCHES_PER_FOOT
        val wallHeightIn = safeHeightFt * INCHES_PER_FOOT

        val coursesCount = max(1, ceil(wallHeightIn / courseHeightIn).toInt())
        val unitsPerCourse = max(1, ceil(wallLenIn / unitPitchIn).toInt())
        val grossUnits = coursesCount * unitsPerCourse
        val grossAreaSqFt = safeLengthFt * safeHeightFt

        val sanitizedOpenings = sanitizeOpenings(spec.openings, safeLengthFt, safeHeightFt)
        val lintelSchedules =
            sanitizedOpenings.map { opening ->
                computeOpeningSchedule(
                    opening = opening,
                    courseHeightIn = courseHeightIn,
                    unitPitchIn = unitPitchIn,
                    bondPattern = spec.bondPattern,
                )
            }

        val openingsAreaSqFt = sanitizedOpenings.sumOf { it.widthFt * it.heightFt }
        val netAreaSqFt = max(0.0, grossAreaSqFt - openingsAreaSqFt)
        val deductedUnits = min(grossUnits, lintelSchedules.sumOf { it.deductedUnits })
        val netUnitsBeforeWaste = max(0, grossUnits - deductedUnits)

        val wastePercent =
            (spec.wasteOverridePercent ?: spec.bondPattern.defaultWastePercent).coerceIn(0.0, 30.0)
        val wasteUnits = ceil(netUnitsBeforeWaste * (wastePercent / 100.0)).toInt()
        val totalUnitsToOrder = netUnitsBeforeWaste + wasteUnits

        val halfUnitsEstimate =
            when (spec.bondPattern) {
                BondPattern.RUNNING -> coursesCount / 2 * 2
                BondPattern.STACK -> 0
                BondPattern.FLEMISH -> max(coursesCount, netUnitsBeforeWaste / 3)
            }

        val mortarCuFt =
            computeMortarCuFt(
                netUnits = netUnitsBeforeWaste,
                unitLenIn = unitLenIn,
                unitHeightIn = unitHeightIn,
                unitDepthIn = unitDepthIn,
                jointIn = jointIn,
                isCmu = isCmu,
                bondPattern = spec.bondPattern,
            )

        val premixed70 = ceil(mortarCuFt / MORTAR_BAG_70_CU_FT).toInt()
        val premixed80 = ceil(mortarCuFt / MORTAR_BAG_80_CU_FT).toInt()

        val bulkMix = computeBulkMix(mortarCuFt, spec.mortarType)

        val (groutedCellsCount, groutCuFt) =
            computeCoreGrout(
                isCmu = isCmu,
                wallLenIn = wallLenIn,
                coursesCount = coursesCount,
                rebarSpacing = spec.rebarSpacing,
                coreVolCuInPerBlock = coreVolCuIn,
                openings = sanitizedOpenings,
                courseHeightIn = courseHeightIn,
            )
        val groutCuYd = groutCuFt / CU_FT_PER_CU_YD
        val groutBags80Lb = if (groutCuFt > 0.0) ceil(groutCuFt / GROUT_BAG_80_CU_FT).toInt() else 0

        val wireCourses = if (spec.includeWireReinforcement) coursesCount / 2 else 0
        val averageOpeningWidthFt =
            if (sanitizedOpenings.isEmpty()) 0.0 else sanitizedOpenings.sumOf { it.widthFt } / 2.0
        val wireLinearFt =
            if (wireCourses > 0) {
                max(0.0, (wireCourses * safeLengthFt) - (wireCourses * averageOpeningWidthFt * 0.5))
            } else {
                0.0
            }
        val wire10FtRolls = if (wireLinearFt > 0.0) ceil(wireLinearFt / WIRE_ROLL_LENGTH_FT).toInt() else 0

        val mortarComparison =
            MortarType.entries.map { type ->
                val mix = computeBulkMix(mortarCuFt, type)
                MortarMatrixRow(
                    mortarType = type,
                    bags80Lb = premixed80,
                    bags70Lb = premixed70,
                    portlandBags94Lb = mix.portlandBags,
                    limeBags50Lb = mix.limeBags,
                    sandCuYd = mix.sandCuYd,
                )
            }

        return MasonryEstimate(
            grossWallAreaSqFt = grossAreaSqFt,
            openingsAreaSqFt = openingsAreaSqFt,
            netWallAreaSqFt = netAreaSqFt,
            coursesCount = coursesCount,
            unitsPerCourse = unitsPerCourse,
            courseHeightIn = courseHeightIn,
            unitPitchIn = unitPitchIn,
            grossUnits = grossUnits,
            deductedUnits = deductedUnits,
            netUnitsBeforeWaste = netUnitsBeforeWaste,
            wastePercentApplied = wastePercent,
            wasteUnits = wasteUnits,
            totalUnitsToOrder = totalUnitsToOrder,
            halfUnitsEstimate = halfUnitsEstimate,
            mortarCuFt = mortarCuFt,
            premixed70LbBags = premixed70,
            premixed80LbBags = premixed80,
            bulkPortlandBags94Lb = bulkMix.portlandBags,
            bulkHydratedLimeBags50Lb = bulkMix.limeBags,
            bulkMasonSandCuYd = bulkMix.sandCuYd,
            bulkSandTons = bulkMix.sandCuYd * SAND_TONS_PER_CU_YD,
            groutedCellsCount = groutedCellsCount,
            groutCuFt = groutCuFt,
            groutCuYd = groutCuYd,
            groutBags80Lb = groutBags80Lb,
            wireReinforcementCourses = wireCourses,
            wireLinearFt = wireLinearFt,
            wire10FtRolls = wire10FtRolls,
            lintelSchedules = lintelSchedules,
            mortarComparison = mortarComparison,
        )
    }

    fun calculateBid(
        estimate: MasonryEstimate,
        config: BidCostConfig,
    ): MasonryBidSummary {
        val unitsCost = estimate.totalUnitsToOrder * config.unitCostUsd.coerceAtLeast(0.0)
        val mortarCost = estimate.premixed80LbBags * config.mortarBagCostUsd.coerceAtLeast(0.0)
        val groutCost = estimate.groutCuYd * config.groutCuYdCostUsd.coerceAtLeast(0.0)
        val wireCost = estimate.wire10FtRolls * config.wireRollCostUsd.coerceAtLeast(0.0)
        val totalLintelFt = estimate.lintelSchedules.sumOf { it.totalLintelLengthIn } / INCHES_PER_FOOT
        val lintelsCost = totalLintelFt * config.lintelPerFtCostUsd.coerceAtLeast(0.0)
        val materialsSubtotal = unitsCost + mortarCost + groutCost + wireCost + lintelsCost
        val laborCost = estimate.netWallAreaSqFt * config.laborPerSqFtUsd.coerceAtLeast(0.0)
        val scaffoldCost = config.scaffoldFlatUsd.coerceAtLeast(0.0)
        val taxUsd = materialsSubtotal * (config.taxPercent.coerceIn(0.0, 25.0) / 100.0)
        val grandTotal = materialsSubtotal + laborCost + scaffoldCost + taxUsd
        return MasonryBidSummary(
            unitsCostUsd = unitsCost,
            mortarCostUsd = mortarCost,
            groutCostUsd = groutCost,
            wireCostUsd = wireCost,
            lintelsCostUsd = lintelsCost,
            materialsSubtotalUsd = materialsSubtotal,
            laborCostUsd = laborCost,
            scaffoldCostUsd = scaffoldCost,
            taxUsd = taxUsd,
            grandTotalUsd = grandTotal,
        )
    }

    private fun sanitizeOpenings(
        openings: List<WallOpening>,
        wallLenFt: Double,
        wallHeightFt: Double,
    ): List<WallOpening> {
        return openings.mapNotNull { opening ->
            val clampedWidth = opening.widthFt.coerceIn(0.5, wallLenFt)
            val clampedHeight = opening.heightFt.coerceIn(0.5, wallHeightFt)
            val clampedOffset = opening.offsetFromLeftFt.coerceIn(0.0, max(0.0, wallLenFt - clampedWidth))
            val clampedSill =
                if (opening.kind == OpeningKind.DOOR) {
                    0.0
                } else {
                    opening.sillHeightFt.coerceIn(0.0, max(0.0, wallHeightFt - clampedHeight))
                }
            if (clampedWidth <= 0.0 || clampedHeight <= 0.0) {
                null
            } else {
                opening.copy(
                    widthFt = clampedWidth,
                    heightFt = clampedHeight,
                    offsetFromLeftFt = clampedOffset,
                    sillHeightFt = clampedSill,
                    lintelBearingIn = opening.lintelBearingIn.coerceIn(4, 8),
                )
            }
        }
    }

    private fun computeOpeningSchedule(
        opening: WallOpening,
        courseHeightIn: Double,
        unitPitchIn: Double,
        bondPattern: BondPattern,
    ): OpeningLintelSchedule {
        val clearSpanIn = opening.widthFt * INCHES_PER_FOOT
        val openingHeightIn = opening.heightFt * INCHES_PER_FOOT
        val bearingIn = opening.lintelBearingIn.coerceIn(4, 8)
        val rawTotalLintelIn = clearSpanIn + (2.0 * bearingIn)
        val stockRoundedLintelIn = ceil(rawTotalLintelIn / 2.0) * 2.0

        val cutCourses = max(1, floor(openingHeightIn / courseHeightIn).toInt())
        val unitsAcross = max(1, floor(clearSpanIn / unitPitchIn).toInt())
        val bondMultiplier = if (bondPattern == BondPattern.FLEMISH) 1.25 else 1.0
        val deductedUnits = max(0, (cutCourses * unitsAcross * bondMultiplier).roundToInt())

        val lintelSpec =
            when (opening.lintelType) {
                LintelType.STEEL_ANGLE -> {
                    val section =
                        when {
                            clearSpanIn <= 48.0 -> "L3.5×3.5×1/4\""
                            clearSpanIn <= 84.0 -> "L4×3.5×5/16\""
                            else -> "L5×3.5×3/8\""
                        }
                    "$section Steel (${stockRoundedLintelIn.toInt()}\")"
                }
                LintelType.PRECAST_CONCRETE -> "Precast 8×8\" (${stockRoundedLintelIn.toInt()}\")"
                LintelType.BOND_BEAM_CMU -> "2-#4 Bond Beam (${stockRoundedLintelIn.toInt()}\")"
            }

        return OpeningLintelSchedule(
            openingId = opening.id,
            label = opening.label,
            clearSpanIn = clearSpanIn,
            bearingEachSideIn = bearingIn,
            totalLintelLengthIn = stockRoundedLintelIn,
            lintelSpec = lintelSpec,
            deductedUnits = deductedUnits,
            cutCourses = cutCourses,
        )
    }

    private fun computeMortarCuFt(
        netUnits: Int,
        unitLenIn: Double,
        unitHeightIn: Double,
        unitDepthIn: Double,
        jointIn: Double,
        isCmu: Boolean,
        bondPattern: BondPattern,
    ): Double {
        if (netUnits <= 0) return 0.0
        // Face-shell bedding on hollow CMU (~45% of full bed thickness) vs full mortar bed on solid brick.
        val bedCoverage = if (isCmu) 0.45 else 1.0
        val bedJointVolCuIn = unitLenIn * unitDepthIn * jointIn * bedCoverage
        val headJointVolCuIn = unitHeightIn * unitDepthIn * jointIn * (if (isCmu) 0.45 else 1.0)
        val flemishHeaderFactor = if (bondPattern == BondPattern.FLEMISH) 1.12 else 1.0
        val totalCuIn = netUnits * (bedJointVolCuIn + headJointVolCuIn) * flemishHeaderFactor * MORTAR_WASTE_FACTOR
        return totalCuIn / CU_IN_PER_CU_FT
    }

    private data class BulkMixResult(
        val portlandBags: Int,
        val limeBags: Int,
        val sandCuYd: Double,
    )

    private fun computeBulkMix(
        mortarCuFt: Double,
        mortarType: MortarType,
    ): BulkMixResult {
        if (mortarCuFt <= 0.0) return BulkMixResult(0, 0, 0.0)
        // ASTM C270 aggregate volume yield closely tracks sand volume due to cement/lime filling sand voids.
        val sandCuFt = mortarCuFt * 1.05
        val sandCuYd = sandCuFt / CU_FT_PER_CU_YD
        val portlandCuFt = sandCuFt * (mortarType.portlandParts / mortarType.sandParts)
        val limeCuFt = sandCuFt * (mortarType.limeParts / mortarType.sandParts)
        val portlandBags = max(1, ceil(portlandCuFt / PORTLAND_BAG_CU_FT).toInt())
        val limeBags = max(1, ceil(limeCuFt / LIME_BAG_CU_FT).toInt())
        return BulkMixResult(
            portlandBags = portlandBags,
            limeBags = limeBags,
            sandCuYd = sandCuYd,
        )
    }

    private fun computeCoreGrout(
        isCmu: Boolean,
        wallLenIn: Double,
        coursesCount: Int,
        rebarSpacing: RebarGroutSpacing,
        coreVolCuInPerBlock: Double,
        openings: List<WallOpening>,
        courseHeightIn: Double,
    ): Pair<Int, Double> {
        if (!isCmu || rebarSpacing == RebarGroutSpacing.NONE || coreVolCuInPerBlock <= 0.0) {
            return 0 to 0.0
        }
        val spacing = rebarSpacing.spacingInches ?: return 0 to 0.0
        val singleCellVolCuIn = coreVolCuInPerBlock / 2.0
        val baseColumns = max(2, floor(wallLenIn / spacing).toInt() + 1)
        val jambBonusColumns = openings.size * 2
        val totalCellColumns =
            if (rebarSpacing == RebarGroutSpacing.SOLID) {
                max(2, ceil(wallLenIn / 8.0).toInt())
            } else {
                baseColumns + jambBonusColumns
            }

        val openingDeductCells =
            openings.sumOf { opening ->
                val openWidthIn = opening.widthFt * INCHES_PER_FOOT
                val openHeightIn = opening.heightFt * INCHES_PER_FOOT
                val openCourses = max(1, floor(openHeightIn / courseHeightIn).toInt())
                val colsInside =
                    if (rebarSpacing == RebarGroutSpacing.SOLID) {
                        max(1, floor(openWidthIn / 8.0).toInt())
                    } else {
                        floor(openWidthIn / spacing).toInt()
                    }
                openCourses * colsInside
            }

        val totalFilledCells = max(0, (totalCellColumns * coursesCount) - openingDeductCells)
        val groutCuFt = (totalFilledCells * singleCellVolCuIn * GROUT_WASTE_FACTOR) / CU_IN_PER_CU_FT
        return totalFilledCells to groutCuFt
    }
}
