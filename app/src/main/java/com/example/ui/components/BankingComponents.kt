package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PriorityType
import com.example.domain.model.TicketStatus
import com.example.ui.theme.AmberOnSoft
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonOnSoft
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldOnSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SkyOnSoft
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSubtle
import com.example.ui.viewmodel.CustomerFeedbackBanner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun serviceIconFor(iconKey: String): ImageVector = when (iconKey) {
    "deposit" -> Icons.Rounded.Savings
    "withdraw" -> Icons.Rounded.Payments
    "transfer" -> Icons.AutoMirrored.Rounded.CompareArrows
    "account_open" -> Icons.Rounded.PersonAdd
    "account_info" -> Icons.Rounded.Badge
    "loan" -> Icons.Rounded.RequestQuote
    "card" -> Icons.Rounded.CreditCard
    "support" -> Icons.Rounded.SupportAgent
    else -> Icons.AutoMirrored.Rounded.HelpOutline
}

fun formatClockTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(millis))

@Composable
fun FeedbackBannerBar(
    banner: CustomerFeedbackBanner?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = banner != null, modifier = modifier) {
        banner?.let { b ->
            val bg = if (b.isError) CrimsonSoft else EmeraldSoft
            val fg = if (b.isError) CrimsonOnSoft else EmeraldOnSoft
            Surface(
                color = bg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = if (b.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = b.message,
                        color = fg,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss message",
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: TicketStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        TicketStatus.WAITING -> SkySoft to SkyOnSoft
        TicketStatus.CALLED -> AmberSoft to AmberOnSoft
        TicketStatus.SERVING -> EmeraldSoft to EmeraldOnSoft
        TicketStatus.COMPLETED -> Color(0xFFE6EDF5) to NavyPrimary
        TicketStatus.SKIPPED -> CrimsonSoft to CrimsonOnSoft
        TicketStatus.CANCELLED -> Color(0xFFECEFF4) to SlateSubtle
    }
    Surface(color = bg, shape = RoundedCornerShape(50.dp), modifier = modifier) {
        Text(
            text = status.label.uppercase(),
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriorityBadge(priority: PriorityType, modifier: Modifier = Modifier) {
    if (!priority.isPriority) return
    val (bg, fg) = when (priority) {
        PriorityType.EMERGENCY -> CrimsonSoft to CrimsonOnSoft
        PriorityType.DISABILITY -> SkySoft to SkyOnSoft
        PriorityType.PREGNANT -> Color(0xFFF3E8FF) to Color(0xFF6B21A8)
        PriorityType.ELDERLY -> AmberSoft to AmberOnSoft
        PriorityType.NORMAL -> Color.Transparent to SlateMuted
    }
    Surface(color = bg, shape = RoundedCornerShape(50.dp), modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PriorityHigh,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = priority.label,
                color = fg,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

/** Boarding-pass styled active digital queue ticket with perforation divider and tabular ticket code. */
@Composable
fun DigitalTicketPass(
    ticketNumber: String,
    branchName: String,
    serviceName: String,
    status: TicketStatus,
    priority: PriorityType,
    positionLabel: String,
    etaMinutes: Int,
    counterLabel: String?,
    issuedAtMillis: Long,
    modifier: Modifier = Modifier,
    footerContent: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(NavyDeep, NavyPrimary, NavySurface)
                    )
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(EmeraldAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = branchName,
                            color = Color(0xFFD6E4F5),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(status = status)
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "QUEUE TICKET",
                            color = Color(0xFF8EA8C8),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp)
                        )
                        Text(
                            text = ticketNumber,
                            color = Color.White,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = serviceName,
                            color = Color(0xFF6EE7B7),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (priority.isPriority) {
                        PriorityBadge(priority = priority)
                    }
                }
            }

            // Ticket perforation dashed line with semicircular side cutouts
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                    val r = 10.dp.toPx()
                    drawCircle(color = Color(0xFFF3F6FA), radius = r, center = Offset(0f, size.height / 2f))
                    drawCircle(color = Color(0xFFF3F6FA), radius = r, center = Offset(size.width, size.height / 2f))
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(r + 8.dp.toPx(), size.height / 2f),
                        end = Offset(size.width - r - 8.dp.toPx(), size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                }
            }

            Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TicketMetaStat(label = "POSITION", value = positionLabel)
                    TicketMetaStat(
                        label = "EST. WAIT",
                        value = if (status == TicketStatus.CALLED || status == TicketStatus.SERVING) "NOW" else "~$etaMinutes min"
                    )
                    TicketMetaStat(
                        label = if (counterLabel != null) "COUNTER" else "ISSUED",
                        value = counterLabel ?: formatClockTime(issuedAtMillis)
                    )
                }
                if (footerContent != null) {
                    Spacer(Modifier.height(14.dp))
                    footerContent()
                }
            }
        }
    }
}

@Composable
private fun TicketMetaStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            color = Color(0xFF8EA8C8),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    color = SlateSubtle,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    message: String,
    icon: ImageVector = Icons.Rounded.Info,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateSubtle
            )
        }
    }
}
