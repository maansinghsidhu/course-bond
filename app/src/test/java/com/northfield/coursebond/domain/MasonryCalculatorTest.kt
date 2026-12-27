package com.northfield.coursebond.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MasonryCalculatorTest {
    @Test
    fun modularBrickWithThreeEighthsJointComputesExactCourses() {
        val spec =
            WallSpecification(
                unitType = MasonryUnitType.MODULAR_BRICK,
                bondPattern = BondPattern.RUNNING,
                wallLengthFt = 12.0,
                wallHeightFt = 8.0,
                jointSize = MortarJointSize.THREE_EIGHTHS,
                rebarSpacing = RebarGroutSpacing.NONE,
                includeWireReinforcement = false,
            )
        val est = MasonryCalculator.calculate(spec)

        // Modular brick (2.25" + 0.375" = 2.625"): 96" / 2.625" = 36.57 -> 37 courses
        assertEquals(37, est.coursesCount)
        assertEquals(18, est.unitsPerCourse)
        assertEquals(666, est.grossUnits)
        assertEquals(0, est.groutedCellsCount)
        assertTrue(est.totalUnitsToOrder > est.grossUnits)
        assertTrue(est.premixed80LbBags > 0)
        assertTrue(est.premixed70LbBags >= est.premixed80LbBags)
    }

    @Test
    fun cmu8InchWallCalculatesGroutWireAndBulkRatios() {
        val spec =
            WallSpecification(
                unitType = MasonryUnitType.CMU_8,
                bondPattern = BondPattern.RUNNING,
                wallLengthFt = 24.0,
                wallHeightFt = 10.0,
                jointSize = MortarJointSize.THREE_EIGHTHS,
                mortarType = MortarType.TYPE_S,
                rebarSpacing = RebarGroutSpacing.OC_32,
                includeWireReinforcement = true,
            )
        val est = MasonryCalculator.calculate(spec)

        // 8" CMU nominal (7.625 + 0.375 = 8.0"): 120" / 8" = 15 courses, 288" / 16" = 18 blocks/course
        assertEquals(15, est.coursesCount)
        assertEquals(18, est.unitsPerCourse)
        assertEquals(270, est.grossUnits)
        assertEquals(284, est.totalUnitsToOrder) // 270 + ceil(270 * 0.05 = 13.5 -> 14)
        assertTrue(est.groutedCellsCount > 0)
        assertTrue(est.groutCuYd > 0.0)
        assertTrue(est.wire10FtRolls > 0)
        assertEquals(4, est.mortarComparison.size)
    }

    @Test
    fun openingsDeductUnitsAndSizeSteelLintelWithBearing() {
        val base =
            WallSpecification(
                unitType = MasonryUnitType.CMU_8,
                wallLengthFt = 20.0,
                wallHeightFt = 10.0,
                rebarSpacing = RebarGroutSpacing.OC_32,
            )
        val withWindow =
            base.copy(
                openings =
                    listOf(
                        WallOpening(
                            id = "win-1",
                            label = "Shop Window",
                            kind = OpeningKind.WINDOW,
                            offsetFromLeftFt = 6.0,
                            sillHeightFt = 3.0,
                            widthFt = 5.0,
                            heightFt = 4.0,
                            lintelBearingIn = 6,
                            lintelType = LintelType.STEEL_ANGLE,
                        ),
                    ),
            )
        val baseEst = MasonryCalculator.calculate(base)
        val openEst = MasonryCalculator.calculate(withWindow)

        assertTrue(openEst.deductedUnits > 0)
        assertTrue(openEst.totalUnitsToOrder < baseEst.totalUnitsToOrder)
        assertEquals(1, openEst.lintelSchedules.size)
        val lintel = openEst.lintelSchedules.first()
        // 5 ft = 60" clear + 2 * 6" bearing = 72"
        assertEquals(72.0, lintel.totalLintelLengthIn, 0.01)
        assertTrue(lintel.lintelSpec.contains("L4×3.5×5/16\""))
    }

    @Test
    fun flemishBondHasHigherWasteThanStackBond() {
        val stack =
            MasonryCalculator.calculate(
                WallSpecification(unitType = MasonryUnitType.STANDARD_BRICK, bondPattern = BondPattern.STACK),
            )
        val flemish =
            MasonryCalculator.calculate(
                WallSpecification(unitType = MasonryUnitType.STANDARD_BRICK, bondPattern = BondPattern.FLEMISH),
            )
        assertTrue(flemish.wasteUnits > stack.wasteUnits)
        assertTrue(flemish.halfUnitsEstimate > stack.halfUnitsEstimate)
    }

    @Test
    fun bidCalculatorComputesMaterialsLaborScaffoldAndTax() {
        val est = MasonryCalculator.calculate(WallSpecification())
        val cfg =
            BidCostConfig(
                unitCostUsd = 3.0,
                mortarBagCostUsd = 8.0,
                groutCuYdCostUsd = 180.0,
                wireRollCostUsd = 12.0,
                lintelPerFtCostUsd = 20.0,
                laborPerSqFtUsd = 15.0,
                scaffoldFlatUsd = 500.0,
                taxPercent = 8.0,
            )
        val bid = MasonryCalculator.calculateBid(est, cfg)
        assertTrue(bid.materialsSubtotalUsd > 0.0)
        assertEquals(240.0 * 15.0, bid.laborCostUsd, 0.01)
        assertEquals(500.0, bid.scaffoldCostUsd, 0.01)
        assertTrue(bid.grandTotalUsd > bid.materialsSubtotalUsd + bid.laborCostUsd)
    }
}
