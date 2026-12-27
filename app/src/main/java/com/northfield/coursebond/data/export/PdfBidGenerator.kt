package com.northfield.coursebond.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.northfield.coursebond.domain.BidCostConfig
import com.northfield.coursebond.domain.MasonryBidSummary
import com.northfield.coursebond.domain.MasonryEstimate
import com.northfield.coursebond.domain.WallSpecification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfBidGenerator(private val context: Context) {
    suspend fun generateMasonryBidPdf(
        spec: WallSpecification,
        estimate: MasonryEstimate,
        costConfig: BidCostConfig,
        bidSummary: MasonryBidSummary,
    ): File =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = spec.wallName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "wall" }
            val outFile = File(exportDir, "CourseBond_Bid_${safeName}.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
            val page = document.startPage(pageInfo)
            drawBidPage(page.canvas, spec, estimate, costConfig, bidSummary)
            document.finishPage(page)

            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
            document.close()
            outFile
        }

    private fun drawBidPage(
        canvas: Canvas,
        spec: WallSpecification,
        estimate: MasonryEstimate,
        costConfig: BidCostConfig,
        bidSummary: MasonryBidSummary,
    ) {
        val headerPaint =
            Paint().apply {
                color = Color.parseColor("#A63A2B")
                style = Paint.Style.FILL
            }
        val titlePaint =
            Paint().apply {
                color = Color.WHITE
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
        val subtitlePaint =
            Paint().apply {
                color = Color.parseColor("#F5EDE6")
                textSize = 11f
                isAntiAlias = true
            }
        val sectionPaint =
            Paint().apply {
                color = Color.parseColor("#A63A2B")
                textSize = 13f
                isFakeBoldText = true
                isAntiAlias = true
            }
        val bodyPaint =
            Paint().apply {
                color = Color.parseColor("#1E1714")
                textSize = 10.5f
                isAntiAlias = true
            }
        val boldPaint =
            Paint().apply {
                color = Color.parseColor("#1E1714")
                textSize = 11f
                isFakeBoldText = true
                isAntiAlias = true
            }
        val linePaint =
            Paint().apply {
                color = Color.parseColor("#D8CCC2")
                strokeWidth = 1f
            }

        canvas.drawRect(0f, 0f, 612f, 84f, headerPaint)
        canvas.drawText(costConfig.companyName.ifBlank { "CourseBond Masonry Estimate" }, 36f, 38f, titlePaint)
        val dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        canvas.drawText(
            "Proposal for ${costConfig.clientName}  |  Project: ${spec.projectName}  |  $dateText",
            36f,
            60f,
            subtitlePaint,
        )

        var y = 112f
        canvas.drawText("1. WALL GEOMETRY & UNIT SPECIFICATION", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText(
            "Wall: ${spec.wallName} (${spec.wallLengthFt} ft L × ${spec.wallHeightFt} ft H)  |  " +
                "Net Area: ${fmt1(estimate.netWallAreaSqFt)} sq ft (${estimate.coursesCount} courses)",
            36f,
            y,
            bodyPaint,
        )
        y += 16f
        val unitTitle = if (spec.useCustomUnit) spec.customUnitName else spec.unitType.label
        canvas.drawText(
            "Unit: $unitTitle  |  Bond: ${spec.bondPattern.shortLabel}  |  Joint: ${spec.jointSize.label}",
            36f,
            y,
            bodyPaint,
        )
        y += 16f
        canvas.drawText(
            "Mortar: Type ${spec.mortarType.code} (${spec.mortarType.ratioDisplay})  |  " +
                "Reinforcement: ${spec.rebarSpacing.label}" +
                if (spec.includeWireReinforcement) " + Ladder Wire (every 2nd course)" else "",
            36f,
            y,
            bodyPaint,
        )
        y += 14f
        canvas.drawLine(36f, y, 576f, y, linePaint)
        y += 22f

        canvas.drawText("2. STRUCTURAL MATERIAL & COST SCHEDULE", 36f, y, sectionPaint)
        y += 20f
        drawCostRow(
            canvas,
            y,
            "Masonry Units (${estimate.totalUnitsToOrder} pcs incl. ${fmt0(estimate.wastePercentApplied)}% waste)",
            fmtUsd(bidSummary.unitsCostUsd),
            bodyPaint,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Mortar Type ${spec.mortarType.code} (${estimate.premixed80LbBags} × 80-lb bags / " +
                "${estimate.premixed70LbBags} × 70-lb)",
            fmtUsd(bidSummary.mortarCostUsd),
            bodyPaint,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Core-Fill Grout (${fmt2(estimate.groutCuYd)} cu yd across ${estimate.groutedCellsCount} cells)",
            fmtUsd(bidSummary.groutCostUsd),
            bodyPaint,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Horizontal Wire Reinforcement (${estimate.wire10FtRolls} × 10-ft rolls)",
            fmtUsd(bidSummary.wireCostUsd),
            bodyPaint,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Opening Lintels (${estimate.lintelSchedules.size} openings)",
            fmtUsd(bidSummary.lintelsCostUsd),
            bodyPaint,
        )
        y += 14f
        canvas.drawLine(36f, y, 576f, y, linePaint)
        y += 18f
        drawCostRow(canvas, y, "Materials Subtotal", fmtUsd(bidSummary.materialsSubtotalUsd), boldPaint)
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Masonry Labor (${fmt1(estimate.netWallAreaSqFt)} sq ft @ ${fmtUsd(costConfig.laborPerSqFtUsd)}/sq ft)",
            fmtUsd(bidSummary.laborCostUsd),
            bodyPaint,
        )
        y += 18f
        drawCostRow(canvas, y, "Scaffolding & Site Mobilization", fmtUsd(bidSummary.scaffoldCostUsd), bodyPaint)
        y += 18f
        drawCostRow(canvas, y, "Materials Tax (${fmt1(costConfig.taxPercent)}%)", fmtUsd(bidSummary.taxUsd), bodyPaint)
        y += 14f
        canvas.drawLine(36f, y, 576f, y, linePaint)
        y += 22f
        drawCostRow(canvas, y, "TOTAL ESTIMATED PROPOSAL", fmtUsd(bidSummary.grandTotalUsd), sectionPaint)
        y += 28f

        if (estimate.lintelSchedules.isNotEmpty()) {
            canvas.drawText("3. OPENING & LINTEL BEARING SCHEDULE", 36f, y, sectionPaint)
            y += 18f
            estimate.lintelSchedules.take(8).forEach { lintel ->
                canvas.drawText(
                    "• ${lintel.label}: ${lintel.lintelSpec}  |  Clear Span ${fmt0(lintel.clearSpanIn)}\" + " +
                        "${lintel.bearingEachSideIn}\" bearing/jamb  |  Deducted ${lintel.deductedUnits} units",
                    36f,
                    y,
                    bodyPaint,
                )
                y += 16f
            }
            y += 10f
        }

        canvas.drawText("4. SCOPE & MORTAR NOTES", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText(costConfig.notes.take(110), 36f, y, bodyPaint)
        y += 24f
        canvas.drawText("Generated by CourseBond • Offline Structural Masonry Studio", 36f, 760f, bodyPaint)
    }

    private fun drawCostRow(
        canvas: Canvas,
        y: Float,
        label: String,
        amount: String,
        paint: Paint,
    ) {
        canvas.drawText(label, 36f, y, paint)
        val width = paint.measureText(amount)
        canvas.drawText(amount, 576f - width, y, paint)
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%.0f", v)

    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun fmtUsd(v: Double): String = String.format(Locale.US, "$%,.2f", v)
}
