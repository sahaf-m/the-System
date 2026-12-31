package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.ComplaintEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.domain.model.ComplaintStatus
import com.example.domain.model.PriorityType
import com.example.ui.components.formatDateTime
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSubtle
import com.example.ui.viewmodel.AdminDashboardState

@Composable
fun AdminManageTab(
    state: AdminDashboardState,
    onAddBranch: (String, String, String, String, Int) -> Unit,
    onToggleBranch: (BranchEntity) -> Unit,
    onAddService: (String, String, String, Int) -> Unit,
    onToggleService: (BankingServiceEntity) -> Unit,
    onAddCounter: (Long, Long?) -> Unit,
    onToggleCounter: (ServiceCounterEntity) -> Unit,
    onAddEmployee: (String, String, String, String, Long, Long?) -> Unit
) {
    var section by remember { mutableIntStateOf(0) }
    var showAddBranch by remember { mutableStateOf(false) }
    var showAddService by remember { mutableStateOf(false) }
    var showAddEmployee by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("Branches", "Services", "Counters", "Staff").withIndex().toList()) { (i, label) ->
                FilterChip(
                    selected = section == i,
                    onClick = { section = i },
                    label = { Text(label) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (section) {
                0 -> {
                    item {
                        Button(
                            onClick = { showAddBranch = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Bank Branch")
                        }
                    }
                    items(state.branches, key = { it.id }) { br ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${br.name} (${br.code})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text(br.address, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                                    Text("${br.openHours} • ${br.totalCounters} counters", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                                Switch(checked = br.isActive, onCheckedChange = { onToggleBranch(br) })
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Button(
                            onClick = { showAddService = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Banking Service")
                        }
                    }
                    items(state.services, key = { it.id }) { svc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${svc.name} (${svc.code})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text(svc.description, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                                    Text("Avg duration: ${svc.avgDurationMinutes} min", style = MaterialTheme.typography.labelSmall, color = EmeraldAccent)
                                }
                                Switch(checked = svc.isActive, onCheckedChange = { onToggleService(svc) })
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        val firstBranch = state.branches.firstOrNull()
                        if (firstBranch != null) {
                            OutlinedButton(
                                onClick = { onAddCounter(firstBranch.id, null) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Universal Counter to ${firstBranch.code}")
                            }
                        }
                    }
                    items(state.counters, key = { it.id }) { ctr ->
                        val br = state.branches.firstOrNull { it.id == ctr.branchId }?.code ?: ""
                        val svcName = ctr.serviceId?.let { id -> state.services.firstOrNull { it.id == id }?.name } ?: "Universal"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$br — ${ctr.label}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text("Routing: $svcName • Status: ${ctr.status}", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                                }
                                Switch(checked = ctr.status != "CLOSED", onCheckedChange = { onToggleCounter(ctr) })
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Button(
                            onClick = { showAddEmployee = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Bank Teller")
                        }
                    }
                    items(state.employees, key = { it.userId }) { emp ->
                        val user = state.users.firstOrNull { it.id == emp.userId }
                        val br = state.branches.firstOrNull { it.id == emp.branchId }?.name ?: "Branch"
                        val ctr = state.counters.firstOrNull { it.id == emp.assignedCounterId }?.label ?: "Unassigned"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user?.fullName ?: emp.employeeCode, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text("$br • $ctr", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                                    Text(user?.email ?: "", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                                Text(emp.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBranch) {
        var code by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var hours by remember { mutableStateOf("09:00 – 17:00") }
        AlertDialog(
            onDismissRequest = { showAddBranch = false },
            title = { Text("Add Bank Branch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Branch Code (e.g. WST)") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, label = { Text("Branch Name") }, singleLine = true)
                    OutlinedTextField(address, { address = it }, label = { Text("Address") }, singleLine = true)
                    OutlinedTextField(hours, { hours = it }, label = { Text("Open Hours") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddBranch(code, name, address, hours, 3); showAddBranch = false }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddBranch = false }) { Text("Cancel") } }
        )
    }

    if (showAddService) {
        var code by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var avg by remember { mutableStateOf("8") }
        AlertDialog(
            onDismissRequest = { showAddService = false },
            title = { Text("Add Banking Service") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Code (e.g. FXS)") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, label = { Text("Service Name") }, singleLine = true)
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(avg, { avg = it.filter { ch -> ch.isDigit() } }, label = { Text("Avg Minutes") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddService(code, name, desc, avg.toIntOrNull() ?: 8); showAddService = false }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddService = false }) { Text("Cancel") } }
        )
    }

    if (showAddEmployee) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("+1-555-0190") }
        var password by remember { mutableStateOf("Teller123!") }
        val branchId = state.branches.firstOrNull()?.id ?: 1L
        val counterId = state.counters.firstOrNull { it.branchId == branchId }?.id
        AlertDialog(
            onDismissRequest = { showAddEmployee = false },
            title = { Text("Add Bank Teller") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(password, { password = it }, label = { Text("Initial Password") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddEmployee(name, email, phone, password, branchId, counterId); showAddEmployee = false }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddEmployee = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminPoliciesAndAuditTab(
    state: AdminDashboardState,
    onUpdatePolicy: (PriorityPolicyEntity) -> Unit,
    onUpdateComplaint: (Long, ComplaintStatus, String) -> Unit
) {
    var selectedComplaint by remember { mutableStateOf<ComplaintEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Priority Queue Policies", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            Text("Configurable fairness rules & anti-starvation caps.", style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
        }
        items(state.policies.filter { PriorityType.fromName(it.priorityType).isPriority }, key = { it.priorityType }) { pol ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pol.label, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text(pol.description, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                        }
                        Switch(checked = pol.isEnabled, onCheckedChange = { onUpdatePolicy(pol.copy(isEnabled = it)) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Score: ${pol.weightScore} • Max streak: ${pol.maxConsecutivePriority}",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = EmeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onUpdatePolicy(pol.copy(maxConsecutivePriority = (pol.maxConsecutivePriority % 4) + 1)) }) {
                            Text("Adjust Cap")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Customer Complaints (${state.complaints.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
        }
        items(state.complaints, key = { it.id }) { cp ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateBorder),
                onClick = { selectedComplaint = cp },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cp.subject, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        Text(cp.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldAccent)
                    }
                    Text(cp.description, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                    if (cp.adminResponse.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Admin reply: ${cp.adminResponse}", style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Security, null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                Text("Security Audit Log", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            }
        }
        items(state.auditLogs.take(20), key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = NavyPrimary)
                        Text(formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = SlateSubtle)
                }
            }
        }
    }

    selectedComplaint?.let { cp ->
        var response by remember(cp.id) { mutableStateOf(cp.adminResponse) }
        var status by remember(cp.id) { mutableStateOf(ComplaintStatus.fromName(cp.status)) }
        AlertDialog(
            onDismissRequest = { selectedComplaint = null },
            title = { Text("Respond to Complaint") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(cp.subject, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ComplaintStatus.entries) { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                        }
                    }
                    OutlinedTextField(response, { response = it }, label = { Text("Admin Response") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = { onUpdateComplaint(cp.id, status, response); selectedComplaint = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { selectedComplaint = null }) { Text("Cancel") } }
        )
    }
}
