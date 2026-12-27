package com.northfield.coursebond.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.coursebond.R
import com.northfield.coursebond.domain.BondPattern
import com.northfield.coursebond.domain.MasonryEstimate
import com.northfield.coursebond.domain.RebarGroutSpacing
import com.northfield.coursebond.domain.WallOpening
import com.northfield.coursebond.domain.WallSpecification
import com.northfield.coursebond.ui.theme.MetricSmallMonoStyle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class CanvasPalette(
    val unitMain: Color,
    val unitAlt: Color,
    val mortarBed: Color,
    val groutCell: Color,
    val wire: Color,
    val lintel: Color,
    val openingFill: Color,
    val selectedOutline: Color,
)

private data class WallGeometryLayout(
    val originX: Float,
    val originY: Float,
    val wallPxW: Float,
    val wallPxH: Float,
    val scale: Float,
    val wallLenIn: Float,
)

private data class CourseDrawMetrics(
    val rowTop: Float,
    val unitH: Float,
    val jointPx: Float,
    val unitPitchPx: Float,
    val staggerPx: Float,
    val bondPattern: BondPattern,
)

@Composable
fun CourseElevationCanvasPanel(
    spec: WallSpecification,
    estimate: MasonryEstimate,
    selectedOpeningId: String?,
    onSelectOpening: (WallOpening) -> Unit,
    onStepCourses: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val palette = rememberCanvasPalette(spec)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            CanvasHeaderRow(
                spec = spec,
                estimate = estimate,
                onZoomOut = { zoom = (zoom - 0.25f).coerceIn(1f, 3.5f) },
                onReset = {
                    zoom = 1f
                    panOffset = Offset.Zero
                },
                onZoomIn = { zoom = (zoom + 0.25f).coerceIn(1f, 3.5f) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(212.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InteractiveWallViewport(
                    spec = spec,
                    estimate = estimate,
                    selectedOpeningId = selectedOpeningId,
                    palette = palette,
                    zoom = zoom,
                    panOffset = panOffset,
                    onTransform = { nextZoom, nextPan ->
                        zoom = nextZoom
                        panOffset = nextPan
                    },
                    onSelectOpening = onSelectOpening,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                HapticCourseRuler(
                    coursesCount = estimate.coursesCount,
                    onStepCourses = onStepCourses,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            CanvasLegendRow(palette = palette)
        }
    }
}

@Composable
private fun rememberCanvasPalette(spec: WallSpecification): CanvasPalette {
    val isCmu = if (spec.useCustomUnit) spec.customHeightIn >= 5.0 else spec.unitType.isCmu
    val unitMain =
        if (isCmu) {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.primary
        }
    val unitAlt =
        if (isCmu) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
        }
    return CanvasPalette(
        unitMain = unitMain,
        unitAlt = unitAlt,
        mortarBed = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
        groutCell = MaterialTheme.colorScheme.tertiary,
        wire = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f),
        lintel = MaterialTheme.colorScheme.onSurface,
        openingFill = MaterialTheme.colorScheme.surface,
        selectedOutline = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun CanvasHeaderRow(
    spec: WallSpecification,
    estimate: MasonryEstimate,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    onZoomIn: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.elevation_canvas_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.elevation_canvas_subtitle,
                        estimate.coursesCount,
                        spec.jointSize.label,
                        spec.bondPattern.shortLabel,
                    ),
                style = MetricSmallMonoStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(
                onClick = onZoomOut,
                modifier = Modifier.size(48.dp).testTag("btn_canvas_zoom_out"),
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.cd_zoom_out))
            }
            FilledTonalIconButton(
                onClick = onReset,
                modifier = Modifier.size(48.dp).testTag("btn_canvas_reset"),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_zoom_reset))
            }
            FilledTonalIconButton(
                onClick = onZoomIn,
                modifier = Modifier.size(48.dp).testTag("btn_canvas_zoom_in"),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_zoom_in))
            }
        }
    }
}

@Composable
private fun InteractiveWallViewport(
    spec: WallSpecification,
    estimate: MasonryEstimate,
    selectedOpeningId: String?,
    palette: CanvasPalette,
    zoom: Float,
    panOffset: Offset,
    onTransform: (Float, Offset) -> Unit,
    onSelectOpening: (WallOpening) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canvasDesc =
        stringResource(
            R.string.cd_elevation_canvas,
            estimate.coursesCount,
            spec.bondPattern.shortLabel,
            spec.jointSize.label,
        )
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                )
                .background(MaterialTheme.colorScheme.surface)
                .clipToBounds(),
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .testTag("course_elevation_canvas")
                    .semantics { contentDescription = canvasDesc }
                    .pointerInput(zoom, panOffset) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                            val nextPan =
                                if (nextZoom > 1f) {
                                    val maxX = size.width * (nextZoom - 1f) / 2f
                                    val maxY = size.height * (nextZoom - 1f) / 2f
                                    Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (panOffset.y + pan.y).coerceIn(-maxY, maxY),
                                    )
                                } else {
                                    Offset.Zero
                                }
                            onTransform(nextZoom, nextPan)
                        }
                    }
                    .pointerInput(spec.openings, spec.wallLengthFt, spec.wallHeightFt, zoom, panOffset) {
                        detectTapGestures { tap ->
                            val layout =
                                computeWallLayout(
                                    canvasWidth = size.width.toFloat(),
                                    canvasHeight = size.height.toFloat(),
                                    spec = spec,
                                    zoom = zoom,
                                    panOffset = panOffset,
                                )
                            findTappedOpening(tap, spec.openings, layout)?.let(onSelectOpening)
                        }
                    },
        ) {
            val layout = computeWallLayout(size.width, size.height, spec, zoom, panOffset)
            drawCoursesAndWire(spec, estimate, layout, palette)
            drawGroutCells(spec, layout, palette)
            drawOpeningsAndLintels(spec, selectedOpeningId, layout, palette)
        }
    }
}

private fun computeWallLayout(
    canvasWidth: Float,
    canvasHeight: Float,
    spec: WallSpecification,
    zoom: Float,
    panOffset: Offset,
): WallGeometryLayout {
    val pad = 20f
    val availW = (canvasWidth - pad * 2) * zoom
    val availH = (canvasHeight - pad * 2) * zoom
    val wallLenIn = (spec.wallLengthFt * 12.0).toFloat().coerceAtLeast(12f)
    val wallHIn = (spec.wallHeightFt * 12.0).toFloat().coerceAtLeast(12f)
    val scale = min(availW / wallLenIn, availH / wallHIn)
    val wallPxW = wallLenIn * scale
    val wallPxH = wallHIn * scale
    return WallGeometryLayout(
        originX = (canvasWidth - wallPxW) / 2f + panOffset.x,
        originY = (canvasHeight - wallPxH) / 2f + panOffset.y,
        wallPxW = wallPxW,
        wallPxH = wallPxH,
        scale = scale,
        wallLenIn = wallLenIn,
    )
}

private fun findTappedOpening(
    tap: Offset,
    openings: List<WallOpening>,
    layout: WallGeometryLayout,
): WallOpening? {
    return openings.firstOrNull { opening ->
        val ox = layout.originX + (opening.offsetFromLeftFt * 12.0).toFloat() * layout.scale
        val ow = (opening.widthFt * 12.0).toFloat() * layout.scale
        val oh = (opening.heightFt * 12.0).toFloat() * layout.scale
        val oy =
            layout.originY + layout.wallPxH -
                ((opening.sillHeightFt + opening.heightFt) * 12.0).toFloat() * layout.scale
        tap.x in ox..(ox + ow) && tap.y in oy..(oy + oh)
    }
}

private fun DrawScope.drawCoursesAndWire(
    spec: WallSpecification,
    estimate: MasonryEstimate,
    layout: WallGeometryLayout,
    palette: CanvasPalette,
) {
    drawRect(
        color = palette.mortarBed,
        topLeft = Offset(layout.originX, layout.originY),
        size = Size(layout.wallPxW, layout.wallPxH),
    )

    val courses = estimate.coursesCount.coerceIn(1, 80)
    val coursePitchPx = layout.wallPxH / courses
    val jointPx = max(1.2f, spec.jointSize.inches.toFloat() * layout.scale)
    val unitH = (coursePitchPx - jointPx).coerceAtLeast(2f)
    val unitLenIn =
        if (spec.useCustomUnit) spec.customLengthIn.toFloat() else spec.unitType.actualLengthIn.toFloat()
    val unitPitchPx = (unitLenIn + spec.jointSize.inches.toFloat()) * layout.scale

    for (courseIndex in 0 until courses) {
        val rowTop = layout.originY + layout.wallPxH - ((courseIndex + 1) * coursePitchPx) + jointPx * 0.5f
        val staggerPx =
            if (courseIndex % 2 == 1 && spec.bondPattern != BondPattern.STACK) unitPitchPx * 0.5f else 0f
        drawSingleCourse(
            metrics = CourseDrawMetrics(rowTop, unitH, jointPx, unitPitchPx, staggerPx, spec.bondPattern),
            layout = layout,
            palette = palette,
        )
        if (spec.includeWireReinforcement && courseIndex > 0 && courseIndex % 2 == 0) {
            val wireY = rowTop + unitH + jointPx * 0.5f
            drawLine(
                color = palette.wire,
                start = Offset(layout.originX, wireY),
                end = Offset(layout.originX + layout.wallPxW, wireY),
                strokeWidth = 2.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
            )
        }
    }
}

private fun DrawScope.drawSingleCourse(
    metrics: CourseDrawMetrics,
    layout: WallGeometryLayout,
    palette: CanvasPalette,
) {
    var xCursor = layout.originX - metrics.staggerPx
    var colIndex = 0
    while (xCursor < layout.originX + layout.wallPxW) {
        val isFlemishHeader = metrics.bondPattern == BondPattern.FLEMISH && colIndex % 2 == 1
        val rawW =
            if (isFlemishHeader) {
                metrics.unitPitchPx * 0.5f - metrics.jointPx
            } else {
                metrics.unitPitchPx - metrics.jointPx
            }
        val clippedLeft = max(xCursor, layout.originX)
        val clippedRight = min(xCursor + rawW, layout.originX + layout.wallPxW)
        val clippedW = clippedRight - clippedLeft
        if (clippedW > 1f) {
            drawRect(
                color = if (isFlemishHeader) palette.unitAlt else palette.unitMain,
                topLeft = Offset(clippedLeft, metrics.rowTop),
                size = Size(clippedW, metrics.unitH),
            )
        }
        xCursor += rawW + metrics.jointPx
        colIndex++
    }
}

private fun DrawScope.drawGroutCells(
    spec: WallSpecification,
    layout: WallGeometryLayout,
    palette: CanvasPalette,
) {
    val isCmu = if (spec.useCustomUnit) spec.customHeightIn >= 5.0 else spec.unitType.isCmu
    if (!isCmu || spec.rebarSpacing == RebarGroutSpacing.NONE) return
    val spacingIn = (spec.rebarSpacing.spacingInches ?: 32).toFloat()
    val cellW = max(4f, 6f * layout.scale)
    var cellIn = 4f
    while (cellIn < layout.wallLenIn) {
        val cx = originXForCell(layout, cellIn, cellW)
        drawRect(
            color = palette.groutCell.copy(alpha = 0.55f),
            topLeft = Offset(cx, layout.originY),
            size = Size(cellW, layout.wallPxH),
        )
        cellIn += spacingIn
    }
}

private fun originXForCell(
    layout: WallGeometryLayout,
    cellIn: Float,
    cellW: Float,
): Float = layout.originX + cellIn * layout.scale - cellW / 2f

private fun DrawScope.drawOpeningsAndLintels(
    spec: WallSpecification,
    selectedOpeningId: String?,
    layout: WallGeometryLayout,
    palette: CanvasPalette,
) {
    spec.openings.forEach { opening ->
        val rawOx = layout.originX + (opening.offsetFromLeftFt * 12.0).toFloat() * layout.scale
        val rawOw = (opening.widthFt * 12.0).toFloat() * layout.scale
        val rawOh = (opening.heightFt * 12.0).toFloat() * layout.scale
        val rawOy =
            layout.originY + layout.wallPxH -
                ((opening.sillHeightFt + opening.heightFt) * 12.0).toFloat() * layout.scale
        val ox = rawOx.coerceIn(layout.originX, layout.originX + layout.wallPxW - 4f)
        val oy = rawOy.coerceIn(layout.originY, layout.originY + layout.wallPxH - 4f)
        val ow = min(rawOw, layout.originX + layout.wallPxW - ox)
        val oh = min(rawOh, layout.originY + layout.wallPxH - oy)

        drawRect(color = palette.openingFill, topLeft = Offset(ox, oy), size = Size(ow, oh))
        drawRect(
            color = if (opening.id == selectedOpeningId) palette.selectedOutline else palette.lintel,
            topLeft = Offset(ox, oy),
            size = Size(ow, oh),
            style = Stroke(width = if (opening.id == selectedOpeningId) 4f else 2f),
        )
        drawLine(palette.lintel.copy(alpha = 0.35f), Offset(ox, oy), Offset(ox + ow, oy + oh), strokeWidth = 1.5f)
        drawLine(palette.lintel.copy(alpha = 0.35f), Offset(ox + ow, oy), Offset(ox, oy + oh), strokeWidth = 1.5f)

        val bearingPx = (opening.lintelBearingIn.toFloat() * layout.scale).coerceAtLeast(6f)
        val lintelLeft = max(layout.originX, ox - bearingPx)
        val lintelRight = min(layout.originX + layout.wallPxW, ox + ow + bearingPx)
        val lintelH = max(4.5f, 4f * layout.scale)
        val lintelTop = max(layout.originY, oy - lintelH)
        drawRect(palette.lintel, Offset(lintelLeft, lintelTop), Size(lintelRight - lintelLeft, lintelH))
        drawRect(palette.groutCell, Offset(lintelLeft, lintelTop), Size((ox - lintelLeft).coerceAtLeast(0f), lintelH))
        drawRect(
            palette.groutCell,
            Offset(ox + ow, lintelTop),
            Size((lintelRight - (ox + ow)).coerceAtLeast(0f), lintelH),
        )
    }
}

@Composable
private fun HapticCourseRuler(
    coursesCount: Int,
    onStepCourses: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var lastHapticCourse by remember(coursesCount) { mutableIntStateOf(coursesCount) }
    var rulerAccumulatedPx by remember { mutableFloatStateOf(0f) }

    Column(
        modifier =
            Modifier
                .widthIn(min = 64.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .testTag("haptic_course_ruler")
                .pointerInput(coursesCount) {
                    detectVerticalDragGestures(onDragEnd = { rulerAccumulatedPx = 0f }) { _, dragAmount ->
                        rulerAccumulatedPx += dragAmount
                        val threshold = 18f
                        if (rulerAccumulatedPx <= -threshold) {
                            val steps = (-rulerAccumulatedPx / threshold).roundToInt().coerceAtLeast(1)
                            rulerAccumulatedPx = 0f
                            val next = coursesCount + steps
                            if (next != lastHapticCourse) {
                                lastHapticCourse = next
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStepCourses(steps)
                            }
                        } else if (rulerAccumulatedPx >= threshold) {
                            val steps = (rulerAccumulatedPx / threshold).roundToInt().coerceAtLeast(1)
                            rulerAccumulatedPx = 0f
                            val next = max(2, coursesCount - steps)
                            if (next != lastHapticCourse) {
                                lastHapticCourse = next
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStepCourses(-steps)
                            }
                        }
                    }
                }
                .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        FilledTonalIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onStepCourses(1)
            },
            modifier = Modifier.size(48.dp).testTag("btn_ruler_course_up"),
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_course_up))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${coursesCount}C",
                style = MetricSmallMonoStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = stringResource(R.string.ruler_course_unit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
        FilledTonalIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onStepCourses(-1)
            },
            modifier = Modifier.size(48.dp).testTag("btn_ruler_course_down"),
        ) {
            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.cd_course_down))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasLegendRow(palette: CanvasPalette) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CanvasLegendDot(color = palette.unitMain, label = stringResource(R.string.legend_units))
        CanvasLegendDot(color = palette.groutCell, label = stringResource(R.string.legend_grout_wire))
        CanvasLegendDot(color = palette.lintel, label = stringResource(R.string.legend_lintel_bearing))
    }
}

@Composable
private fun CanvasLegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
