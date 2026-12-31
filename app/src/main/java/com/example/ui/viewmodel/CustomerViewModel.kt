package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.ComplaintEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.data.repository.AppResult
import com.example.data.repository.BankQueueRepository
import com.example.domain.model.CounterStatus
import com.example.domain.model.PriorityType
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerFeedbackBanner(
    val message: String,
    val isError: Boolean = false
)

data class CustomerDashboardState(
    val branches: List<BranchEntity> = emptyList(),
    val services: List<BankingServiceEntity> = emptyList(),
    val counters: List<ServiceCounterEntity> = emptyList(),
    val policies: List<PriorityPolicyEntity> = emptyList(),
    val allTickets: List<QueueTicketEntity> = emptyList(),
    val customerTickets: List<QueueTicketEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val unreadCount: Int = 0,
    val complaints: List<ComplaintEntity> = emptyList(),
    val selectedBranchId: Long? = null,
    val selectedServiceId: Long? = null,
    val selectedPriority: PriorityType = PriorityType.NORMAL,
    val orderedBranchQueue: List<QueueEngine.QueueOrderEntry> = emptyList(),
    val activeTicketPosition: Int? = null,
    val activeTicketEta: Int? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerViewModel(private val repository: BankQueueRepository) : ViewModel() {

    private val _selectedBranchId = MutableStateFlow<Long?>(null)
    private val _selectedServiceId = MutableStateFlow<Long?>(null)
    private val _selectedPriority = MutableStateFlow(PriorityType.NORMAL)
    private val _banner = MutableStateFlow<CustomerFeedbackBanner?>(null)
    val banner: StateFlow<CustomerFeedbackBanner?> = _banner.asStateFlow()

    private val customerTicketsFlow = repository.session.flatMapLatest { s ->
        if (s != null) repository.observeCustomerTickets(s.userId) else flowOf(emptyList())
    }
    private val notificationsFlow = repository.session.flatMapLatest { s ->
        if (s != null) repository.observeNotifications(s.userId) else flowOf(emptyList())
    }
    private val unreadFlow = repository.session.flatMapLatest { s ->
        if (s != null) repository.observeUnreadCount(s.userId) else flowOf(0)
    }
    private val complaintsFlow = repository.session.flatMapLatest { s ->
        if (s != null) repository.observeCustomerComplaints(s.userId) else flowOf(emptyList())
    }

    val state: StateFlow<CustomerDashboardState> = combine(
        combine(
            repository.branches,
            repository.services,
            repository.counters,
            repository.priorityPolicies,
            repository.allTickets
        ) { branches, services, counters, policies, tickets ->
            Triple(branches to services, counters to policies, tickets)
        },
        combine(customerTicketsFlow, notificationsFlow, unreadFlow, complaintsFlow) { ct, nf, un, cp ->
            Pair(ct to nf, un to cp)
        },
        combine(_selectedBranchId, _selectedServiceId, _selectedPriority, repository.session) { bId, sId, pr, sess ->
            Triple(bId ?: sess?.branchId, sId, pr)
        }
    ) { (branchAndService, counterAndPolicy, allTickets), (custAndNotif, unreadAndComp), (bId, sId, priority) ->
        val (branches, services) = branchAndService
        val (counters, policies) = counterAndPolicy
        val (customerTickets, notifications) = custAndNotif
        val (unreadCount, complaints) = unreadAndComp

        val activeBranches = branches.filter { it.isActive }
        val resolvedBranchId = bId?.takeIf { id -> activeBranches.any { it.id == id } }
            ?: activeBranches.firstOrNull()?.id
        val activeServices = services.filter { it.isActive }
        val resolvedServiceId = sId?.takeIf { id -> activeServices.any { it.id == id } }
            ?: activeServices.firstOrNull()?.id

        val policyMap = policies.associateBy { it.priorityType }
        val avgMap = services.associate { it.id to it.avgDurationMinutes }

        val activeCustomerTicket = customerTickets.firstOrNull {
            TicketStatus.fromName(it.status).isActive
        }
        val monitorBranchId = activeCustomerTicket?.branchId ?: resolvedBranchId
        val branchWaiting = allTickets.filter {
            it.branchId == monitorBranchId && it.status == TicketStatus.WAITING.name
        }
        val branchRecent = allTickets.filter {
            it.branchId == monitorBranchId && (it.status == TicketStatus.COMPLETED.name || it.status == TicketStatus.CALLED.name || it.status == TicketStatus.SERVING.name)
        }.sortedByDescending { it.calledAt ?: it.completedAt ?: it.createdAt }.take(10)
        val openCounters = counters.filter {
            it.branchId == monitorBranchId && it.status != CounterStatus.CLOSED.name
        }

        val orderedQueue = QueueEngine.computeOrderedQueue(
            waitingTickets = branchWaiting,
            recentDispatchedTickets = branchRecent,
            policies = policyMap,
            avgServiceMinutesByService = avgMap,
            activeCounterCountForService = { svcId ->
                openCounters.count { it.serviceId == null || it.serviceId == svcId }.coerceAtLeast(1)
            }
        )
        val posEntry = activeCustomerTicket?.let { t ->
            orderedQueue.firstOrNull { it.ticket.id == t.id }
        }

        CustomerDashboardState(
            branches = branches,
            services = services,
            counters = counters,
            policies = policies,
            allTickets = allTickets,
            customerTickets = customerTickets,
            notifications = notifications,
            unreadCount = unreadCount,
            complaints = complaints,
            selectedBranchId = resolvedBranchId,
            selectedServiceId = resolvedServiceId,
            selectedPriority = priority,
            orderedBranchQueue = orderedQueue,
            activeTicketPosition = posEntry?.position,
            activeTicketEta = posEntry?.estimatedWaitMinutes ?: activeCustomerTicket?.estimatedWaitMinutes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerDashboardState())

    fun selectBranch(branchId: Long) {
        _selectedBranchId.value = branchId
    }

    fun selectService(serviceId: Long) {
        _selectedServiceId.value = serviceId
    }

    fun selectPriority(priority: PriorityType) {
        _selectedPriority.value = priority
    }

    fun clearBanner() {
        _banner.value = null
    }

    fun generateTicket(notes: String, onSuccess: () -> Unit) {
        val current = state.value
        val bId = current.selectedBranchId ?: return
        val sId = current.selectedServiceId ?: return
        viewModelScope.launch {
            when (val res = repository.generateTicket(bId, sId, current.selectedPriority, notes)) {
                is AppResult.Success -> {
                    _banner.value = CustomerFeedbackBanner("Ticket ${res.data.ticketNumber} created successfully!")
                    _selectedPriority.value = PriorityType.NORMAL
                    onSuccess()
                }
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, isError = true)
            }
        }
    }

    fun cancelTicket(ticketId: Long) {
        viewModelScope.launch {
            when (val res = repository.cancelTicket(ticketId)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Ticket cancelled.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, isError = true)
            }
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllRead() {
        val uid = repository.session.value?.userId ?: return
        viewModelScope.launch { repository.markAllNotificationsRead(uid) }
    }

    fun submitComplaint(branchId: Long, ticketId: Long?, subject: String, description: String) {
        viewModelScope.launch {
            when (val res = repository.submitComplaint(branchId, ticketId, subject, description)) {
                is AppResult.Success -> _banner.value = CustomerFeedbackBanner("Feedback submitted to branch operations.")
                is AppResult.Error -> _banner.value = CustomerFeedbackBanner(res.message, isError = true)
            }
        }
    }
}
