package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.data.local.entity.ServiceRecordEntity
import com.example.data.local.entity.UserEntity
import com.example.data.repository.AppResult
import com.example.data.repository.BankQueueRepository
import com.example.domain.model.CounterStatus
import com.example.domain.model.EmployeeStatus
import com.example.domain.model.TicketStatus
import com.example.domain.queue.QueueEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EmployeeDashboardState(
    val employee: EmployeeEntity? = null,
    val branch: BranchEntity? = null,
    val counter: ServiceCounterEntity? = null,
    val services: List<BankingServiceEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val currentTicket: QueueTicketEntity? = null,
    val orderedWaitingQueue: List<QueueEngine.QueueOrderEntry> = emptyList(),
    val todayServedCount: Int = 0,
    val todaySkippedCount: Int = 0,
    val avgServiceMinutes: Double = 0.0,
    val serviceRecords: List<ServiceRecordEntity> = emptyList(),
    val maxConsecutivePriority: Int = 2
)

@OptIn(ExperimentalCoroutinesApi::class)
class EmployeeViewModel(private val repository: BankQueueRepository) : ViewModel() {

    private val _banner = MutableStateFlow<CustomerFeedbackBanner?>(null)
    val banner: StateFlow<CustomerFeedbackBanner?> = _banner.asStateFlow()

    private val recordsFlow = repository.session.flatMapLatest { s ->
        if (s != null) repository.observeEmployeeServiceRecords(s.userId) else flowOf(emptyList())
    }

    val state: StateFlow<EmployeeDashboardState> = combine(
        combine(
            repository.session,
            repository.allEmployees,
            repository.branches,
            repository.counters,
            repository.services
        ) { sess, emps, branches, counters, services ->
            val emp = emps.firstOrNull { it.userId == sess?.userId }
            val branch = branches.firstOrNull { it.id == emp?.branchId }
            val counter = counters.firstOrNull { it.id == emp?.assignedCounterId }
            Triple(emp, branch to counter, counters to services)
        },
        combine(
            repository.allTickets,
            repository.priorityPolicies,
            repository.allUsers,
            recordsFlow
        ) { tickets, policies, users, records ->
            Pair(tickets to policies, users to records)
        }
    ) { (emp, branchCounter, countersServices), (ticketsPolicies, usersRecords) ->
        val (branch, counter) = branchCounter
        val (allCounters, services) = countersServices
        val (tickets, policies) = ticketsPolicies
        val (users, records) = usersRecords

        val policyMap = policies.associateBy { it.priorityType }
        val avgMap = services.associate { it.id to it.avgDurationMinutes }
        val todayKey = QueueEngine.dayKeyFor()

        val currentTicket = emp?.let { e ->
            tickets.firstOrNull {
                it.assignedEmployeeId == e.userId &&
                    (it.status == TicketStatus.CALLED.name || it.status == TicketStatus.SERVING.name)
            }
        }
        val waiting = emp?.let { e ->
            tickets.filter { it.branchId == e.branchId && it.status == TicketStatus.WAITING.name }
        } ?: emptyList()
        val recent = emp?.let { e ->
            tickets.filter {
                it.branchId == e.branchId &&
                    (it.status == TicketStatus.COMPLETED.name || it.status == TicketStatus.CALLED.name || it.status == TicketStatus.SERVING.name)
            }.sortedByDescending { it.calledAt ?: it.completedAt ?: it.createdAt }.take(10)
        } ?: emptyList()
        val openCounters = emp?.let { e ->
            allCounters.filter { it.branchId == e.branchId && it.status != CounterStatus.CLOSED.name }
        } ?: emptyList()

        val orderedQueue = QueueEngine.computeOrderedQueue(
            waitingTickets = waiting,
            recentDispatchedTickets = recent,
            policies = policyMap,
            avgServiceMinutesByService = avgMap,
            activeCounterCountForService = { svcId ->
                openCounters.count { it.serviceId == null || it.serviceId == svcId }.coerceAtLeast(1)
            }
        )

        val todayServed = emp?.let { e ->
            tickets.count { it.assignedEmployeeId == e.userId && it.dayKey == todayKey && it.status == TicketStatus.COMPLETED.name }
        } ?: 0
        val todaySkipped = emp?.let { e ->
            tickets.count { it.assignedEmployeeId == e.userId && it.dayKey == todayKey && it.status == TicketStatus.SKIPPED.name }
        } ?: 0
        val avgMin = if (records.isNotEmpty()) {
            records.map { it.serviceDurationSeconds }.average() / 60.0
        } else 0.0

        val maxConsec = policies.filter { it.isEnabled }.minOfOrNull { it.maxConsecutivePriority } ?: 2

        EmployeeDashboardState(
            employee = emp,
            branch = branch,
            counter = counter,
            services = services,
            users = users,
            currentTicket = currentTicket,
            orderedWaitingQueue = orderedQueue,
            todayServedCount = todayServed,
            todaySkippedCount = todaySkipped,
            avgServiceMinutes = avgMin,
            serviceRecords = records,
            maxConsecutivePriority = maxConsec
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EmployeeDashboardState())

    fun clearBanner() { _banner.value = null }

    fun setStatus(status: EmployeeStatus) {
        viewModelScope.launch {
            when (val res = repository.updateTellerStatus(status)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Desk status set to ${status.label}.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }

    fun callNext() {
        viewModelScope.launch {
            when (val res = repository.callNextCustomer()) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Called ${res.data.ticketNumber} to your counter.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }

    fun startServing(ticketId: Long) {
        viewModelScope.launch {
            when (val res = repository.startServing(ticketId)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Service timer started.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }

    fun recall(ticketId: Long) {
        viewModelScope.launch {
            when (val res = repository.recallTicket(ticketId)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Recall alert sent to customer.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }

    fun complete(ticketId: Long, outcomeNote: String) {
        viewModelScope.launch {
            when (val res = repository.completeTicket(ticketId, outcomeNote)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Service completed and recorded.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }

    fun skip(ticketId: Long) {
        viewModelScope.launch {
            when (val res = repository.skipTicket(ticketId)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Customer marked absent / skipped.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }

    fun transfer(ticketId: Long, targetServiceId: Long) {
        viewModelScope.launch {
            when (val res = repository.transferTicketToService(ticketId, targetServiceId)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Ticket transferred to selected queue.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, true)
            }
        }
    }
}
