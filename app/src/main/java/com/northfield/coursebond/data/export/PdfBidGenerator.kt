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

private data class BidDocumentInput(
    val spec: WallSpecification,
    val estimate: MasonryEstimate,
    val costConfig: BidCostConfig,
    val bidSummary: MasonryBidSummary,
)

class PdfBidGenerator(private val context: Context) {
    private class PdfPaints {
        val header =
            Paint().apply {
                color = Color.parseColor("#A63A2B")
                style = Paint.Style.FILL
            }
        val title =
            Paint().apply {
                color = Color.WHITE
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
        val subtitle =
            Paint().apply {
                color = Color.parseColor("#F5EDE6")
                textSize = 11f
                isAntiAlias = true
            }
        val section =
            Paint().apply {
                color = Color.parseColor("#A63A2B")
                textSize = 13f
                isFakeBoldText = true
                isAntiAlias = true
            }
        val body =
            Paint().apply {
                color = Color.parseColor("#1E1714")
                textSize = 10.5f
                isAntiAlias = true
            }
        val bold =
            Paint().apply {
                color = Color.parseColor("#1E1714")
                textSize = 11f
                isFakeBoldText = true
                isAntiAlias = true
            }
        val line =
            Paint().apply {
                color = Color.parseColor("#D8CCC2")
                strokeWidth = 1f
            }
    }

    suspend fun generateMasonryBidPdf(
        spec: WallSpecification,
        estimate: MasonryEstimate,
        costConfig: BidCostConfig,
        bidSummary: MasonryBidSummary,
    ): File =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = spec.wallName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "wall" }
            val outFile = File(exportDir, "CourseBond_Bid_$safeName.pdf")
            val payload = BidDocumentInput(spec, estimate, costConfig, bidSummary)

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
            val page = document.startPage(pageInfo)
            val paints = PdfPaints()
            drawHeader(page.canvas, payload, paints)
            var y = drawGeometrySection(page.canvas, payload, paints, 112f)
            y = drawCostSection(page.canvas, payload, paints, y)
            drawOpeningsAndFooter(page.canvas, payload, paints, y)
            document.finishPage(page)

            FileOutputStream(outFile).use { stream -> document.writeTo(stream) }
            document.close()
            outFile
        }

    private fun drawHeader(
        canvas: Canvas,
        payload: BidDocumentInput,
        paints: PdfPaints,
    ) {
        canvas.drawRect(0f, 0f, 612f, 84f, paints.header)
        val company = payload.costConfig.companyName.ifBlank { "CourseBond Masonry Estimate" }
        canvas.drawText(company, 36f, 38f, paints.title)
        val dateText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        canvas.drawText(
            "Proposal for ${payload.costConfig.clientName}  |  Project: ${payload.spec.projectName}  |  $dateText",
            36f,
            60f,
            paints.subtitle,
        )
    }

    private fun drawGeometrySection(
        canvas: Canvas,
        payload: BidDocumentInput,
        paints: PdfPaints,
        startY: Float,
    ): Float {
        var y = startY
        val spec = payload.spec
        val estimate = payload.estimate
        canvas.drawText("1. WALL GEOMETRY & UNIT SPECIFICATION", 36f, y, paints.section)
        y += 18f
        canvas.drawText(
            "Wall: ${spec.wallName} (${spec.wallLengthFt} ft L × ${spec.wallHeightFt} ft H)  |  " +
                "Net Area: ${fmt1(estimate.netWallAreaSqFt)} sq ft (${estimate.coursesCount} courses)",
            36f,
            y,
            paints.body,
        )
        y += 16f
        val unitTitle = if (spec.useCustomUnit) spec.customUnitName else spec.unitType.label
        canvas.drawText(
            "Unit: $unitTitle  |  Bond: ${spec.bondPattern.shortLabel}  |  Joint: ${spec.jointSize.label}",
            36f,
            y,
            paints.body,
        )
        y += 16f
        val wireSuffix = if (spec.includeWireReinforcement) " + Ladder Wire (every 2nd course)" else ""
        canvas.drawText(
            "Mortar: Type ${spec.mortarType.code} (${spec.mortarType.ratioDisplay})  |  " +
                "Reinforcement: ${spec.rebarSpacing.label}$wireSuffix",
            36f,
            y,
            paints.body,
        )
        y += 14f
        canvas.drawLine(36f, y, 576f, y, paints.line)
        return y + 22f
    }

    private fun drawCostSection(
        canvas: Canvas,
        payload: BidDocumentInput,
        paints: PdfPaints,
        startY: Float,
    ): Float {
        var y = startY
        val spec = payload.spec
        val estimate = payload.estimate
        val costConfig = payload.costConfig
        val bidSummary = payload.bidSummary

        canvas.drawText("2. STRUCTURAL MATERIAL & COST SCHEDULE", 36f, y, paints.section)
        y += 20f
        drawCostRow(
            canvas,
            y,
            "Masonry Units (${estimate.totalUnitsToOrder} pcs incl. ${fmt0(estimate.wastePercentApplied)}% waste)",
            fmtUsd(bidSummary.unitsCostUsd),
            paints.body,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Mortar Type ${spec.mortarType.code} (${estimate.premixed80LbBags} × 80-lb bags)",
            fmtUsd(bidSummary.mortarCostUsd),
            paints.body,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Core-Fill Grout (${fmt2(estimate.groutCuYd)} cu yd · ${estimate.groutedCellsCount} cells)",
            fmtUsd(bidSummary.groutCostUsd),
            paints.body,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Horizontal Wire Reinforcement (${estimate.wire10FtRolls} × 10-ft rolls)",
            fmtUsd(bidSummary.wireCostUsd),
            paints.body,
        )
        y += 18f
        drawCostRow(
            canvas,
            y,
            "Opening Lintels (${estimate.lintelSchedules.size} openings)",
            fmtUsd(bidSummary.lintelsCostUsd),
            paints.body,
        )
        y += 14f
        canvas.drawLine(36f, y, 576f, y, paints.line)
        y += 18f
        drawCostRow(canvas, y, "Materials Subtotal", fmtUsd(bidSummary.materialsSubtotalUsd), paints.bold)
        y += 18f
        val laborLabel =
            "Masonry Labor (${fmt1(estimate.netWallAreaSqFt)} sq ft @ ${fmtUsd(costConfig.laborPerSqFtUsd)}/sf)"
        drawCostRow(canvas, y, laborLabel, fmtUsd(bidSummary.laborCostUsd), paints.body)
        y += 18f
        drawCostRow(canvas, y, "Scaffolding & Mobilization", fmtUsd(bidSummary.scaffoldCostUsd), paints.body)
        y += 18f
        val taxLabel = "Materials Tax (${fmt1(costConfig.taxPercent)}%)"
        drawCostRow(canvas, y, taxLabel, fmtUsd(bidSummary.taxUsd), paints.body)
        y += 14f
        canvas.drawLine(36f, y, 576f, y, paints.line)
        y += 22f
        drawCostRow(canvas, y, "TOTAL ESTIMATED PROPOSAL", fmtUsd(bidSummary.grandTotalUsd), paints.section)
        return y + 28f
    }

    private fun drawOpeningsAndFooter(
        canvas: Canvas,
        payload: BidDocumentInput,
        paints: PdfPaints,
        startY: Float,
    ) {
        var y = startY
        if (payload.estimate.lintelSchedules.isNotEmpty()) {
            canvas.drawText("3. OPENING & LINTEL BEARING SCHEDULE", 36f, y, paints.section)
            y += 18f
            payload.estimate.lintelSchedules.take(8).forEach { lintel ->
                val line =
                    "• ${lintel.label}: ${lintel.lintelSpec} | " +
                        "${lintel.bearingEachSideIn}\" brg | -${lintel.deductedUnits} units"
                canvas.drawText(line, 36f, y, paints.body)
                y += 16f
            }
            y += 10f
        }
        canvas.drawText("4. SCOPE & MORTAR NOTES", 36f, y, paints.section)
        y += 18f
        canvas.drawText(payload.costConfig.notes.take(110), 36f, y, paints.body)
        canvas.drawText("Generated by CourseBond • Offline Structural Masonry Studio", 36f, 760f, paints.body)
    }

    private fun drawCostRow(
        canvas: Canvas,
        y: Float,
        label: String,
        amount: String,
        paint: Paint,
    ) {
        canvas.drawText(label, 36f, y, paint)
        canvas.drawText(amount, 576f - paint.measureText(amount), y, paint)
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%.0f", v)

    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun fmtUsd(v: Double): String = String.format(Locale.US, "$%,.2f", v)
}
