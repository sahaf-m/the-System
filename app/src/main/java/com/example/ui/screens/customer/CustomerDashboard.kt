package com.example.ui.screens.customer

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PriorityType
import com.example.domain.model.TicketStatus
import com.example.security.UserSession
import com.example.ui.components.DigitalTicketPass
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeedbackBannerBar
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.components.serviceIconFor
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSubtle
import com.example.ui.viewmodel.CustomerDashboardState
import com.example.ui.viewmodel.CustomerFeedbackBanner

private data class CustNavTab(
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDashboardScreen(
    session: UserSession,
    state: CustomerDashboardState,
    banner: CustomerFeedbackBanner?,
    onDismissBanner: () -> Unit,
    onSelectBranch: (Long) -> Unit,
    onSelectService: (Long) -> Unit,
    onSelectPriority: (PriorityType) -> Unit,
    onGenerateTicket: (String, () -> Unit) -> Unit,
    onCancelTicket: (Long) -> Unit,
    onMarkNotificationRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onSubmitComplaint: (Long, Long?, String, String) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showComplaintDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }

    val tabs = listOf(
        CustNavTab("Home", Icons.Rounded.Home, Icons.Outlined.Home),
        CustNavTab("Ticket", Icons.Rounded.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
        CustNavTab("History", Icons.Rounded.History, Icons.Outlined.History),
        CustNavTab("Alerts", Icons.Rounded.Notifications, Icons.Outlined.Notifications)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isDesktop = maxWidth >= 840.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "TrustQueue",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${session.fullName} • ${session.accountRef ?: "Customer"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBBD0EA)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showComplaintDialog = true },
                            modifier = Modifier.testTag("customer_feedback_btn")
                        ) {
                            Icon(Icons.Rounded.Feedback, contentDescription = "Submit feedback", tint = Color.White)
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("customer_logout_btn")
                        ) {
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
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 3 && state.unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${state.unreadCount}") } }) {
                                            Icon(if (selectedTab == idx) tab.activeIcon else tab.inactiveIcon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(if (selectedTab == idx) tab.activeIcon else tab.inactiveIcon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("cust_nav_${tab.label.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Color.White,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    if (idx == 3 && state.unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${state.unreadCount}") } }) {
                                            Icon(if (selectedTab == idx) tab.activeIcon else tab.inactiveIcon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(if (selectedTab == idx) tab.activeIcon else tab.inactiveIcon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    FeedbackBannerBar(
                        banner = banner,
                        onDismiss = onDismissBanner,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    when (selectedTab) {
                        0 -> CustomerHomeTab(
                            state = state,
                            isDesktop = isDesktop,
                            onGoToTicket = { selectedTab = 1 },
                            onCancelTicket = onCancelTicket
                        )
                        1 -> CustomerGetTicketTab(
                            state = state,
                            isDesktop = isDesktop,
                            onSelectBranch = onSelectBranch,
                            onSelectService = onSelectService,
                            onSelectPriority = onSelectPriority,
                            onGenerateTicket = { notes -> onGenerateTicket(notes) { selectedTab = 0 } }
                        )
                        2 -> CustomerHistoryTab(state = state, onOpenFeedback = { showComplaintDialog = true })
                        3 -> CustomerAlertsTab(
                            state = state,
                            onMarkRead = onMarkNotificationRead,
                            onMarkAllRead = onMarkAllRead
                        )
                    }
                }
            }
        }
    }

    if (showComplaintDialog) {
        SubmitComplaintDialog(
            state = state,
            onDismiss = { showComplaintDialog = false },
            onSubmit = { bId, tId, subj, desc ->
                onSubmitComplaint(bId, tId, subj, desc)
                showComplaintDialog = false
            }
        )
    }
}

@Composable
private fun CustomerHomeTab(
    state: CustomerDashboardState,
    isDesktop: Boolean,
    onGoToTicket: () -> Unit,
    onCancelTicket: (Long) -> Unit
) {
    val activeTicket = state.customerTickets.firstOrNull { TicketStatus.fromName(it.status).isActive }
    val activeBranch = state.branches.firstOrNull { it.id == (activeTicket?.branchId ?: state.selectedBranchId) }
    val branchTickets = state.allTickets.filter { it.branchId == activeBranch?.id }
    val servingTickets = branchTickets.filter { it.status == TicketStatus.SERVING.name || it.status == TicketStatus.CALLED.name }
    val waitingCount = branchTickets.count { it.status == TicketStatus.WAITING.name }
    val openCounters = state.counters.count { it.branchId == activeBranch?.id && it.status != "CLOSED" }

    val leftColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (activeTicket != null) {
                val svcName = state.services.firstOrNull { it.id == activeTicket.serviceId }?.name ?: "Banking Service"
                val counterLabel = activeTicket.assignedCounterId?.let { cid ->
                    state.counters.firstOrNull { it.id == cid }?.label
                }
                DigitalTicketPass(
                    ticketNumber = activeTicket.ticketNumber,
                    branchName = activeBranch?.name ?: "Branch",
                    serviceName = svcName,
                    status = TicketStatus.fromName(activeTicket.status),
                    priority = PriorityType.fromName(activeTicket.priorityType),
                    positionLabel = when (TicketStatus.fromName(activeTicket.status)) {
                        TicketStatus.CALLED, TicketStatus.SERVING -> "CALL"
                        else -> "#${state.activeTicketPosition ?: 1}"
                    },
                    etaMinutes = state.activeTicketEta ?: activeTicket.estimatedWaitMinutes,
                    counterLabel = counterLabel,
                    issuedAtMillis = activeTicket.createdAt,
                    footerContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onCancelTicket(activeTicket.id) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_active_ticket_btn")
                            ) {
                                Icon(Icons.Rounded.Cancel, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cancel Ticket", color = Color.White)
                            }
                            Button(
                                onClick = onGoToTicket,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AddCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Another Service")
                            }
                        }
                    }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NavyPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "No Active Queue Ticket",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Pick your branch and banking service to reserve a digital ticket and wait comfortably.",
                            color = Color(0xFFD0DFEE),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onGoToTicket,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                            modifier = Modifier.height(48.dp).testTag("home_get_ticket_btn")
                        ) {
                            Icon(Icons.Rounded.AddCircle, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Digital Ticket")
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiMetricCard(
                    title = "Waiting Now",
                    value = "$waitingCount",
                    subtitle = activeBranch?.code ?: "Branch",
                    icon = Icons.Rounded.Schedule,
                    accentColor = SkyInfo,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Open Counters",
                    value = "$openCounters",
                    subtitle = "Serving live",
                    icon = Icons.Rounded.AccountBalance,
                    accentColor = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val rightColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Currently Serving — ${activeBranch?.name ?: "Branch"}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (servingTickets.isEmpty()) {
                EmptyStateCard(
                    title = "Counters Ready",
                    message = "No ticket is actively being served right now. Next call appears here live.",
                    icon = Icons.Rounded.AccountBalance
                )
            } else {
                servingTickets.forEach { t ->
                    val svc = state.services.firstOrNull { it.id == t.serviceId }?.name ?: "Service"
                    val ctr = state.counters.firstOrNull { it.id == t.assignedCounterId }?.label ?: "Counter"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EmeraldSoft)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = t.ticketNumber,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldAccent,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = svc, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(text = ctr, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            }
                            StatusPill(status = TicketStatus.fromName(t.status))
                        }
                    }
                }
            }

            if (state.orderedBranchQueue.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Upcoming Queue Order",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                state.orderedBranchQueue.take(6).forEach { entry ->
                    val svc = state.services.firstOrNull { it.id == entry.ticket.serviceId }?.name ?: "Service"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "#${entry.position}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = SlateSubtle,
                                modifier = Modifier.width(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = entry.ticket.ticketNumber,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NavyPrimary
                                    )
                                    PriorityBadge(PriorityType.fromName(entry.ticket.priorityType))
                                }
                                Text(text = svc, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            }
                            Text(
                                text = "~${entry.estimatedWaitMinutes}m",
                                fontFamily = MonoFontFamily,
                                fontSize = 13.sp,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (isDesktop) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1.05f)) { leftColumn() }
                    Box(modifier = Modifier.weight(0.95f)) { rightColumn() }
                }
            }
        } else {
            item { leftColumn() }
            item { rightColumn() }
        }
    }
}

@Composable
private fun CustomerGetTicketTab(
    state: CustomerDashboardState,
    isDesktop: Boolean,
    onSelectBranch: (Long) -> Unit,
    onSelectService: (Long) -> Unit,
    onSelectPriority: (PriorityType) -> Unit,
    onGenerateTicket: (String) -> Unit
) {
    var notes by remember { mutableStateOf("") }
    val activeBranches = state.branches.filter { it.isActive }
    val activeServices = state.services.filter { it.isActive }
    val enabledPolicies = state.policies.filter { it.isEnabled }.associateBy { it.priorityType }
    val selectedBranch = activeBranches.firstOrNull { it.id == state.selectedBranchId }
    val selectedService = activeServices.firstOrNull { it.id == state.selectedServiceId }

    val selectionPane: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "1. Select Branch",
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(activeBranches, key = { it.id }) { branch ->
                    val selected = branch.id == state.selectedBranchId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) NavyPrimary else Color.White,
                        border = BorderStroke(1.dp, if (selected) NavyPrimary else SlateBorder),
                        modifier = Modifier
                            .width(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectBranch(branch.id) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = branch.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) Color.White else NavyPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = branch.openHours,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) Color(0xFFBBD0EA) else SlateSubtle
                            )
                        }
                    }
                }
            }

            Text(
                text = "2. Choose Banking Service",
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary
            )
            activeServices.forEach { svc ->
                val selected = svc.id == state.selectedServiceId
                val waitingForSvc = state.allTickets.count {
                    it.branchId == state.selectedBranchId && it.serviceId == svc.id && it.status == TicketStatus.WAITING.name
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) EmeraldSoft else Color.White,
                    border = BorderStroke(1.5.dp, if (selected) EmeraldAccent else SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectService(svc.id) }
                        .testTag("service_option_${svc.code.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) EmeraldAccent else Color(0xFFEAF0F7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = serviceIconFor(svc.iconKey),
                                contentDescription = svc.name,
                                tint = if (selected) Color.White else NavyPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = svc.name, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text(text = svc.description, style = MaterialTheme.typography.bodySmall, color = SlateSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${svc.avgDurationMinutes}m avg",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = NavyPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$waitingForSvc waiting",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        }
    }

    val confirmPane: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    text = "3. Priority & Confirmation",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary
                )
                if (isDesktop && selectedBranch != null && selectedService != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(selectedBranch.name, style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                            Text(
                                "${selectedService.name} (${selectedService.code}) • ~${selectedService.avgDurationMinutes}m avg",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSubtle
                            )
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = PriorityType.entries.filter { it == PriorityType.NORMAL || enabledPolicies.containsKey(it.name) }
                    items(options, key = { it.name }) { p ->
                        FilterChip(
                            selected = state.selectedPriority == p,
                            onClick = { onSelectPriority(p) },
                            label = { Text(p.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Request Note (Optional, no PINs/secrets)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ticket_notes_input")
                )
                Button(
                    onClick = {
                        onGenerateTicket(notes)
                        notes = ""
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("generate_ticket_submit_btn")
                ) {
                    Icon(Icons.Rounded.ConfirmationNumber, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Digital Queue Ticket", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (isDesktop) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1.2f)) { selectionPane() }
                    Box(modifier = Modifier.weight(0.8f)) { confirmPane() }
                }
            }
        } else {
            item { selectionPane() }
            item { confirmPane() }
        }
    }
}

@Composable
private fun CustomerHistoryTab(
    state: CustomerDashboardState,
    onOpenFeedback: () -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = state.customerTickets.filter {
        when (filter) {
            "ACTIVE" -> TicketStatus.fromName(it.status).isActive
            "COMPLETED" -> it.status == TicketStatus.COMPLETED.name
            "CANCELLED" -> it.status == TicketStatus.CANCELLED.name || it.status == TicketStatus.SKIPPED.name
            else -> true
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Queue History", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                TextButton(onClick = onOpenFeedback) {
                    Text("Report Issue")
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "ACTIVE", "COMPLETED", "CANCELLED")) { tag ->
                    FilterChip(
                        selected = filter == tag,
                        onClick = { filter = tag },
                        label = { Text(tag.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Tickets Found",
                    message = "Your completed, cancelled, and active queue tickets will appear here.",
                    icon = Icons.Rounded.History
                )
            }
        } else {
            items(filtered, key = { it.id }) { t ->
                val branch = state.branches.firstOrNull { it.id == t.branchId }?.name ?: "Branch"
                val svc = state.services.firstOrNull { it.id == t.serviceId }?.name ?: "Service"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = t.ticketNumber,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyPrimary
                                )
                                PriorityBadge(PriorityType.fromName(t.priorityType))
                            }
                            Text("$svc • $branch", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            Text(formatDateTime(t.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                        StatusPill(TicketStatus.fromName(t.status))
                    }
                }
            }
        }

        if (state.complaints.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Submitted Feedback", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            }
            items(state.complaints, key = { "c_${it.id}" }) { c ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.subject, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text(c.status, style = MaterialTheme.typography.labelSmall, color = EmeraldAccent, fontWeight = FontWeight.Bold)
                        }
                        Text(c.description, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                        if (c.adminResponse.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Response: ${c.adminResponse}", style = MaterialTheme.typography.bodySmall, color = NavyPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerAlertsTab(
    state: CustomerDashboardState,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Smart Queue Alerts", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                if (state.unreadCount > 0) {
                    TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
                }
            }
        }
        if (state.notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "You're All Caught Up",
                    message = "Receive live updates when tickets are issued, approaching, called, or updated.",
                    icon = Icons.Rounded.Notifications
                )
            }
        } else {
            items(state.notifications, key = { it.id }) { n ->
                val accent = when (n.type) {
                    "CALLED" -> AmberWarn
                    "SKIPPED", "CANCELLED" -> CrimsonAlert
                    "APPROACHING" -> EmeraldAccent
                    else -> NavyPrimary
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (n.isRead) Color.White else EmeraldSoft.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (n.isRead) SlateBorder else EmeraldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onMarkRead(n.id) }
                ) {
                    Row(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (n.isRead) Icons.Rounded.CheckCircle else Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            Spacer(Modifier.height(4.dp))
                            Text("${formatDateTime(n.createdAt)} • In-App + SMS-Ready", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmitComplaintDialog(
    state: CustomerDashboardState,
    onDismiss: () -> Unit,
    onSubmit: (Long, Long?, String, String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val branchId = state.selectedBranchId ?: state.branches.firstOrNull()?.id ?: 1L
    val latestTicketId = state.customerTickets.firstOrNull()?.id

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Branch Feedback") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe your experience") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(branchId, latestTicketId, subject, description) },
                enabled = subject.trim().length >= 3 && description.trim().length >= 10
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
