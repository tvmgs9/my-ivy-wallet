package com.ivy.wallet.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivy.wallet.ui.CategorySlice
import com.ivy.wallet.ui.i18n.LocalAppLanguage
import com.ivy.wallet.ui.i18n.LocalAppStrings
import com.ivy.wallet.ui.icons.resolveCategoryIcon
import com.ivy.wallet.ui.theme.MonefyColors
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MonefyDonutChart(
    slices: List<CategorySlice>,
    centerIncome: Double,
    centerExpense: Double,
    currencyCode: String,
    hideBalance: Boolean,
    showOnlyTotal: Boolean = false,
    centerLabel: String? = null,
    centerTotal: Double = 0.0,
    onSliceClick: ((CategorySlice) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val totalValue = slices.sumOf { it.amount }
    val sweepProgress by animateFloatAsState(
        targetValue = if (totalValue > 0.0) 1f else 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "donut_sweep",
    )

    // Keep chart math strictly LTR so radial angles and leader lines align accurately in Arabic RTL
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(312.dp),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val minDimPx = min(widthPx, heightPx)

            // Sized generously for the donut in the center while leaving room for surrounding icons
            val outerRingRadiusPx = minDimPx * (if (slices.isEmpty()) 0.36f else 0.27f)
            val strokeWidthPx = outerRingRadiusPx * 0.44f
            val nodeOrbitRadiusX = minDimPx * 0.43f
            val nodeOrbitRadiusY = heightPx * 0.41f
            val centerX = widthPx / 2f
            val centerY = heightPx / 2f

            // Compute up to 8 visible slice nodes around the ring
            val visibleSlices = slices.take(8)
            val sliceAngles = mutableListOf<Pair<CategorySlice, Double>>()
            if (totalValue > 0.0) {
                var runningStart = -90.0
                for (slice in slices) {
                    val sweep = (slice.amount / totalValue) * 360.0
                    val midAngle = runningStart + sweep / 2.0
                    if (visibleSlices.contains(slice)) {
                        sliceAngles.add(slice to midAngle)
                    }
                    runningStart += sweep
                }
            }

            val emptyRingColor = MonefyColors.EmptyRing
            val bgColor = MaterialTheme.colorScheme.background

            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val ringDiameter = (outerRingRadiusPx - strokeWidthPx / 2f) * 2f
                val topLeft = Offset(
                    c.x - ringDiameter / 2f,
                    c.y - ringDiameter / 2f,
                )
                val arcSize = Size(ringDiameter, ringDiameter)

                if (totalValue <= 0.0 || slices.isEmpty()) {
                    drawArc(
                        color = emptyRingColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt),
                    )
                } else {
                    // Draw thin radial leader lines first so they sit cleanly behind the ring & icons
                    for ((slice, midDeg) in sliceAngles) {
                        val rad = Math.toRadians(midDeg)
                        val startPoint = Offset(
                            c.x + (outerRingRadiusPx + 2f) * cos(rad).toFloat(),
                            c.y + (outerRingRadiusPx + 2f) * sin(rad).toFloat(),
                        )
                        val endPoint = Offset(
                            c.x + (nodeOrbitRadiusX * 0.78f) * cos(rad).toFloat(),
                            c.y + (nodeOrbitRadiusY * 0.78f) * sin(rad).toFloat(),
                        )
                        drawLine(
                            color = slice.color.copy(alpha = 0.55f),
                            start = startPoint,
                            end = endPoint,
                            strokeWidth = 2.2f,
                        )
                    }

                    // Draw colored arcs
                    var startAngle = -90f
                    val gapAngle = if (slices.size > 1) 1.0f else 0f
                    for (slice in slices) {
                        val rawSweep = ((slice.amount / totalValue) * 360.0 * sweepProgress).toFloat()
                        val sweep = (rawSweep - gapAngle).coerceAtLeast(1.5f)
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt),
                        )
                        startAngle += rawSweep
                    }

                    // Subtle crisp inner border
                    drawCircle(
                        color = bgColor,
                        radius = (outerRingRadiusPx - strokeWidthPx) - 1f,
                        center = c,
                    )
                }
            }

            // Center totals inside the donut hole
            val innerHoleDp = with(density) { ((outerRingRadiusPx - strokeWidthPx) * 1.9f).toDp() }
            Column(
                modifier = Modifier
                    .size(innerHoleDp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (showOnlyTotal) {
                    if (centerLabel != null) {
                        Text(
                            text = centerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = if (hideBalance) "••••" else formatMoney(centerTotal, currencyCode, language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = if (hideBalance) "••••" else formatMoney(centerIncome, currencyCode, language),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = MonefyColors.IncomeGreen,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (hideBalance) "••••" else formatMoney(centerExpense, currencyCode, language),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = MonefyColors.ExpenseRed,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Surrounding colorful outlined category icons with % labels
            val nodeHalfSizePx = with(density) { 26.dp.toPx() }
            sliceAngles.forEach { (slice, midDeg) ->
                val rad = Math.toRadians(midDeg)
                val targetX = centerX + nodeOrbitRadiusX * cos(rad).toFloat()
                val targetY = centerY + nodeOrbitRadiusY * sin(rad).toFloat()
                val clampedX = targetX.coerceIn(nodeHalfSizePx, widthPx - nodeHalfSizePx)
                val clampedY = targetY.coerceIn(nodeHalfSizePx, heightPx - nodeHalfSizePx)
                val offsetX = (clampedX - centerX).roundToInt()
                val offsetY = (clampedY - centerY).roundToInt()
                val catName = slice.category?.name?.value ?: strings.uncategorized

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(offsetX, offsetY) }
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .then(
                            if (onSliceClick != null) {
                                Modifier.clickable { onSliceClick(slice) }
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            contentDescription = "$catName ${formatPercent(slice.percentage)}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = resolveCategoryIcon(slice.category?.icon?.id),
                            contentDescription = null,
                            tint = slice.color,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = formatPercent(slice.percentage),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
