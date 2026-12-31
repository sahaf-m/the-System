package com.example.ui.screens.employee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.EmployeeStatus
import com.example.domain.model.PriorityType
import com.example.domain.model.TicketStatus
import com.example.security.UserSession
import com.example.ui.components.DigitalTicketPass
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeedbackBannerBar
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.formatDateTime
import com.example.ui.theme.AmberOnSoft
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSubtle
import com.example.ui.viewmodel.CustomerFeedbackBanner
import com.example.ui.viewmodel.EmployeeDashboardState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeDashboardScreen(
    session: UserSession,
    state: EmployeeDashboardState,
    banner: CustomerFeedbackBanner?,
    onDismissBanner: () -> Unit,
    onSetStatus: (EmployeeStatus) -> Unit,
    onCallNext: () -> Unit,
    onStartServing: (Long) -> Unit,
    onRecall: (Long) -> Unit,
    onComplete: (Long, String) -> Unit,
    onSkip: (Long) -> Unit,
    onTransfer: (Long, Long) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isDesktop = maxWidth >= 840.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Teller Desk Console",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${session.fullName} • ${state.counter?.label ?: "Unassigned"} (${state.branch?.code ?: ""})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBBD0EA)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onLogout, modifier = Modifier.testTag("teller_logout_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavyPrimary,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(if (selectedTab == 0) Icons.Rounded.SupportAgent else Icons.Outlined.SupportAgent, "Desk") },
                            label = { Text("Desk") },
                            modifier = Modifier.testTag("emp_nav_desk")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(if (selectedTab == 1) Icons.Rounded.FormatListNumbered else Icons.Outlined.FormatListNumbered, "Queue") },
                            label = { Text("Queue (${state.orderedWaitingQueue.size})") },
                            modifier = Modifier.testTag("emp_nav_queue")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(if (selectedTab == 2) Icons.Rounded.Analytics else Icons.Outlined.Analytics, "Stats") },
                            label = { Text("Stats") },
                            modifier = Modifier.testTag("emp_nav_stats")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = Color.White, modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.SupportAgent, "Desk") },
                            label = { Text("Desk") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.FormatListNumbered, "Queue") },
                            label = { Text("Queue") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Analytics, "Stats") },
                            label = { Text("Stats") }
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    FeedbackBannerBar(
                        banner = banner,
                        onDismiss = onDismissBanner,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    when (selectedTab) {
                        0 -> if (isDesktop) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                                    TellerDeskTab(
                                        state = state,
                                        onSetStatus = onSetStatus,
                                        onCallNext = onCallNext,
                                        onStartServing = onStartServing,
                                        onRecall = onRecall,
                                        onOpenComplete = { showCompleteDialog = true },
                                        onSkip = onSkip,
                                        onOpenTransfer = { showTransferDialog = true }
                                    )
                                }
                                Box(modifier = Modifier.weight(0.9f).fillMaxHeight()) {
                                    TellerQueueListTab(state = state)
                                }
                            }
                        } else {
                            TellerDeskTab(
                                state = state,
                                onSetStatus = onSetStatus,
                                onCallNext = onCallNext,
                                onStartServing = onStartServing,
                                onRecall = onRecall,
                                onOpenComplete = { showCompleteDialog = true },
                                onSkip = onSkip,
                                onOpenTransfer = { showTransferDialog = true }
                            )
                        }
                        1 -> TellerQueueListTab(state = state)
                        2 -> TellerStatsTab(state = state)
                    }
                }
            }
        }
    }

    val currentTicket = state.currentTicket
    if (showCompleteDialog && currentTicket != null) {
        var note by remember { mutableStateOf("Transaction completed cleanly") }
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text("Complete ${currentTicket.ticketNumber}") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Outcome Note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onComplete(currentTicket.id, note)
                    showCompleteDialog = false
                }) { Text("Complete") }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showTransferDialog && currentTicket != null) {
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text("Transfer ${currentTicket.ticketNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Route customer to another banking service queue:", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                    state.services.filter { it.isActive && it.id != currentTicket.serviceId }.forEach { svc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onTransfer(currentTicket.id, svc.id)
                                    showTransferDialog = false
                                }
                        ) {
                            Text(
                                text = "${svc.name} (${svc.code})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NavyPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTransferDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TellerDeskTab(
    state: EmployeeDashboardState,
    onSetStatus: (EmployeeStatus) -> Unit,
    onCallNext: () -> Unit,
    onStartServing: (Long) -> Unit,
    onRecall: (Long) -> Unit,
    onOpenComplete: () -> Unit,
    onSkip: (Long) -> Unit,
    onOpenTransfer: () -> Unit
) {
    val activeStatus = EmployeeStatus.fromName(state.employee?.status ?: "AVAILABLE")
    val ticket = state.currentTicket

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Counter Status:", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                EmployeeStatus.entries.forEach { st ->
                    FilterChip(
                        selected = activeStatus == st,
                        onClick = { onSetStatus(st) },
                        label = { Text(st.label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        item {
            if (ticket == null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "${state.orderedWaitingQueue.size} Waiting in Branch",
                            style = MaterialTheme.typography.headlineSmall,
                            color = NavyPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Fair anti-starvation scheduler caps consecutive priority turns at ${state.maxConsecutivePriority}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSubtle
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onCallNext,
                            enabled = state.orderedWaitingQueue.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("call_next_customer_btn")
                        ) {
                            Icon(Icons.Rounded.Campaign, null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Call Next Customer", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                val svcName = state.services.firstOrNull { it.id == ticket.serviceId }?.name ?: "Service"
                val custName = state.users.firstOrNull { it.id == ticket.customerId }?.fullName ?: "Customer"
                DigitalTicketPass(
                    ticketNumber = ticket.ticketNumber,
                    branchName = "$custName • ${state.branch?.name ?: ""}",
                    serviceName = svcName,
                    status = TicketStatus.fromName(ticket.status),
                    priority = PriorityType.fromName(ticket.priorityType),
                    positionLabel = "DESK",
                    etaMinutes = 0,
                    counterLabel = state.counter?.label ?: "Desk",
                    issuedAtMillis = ticket.createdAt,
                    footerContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (ticket.notes.isNotBlank()) {
                                Text(
                                    text = "Note: ${ticket.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD6E4F5)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (ticket.status == TicketStatus.CALLED.name) {
                                    Button(
                                        onClick = { onStartServing(ticket.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("start_service_btn")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Start")
                                    }
                                    OutlinedButton(
                                        onClick = { onRecall(ticket.id) },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("recall_ticket_btn")
                                    ) {
                                        Icon(Icons.Rounded.Replay, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Recall", color = Color.White)
                                    }
                                } else {
                                    Button(
                                        onClick = onOpenComplete,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("complete_service_btn")
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Complete Service")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSkip(ticket.id) },
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("skip_ticket_btn")
                                ) {
                                    Icon(Icons.Rounded.SkipNext, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Skip Absent", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = onOpenTransfer,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("transfer_ticket_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Transfer", color = Color.White)
                                }
                            }
                        }
                    }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiMetricCard(
                    title = "Served Today",
                    value = "${state.todayServedCount}",
                    subtitle = "Completed",
                    icon = Icons.Rounded.CheckCircle,
                    accentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Avg Handle",
                    value = "${"%.1f".format(state.avgServiceMinutes)}m",
                    subtitle = "Per customer",
                    icon = Icons.Rounded.Timer,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.orderedWaitingQueue.isNotEmpty()) {
            item { Text("Up Next (Algorithm Preview)", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
            items(state.orderedWaitingQueue.take(3), key = { it.ticket.id }) { entry ->
                val svc = state.services.firstOrNull { it.id == entry.ticket.serviceId }?.name ?: "Service"
                val cust = state.users.firstOrNull { it.id == entry.ticket.customerId }?.fullName ?: "Customer"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Text(
                            "#${entry.position}",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = SlateSubtle,
                            modifier = Modifier.width(34.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.ticket.ticketNumber, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                PriorityBadge(PriorityType.fromName(entry.ticket.priorityType))
                            }
                            Text("$cust • $svc", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                        }
                        if (entry.promotedByAntiStarvation) {
                            Surface(color = AmberSoft, shape = RoundedCornerShape(50.dp)) {
                                Text(
                                    "FAIR TURN",
                                    color = AmberOnSoft,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TellerQueueListTab(state: EmployeeDashboardState) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Live Waiting Queue (${state.orderedWaitingQueue.size})",
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary
            )
            Text(
                text = "Ordered by PriorityQueue + FIFO with max ${state.maxConsecutivePriority} consecutive priority dispatches.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateSubtle
            )
        }
        if (state.orderedWaitingQueue.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Queue Is Clear",
                    message = "All customers at this branch have been served.",
                    icon = Icons.Rounded.CheckCircle
                )
            }
        } else {
            items(state.orderedWaitingQueue, key = { it.ticket.id }) { entry ->
                val svc = state.services.firstOrNull { it.id == entry.ticket.serviceId }?.name ?: "Service"
                val cust = state.users.firstOrNull { it.id == entry.ticket.customerId }?.fullName ?: "Customer"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Text(
                            "#${entry.position}",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldAccent,
                            modifier = Modifier.width(34.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.ticket.ticketNumber, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                PriorityBadge(PriorityType.fromName(entry.ticket.priorityType))
                            }
                            Text("$cust • $svc", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            if (entry.promotedByAntiStarvation) {
                                Text("Promoted by anti-starvation fairness rule", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                            }
                        }
                        Text(
                            "~${entry.estimatedWaitMinutes}m",
                            fontFamily = MonoFontFamily,
                            fontSize = 13.sp,
                            color = NavyPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TellerStatsTab(state: EmployeeDashboardState) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiMetricCard(
                    title = "Served Today",
                    value = "${state.todayServedCount}",
                    subtitle = "Completed tickets",
                    icon = Icons.Rounded.CheckCircle,
                    accentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Skipped Today",
                    value = "${state.todaySkippedCount}",
                    subtitle = "Marked absent",
                    icon = Icons.Rounded.SkipNext,
                    accentColor = CrimsonAlert,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Text("Service Records Log", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
        }
        if (state.serviceRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Completed Records Yet",
                    message = "Finished customer sessions will be logged here with handle time metrics.",
                    icon = Icons.Rounded.Analytics
                )
            }
        } else {
            items(state.serviceRecords, key = { it.id }) { rec ->
                val svc = state.services.firstOrNull { it.id == rec.serviceId }?.name ?: "Service"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(svc, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text(rec.outcomeNote, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            Text(formatDateTime(rec.recordedAt), style = MaterialTheme.typography.labelSmall, color = SlateSubtle)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${rec.serviceDurationSeconds / 60}m ${rec.serviceDurationSeconds % 60}s",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAccent
                            )
                            Text("Wait ${rec.waitDurationSeconds / 60}m", style = MaterialTheme.typography.labelSmall, color = SlateSubtle)
                        }
                    }
                }
            }
        }
    }
}
