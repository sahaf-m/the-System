package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.ComplaintEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.data.local.entity.ServiceRecordEntity
import com.example.data.local.entity.UserEntity
import com.example.data.repository.AppResult
import com.example.data.repository.BankQueueRepository
import com.example.domain.model.ComplaintStatus
import com.example.domain.model.EmployeeStatus
import com.example.domain.model.PriorityType
import com.example.domain.model.ReportPeriod
import com.example.domain.model.TicketStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ServiceStatRow(
    val serviceName: String,
    val code: String,
    val count: Int,
    val avgMinutes: Double
)

data class BranchStatRow(
    val branchId: Long,
    val branchName: String,
    val activeWaiting: Int,
    val completedCount: Int,
    val openCounters: Int
)

data class AdminDashboardState(
    val customerCount: Int = 0,
    val branches: List<BranchEntity> = emptyList(),
    val services: List<BankingServiceEntity> = emptyList(),
    val counters: List<ServiceCounterEntity> = emptyList(),
    val employees: List<EmployeeEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val tickets: List<QueueTicketEntity> = emptyList(),
    val serviceRecords: List<ServiceRecordEntity> = emptyList(),
    val policies: List<PriorityPolicyEntity> = emptyList(),
    val complaints: List<ComplaintEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val activeTicketsCount: Int = 0,
    val servingNowCount: Int = 0,
    val availableTellersCount: Int = 0,
    val busyTellersCount: Int = 0,
    val avgWaitMinutes: Double = 0.0,
    val openComplaintsCount: Int = 0,
    val reportPeriod: ReportPeriod = ReportPeriod.WEEKLY,
    val periodTicketCount: Int = 0,
    val periodCompletedCount: Int = 0,
    val periodPriorityCount: Int = 0,
    val periodNormalCount: Int = 0,
    val serviceBreakdown: List<ServiceStatRow> = emptyList(),
    val branchBreakdown: List<BranchStatRow> = emptyList()
)

class AdminViewModel(private val repository: BankQueueRepository) : ViewModel() {
    private val _reportPeriod = MutableStateFlow(ReportPeriod.WEEKLY)
    private val _banner = MutableStateFlow<CustomerFeedbackBanner?>(null)
    val banner: StateFlow<CustomerFeedbackBanner?> = _banner.asStateFlow()

    val state: StateFlow<AdminDashboardState> = combine(
        combine(
            repository.customerCount,
            repository.branches,
            repository.services,
            repository.counters,
            repository.allEmployees
        ) { cc, br, sv, ct, em ->
            Triple(cc, br to sv, ct to em)
        },
        combine(
            repository.allUsers,
            repository.allTickets,
            repository.allServiceRecords,
            repository.priorityPolicies
        ) { us, tk, sr, pl ->
            Pair(us to tk, sr to pl)
        },
        combine(
            repository.allComplaints,
            repository.auditLogs,
            _reportPeriod
        ) { cp, al, rp ->
            Triple(cp, al, rp)
        }
    ) { (custCount, brSv, ctEm), (usTk, srPl), (complaints, logs, period) ->
        val (branches, services) = brSv
        val (counters, employees) = ctEm
        val (users, tickets) = usTk
        val (records, policies) = srPl

        val cutoff = System.currentTimeMillis() - period.daysBack * 24L * 60L * 60L * 1000L
        val periodTickets = tickets.filter { it.createdAt >= cutoff }
        val periodRecords = records.filter { it.recordedAt >= cutoff }

        val activeCount = tickets.count { TicketStatus.fromName(it.status).isActive }
        val servingCount = tickets.count {
            it.status == TicketStatus.SERVING.name || it.status == TicketStatus.CALLED.name
        }
        val availTellers = employees.count { it.status == EmployeeStatus.AVAILABLE.name }
        val busyTellers = employees.count { it.status == EmployeeStatus.BUSY.name }
        val avgWait = if (periodRecords.isNotEmpty()) {
            periodRecords.map { it.waitDurationSeconds }.average() / 60.0
        } else {
            val activeWaits = tickets.filter { it.status == TicketStatus.WAITING.name }.map { it.estimatedWaitMinutes }
            if (activeWaits.isNotEmpty()) activeWaits.average() else 0.0
        }

        val serviceStats = services.map { svc ->
            val matchingTickets = periodTickets.filter { it.serviceId == svc.id }
            val matchingRecords = periodRecords.filter { it.serviceId == svc.id }
            val avg = if (matchingRecords.isNotEmpty()) {
                matchingRecords.map { it.serviceDurationSeconds }.average() / 60.0
            } else {
                svc.avgDurationMinutes.toDouble()
            }
            ServiceStatRow(svc.name, svc.code, matchingTickets.size, avg)
        }.sortedByDescending { it.count }

        val branchStats = branches.map { br ->
            BranchStatRow(
                branchId = br.id,
                branchName = br.name,
                activeWaiting = tickets.count { it.branchId == br.id && it.status == TicketStatus.WAITING.name },
                completedCount = periodTickets.count { it.branchId == br.id && it.status == TicketStatus.COMPLETED.name },
                openCounters = counters.count { it.branchId == br.id && it.status != "CLOSED" }
            )
        }

        AdminDashboardState(
            customerCount = custCount,
            branches = branches,
            services = services,
            counters = counters,
            employees = employees,
            users = users,
            tickets = tickets,
            serviceRecords = records,
            policies = policies,
            complaints = complaints,
            auditLogs = logs,
            activeTicketsCount = activeCount,
            servingNowCount = servingCount,
            availableTellersCount = availTellers,
            busyTellersCount = busyTellers,
            avgWaitMinutes = avgWait,
            openComplaintsCount = complaints.count { it.status != ComplaintStatus.RESOLVED.name },
            reportPeriod = period,
            periodTicketCount = periodTickets.size,
            periodCompletedCount = periodTickets.count { it.status == TicketStatus.COMPLETED.name },
            periodPriorityCount = periodTickets.count { PriorityType.fromName(it.priorityType).isPriority },
            periodNormalCount = periodTickets.count { !PriorityType.fromName(it.priorityType).isPriority },
            serviceBreakdown = serviceStats,
            branchBreakdown = branchStats
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminDashboardState())

    fun clearBanner() { _banner.value = null }

    fun setReportPeriod(period: ReportPeriod) { _reportPeriod.value = period }

    fun addBranch(code: String, name: String, address: String, openHours: String, counters: Int) {
        viewModelScope.launch {
            handleResult(repository.addBranch(code, name, address, openHours, counters), "Branch created.")
        }
    }

    fun toggleBranch(branch: BranchEntity) {
        viewModelScope.launch {
            handleResult(repository.toggleBranchActive(branch), "Branch status updated.")
        }
    }

    fun addService(code: String, name: String, description: String, avgMinutes: Int) {
        viewModelScope.launch {
            handleResult(repository.addBankingService(code, name, description, avgMinutes), "Service added.")
        }
    }

    fun toggleService(service: BankingServiceEntity) {
        viewModelScope.launch {
            handleResult(repository.updateService(service.copy(isActive = !service.isActive)), "Service updated.")
        }
    }

    fun addCounter(branchId: Long, serviceId: Long?) {
        viewModelScope.launch {
            handleResult(repository.addCounterToBranch(branchId, serviceId), "Counter added.")
        }
    }

    fun toggleCounter(counter: ServiceCounterEntity) {
        viewModelScope.launch {
            handleResult(repository.toggleCounterStatus(counter), "Counter updated.")
        }
    }

    fun addEmployee(name: String, email: String, phone: String, password: String, branchId: Long, counterId: Long?) {
        viewModelScope.launch {
            handleResult(repository.addEmployee(name, email, phone, password, branchId, counterId), "Teller added.")
        }
    }

    fun updatePolicy(policy: PriorityPolicyEntity) {
        viewModelScope.launch {
            handleResult(repository.updatePriorityPolicy(policy), "Priority policy saved.")
        }
    }

    fun updateComplaint(id: Long, status: ComplaintStatus, response: String) {
        viewModelScope.launch {
            handleResult(repository.updateComplaintStatus(id, status, response), "Complaint updated.")
        }
    }

    fun buildExportSummary(): String {
        val s = state.value
        val sb = StringBuilder()
        sb.appendLine("TrustQueue — ${s.reportPeriod.label} Operations Report")
        sb.appendLine("=========================================")
        sb.appendLine("Registered Customers: ${s.customerCount}")
        sb.appendLine("Period Tickets Issued: ${s.periodTicketCount}")
        sb.appendLine("Completed Services: ${s.periodCompletedCount}")
        sb.appendLine("Avg Wait Time: ${"%.1f".format(s.avgWaitMinutes)} min")
        sb.appendLine("Priority / Normal Split: ${s.periodPriorityCount} / ${s.periodNormalCount}")
        sb.appendLine()
        sb.appendLine("Service Breakdown:")
        s.serviceBreakdown.forEach {
            sb.appendLine("- ${it.serviceName} (${it.code}): ${it.count} tickets (avg ${"%.1f".format(it.avgMinutes)}m)")
        }
        sb.appendLine()
        sb.appendLine("Branch Snapshot:")
        s.branchBreakdown.forEach {
            sb.appendLine("- ${it.branchName}: ${it.activeWaiting} waiting, ${it.completedCount} completed, ${it.openCounters} open counters")
        }
        return sb.toString()
    }

    private fun handleResult(res: AppResult<Unit>, okMsg: String) {
        _banner.value = when (res) {
            is AppResult.Success -> CustomerFeedbackBanner(okMsg)
            is AppResult.Error -> CustomerFeedbackBanner(res.message, isError = true)
        }
    }
}
