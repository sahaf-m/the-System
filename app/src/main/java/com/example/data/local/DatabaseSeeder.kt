package com.example.data.local

import androidx.room.withTransaction
import com.example.data.local.entity.AdministratorEntity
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
import com.example.domain.model.PriorityType
import com.example.domain.model.UserRole
import com.example.domain.queue.QueueEngine
import com.example.security.SecurityManager

/**
 * Idempotent initial data seeder providing realistic branches, services, counters,
 * staff, customers (with PBKDF2-salted password hashes), active queues, and historical analytics.
 */
object DatabaseSeeder {

    suspend fun seedIfEmpty(db: SmartBankDatabase) {
        if (db.authDao().countUsers() > 0 && db.branchServiceDao().countBranches() > 0) return

        val now = System.currentTimeMillis()
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        val todayKey = QueueEngine.dayKeyFor(now)

        db.withTransaction {
            val authDao = db.authDao()
            val bsDao = db.branchServiceDao()
            val queueDao = db.queueDao()
            val opsDao = db.opsDao()

            // 1. Priority policies (configurable anti-starvation cap = max 2 consecutive priority tickets)
            PriorityType.entries.forEach { pt ->
                bsDao.upsertPriorityPolicy(
                    PriorityPolicyEntity(
                        priorityType = pt.name,
                        label = pt.label,
                        weightScore = pt.defaultScore,
                        maxConsecutivePriority = 2,
                        isEnabled = true,
                        description = when (pt) {
                            PriorityType.NORMAL -> "Standard first-in, first-out queue service."
                            PriorityType.ELDERLY -> "Dedicated priority lane for customers aged 65+."
                            PriorityType.PREGNANT -> "Priority seating and accelerated counter routing."
                            PriorityType.DISABILITY -> "Accessible service counter priority routing."
                            PriorityType.EMERGENCY -> "Urgent fraud lock, lost card, or medical-urgent requests."
                        }
                    )
                )
            }

            // 2. Bank Branches
            val bDowntown = bsDao.insertBranch(
                BranchEntity(
                    code = "DTN",
                    name = "Downtown Main Branch",
                    address = "140 Financial Plaza, Suite 100",
                    openHours = "08:30 – 17:00",
                    totalCounters = 5,
                    isActive = true
                )
            )
            val bMidtown = bsDao.insertBranch(
                BranchEntity(
                    code = "MDT",
                    name = "Midtown Commerce Center",
                    address = "882 Park Avenue East",
                    openHours = "09:00 – 18:00",
                    totalCounters = 4,
                    isActive = true
                )
            )
            val bHarbor = bsDao.insertBranch(
                BranchEntity(
                    code = "HBR",
                    name = "Harbor Tech Hub",
                    address = "25 Waterfront Boulevard",
                    openHours = "08:30 – 16:30",
                    totalCounters = 3,
                    isActive = true
                )
            )

            // 3. Banking Services (all 8 requested services)
            val sDeposit = bsDao.insertService(
                BankingServiceEntity(code = "DEP", name = "Cash Deposit", description = "Teller deposits, checks, and vault slips", avgDurationMinutes = 5, iconKey = "deposit")
            )
            val sWithdraw = bsDao.insertService(
                BankingServiceEntity(code = "WDR", name = "Cash Withdrawal", description = "Over-the-counter withdrawals and FX cash", avgDurationMinutes = 4, iconKey = "withdraw")
            )
            val sTransfer = bsDao.insertService(
                BankingServiceEntity(code = "TRF", name = "Money Transfer", description = "Wire transfers, RTGS, and domestic remittances", avgDurationMinutes = 7, iconKey = "transfer")
            )
            val sAccountOpen = bsDao.insertService(
                BankingServiceEntity(code = "OPN", name = "Account Opening", description = "Personal, savings, and business onboarding", avgDurationMinutes = 14, iconKey = "account_open")
            )
            val sAccountInfo = bsDao.insertService(
                BankingServiceEntity(code = "INF", name = "Account Information", description = "Statements, balances, and certificate letters", avgDurationMinutes = 6, iconKey = "account_info")
            )
            val sLoan = bsDao.insertService(
                BankingServiceEntity(code = "LON", name = "Loan Services", description = "Mortgage, auto, and personal credit desk", avgDurationMinutes = 16, iconKey = "loan")
            )
            val sCard = bsDao.insertService(
                BankingServiceEntity(code = "ATM", name = "ATM Card Services", description = "Card issuance, PIN reset, and disputes", avgDurationMinutes = 8, iconKey = "card")
            )
            val sSupport = bsDao.insertService(
                BankingServiceEntity(code = "SUP", name = "Customer Support", description = "General inquiries and profile updates", avgDurationMinutes = 6, iconKey = "support")
            )

            // 4. Service Counters
            val c1 = bsDao.insertCounter(ServiceCounterEntity(branchId = bDowntown, counterNumber = 1, label = "Counter 1", serviceId = null, status = "BUSY"))
            val c2 = bsDao.insertCounter(ServiceCounterEntity(branchId = bDowntown, counterNumber = 2, label = "Counter 2", serviceId = sDeposit, status = "OPEN"))
            val c3 = bsDao.insertCounter(ServiceCounterEntity(branchId = bDowntown, counterNumber = 3, label = "Counter 3", serviceId = sTransfer, status = "OPEN"))
            val c4 = bsDao.insertCounter(ServiceCounterEntity(branchId = bDowntown, counterNumber = 4, label = "Counter 4", serviceId = sLoan, status = "OPEN"))
            bsDao.insertCounter(ServiceCounterEntity(branchId = bDowntown, counterNumber = 5, label = "Counter 5", serviceId = sCard, status = "OPEN"))

            val cMid1 = bsDao.insertCounter(ServiceCounterEntity(branchId = bMidtown, counterNumber = 1, label = "Counter 1", serviceId = null, status = "OPEN"))
            bsDao.insertCounter(ServiceCounterEntity(branchId = bMidtown, counterNumber = 2, label = "Counter 2", serviceId = sWithdraw, status = "OPEN"))
            bsDao.insertCounter(ServiceCounterEntity(branchId = bMidtown, counterNumber = 3, label = "Counter 3", serviceId = sAccountOpen, status = "OPEN"))
            bsDao.insertCounter(ServiceCounterEntity(branchId = bMidtown, counterNumber = 4, label = "Counter 4", serviceId = sSupport, status = "CLOSED"))

            val cHar1 = bsDao.insertCounter(ServiceCounterEntity(branchId = bHarbor, counterNumber = 1, label = "Counter 1", serviceId = null, status = "OPEN"))
            bsDao.insertCounter(ServiceCounterEntity(branchId = bHarbor, counterNumber = 2, label = "Counter 2", serviceId = sDeposit, status = "OPEN"))
            bsDao.insertCounter(ServiceCounterEntity(branchId = bHarbor, counterNumber = 3, label = "Counter 3", serviceId = sAccountInfo, status = "OPEN"))

            suspend fun createUser(name: String, email: String, phone: String, rawPass: String, role: UserRole): Long {
                val hashed = SecurityManager.hashPassword(rawPass)
                return authDao.insertUser(
                    UserEntity(
                        fullName = name,
                        email = email,
                        phone = phone,
                        passwordHash = hashed.hashBase64,
                        passwordSalt = hashed.saltBase64,
                        role = role.name,
                        createdAt = now - 25 * day
                    )
                )
            }

            // 5. Admin Account
            val adminId = createUser("Elena Rostova", "admin@trustbank.example", "+1-555-0100", "Admin123!", UserRole.ADMIN)
            authDao.insertAdministrator(AdministratorEntity(userId = adminId, adminLevel = "Regional Director", department = "Branch Operations"))

            // 6. Bank Employees / Tellers
            val empJames = createUser("James Okafor", "james.okafor@trustbank.example", "+1-555-0111", "Teller123!", UserRole.EMPLOYEE)
            authDao.insertEmployee(EmployeeEntity(userId = empJames, employeeCode = "EMP-101", branchId = bDowntown, assignedCounterId = c1, status = "BUSY"))

            val empMaya = createUser("Maya Patel", "maya.patel@trustbank.example", "+1-555-0112", "Teller123!", UserRole.EMPLOYEE)
            authDao.insertEmployee(EmployeeEntity(userId = empMaya, employeeCode = "EMP-102", branchId = bDowntown, assignedCounterId = c2, status = "AVAILABLE"))

            val empLiam = createUser("Liam Brooks", "liam.brooks@trustbank.example", "+1-555-0113", "Teller123!", UserRole.EMPLOYEE)
            authDao.insertEmployee(EmployeeEntity(userId = empLiam, employeeCode = "EMP-103", branchId = bMidtown, assignedCounterId = cMid1, status = "AVAILABLE"))

            val empSofia = createUser("Sofia Morales", "sofia.morales@trustbank.example", "+1-555-0114", "Teller123!", UserRole.EMPLOYEE)
            authDao.insertEmployee(EmployeeEntity(userId = empSofia, employeeCode = "EMP-104", branchId = bHarbor, assignedCounterId = cHar1, status = "AVAILABLE"))

            // 7. Customers
            val custSarah = createUser("Sarah Chen", "sarah.chen@trustbank.example", "+1-555-0201", "Bank123!", UserRole.CUSTOMER)
            authDao.insertCustomer(CustomerEntity(userId = custSarah, accountRef = SecurityManager.maskAccountRef(custSarah), defaultBranchId = bDowntown))

            val custDavid = createUser("David Kim", "david.kim@trustbank.example", "+1-555-0202", "Bank123!", UserRole.CUSTOMER)
            authDao.insertCustomer(CustomerEntity(userId = custDavid, accountRef = SecurityManager.maskAccountRef(custDavid), defaultBranchId = bDowntown, isPriorityEligible = true, defaultPriorityType = "ELDERLY"))

            val custAmina = createUser("Amina Hassan", "amina.hassan@trustbank.example", "+1-555-0203", "Bank123!", UserRole.CUSTOMER)
            authDao.insertCustomer(CustomerEntity(userId = custAmina, accountRef = SecurityManager.maskAccountRef(custAmina), defaultBranchId = bDowntown, isPriorityEligible = true, defaultPriorityType = "PREGNANT"))

            val custNoah = createUser("Noah Lindqvist", "noah.l@trustbank.example", "+1-555-0204", "Bank123!", UserRole.CUSTOMER)
            authDao.insertCustomer(CustomerEntity(userId = custNoah, accountRef = SecurityManager.maskAccountRef(custNoah), defaultBranchId = bDowntown))

            val custPriya = createUser("Priya Nair", "priya.nair@trustbank.example", "+1-555-0205", "Bank123!", UserRole.CUSTOMER)
            authDao.insertCustomer(CustomerEntity(userId = custPriya, accountRef = SecurityManager.maskAccountRef(custPriya), defaultBranchId = bMidtown, isPriorityEligible = true, defaultPriorityType = "DISABILITY"))

            val custMarcus = createUser("Marcus Rivera", "marcus.r@trustbank.example", "+1-555-0206", "Bank123!", UserRole.CUSTOMER)
            authDao.insertCustomer(CustomerEntity(userId = custMarcus, accountRef = SecurityManager.maskAccountRef(custMarcus), defaultBranchId = bHarbor))

            // 8. Active Queue Tickets at Downtown Main Branch
            val tServing = queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "DEP-001", dayKey = todayKey, branchId = bDowntown, serviceId = sDeposit,
                    customerId = custNoah, assignedCounterId = c1, assignedEmployeeId = empJames,
                    priorityType = "NORMAL", priorityScore = 0, status = "SERVING",
                    createdAt = now - 16 * minute, calledAt = now - 6 * minute, servingStartedAt = now - 5 * minute,
                    estimatedWaitMinutes = 0, notes = "Check + cash deposit slip"
                )
            )
            queueDao.insertHistory(QueueHistoryEntity(ticketId = tServing, fromStatus = "NEW", toStatus = "WAITING", actorUserId = custNoah, note = "Digital ticket generated", changedAt = now - 16 * minute))
            queueDao.insertHistory(QueueHistoryEntity(ticketId = tServing, fromStatus = "WAITING", toStatus = "CALLED", actorUserId = empJames, note = "Called to Counter 1", changedAt = now - 6 * minute))
            queueDao.insertHistory(QueueHistoryEntity(ticketId = tServing, fromStatus = "CALLED", toStatus = "SERVING", actorUserId = empJames, note = "Service started", changedAt = now - 5 * minute))

            val tWaitingPriority = queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "DEP-002", dayKey = todayKey, branchId = bDowntown, serviceId = sDeposit,
                    customerId = custDavid, priorityType = "ELDERLY", priorityScore = 20, status = "WAITING",
                    createdAt = now - 12 * minute, estimatedWaitMinutes = 3, notes = "Senior priority check deposit"
                )
            )
            queueDao.insertHistory(QueueHistoryEntity(ticketId = tWaitingPriority, fromStatus = "NEW", toStatus = "WAITING", actorUserId = custDavid, note = "Priority ticket issued", changedAt = now - 12 * minute))

            val tWaitingSarah = queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "DEP-003", dayKey = todayKey, branchId = bDowntown, serviceId = sDeposit,
                    customerId = custSarah, priorityType = "NORMAL", priorityScore = 0, status = "WAITING",
                    createdAt = now - 8 * minute, estimatedWaitMinutes = 7, notes = "Monthly business deposit"
                )
            )
            queueDao.insertHistory(QueueHistoryEntity(ticketId = tWaitingSarah, fromStatus = "NEW", toStatus = "WAITING", actorUserId = custSarah, note = "Digital ticket generated", changedAt = now - 8 * minute))

            queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "TRF-001", dayKey = todayKey, branchId = bDowntown, serviceId = sTransfer,
                    customerId = custAmina, priorityType = "PREGNANT", priorityScore = 25, status = "WAITING",
                    createdAt = now - 10 * minute, estimatedWaitMinutes = 4, notes = "Domestic family remittance"
                )
            )
            queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "ATM-001", dayKey = todayKey, branchId = bDowntown, serviceId = sCard,
                    customerId = custMarcus, priorityType = "EMERGENCY", priorityScore = 50, status = "WAITING",
                    createdAt = now - 4 * minute, estimatedWaitMinutes = 2, notes = "Lost debit card replacement"
                )
            )
            queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "LON-001", dayKey = todayKey, branchId = bMidtown, serviceId = sLoan,
                    customerId = custPriya, priorityType = "DISABILITY", priorityScore = 30, status = "WAITING",
                    createdAt = now - 11 * minute, estimatedWaitMinutes = 6, notes = "Home refinance inquiry"
                )
            )
            queueDao.insertTicket(
                QueueTicketEntity(
                    ticketNumber = "WDR-001", dayKey = todayKey, branchId = bHarbor, serviceId = sWithdraw,
                    customerId = custMarcus, priorityType = "NORMAL", priorityScore = 0, status = "WAITING",
                    createdAt = now - 6 * minute, estimatedWaitMinutes = 4, notes = "Counter cash withdrawal"
                )
            )

            // Sync sequences for today so new tickets continue seamlessly without collisions
            queueDao.upsertSequence(QueueSequenceEntity(bDowntown, sDeposit, todayKey, 3))
            queueDao.upsertSequence(QueueSequenceEntity(bDowntown, sTransfer, todayKey, 1))
            queueDao.upsertSequence(QueueSequenceEntity(bDowntown, sCard, todayKey, 1))
            queueDao.upsertSequence(QueueSequenceEntity(bMidtown, sLoan, todayKey, 1))
            queueDao.upsertSequence(QueueSequenceEntity(bHarbor, sWithdraw, todayKey, 1))

            // 9. Historical Completed Tickets & Service Records for Daily / Weekly / Monthly Analytics
            data class HistSeed(
                val num: String,
                val dayOffset: Long,
                val branchId: Long,
                val serviceId: Long,
                val custId: Long,
                val empId: Long,
                val counterId: Long,
                val priority: PriorityType,
                val waitSec: Long,
                val serveSec: Long,
                val note: String
            )

            val histSeeds = listOf(
                HistSeed("WDR-901", 0, bDowntown, sWithdraw, custSarah, empJames, c1, PriorityType.NORMAL, 240, 210, "Completed withdrawal smoothly"),
                HistSeed("INF-902", 0, bDowntown, sAccountInfo, custDavid, empMaya, c2, PriorityType.ELDERLY, 180, 320, "Printed stamped statement"),
                HistSeed("TRF-903", 0, bDowntown, sTransfer, custAmina, empJames, c1, PriorityType.PREGNANT, 150, 390, "Wire reference issued"),
                HistSeed("DEP-904", 0, bMidtown, sDeposit, custPriya, empLiam, cMid1, PriorityType.DISABILITY, 210, 280, "Check deposit verified"),
                HistSeed("ATM-905", 0, bHarbor, sCard, custMarcus, empSofia, cHar1, PriorityType.NORMAL, 300, 410, "Issued replacement card"),
                HistSeed("OPN-811", 2, bDowntown, sAccountOpen, custSarah, empMaya, c2, PriorityType.NORMAL, 480, 780, "Opened savings account"),
                HistSeed("LON-812", 3, bDowntown, sLoan, custNoah, empJames, c1, PriorityType.NORMAL, 600, 890, "Loan checklist completed"),
                HistSeed("SUP-813", 4, bMidtown, sSupport, custPriya, empLiam, cMid1, PriorityType.DISABILITY, 190, 310, "Updated contact address"),
                HistSeed("ATM-814", 5, bHarbor, sCard, custMarcus, empSofia, cHar1, PriorityType.EMERGENCY, 120, 420, "Locked lost card + reissued"),
                HistSeed("DEP-815", 6, bDowntown, sDeposit, custDavid, empJames, c1, PriorityType.ELDERLY, 160, 250, "Pension check deposit"),
                HistSeed("TRF-701", 12, bDowntown, sTransfer, custSarah, empJames, c1, PriorityType.NORMAL, 380, 430, "Scheduled transfer setup"),
                HistSeed("INF-702", 16, bMidtown, sAccountInfo, custAmina, empLiam, cMid1, PriorityType.NORMAL, 310, 290, "Account balance letter"),
                HistSeed("WDR-703", 19, bHarbor, sWithdraw, custMarcus, empSofia, cHar1, PriorityType.NORMAL, 220, 195, "Cash withdrawal"),
                HistSeed("DEP-704", 22, bDowntown, sDeposit, custNoah, empMaya, c2, PriorityType.NORMAL, 290, 240, "Commercial deposit"),
                HistSeed("LON-705", 26, bMidtown, sLoan, custDavid, empLiam, cMid1, PriorityType.ELDERLY, 350, 920, "Senior mortgage review")
            )

            histSeeds.forEachIndexed { idx, s ->
                val created = now - s.dayOffset * day - (3 * hour) + idx * minute
                val called = created + s.waitSec * 1000L
                val started = called + 25_000L
                val completed = started + s.serveSec * 1000L
                val tId = queueDao.insertTicket(
                    QueueTicketEntity(
                        ticketNumber = s.num,
                        dayKey = QueueEngine.dayKeyFor(created),
                        branchId = s.branchId,
                        serviceId = s.serviceId,
                        customerId = s.custId,
                        assignedCounterId = s.counterId,
                        assignedEmployeeId = s.empId,
                        priorityType = s.priority.name,
                        priorityScore = s.priority.defaultScore,
                        status = "COMPLETED",
                        createdAt = created,
                        calledAt = called,
                        servingStartedAt = started,
                        completedAt = completed,
                        estimatedWaitMinutes = (s.waitSec / 60L).toInt().coerceAtLeast(1),
                        notes = s.note
                    )
                )
                queueDao.insertServiceRecord(
                    ServiceRecordEntity(
                        ticketId = tId,
                        employeeId = s.empId,
                        counterId = s.counterId,
                        serviceId = s.serviceId,
                        waitDurationSeconds = s.waitSec,
                        serviceDurationSeconds = s.serveSec,
                        outcomeNote = s.note,
                        recordedAt = completed
                    )
                )
            }

            // 10. Notifications for Sarah
            opsDao.insertNotification(
                NotificationEntity(
                    userId = custSarah,
                    ticketId = tWaitingSarah,
                    channel = "IN_APP",
                    type = "GENERATED",
                    title = "Ticket DEP-003 Issued",
                    message = "Your Cash Deposit ticket at Downtown Main Branch is confirmed. Current position: #2 (est. 7 min).",
                    isRead = false,
                    createdAt = now - 8 * minute
                )
            )
            opsDao.insertNotification(
                NotificationEntity(
                    userId = custSarah,
                    ticketId = tWaitingSarah,
                    channel = "IN_APP",
                    type = "APPROACHING",
                    title = "Your Turn Is Approaching",
                    message = "Only 1 customer is ahead of DEP-003. Please stay near Counters 1–2.",
                    isRead = false,
                    createdAt = now - 2 * minute
                )
            )

            // 11. Sample Complaints
            opsDao.insertComplaint(
                ComplaintEntity(
                    customerId = custSarah,
                    branchId = bDowntown,
                    ticketId = null,
                    subject = "Digital lobby screen brightness",
                    description = "The wall-mounted queue board near Counter 3 had glare during the morning rush.",
                    status = "IN_REVIEW",
                    adminResponse = "Facilities team scheduled anti-glare calibration for this Friday.",
                    createdAt = now - 2 * day
                )
            )
            opsDao.insertComplaint(
                ComplaintEntity(
                    customerId = custMarcus,
                    branchId = bHarbor,
                    ticketId = null,
                    subject = "Request for extra card counter",
                    description = "ATM Card Services peaked around lunch; adding a second specialist counter would help.",
                    status = "OPEN",
                    adminResponse = "",
                    createdAt = now - 14 * hour
                )
            )

            // 12. Audit Log baseline
            opsDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = adminId,
                    actorRole = UserRole.ADMIN.name,
                    action = "SYSTEM_INITIALIZED",
                    entityType = "DATABASE",
                    entityId = "v1",
                    details = "Initialized 3 branches, 8 banking services, 12 counters, and anti-starvation priority policies.",
                    createdAt = now - 25 * day
                )
            )
            opsDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = adminId,
                    actorRole = UserRole.ADMIN.name,
                    action = "POLICY_UPDATED",
                    entityType = "PRIORITY_POLICY",
                    entityId = "ALL",
                    details = "Set max consecutive priority dispatches to 2 to prevent standard queue starvation.",
                    createdAt = now - 3 * day
                )
            )
        }
    }
}
