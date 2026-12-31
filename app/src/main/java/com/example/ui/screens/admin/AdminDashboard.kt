package com.example.ui.screens.admin

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.domain.model.ComplaintStatus
import com.example.domain.model.ReportPeriod
import com.example.security.UserSession
import com.example.ui.components.FeedbackBannerBar
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PrioritySplitDonut
import com.example.ui.components.ServiceDistributionBars
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSubtle
import com.example.ui.viewmodel.AdminDashboardState
import com.example.ui.viewmodel.CustomerFeedbackBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    session: UserSession,
    state: AdminDashboardState,
    banner: CustomerFeedbackBanner?,
    onDismissBanner: () -> Unit,
    onSetPeriod: (ReportPeriod) -> Unit,
    onAddBranch: (String, String, String, String, Int) -> Unit,
    onToggleBranch: (BranchEntity) -> Unit,
    onAddService: (String, String, String, Int) -> Unit,
    onToggleService: (BankingServiceEntity) -> Unit,
    onAddCounter: (Long, Long?) -> Unit,
    onToggleCounter: (ServiceCounterEntity) -> Unit,
    onAddEmployee: (String, String, String, String, Long, Long?) -> Unit,
    onUpdatePolicy: (PriorityPolicyEntity) -> Unit,
    onUpdateComplaint: (Long, ComplaintStatus, String) -> Unit,
    buildExportText: () -> String,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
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
                                text = "Operations Command",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${session.fullName} • ${session.adminLevel ?: "Administrator"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBBD0EA)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_btn")) {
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
                            icon = { Icon(if (selectedTab == 0) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard, "Overview") },
                            label = { Text("Overview") },
                            modifier = Modifier.testTag("admin_nav_overview")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(if (selectedTab == 1) Icons.Rounded.Settings else Icons.Outlined.Settings, "Ops") },
                            label = { Text("Manage") },
                            modifier = Modifier.testTag("admin_nav_manage")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(if (selectedTab == 2) Icons.Rounded.Analytics else Icons.Outlined.Analytics, "Reports") },
                            label = { Text("Reports") },
                            modifier = Modifier.testTag("admin_nav_reports")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(if (selectedTab == 3) Icons.Rounded.Policy else Icons.Outlined.Policy, "Policies") },
                            label = { Text("Policies") },
                            modifier = Modifier.testTag("admin_nav_policies")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = Color.White, modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Rounded.Dashboard, "Overview") }, label = { Text("Overview") })
                        NavigationRailItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Rounded.Settings, "Manage") }, label = { Text("Manage") })
                        NavigationRailItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Rounded.Analytics, "Reports") }, label = { Text("Reports") })
                        NavigationRailItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Rounded.Policy, "Policies") }, label = { Text("Policies") })
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    FeedbackBannerBar(
                        banner = banner,
                        onDismiss = onDismissBanner,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    when (selectedTab) {
                        0 -> AdminOverviewTab(state = state, isDesktop = isDesktop, onOpenComplaints = { selectedTab = 3 })
                        1 -> AdminManageTab(
                            state = state,
                            onAddBranch = onAddBranch,
                            onToggleBranch = onToggleBranch,
                            onAddService = onAddService,
                            onToggleService = onToggleService,
                            onAddCounter = onAddCounter,
                            onToggleCounter = onToggleCounter,
                            onAddEmployee = onAddEmployee
                        )
                        2 -> AdminAnalyticsTab(
                            state = state,
                            isDesktop = isDesktop,
                            onSetPeriod = onSetPeriod,
                            buildExportText = buildExportText
                        )
                        3 -> AdminPoliciesAndAuditTab(
                            state = state,
                            onUpdatePolicy = onUpdatePolicy,
                            onUpdateComplaint = onUpdateComplaint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    state: AdminDashboardState,
    isDesktop: Boolean,
    onOpenComplaints: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (isDesktop) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard("Customers", "${state.customerCount}", "Registered", Icons.Rounded.People, NavyPrimary, Modifier.weight(1f))
                    KpiMetricCard("Active Queue", "${state.activeTicketsCount}", "${state.servingNowCount} serving now", Icons.Rounded.ConfirmationNumber, SkyInfo, Modifier.weight(1f))
                    KpiMetricCard("Avg Wait", "${"%.1f".format(state.avgWaitMinutes)}m", "${state.reportPeriod.label} window", Icons.Rounded.Timer, EmeraldAccent, Modifier.weight(1f))
                    KpiMetricCard("Tellers", "${state.availableTellersCount}/${state.employees.size}", "${state.busyTellersCount} busy", Icons.Rounded.SupportAgent, AmberWarn, Modifier.weight(1f))
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard("Customers", "${state.customerCount}", "Registered", Icons.Rounded.People, NavyPrimary, Modifier.weight(1f))
                    KpiMetricCard("Active Queue", "${state.activeTicketsCount}", "${state.servingNowCount} serving now", Icons.Rounded.ConfirmationNumber, SkyInfo, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard("Avg Wait", "${"%.1f".format(state.avgWaitMinutes)}m", "${state.reportPeriod.label} window", Icons.Rounded.Timer, EmeraldAccent, Modifier.weight(1f))
                    KpiMetricCard("Tellers", "${state.availableTellersCount}/${state.employees.size}", "${state.busyTellersCount} busy", Icons.Rounded.SupportAgent, AmberWarn, Modifier.weight(1f))
                }
            }
        }

        if (state.openComplaintsCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberSoft,
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f)),
                    onClick = onOpenComplaints,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.ReportProblem, null, tint = AmberWarn, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${state.openComplaintsCount} Open Customer Complaint(s)",
                                style = MaterialTheme.typography.titleSmall,
                                color = NavyPrimary
                            )
                            Text("Tap to review and respond in Policies & Audit", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                        }
                    }
                }
            }
        }

        val branchPanel: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Branch Performance Snapshot", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                state.branchBreakdown.forEach { br ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Rounded.AccountBalance, null, tint = NavyPrimary, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(br.branchName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text("${br.openCounters} open counters", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${br.activeWaiting} wait", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = SkyInfo, fontSize = 13.sp)
                                Text("${br.completedCount} done", fontFamily = MonoFontFamily, color = EmeraldAccent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        val volumePanel: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Service Volume (${state.reportPeriod.label})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Spacer(Modifier.height(12.dp))
                    ServiceDistributionBars(rows = state.serviceBreakdown.take(5))
                }
            }
        }

        if (isDesktop) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) { branchPanel() }
                    Column(modifier = Modifier.weight(1f)) {
                        Spacer(Modifier.height(30.dp))
                        volumePanel()
                    }
                }
            }
        } else {
            item { branchPanel() }
            item { volumePanel() }
        }
    }
}

@Composable
private fun AdminAnalyticsTab(
    state: AdminDashboardState,
    isDesktop: Boolean,
    onSetPeriod: (ReportPeriod) -> Unit,
    buildExportText: () -> String
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ReportPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = state.reportPeriod == p,
                        onClick = { onSetPeriod(p) },
                        label = { Text(p.label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
                if (isDesktop) {
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "TrustQueue ${state.reportPeriod.label} Report")
                                putExtra(Intent.EXTRA_TEXT, buildExportText())
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Report"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.height(48.dp).testTag("export_report_btn")
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export ${state.reportPeriod.label} Summary")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiMetricCard("Issued", "${state.periodTicketCount}", state.reportPeriod.label, Icons.Rounded.ConfirmationNumber, NavyPrimary, Modifier.weight(1f))
                KpiMetricCard("Completed", "${state.periodCompletedCount}", "Avg ${"%.1f".format(state.avgWaitMinutes)}m wait", Icons.Rounded.Analytics, EmeraldAccent, Modifier.weight(1f))
            }
        }

        val donutCard: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Priority vs Standard Queue Split", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Spacer(Modifier.height(12.dp))
                    PrioritySplitDonut(
                        priorityCount = state.periodPriorityCount,
                        normalCount = state.periodNormalCount
                    )
                }
            }
        }

        val servicesCard: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("All Banking Services", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Spacer(Modifier.height(12.dp))
                    ServiceDistributionBars(rows = state.serviceBreakdown)
                }
            }
        }

        if (isDesktop) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(0.9f)) { donutCard() }
                    Column(modifier = Modifier.weight(1.1f)) { servicesCard() }
                }
            }
        } else {
            item { donutCard() }
            item { servicesCard() }
            item {
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "TrustQueue ${state.reportPeriod.label} Report")
                            putExtra(Intent.EXTRA_TEXT, buildExportText())
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Report"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_report_btn")
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export ${state.reportPeriod.label} Summary")
                }
            }
        }
    }
}
