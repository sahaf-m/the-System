package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.DatabaseSeeder
import com.example.data.local.SmartBankDatabase
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.BankingServiceEntity
import com.example.data.local.entity.BranchEntity
import com.example.data.local.entity.ComplaintEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.EmployeeEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueHistoryEntity
import com.example.data.local.entity.QueueSequenceEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.data.local.entity.ServiceCounterEntity
import com.example.data.local.entity.ServiceRecordEntity
import com.example.data.local.entity.UserEntity
import com.example.domain.model.ComplaintStatus
import com.example.domain.model.CounterStatus
import com.example.domain.model.EmployeeStatus
import com.example.domain.model.PriorityType
import com.example.domain.model.TicketStatus
import com.example.domain.model.UserRole
import com.example.domain.notification.LocalSmsOutboxAdapter
import com.example.domain.notification.NotificationService
import com.example.domain.queue.QueueEngine
import com.example.security.SecurityManager
import com.example.security.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Error(val message: String) : AppResult<Nothing>()
}

class BankQueueRepository(private val db: SmartBankDatabase) {
    private val authDao = db.authDao()
    private val bsDao = db.branchServiceDao()
    private val queueDao = db.queueDao()
    private val opsDao = db.opsDao()
    private val notificationService = NotificationService(opsDao, LocalSmsOutboxAdapter(opsDao))
    private val ticketMutex = Mutex()

    private val _session = MutableStateFlow<UserSession?>(null)
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    val branches: Flow<List<BranchEntity>> = bsDao.observeAllBranches()
    val services: Flow<List<BankingServiceEntity>> = bsDao.observeAllServices()
    val counters: Flow<List<ServiceCounterEntity>> = bsDao.observeAllCounters()
    val priorityPolicies: Flow<List<PriorityPolicyEntity>> = bsDao.observePriorityPolicies()
    val allTickets: Flow<List<QueueTicketEntity>> = queueDao.observeAllTickets()
    val allServiceRecords: Flow<List<ServiceRecordEntity>> = queueDao.observeAllServiceRecords()
    val allUsers: Flow<List<UserEntity>> = authDao.observeAllUsers()
    val allEmployees: Flow<List<EmployeeEntity>> = authDao.observeAllEmployees()
    val allCustomers: Flow<List<CustomerEntity>> = authDao.observeAllCustomers()
    val customerCount: Flow<Int> = authDao.observeCustomerCount()
    val allComplaints: Flow<List<ComplaintEntity>> = opsDao.observeAllComplaints()
    val auditLogs: Flow<List<AuditLogEntity>> = opsDao.observeAuditLogs()

    fun observeCustomerTickets(customerId: Long): Flow<List<QueueTicketEntity>> =
        queueDao.observeCustomerTickets(customerId)

    fun observeNotifications(userId: Long): Flow<List<NotificationEntity>> =
        opsDao.observeNotificationsForUser(userId)

    fun observeUnreadCount(userId: Long): Flow<Int> = opsDao.observeUnreadCount(userId)

    fun observeCustomerComplaints(customerId: Long): Flow<List<ComplaintEntity>> =
        opsDao.observeCustomerComplaints(customerId)

    fun observeTicketHistory(ticketId: Long): Flow<List<QueueHistoryEntity>> =
        queueDao.observeHistoryForTicket(ticketId)

    fun observeEmployeeServiceRecords(employeeId: Long): Flow<List<ServiceRecordEntity>> =
        queueDao.observeEmployeeServiceRecords(employeeId)

    suspend fun initialize() {
        DatabaseSeeder.seedIfEmpty(db)
    }

    suspend fun login(email: String, password: String): AppResult<UserSession> {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityManager.isValidEmail(cleanEmail)) {
            return AppResult.Error("Please enter a valid email address.")
        }
        if (password.isBlank()) {
            return AppResult.Error("Please enter your password.")
        }
        val user = authDao.getUserByEmail(cleanEmail)
            ?: return AppResult.Error("No account found with that email.")
        if (!user.isActive) {
            return AppResult.Error("This account has been deactivated. Contact an administrator.")
        }
        if (!SecurityManager.verifyPassword(password, user.passwordHash, user.passwordSalt)) {
            return AppResult.Error("Incorrect password. Please try again.")
        }

        val role = UserRole.entries.firstOrNull { it.name == user.role } ?: UserRole.CUSTOMER
        val session = buildSession(user, role)
        _session.value = session
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = user.id,
                actorRole = role.name,
                action = "USER_LOGIN",
                entityType = "SESSION",
                entityId = user.id.toString(),
                details = "${user.fullName} signed in as ${role.displayName}."
            )
        )
        return AppResult.Success(session)
    }

    suspend fun registerCustomer(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        defaultBranchId: Long?
    ): AppResult<UserSession> {
        val cleanName = SecurityManager.sanitizeText(fullName, 80)
        val cleanEmail = email.trim().lowercase()
        val cleanPhone = SecurityManager.sanitizeText(phone, 24)
        if (!SecurityManager.isValidFullName(cleanName)) {
            return AppResult.Error("Please enter your full name (2–80 characters).")
        }
        if (!SecurityManager.isValidEmail(cleanEmail)) {
            return AppResult.Error("Please enter a valid email address.")
        }
        if (!SecurityManager.isValidPhone(cleanPhone)) {
            return AppResult.Error("Please enter a valid phone number.")
        }
        if (!SecurityManager.isValidPassword(password)) {
            return AppResult.Error("Password must be at least 6 characters.")
        }
        if (authDao.getUserByEmail(cleanEmail) != null) {
            return AppResult.Error("An account with this email already exists.")
        }

        val hashed = SecurityManager.hashPassword(password)
        val createdUser = db.withTransaction {
            val uid = authDao.insertUser(
                UserEntity(
                    fullName = cleanName,
                    email = cleanEmail,
                    phone = cleanPhone,
                    passwordHash = hashed.hashBase64,
                    passwordSalt = hashed.saltBase64,
                    role = UserRole.CUSTOMER.name
                )
            )
            authDao.insertCustomer(
                CustomerEntity(
                    userId = uid,
                    accountRef = SecurityManager.maskAccountRef(uid),
                    defaultBranchId = defaultBranchId
                )
            )
            opsDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = uid,
                    actorRole = UserRole.CUSTOMER.name,
                    action = "CUSTOMER_REGISTERED",
                    entityType = "USER",
                    entityId = uid.toString(),
                    details = "New customer account registered: $cleanEmail"
                )
            )
            authDao.getUserById(uid)!!
        }
        val session = buildSession(createdUser, UserRole.CUSTOMER)
        _session.value = session
        return AppResult.Success(session)
    }

    fun logout() {
        _session.value = null
    }

    private suspend fun buildSession(user: UserEntity, role: UserRole): UserSession {
        return when (role) {
            UserRole.CUSTOMER -> {
                val c = authDao.getCustomerByUserId(user.id)
                UserSession(
                    userId = user.id,
                    fullName = user.fullName,
                    email = user.email,
                    phone = user.phone,
                    role = role,
                    branchId = c?.defaultBranchId,
                    accountRef = c?.accountRef ?: SecurityManager.maskAccountRef(user.id)
                )
            }
            UserRole.EMPLOYEE -> {
                val e = authDao.getEmployeeByUserId(user.id)
                UserSession(
                    userId = user.id,
                    fullName = user.fullName,
                    email = user.email,
                    phone = user.phone,
                    role = role,
                    branchId = e?.branchId,
                    assignedCounterId = e?.assignedCounterId,
                    employeeCode = e?.employeeCode
                )
            }
            UserRole.ADMIN -> {
                val a = authDao.getAdminByUserId(user.id)
                UserSession(
                    userId = user.id,
                    fullName = user.fullName,
                    email = user.email,
                    phone = user.phone,
                    role = role,
                    adminLevel = a?.adminLevel ?: "Administrator"
                )
            }
        }
    }

    private fun requireActiveSession(vararg allowedRoles: UserRole): UserSession {
        val current = _session.value ?: throw SecurityException("Please sign in to continue.")
        if (current.isExpired) {
            _session.value = null
            throw SecurityException("Your session expired. Please sign in again.")
        }
        if (allowedRoles.isNotEmpty()) {
            SecurityManager.requireRole(current.role, *allowedRoles)
        }
        return current
    }

    // ==================== CUSTOMER QUEUE OPERATIONS ====================

    /**
     * Concurrency-safe digital ticket generation using a coroutine Mutex + Room @Transaction
     * and per-(branch, service, day) atomic sequence row.
     */
    suspend fun generateTicket(
        branchId: Long,
        serviceId: Long,
        priorityType: PriorityType,
        notes: String
    ): AppResult<QueueTicketEntity> {
        val current = try {
            requireActiveSession(UserRole.CUSTOMER)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }

        val branch = bsDao.getBranchById(branchId)
            ?: return AppResult.Error("Selected branch was not found.")
        if (!branch.isActive) return AppResult.Error("This branch is currently inactive.")

        val service = bsDao.getServiceById(serviceId)
            ?: return AppResult.Error("Selected service was not found.")
        if (!service.isActive) return AppResult.Error("This banking service is currently paused.")

        val cleanNotes = SecurityManager.sanitizeText(notes, 160)
        val dayKey = QueueEngine.dayKeyFor()

        return ticketMutex.withLock {
            try {
                val existing = queueDao.findDuplicateActiveTicket(current.userId, branchId, serviceId)
                if (existing != null) {
                    return@withLock AppResult.Error(
                        "You already hold active ticket ${existing.ticketNumber} for ${service.name} at ${branch.name}."
                    )
                }

                val policies = bsDao.getAllPriorityPolicies().associateBy { it.priorityType }
                val effectivePolicy = policies[priorityType.name]
                val effectivePriority = if (effectivePolicy != null && !effectivePolicy.isEnabled) {
                    PriorityType.NORMAL
                } else {
                    priorityType
                }
                val score = if (effectivePriority.isPriority) {
                    effectivePolicy?.weightScore ?: effectivePriority.defaultScore
                } else {
                    0
                }

                val created = db.withTransaction {
                    val seq = queueDao.getSequence(branchId, serviceId, dayKey)
                    val nextSeq = (seq?.lastNumber ?: 0) + 1
                    queueDao.upsertSequence(QueueSequenceEntity(branchId, serviceId, dayKey, nextSeq))
                    val ticketNumber = "${service.code}-${nextSeq.toString().padStart(3, '0')}"

                    val avgSec = queueDao.getAverageServiceSeconds(serviceId)
                    val avgMin = avgSec?.let { (it / 60.0).toInt() }?.coerceAtLeast(2) ?: service.avgDurationMinutes
                    val counters = bsDao.getCountersByBranch(branchId)
                        .count { it.status != CounterStatus.CLOSED.name && (it.serviceId == null || it.serviceId == serviceId) }
                        .coerceAtLeast(1)

                    val waitingNow = queueDao.getWaitingTickets(branchId, serviceId)
                    val eta = ((waitingNow.size + 1) * avgMin / counters).coerceAtLeast(2)

                    val ticketId = queueDao.insertTicket(
                        QueueTicketEntity(
                            ticketNumber = ticketNumber,
                            dayKey = dayKey,
                            branchId = branchId,
                            serviceId = serviceId,
                            customerId = current.userId,
                            priorityType = effectivePriority.name,
                            priorityScore = score,
                            status = TicketStatus.WAITING.name,
                            estimatedWaitMinutes = eta,
                            notes = cleanNotes
                        )
                    )
                    queueDao.insertHistory(
                        QueueHistoryEntity(
                            ticketId = ticketId,
                            fromStatus = "NEW",
                            toStatus = TicketStatus.WAITING.name,
                            actorUserId = current.userId,
                            note = "Digital ticket generated (${effectivePriority.label})"
                        )
                    )
                    notificationService.notify(
                        userId = current.userId,
                        ticketId = ticketId,
                        type = "GENERATED",
                        title = "Ticket $ticketNumber Confirmed",
                        message = "${service.name} at ${branch.name}. Est. wait: ~$eta min.",
                        phoneNumberForSmsReady = current.phone
                    )
                    queueDao.getTicketById(ticketId)!!
                }
                recalculateWaitTimesForBranch(branchId)
                AppResult.Success(created)
            } catch (e: Exception) {
                AppResult.Error("Could not generate ticket: ${e.message ?: "database error"}")
            }
        }
    }

    suspend fun cancelTicket(ticketId: Long, reason: String = "Cancelled by customer"): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.CUSTOMER, UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val ticket = queueDao.getTicketById(ticketId)
            ?: return AppResult.Error("Ticket not found.")
        if (current.role == UserRole.CUSTOMER && ticket.customerId != current.userId) {
            return AppResult.Error("You can only cancel your own ticket.")
        }
        val status = TicketStatus.fromName(ticket.status)
        if (!status.isActive) {
            return AppResult.Error("Ticket ${ticket.ticketNumber} is already ${status.label.lowercase()}.")
        }
        val cleanReason = SecurityManager.sanitizeText(reason, 120)
        db.withTransaction {
            queueDao.updateTicket(
                ticket.copy(status = TicketStatus.CANCELLED.name, completedAt = System.currentTimeMillis())
            )
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = ticket.id,
                    fromStatus = ticket.status,
                    toStatus = TicketStatus.CANCELLED.name,
                    actorUserId = current.userId,
                    note = cleanReason
                )
            )
            val customer = authDao.getUserById(ticket.customerId)
            notificationService.notify(
                userId = ticket.customerId,
                ticketId = ticket.id,
                type = "CANCELLED",
                title = "Ticket ${ticket.ticketNumber} Cancelled",
                message = cleanReason,
                phoneNumberForSmsReady = customer?.phone
            )
        }
        recalculateWaitTimesForBranch(ticket.branchId)
        return AppResult.Success(Unit)
    }

    suspend fun markNotificationRead(notificationId: Long) {
        opsDao.markNotificationRead(notificationId)
    }

    suspend fun markAllNotificationsRead(userId: Long) {
        opsDao.markAllNotificationsRead(userId)
    }

    suspend fun submitComplaint(
        branchId: Long,
        ticketId: Long?,
        subject: String,
        description: String
    ): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.CUSTOMER)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val cleanSubject = SecurityManager.sanitizeText(subject, 80)
        val cleanDesc = SecurityManager.sanitizeText(description, 500)
        if (cleanSubject.length < 3) return AppResult.Error("Subject must be at least 3 characters.")
        if (cleanDesc.length < 10) return AppResult.Error("Please provide more details (at least 10 characters).")

        opsDao.insertComplaint(
            ComplaintEntity(
                customerId = current.userId,
                branchId = branchId,
                ticketId = ticketId,
                subject = cleanSubject,
                description = cleanDesc
            )
        )
        return AppResult.Success(Unit)
    }

    // ==================== EMPLOYEE / TELLER OPERATIONS ====================

    suspend fun updateTellerStatus(status: EmployeeStatus): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val emp = authDao.getEmployeeByUserId(current.userId)
            ?: return AppResult.Error("Teller profile not found.")
        authDao.updateEmployeeStatus(emp.userId, status.name)
        emp.assignedCounterId?.let { counterId ->
            val counterStatus = when (status) {
                EmployeeStatus.AVAILABLE -> CounterStatus.OPEN
                EmployeeStatus.BUSY -> CounterStatus.BUSY
                EmployeeStatus.ON_BREAK -> CounterStatus.CLOSED
            }
            bsDao.updateCounterStatus(counterId, counterStatus.name)
        }
        recalculateWaitTimesForBranch(emp.branchId)
        return AppResult.Success(Unit)
    }

    suspend fun callNextCustomer(): AppResult<QueueTicketEntity> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val emp = authDao.getEmployeeByUserId(current.userId)
            ?: return AppResult.Error("Teller profile not found.")
        val counter = emp.assignedCounterId?.let { bsDao.getCounterById(it) }
            ?: return AppResult.Error("No counter is assigned to your profile. Contact admin.")

        val existingActive = queueDao.getActiveTicketForEmployee(emp.userId)
        if (existingActive != null) {
            return AppResult.Error("Complete or skip ${existingActive.ticketNumber} before calling the next customer.")
        }

        val waiting = queueDao.getWaitingTicketsByBranch(emp.branchId)
        val recent = queueDao.getRecentBranchDispatched(emp.branchId)
        val policies = bsDao.getAllPriorityPolicies().associateBy { it.priorityType }

        // Prefer counter-specialized service queue first; fall back to any branch queue if universal or empty
        val pick = QueueEngine.selectNextTicket(waiting, recent, policies, counter.serviceId)
            ?: if (counter.serviceId != null) {
                QueueEngine.selectNextTicket(waiting, recent, policies, null)
            } else null

        val (selected, antiStarvation) = pick
            ?: return AppResult.Error("No customers are currently waiting at this branch.")

        val now = System.currentTimeMillis()
        val updated = db.withTransaction {
            val next = selected.copy(
                assignedCounterId = counter.id,
                assignedEmployeeId = emp.userId,
                status = TicketStatus.CALLED.name,
                calledAt = now,
                estimatedWaitMinutes = 0
            )
            queueDao.updateTicket(next)
            authDao.updateEmployeeStatus(emp.userId, EmployeeStatus.BUSY.name)
            bsDao.updateCounterStatus(counter.id, CounterStatus.BUSY.name)
            val reason = if (antiStarvation) {
                "Called to ${counter.label} (anti-starvation fair turn)"
            } else {
                "Called to ${counter.label}"
            }
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = next.id,
                    fromStatus = TicketStatus.WAITING.name,
                    toStatus = TicketStatus.CALLED.name,
                    actorUserId = emp.userId,
                    note = reason
                )
            )
            val custUser = authDao.getUserById(next.customerId)
            notificationService.notify(
                userId = next.customerId,
                ticketId = next.id,
                type = "CALLED",
                title = "It's Your Turn — ${next.ticketNumber}",
                message = "Please proceed to ${counter.label} (${current.fullName}).",
                phoneNumberForSmsReady = custUser?.phone
            )
            next
        }
        recalculateWaitTimesForBranch(emp.branchId, notifyApproaching = true)
        return AppResult.Success(updated)
    }

    suspend fun startServing(ticketId: Long): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val ticket = queueDao.getTicketById(ticketId) ?: return AppResult.Error("Ticket not found.")
        val now = System.currentTimeMillis()
        db.withTransaction {
            queueDao.updateTicket(
                ticket.copy(status = TicketStatus.SERVING.name, servingStartedAt = now)
            )
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = ticket.id,
                    fromStatus = ticket.status,
                    toStatus = TicketStatus.SERVING.name,
                    actorUserId = current.userId,
                    note = "Service started by ${current.fullName}"
                )
            )
        }
        return AppResult.Success(Unit)
    }

    suspend fun recallTicket(ticketId: Long): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val ticket = queueDao.getTicketById(ticketId) ?: return AppResult.Error("Ticket not found.")
        val counterLabel = ticket.assignedCounterId?.let { bsDao.getCounterById(it)?.label } ?: "teller counter"
        val now = System.currentTimeMillis()
        db.withTransaction {
            queueDao.updateTicket(
                ticket.copy(
                    status = TicketStatus.CALLED.name,
                    calledAt = now,
                    recallCount = ticket.recallCount + 1
                )
            )
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = ticket.id,
                    fromStatus = ticket.status,
                    toStatus = TicketStatus.CALLED.name,
                    actorUserId = current.userId,
                    note = "Recalled (#${ticket.recallCount + 1}) to $counterLabel"
                )
            )
            val custUser = authDao.getUserById(ticket.customerId)
            notificationService.notify(
                userId = ticket.customerId,
                ticketId = ticket.id,
                type = "CALLED",
                title = "Final Call — ${ticket.ticketNumber}",
                message = "Recalled to $counterLabel. Please approach the counter immediately.",
                phoneNumberForSmsReady = custUser?.phone
            )
        }
        return AppResult.Success(Unit)
    }

    suspend fun completeTicket(ticketId: Long, outcomeNote: String): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val ticket = queueDao.getTicketById(ticketId) ?: return AppResult.Error("Ticket not found.")
        val now = System.currentTimeMillis()
        val waitSec = ((ticket.calledAt ?: now) - ticket.createdAt).coerceAtLeast(0L) / 1000L
        val serveSec = (now - (ticket.servingStartedAt ?: ticket.calledAt ?: now)).coerceAtLeast(10_000L) / 1000L
        val cleanNote = SecurityManager.sanitizeText(outcomeNote.ifBlank { "Service completed" }, 200)

        db.withTransaction {
            queueDao.updateTicket(
                ticket.copy(status = TicketStatus.COMPLETED.name, completedAt = now)
            )
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = ticket.id,
                    fromStatus = ticket.status,
                    toStatus = TicketStatus.COMPLETED.name,
                    actorUserId = current.userId,
                    note = cleanNote
                )
            )
            queueDao.insertServiceRecord(
                ServiceRecordEntity(
                    ticketId = ticket.id,
                    employeeId = current.userId,
                    counterId = ticket.assignedCounterId,
                    serviceId = ticket.serviceId,
                    waitDurationSeconds = waitSec,
                    serviceDurationSeconds = serveSec,
                    outcomeNote = cleanNote,
                    recordedAt = now
                )
            )
            authDao.updateEmployeeStatus(current.userId, EmployeeStatus.AVAILABLE.name)
            ticket.assignedCounterId?.let { bsDao.updateCounterStatus(it, CounterStatus.OPEN.name) }
        }
        recalculateWaitTimesForBranch(ticket.branchId)
        return AppResult.Success(Unit)
    }

    suspend fun skipTicket(ticketId: Long, note: String = "Customer absent when called"): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val ticket = queueDao.getTicketById(ticketId) ?: return AppResult.Error("Ticket not found.")
        val now = System.currentTimeMillis()
        val cleanNote = SecurityManager.sanitizeText(note, 160)
        db.withTransaction {
            queueDao.updateTicket(
                ticket.copy(status = TicketStatus.SKIPPED.name, completedAt = now)
            )
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = ticket.id,
                    fromStatus = ticket.status,
                    toStatus = TicketStatus.SKIPPED.name,
                    actorUserId = current.userId,
                    note = cleanNote
                )
            )
            authDao.updateEmployeeStatus(current.userId, EmployeeStatus.AVAILABLE.name)
            ticket.assignedCounterId?.let { bsDao.updateCounterStatus(it, CounterStatus.OPEN.name) }
            val custUser = authDao.getUserById(ticket.customerId)
            notificationService.notify(
                userId = ticket.customerId,
                ticketId = ticket.id,
                type = "SKIPPED",
                title = "Ticket ${ticket.ticketNumber} Skipped",
                message = "Marked absent. Please speak with support or generate a new ticket.",
                phoneNumberForSmsReady = custUser?.phone
            )
        }
        recalculateWaitTimesForBranch(ticket.branchId)
        return AppResult.Success(Unit)
    }

    suspend fun transferTicketToService(ticketId: Long, targetServiceId: Long): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.EMPLOYEE, UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val ticket = queueDao.getTicketById(ticketId) ?: return AppResult.Error("Ticket not found.")
        val targetService = bsDao.getServiceById(targetServiceId)
            ?: return AppResult.Error("Target service not found.")
        if (targetService.id == ticket.serviceId) {
            return AppResult.Error("Select a different service to transfer this ticket.")
        }
        db.withTransaction {
            queueDao.updateTicket(
                ticket.copy(
                    serviceId = targetService.id,
                    status = TicketStatus.WAITING.name,
                    assignedCounterId = null,
                    assignedEmployeeId = null,
                    notes = SecurityManager.sanitizeText("${ticket.notes} [Transferred to ${targetService.name}]", 160)
                )
            )
            queueDao.insertHistory(
                QueueHistoryEntity(
                    ticketId = ticket.id,
                    fromStatus = ticket.status,
                    toStatus = TicketStatus.WAITING.name,
                    actorUserId = current.userId,
                    note = "Transferred to ${targetService.name} queue"
                )
            )
            if (current.role == UserRole.EMPLOYEE) {
                authDao.updateEmployeeStatus(current.userId, EmployeeStatus.AVAILABLE.name)
                ticket.assignedCounterId?.let { bsDao.updateCounterStatus(it, CounterStatus.OPEN.name) }
            }
            val custUser = authDao.getUserById(ticket.customerId)
            notificationService.notify(
                userId = ticket.customerId,
                ticketId = ticket.id,
                type = "TRANSFERRED",
                title = "Ticket ${ticket.ticketNumber} Transferred",
                message = "Your request was routed to ${targetService.name}. Queue position updated.",
                phoneNumberForSmsReady = custUser?.phone
            )
        }
        recalculateWaitTimesForBranch(ticket.branchId)
        return AppResult.Success(Unit)
    }

    // ==================== ADMINISTRATOR OPERATIONS ====================

    suspend fun addBranch(code: String, name: String, address: String, openHours: String, countersCount: Int): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val cleanCode = code.trim().uppercase().take(6)
        val cleanName = SecurityManager.sanitizeText(name, 80)
        val cleanAddr = SecurityManager.sanitizeText(address, 120)
        val cleanHours = SecurityManager.sanitizeText(openHours, 40)
        if (cleanCode.length < 2 || cleanName.length < 3 || cleanAddr.length < 5) {
            return AppResult.Error("Please fill branch code, name, and address.")
        }
        return try {
            val branchId = bsDao.insertBranch(
                BranchEntity(
                    code = cleanCode,
                    name = cleanName,
                    address = cleanAddr,
                    openHours = cleanHours.ifBlank { "09:00 – 17:00" },
                    totalCounters = countersCount.coerceIn(1, 20),
                    isActive = true
                )
            )
            for (i in 1..countersCount.coerceIn(1, 10)) {
                bsDao.insertCounter(
                    ServiceCounterEntity(branchId = branchId, counterNumber = i, label = "Counter $i", serviceId = null, status = "OPEN")
                )
            }
            opsDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = current.userId,
                    actorRole = UserRole.ADMIN.name,
                    action = "BRANCH_CREATED",
                    entityType = "BRANCH",
                    entityId = branchId.toString(),
                    details = "Added branch $cleanName ($cleanCode) with $countersCount counters."
                )
            )
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error("Branch code must be unique (${e.message ?: "constraint error"}). ")
        }
    }

    suspend fun toggleBranchActive(branch: BranchEntity): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        bsDao.updateBranch(branch.copy(isActive = !branch.isActive))
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = current.userId,
                actorRole = UserRole.ADMIN.name,
                action = "BRANCH_STATUS_CHANGED",
                entityType = "BRANCH",
                entityId = branch.id.toString(),
                details = "${branch.name} set to ${if (!branch.isActive) "ACTIVE" else "INACTIVE"}."
            )
        )
        return AppResult.Success(Unit)
    }

    suspend fun addBankingService(code: String, name: String, description: String, avgMinutes: Int): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val cleanCode = code.trim().uppercase().take(5)
        val cleanName = SecurityManager.sanitizeText(name, 60)
        val cleanDesc = SecurityManager.sanitizeText(description, 120)
        if (cleanCode.length < 2 || cleanName.length < 3) {
            return AppResult.Error("Service code and name are required.")
        }
        return try {
            val id = bsDao.insertService(
                BankingServiceEntity(
                    code = cleanCode,
                    name = cleanName,
                    description = cleanDesc.ifBlank { "General banking queue service" },
                    avgDurationMinutes = avgMinutes.coerceIn(2, 60),
                    iconKey = "support",
                    isActive = true
                )
            )
            opsDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = current.userId,
                    actorRole = UserRole.ADMIN.name,
                    action = "SERVICE_CREATED",
                    entityType = "BANKING_SERVICE",
                    entityId = id.toString(),
                    details = "Created service $cleanName ($cleanCode), avg ${avgMinutes}m."
                )
            )
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error("Service code must be unique.")
        }
    }

    suspend fun updateService(service: BankingServiceEntity): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        bsDao.updateService(service)
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = current.userId,
                actorRole = UserRole.ADMIN.name,
                action = "SERVICE_UPDATED",
                entityType = "BANKING_SERVICE",
                entityId = service.id.toString(),
                details = "Updated ${service.name} (active=${service.isActive}, avg=${service.avgDurationMinutes}m)."
            )
        )
        return AppResult.Success(Unit)
    }

    suspend fun toggleCounterStatus(counter: ServiceCounterEntity): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val next = if (counter.status == CounterStatus.CLOSED.name) CounterStatus.OPEN.name else CounterStatus.CLOSED.name
        bsDao.updateCounterStatus(counter.id, next)
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = current.userId,
                actorRole = UserRole.ADMIN.name,
                action = "COUNTER_TOGGLED",
                entityType = "SERVICE_COUNTER",
                entityId = counter.id.toString(),
                details = "${counter.label} status changed to $next."
            )
        )
        recalculateWaitTimesForBranch(counter.branchId)
        return AppResult.Success(Unit)
    }

    suspend fun addCounterToBranch(branchId: Long, serviceId: Long?): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val branch = bsDao.getBranchById(branchId) ?: return AppResult.Error("Branch not found.")
        val existing = bsDao.getCountersByBranch(branchId)
        val nextNum = (existing.maxOfOrNull { it.counterNumber } ?: 0) + 1
        val counterId = bsDao.insertCounter(
            ServiceCounterEntity(
                branchId = branchId,
                counterNumber = nextNum,
                label = "Counter $nextNum",
                serviceId = serviceId,
                status = CounterStatus.OPEN.name
            )
        )
        bsDao.updateBranch(branch.copy(totalCounters = existing.size + 1))
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = current.userId,
                actorRole = UserRole.ADMIN.name,
                action = "COUNTER_ADDED",
                entityType = "SERVICE_COUNTER",
                entityId = counterId.toString(),
                details = "Added Counter $nextNum to ${branch.name}."
            )
        )
        recalculateWaitTimesForBranch(branchId)
        return AppResult.Success(Unit)
    }

    suspend fun updatePriorityPolicy(policy: PriorityPolicyEntity): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        bsDao.upsertPriorityPolicy(policy.copy(maxConsecutivePriority = policy.maxConsecutivePriority.coerceIn(1, 5)))
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = current.userId,
                actorRole = UserRole.ADMIN.name,
                action = "POLICY_UPDATED",
                entityType = "PRIORITY_POLICY",
                entityId = policy.priorityType,
                details = "Score=${policy.weightScore}, enabled=${policy.isEnabled}, maxConsecutive=${policy.maxConsecutivePriority}."
            )
        )
        return AppResult.Success(Unit)
    }

    suspend fun updateComplaintStatus(complaintId: Long, status: ComplaintStatus, adminResponse: String): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val complaint = opsDao.getComplaintById(complaintId) ?: return AppResult.Error("Complaint not found.")
        val cleanResp = SecurityManager.sanitizeText(adminResponse, 300)
        opsDao.updateComplaint(
            complaint.copy(
                status = status.name,
                adminResponse = cleanResp,
                resolvedAt = if (status == ComplaintStatus.RESOLVED) System.currentTimeMillis() else null
            )
        )
        opsDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = current.userId,
                actorRole = UserRole.ADMIN.name,
                action = "COMPLAINT_UPDATED",
                entityType = "COMPLAINT",
                entityId = complaintId.toString(),
                details = "Complaint marked ${status.label}."
            )
        )
        notificationService.notify(
            userId = complaint.customerId,
            ticketId = complaint.ticketId,
            type = "COMPLAINT_UPDATE",
            title = "Feedback Update: ${complaint.subject}",
            message = "Status: ${status.label}. ${cleanResp.ifBlank { "Our branch team reviewed your feedback." }}"
        )
        return AppResult.Success(Unit)
    }

    suspend fun addEmployee(fullName: String, email: String, phone: String, password: String, branchId: Long, counterId: Long?): AppResult<Unit> {
        val current = try {
            requireActiveSession(UserRole.ADMIN)
        } catch (e: SecurityException) {
            return AppResult.Error(e.message ?: "Unauthorized")
        }
        val cleanEmail = email.trim().lowercase()
        val cleanName = SecurityManager.sanitizeText(fullName, 80)
        if (!SecurityManager.isValidFullName(cleanName) || !SecurityManager.isValidEmail(cleanEmail) || !SecurityManager.isValidPassword(password)) {
            return AppResult.Error("Enter valid name, email, and 6+ character password.")
        }
        if (authDao.getUserByEmail(cleanEmail) != null) {
            return AppResult.Error("An account with this email already exists.")
        }
        val hashed = SecurityManager.hashPassword(password)
        db.withTransaction {
            val uid = authDao.insertUser(
                UserEntity(
                    fullName = cleanName,
                    email = cleanEmail,
                    phone = SecurityManager.sanitizeText(phone, 24).ifBlank { "+1-555-0199" },
                    passwordHash = hashed.hashBase64,
                    passwordSalt = hashed.saltBase64,
                    role = UserRole.EMPLOYEE.name
                )
            )
            authDao.insertEmployee(
                EmployeeEntity(
                    userId = uid,
                    employeeCode = "EMP-${100 + uid}",
                    branchId = branchId,
                    assignedCounterId = counterId,
                    status = EmployeeStatus.AVAILABLE.name
                )
            )
            opsDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = current.userId,
                    actorRole = UserRole.ADMIN.name,
                    action = "EMPLOYEE_ADDED",
                    entityType = "EMPLOYEE",
                    entityId = uid.toString(),
                    details = "Added teller $cleanName ($cleanEmail)."
                )
            )
        }
        return AppResult.Success(Unit)
    }

    // ==================== QUEUE ETA RECALCULATION ====================

    private suspend fun recalculateWaitTimesForBranch(branchId: Long, notifyApproaching: Boolean = false) {
        val waiting = queueDao.getWaitingTicketsByBranch(branchId)
        if (waiting.isEmpty()) return
        val recent = queueDao.getRecentBranchDispatched(branchId)
        val policies = bsDao.getAllPriorityPolicies().associateBy { it.priorityType }
        val counters = bsDao.getCountersByBranch(branchId).filter { it.status != CounterStatus.CLOSED.name }

        val avgMap = mutableMapOf<Long, Int>()
        waiting.map { it.serviceId }.distinct().forEach { sId ->
            val fromHistory = queueDao.getAverageServiceSeconds(sId)?.let { (it / 60.0).toInt() }
            val fallback = bsDao.getServiceById(sId)?.avgDurationMinutes ?: 6
            avgMap[sId] = (fromHistory ?: fallback).coerceAtLeast(2)
        }

        val ordered = QueueEngine.computeOrderedQueue(
            waitingTickets = waiting,
            recentDispatchedTickets = recent,
            policies = policies,
            avgServiceMinutesByService = avgMap,
            activeCounterCountForService = { sId ->
                counters.count { it.serviceId == null || it.serviceId == sId }.coerceAtLeast(1)
            }
        )

        ordered.forEach { entry ->
            if (entry.ticket.estimatedWaitMinutes != entry.estimatedWaitMinutes) {
                queueDao.updateTicket(entry.ticket.copy(estimatedWaitMinutes = entry.estimatedWaitMinutes))
            }
            if (notifyApproaching && entry.position == 1) {
                val cust = authDao.getUserById(entry.ticket.customerId)
                notificationService.notify(
                    userId = entry.ticket.customerId,
                    ticketId = entry.ticket.id,
                    type = "APPROACHING",
                    title = "You're Up Next — ${entry.ticket.ticketNumber}",
                    message = "You are #1 in line! Estimated wait is ~${entry.estimatedWaitMinutes} min.",
                    phoneNumberForSmsReady = cust?.phone
                )
            }
        }
    }
}
