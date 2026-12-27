package com.northfield.coursebond.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

object ExportFormatter {
    const val MAX_IMPORT_BYTES = 512 * 1024
    private const val MAX_OPENINGS_PER_WALL = 20

    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

    fun sanitizeCsvCell(raw: String): String {
        val trimmed = raw.replace("\r", " ").replace("\n", " ")
        val escapedFormula =
            if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
                "'$trimmed"
            } else {
                trimmed
            }
        val needsQuotes = escapedFormula.contains(',') || escapedFormula.contains('"')
        return if (needsQuotes) {
            "\"${escapedFormula.replace("\"", "\"\"")}\""
        } else {
            escapedFormula
        }
    }

    fun toYardOrderCsv(
        spec: WallSpecification,
        estimate: MasonryEstimate,
    ): String {
        val rows = mutableListOf<List<String>>()
        rows += listOf("Section", "Item", "Quantity", "Unit", "Notes")
        rows +=
            listOf(
                "Wall",
                "${spec.projectName} - ${spec.wallName}",
                String.format(Locale.US, "%.1f", estimate.netWallAreaSqFt),
                "sq ft",
                "${spec.unitType.label} | ${spec.bondPattern.shortLabel} Bond | ${spec.jointSize.label} Joint",
            )
        rows +=
            listOf(
                "Masonry",
                if (spec.useCustomUnit) spec.customUnitName else spec.unitType.label,
                estimate.totalUnitsToOrder.toString(),
                "units",
                "Net ${estimate.netUnitsBeforeWaste} + ${estimate.wasteUnits} waste " +
                    "(${String.format(Locale.US, "%.0f", estimate.wastePercentApplied)}%)",
            )
        rows +=
            listOf(
                "Mortar",
                "Premixed Type ${spec.mortarType.code} (${spec.mortarType.psi} PSI)",
                estimate.premixed80LbBags.toString(),
                "80-lb bags",
                "Alt: ${estimate.premixed70LbBags} x 70-lb bags | Bulk Ratio ${spec.mortarType.ratioDisplay}",
            )
        rows +=
            listOf(
                "Bulk Mix",
                "Portland Cement / Hydrated Lime / Sand",
                "${estimate.bulkPortlandBags94Lb} / ${estimate.bulkHydratedLimeBags50Lb} / " +
                    String.format(Locale.US, "%.2f", estimate.bulkMasonSandCuYd),
                "94lb / 50lb / cu yd",
                "Sand weight ~${String.format(Locale.US, "%.2f", estimate.bulkSandTons)} tons",
            )
        if (estimate.groutedCellsCount > 0) {
            rows +=
                listOf(
                    "Core Grout",
                    "CMU Cell Grout (${spec.rebarSpacing.label})",
                    String.format(Locale.US, "%.2f", estimate.groutCuYd),
                    "cu yd",
                    "${estimate.groutedCellsCount} filled cells | ${estimate.groutBags80Lb} x 80-lb grout bags",
                )
        }
        if (estimate.wire10FtRolls > 0) {
            rows +=
                listOf(
                    "Reinforcement",
                    "Horizontal Ladder/Truss Wire (10-ft)",
                    estimate.wire10FtRolls.toString(),
                    "rolls",
                    "${estimate.wireReinforcementCourses} courses | " +
                        "${String.format(Locale.US, "%.0f", estimate.wireLinearFt)} lin ft",
                )
        }
        estimate.lintelSchedules.forEach { lintel ->
            rows +=
                listOf(
                    "Lintel",
                    lintel.label,
                    String.format(Locale.US, "%.0f", lintel.totalLintelLengthIn),
                    "inches",
                    "${lintel.lintelSpec} (${lintel.bearingEachSideIn}\" bearing/jamb)",
                )
        }
        return rows.joinToString(separator = "\n") { cols ->
            cols.joinToString(separator = ",") { sanitizeCsvCell(it) }
        }
    }

    fun toYardOrderText(
        spec: WallSpecification,
        estimate: MasonryEstimate,
    ): String {
        return buildString {
            appendLine("COURSEBOND YARD ORDER SUMMARY")
            appendLine("Project: ${spec.projectName} (${spec.wallName})")
            appendLine(
                "Wall: ${spec.wallLengthFt}ft x ${spec.wallHeightFt}ft | " +
                    "${estimate.coursesCount} courses | ${spec.jointSize.label} joints",
            )
            appendLine("----------------------------------------")
            appendLine("Units (${spec.bondPattern.shortLabel}): ${estimate.totalUnitsToOrder} pcs")
            appendLine("  Net: ${estimate.netUnitsBeforeWaste} | Deducted: ${estimate.deductedUnits}")
            appendLine(
                "Mortar Type ${spec.mortarType.code} (${spec.mortarType.ratioDisplay}): " +
                    "${estimate.premixed80LbBags} x 80-lb bags (${estimate.premixed70LbBags} x 70-lb)",
            )
            appendLine(
                "Bulk Mortar: ${estimate.bulkPortlandBags94Lb} Portland (94lb), " +
                    "${estimate.bulkHydratedLimeBags50Lb} Lime (50lb), " +
                    "${String.format(Locale.US, "%.2f", estimate.bulkMasonSandCuYd)} yd3 sand",
            )
            if (estimate.groutedCellsCount > 0) {
                appendLine(
                    "Core Grout (${spec.rebarSpacing.label}): " +
                        "${String.format(Locale.US, "%.2f", estimate.groutCuYd)} yd3 " +
                        "(${estimate.groutBags80Lb} x 80-lb bags)",
                )
            }
            if (estimate.wire10FtRolls > 0) {
                appendLine("Joint Wire: ${estimate.wire10FtRolls} x 10-ft rolls")
            }
            if (estimate.lintelSchedules.isNotEmpty()) {
                appendLine("Lintels:")
                estimate.lintelSchedules.forEach { l ->
                    appendLine("  - ${l.label}: ${l.lintelSpec} (${l.bearingEachSideIn}\" bearing)")
                }
            }
        }
    }

    fun encodeWallSpecJson(spec: WallSpecification): String = json.encodeToString(spec)

    fun decodeWallSpecJson(rawBytes: ByteArray): Result<WallSpecification> {
        if (rawBytes.size > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("Import file exceeds 512 KB limit"))
        }
        return runCatching {
            val decoded = json.decodeFromString<WallSpecification>(rawBytes.decodeToString())
            decoded.copy(
                wallLengthFt = decoded.wallLengthFt.coerceIn(1.0, 500.0),
                wallHeightFt = decoded.wallHeightFt.coerceIn(1.0, 120.0),
                openings = decoded.openings.take(MAX_OPENINGS_PER_WALL),
            )
        }
    }
}
