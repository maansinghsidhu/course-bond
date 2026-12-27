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

    private data class BulkMixResult(
        val portlandBags: Int,
        val limeBags: Int,
        val sandCuYd: Double,
    )

    private data class WireSummary(
        val courses: Int,
        val linearFt: Double,
        val rolls: Int,
    )

    private data class EstimateAssemblyInput(
        val spec: WallSpecification,
        val safeLengthFt: Double,
        val safeHeightFt: Double,
        val courseHeightIn: Double,
        val unitPitchIn: Double,
        val coursesCount: Int,
        val unitsPerCourse: Int,
        val grossUnits: Int,
        val deductedUnits: Int,
        val netUnitsBeforeWaste: Int,
        val wastePercent: Double,
        val wasteUnits: Int,
        val mortarCuFt: Double,
        val premixed70: Int,
        val premixed80: Int,
        val bulkMix: BulkMixResult,
        val groutCells: Int,
        val groutCuFt: Double,
        val wire: WireSummary,
        val openings: List<WallOpening>,
        val lintels: List<OpeningLintelSchedule>,
    )

    fun calculate(spec: WallSpecification): MasonryEstimate {
        val safeLengthFt = spec.wallLengthFt.coerceIn(1.0, 500.0)
        val safeHeightFt = spec.wallHeightFt.coerceIn(1.0, 120.0)
        val jointIn = spec.jointSize.inches
        val dims = resolveUnitDimensions(spec)
        val courseHeightIn = dims.actualHeightIn + jointIn
        val unitPitchIn = dims.actualLengthIn + jointIn

        val coursesCount = max(1, ceil((safeHeightFt * INCHES_PER_FOOT) / courseHeightIn).toInt())
        val unitsPerCourse = max(1, ceil((safeLengthFt * INCHES_PER_FOOT) / unitPitchIn).toInt())
        val grossUnits = coursesCount * unitsPerCourse

        val openings = sanitizeOpenings(spec.openings, safeLengthFt, safeHeightFt)
        val lintels = openings.map { computeOpeningSchedule(it, courseHeightIn, unitPitchIn, spec.bondPattern) }
        val deductedUnits = min(grossUnits, lintels.sumOf { it.deductedUnits })
        val netUnitsBeforeWaste = max(0, grossUnits - deductedUnits)
        val wastePercent = (spec.wasteOverridePercent ?: spec.bondPattern.defaultWastePercent).coerceIn(0.0, 30.0)
        val wasteUnits = ceil(netUnitsBeforeWaste * (wastePercent / 100.0)).toInt()

        val mortarCuFt = computeMortarCuFt(netUnitsBeforeWaste, dims, jointIn, spec.bondPattern)
        val (groutCells, groutCuFt) = computeCoreGrout(spec, dims, coursesCount, openings, courseHeightIn)

        return assembleEstimate(
            EstimateAssemblyInput(
                spec = spec,
                safeLengthFt = safeLengthFt,
                safeHeightFt = safeHeightFt,
                courseHeightIn = courseHeightIn,
                unitPitchIn = unitPitchIn,
                coursesCount = coursesCount,
                unitsPerCourse = unitsPerCourse,
                grossUnits = grossUnits,
                deductedUnits = deductedUnits,
                netUnitsBeforeWaste = netUnitsBeforeWaste,
                wastePercent = wastePercent,
                wasteUnits = wasteUnits,
                mortarCuFt = mortarCuFt,
                premixed70 = ceil(mortarCuFt / MORTAR_BAG_70_CU_FT).toInt(),
                premixed80 = ceil(mortarCuFt / MORTAR_BAG_80_CU_FT).toInt(),
                bulkMix = computeBulkMix(mortarCuFt, spec.mortarType),
                groutCells = groutCells,
                groutCuFt = groutCuFt,
                wire = computeWireSummary(spec.includeWireReinforcement, coursesCount, safeLengthFt, openings),
                openings = openings,
                lintels = lintels,
            ),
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
            grandTotalUsd = materialsSubtotal + laborCost + scaffoldCost + taxUsd,
        )
    }

    private fun resolveUnitDimensions(spec: WallSpecification): UnitDimensions {
        if (!spec.useCustomUnit) return spec.unitType.dims
        val len = spec.customLengthIn.coerceIn(3.0, 24.0)
        val height = spec.customHeightIn.coerceIn(1.5, 16.0)
        val depth = spec.customDepthIn.coerceIn(2.0, 16.0)
        val isCmu = height >= 5.0
        val core = if (isCmu) len * height * depth * 0.35 else 0.0
        return UnitDimensions(len, height, depth, isCmu, core)
    }

    private fun assembleEstimate(input: EstimateAssemblyInput): MasonryEstimate {
        val grossAreaSqFt = input.safeLengthFt * input.safeHeightFt
        val openingsAreaSqFt = input.openings.sumOf { it.widthFt * it.heightFt }
        val halfUnits =
            when (input.spec.bondPattern) {
                BondPattern.RUNNING -> input.coursesCount / 2 * 2
                BondPattern.STACK -> 0
                BondPattern.FLEMISH -> max(input.coursesCount, input.netUnitsBeforeWaste / 3)
            }
        val mortarComparison =
            MortarType.entries.map { type ->
                val mix = computeBulkMix(input.mortarCuFt, type)
                MortarMatrixRow(
                    type,
                    input.premixed80,
                    input.premixed70,
                    mix.portlandBags,
                    mix.limeBags,
                    mix.sandCuYd,
                )
            }
        return MasonryEstimate(
            grossWallAreaSqFt = grossAreaSqFt,
            openingsAreaSqFt = openingsAreaSqFt,
            netWallAreaSqFt = max(0.0, grossAreaSqFt - openingsAreaSqFt),
            coursesCount = input.coursesCount,
            unitsPerCourse = input.unitsPerCourse,
            courseHeightIn = input.courseHeightIn,
            unitPitchIn = input.unitPitchIn,
            grossUnits = input.grossUnits,
            deductedUnits = input.deductedUnits,
            netUnitsBeforeWaste = input.netUnitsBeforeWaste,
            wastePercentApplied = input.wastePercent,
            wasteUnits = input.wasteUnits,
            totalUnitsToOrder = input.netUnitsBeforeWaste + input.wasteUnits,
            halfUnitsEstimate = halfUnits,
            mortarCuFt = input.mortarCuFt,
            premixed70LbBags = input.premixed70,
            premixed80LbBags = input.premixed80,
            bulkPortlandBags94Lb = input.bulkMix.portlandBags,
            bulkHydratedLimeBags50Lb = input.bulkMix.limeBags,
            bulkMasonSandCuYd = input.bulkMix.sandCuYd,
            bulkSandTons = input.bulkMix.sandCuYd * SAND_TONS_PER_CU_YD,
            groutedCellsCount = input.groutCells,
            groutCuFt = input.groutCuFt,
            groutCuYd = input.groutCuFt / CU_FT_PER_CU_YD,
            groutBags80Lb = if (input.groutCuFt > 0.0) ceil(input.groutCuFt / GROUT_BAG_80_CU_FT).toInt() else 0,
            wireReinforcementCourses = input.wire.courses,
            wireLinearFt = input.wire.linearFt,
            wire10FtRolls = input.wire.rolls,
            lintelSchedules = input.lintels,
            mortarComparison = mortarComparison,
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
        val stockRoundedLintelIn = ceil((clearSpanIn + 2.0 * bearingIn) / 2.0) * 2.0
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
        dims: UnitDimensions,
        jointIn: Double,
        bondPattern: BondPattern,
    ): Double {
        if (netUnits <= 0) return 0.0
        val bedCoverage = if (dims.isCmu) 0.45 else 1.0
        val bedJointVolCuIn = dims.actualLengthIn * dims.actualDepthIn * jointIn * bedCoverage
        val headJointVolCuIn = dims.actualHeightIn * dims.actualDepthIn * jointIn * bedCoverage
        val flemishFactor = if (bondPattern == BondPattern.FLEMISH) 1.12 else 1.0
        return (netUnits * (bedJointVolCuIn + headJointVolCuIn) * flemishFactor * MORTAR_WASTE_FACTOR) / CU_IN_PER_CU_FT
    }

    private fun computeBulkMix(
        mortarCuFt: Double,
        mortarType: MortarType,
    ): BulkMixResult {
        if (mortarCuFt <= 0.0) return BulkMixResult(0, 0, 0.0)
        val sandCuFt = mortarCuFt * 1.05
        val sandCuYd = sandCuFt / CU_FT_PER_CU_YD
        val portlandBags =
            max(1, ceil((sandCuFt * (mortarType.portlandParts / mortarType.sandParts)) / PORTLAND_BAG_CU_FT).toInt())
        val limeBags =
            max(1, ceil((sandCuFt * (mortarType.limeParts / mortarType.sandParts)) / LIME_BAG_CU_FT).toInt())
        return BulkMixResult(portlandBags, limeBags, sandCuYd)
    }

    private fun computeCoreGrout(
        spec: WallSpecification,
        dims: UnitDimensions,
        coursesCount: Int,
        openings: List<WallOpening>,
        courseHeightIn: Double,
    ): Pair<Int, Double> {
        val spacing = spec.rebarSpacing.spacingInches
        if (!dims.isCmu || spacing == null || dims.coreVolumeCuInPerUnit <= 0.0) {
            return 0 to 0.0
        }
        val wallLenIn = spec.wallLengthFt.coerceIn(1.0, 500.0) * INCHES_PER_FOOT
        val singleCellVolCuIn = dims.coreVolumeCuInPerUnit / 2.0
        val totalCellColumns =
            if (spec.rebarSpacing == RebarGroutSpacing.SOLID) {
                max(2, ceil(wallLenIn / 8.0).toInt())
            } else {
                max(2, floor(wallLenIn / spacing).toInt() + 1) + (openings.size * 2)
            }
        val openingDeductCells =
            openings.sumOf { opening ->
                val openWidthIn = opening.widthFt * INCHES_PER_FOOT
                val openCourses = max(1, floor((opening.heightFt * INCHES_PER_FOOT) / courseHeightIn).toInt())
                val colsInside =
                    if (spec.rebarSpacing == RebarGroutSpacing.SOLID) {
                        max(1, floor(openWidthIn / 8.0).toInt())
                    } else {
                        floor(openWidthIn / spacing).toInt()
                    }
                openCourses * colsInside
            }
        val filledCells = max(0, (totalCellColumns * coursesCount) - openingDeductCells)
        val groutCuFt = (filledCells * singleCellVolCuIn * GROUT_WASTE_FACTOR) / CU_IN_PER_CU_FT
        return filledCells to groutCuFt
    }

    private fun computeWireSummary(
        includeWire: Boolean,
        coursesCount: Int,
        safeLengthFt: Double,
        openings: List<WallOpening>,
    ): WireSummary {
        val wireCourses = if (includeWire) coursesCount / 2 else 0
        val avgOpeningFt = if (openings.isEmpty()) 0.0 else openings.sumOf { it.widthFt } / 2.0
        val linearFt =
            if (wireCourses > 0) max(0.0, (wireCourses * safeLengthFt) - (wireCourses * avgOpeningFt * 0.5)) else 0.0
        val rolls = if (linearFt > 0.0) ceil(linearFt / WIRE_ROLL_LENGTH_FT).toInt() else 0
        return WireSummary(wireCourses, linearFt, rolls)
    }
}
