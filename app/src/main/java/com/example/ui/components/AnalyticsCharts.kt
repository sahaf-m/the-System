package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSubtle
import com.example.ui.viewmodel.ServiceStatRow

/** Horizontal bar distribution chart rendered with Compose Canvas. */
@Composable
fun ServiceDistributionBars(
    rows: List<ServiceStatRow>,
    modifier: Modifier = Modifier
) {
    val maxCount = (rows.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            val ratio = row.count.toFloat() / maxCount.toFloat()
            val barColor = if (index == 0) EmeraldAccent else NavyPrimary
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.serviceName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${row.count} (${"%.0f".format(row.avgMinutes)}m)",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        color = SlateSubtle
                    )
                }
                Spacer(Modifier.height(4.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    drawRoundRect(
                        color = SlateBorder.copy(alpha = 0.65f),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        size = size
                    )
                    if (ratio > 0f) {
                        drawRoundRect(
                            color = barColor,
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            size = Size(width = (size.width * ratio).coerceAtLeast(12.dp.toPx()), height = size.height)
                        )
                    }
                }
            }
        }
    }
}

/** Priority vs Standard ring donut visualization rendered cleanly with Compose Canvas. */
@Composable
fun PrioritySplitDonut(
    priorityCount: Int,
    normalCount: Int,
    modifier: Modifier = Modifier
) {
    val total = (priorityCount + normalCount).coerceAtLeast(1)
    val prioritySweep = 360f * (priorityCount.toFloat() / total.toFloat())
    val normalSweep = 360f - prioritySweep

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(100.dp)) {
                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Butt)
                val inset = stroke.width / 2f
                val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(
                    color = NavyPrimary,
                    startAngle = -90f + prioritySweep,
                    sweepAngle = normalSweep.coerceAtLeast(if (normalCount > 0) 2f else 0f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = stroke
                )
                if (priorityCount > 0) {
                    drawArc(
                        color = AmberWarn,
                        startAngle = -90f,
                        sweepAngle = prioritySweep.coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = stroke
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${priorityCount + normalCount}",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "TICKETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSubtle
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            LegendItem(color = AmberWarn, label = "Priority Queue", value = "$priorityCount (${(priorityCount * 100 / total)}%)")
            LegendItem(color = NavyPrimary, label = "Standard FIFO", value = "$normalCount (${(normalCount * 100 / total)}%)")
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
