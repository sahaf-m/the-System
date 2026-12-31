package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "queue_sequences",
    primaryKeys = ["branchId", "serviceId", "dayKey"],
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BankingServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["branchId"]),
        Index(value = ["serviceId"])
    ]
)
data class QueueSequenceEntity(
    val branchId: Long,
    val serviceId: Long,
    val dayKey: String, // YYYY-MM-DD
    val lastNumber: Int
)

@Entity(
    tableName = "queue_tickets",
    foreignKeys = [
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = BankingServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["userId"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ServiceCounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedCounterId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["userId"],
            childColumns = ["assignedEmployeeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["branchId", "dayKey", "ticketNumber"], unique = true),
        Index(value = ["branchId", "serviceId", "status"]),
        Index(value = ["serviceId"]),
        Index(value = ["customerId", "status"]),
        Index(value = ["assignedCounterId"]),
        Index(value = ["assignedEmployeeId"]),
        Index(value = ["createdAt"])
    ]
)
data class QueueTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ticketNumber: String, // e.g., DEP-004
    val dayKey: String, // YYYY-MM-DD
    val branchId: Long,
    val serviceId: Long,
    val customerId: Long,
    val assignedCounterId: Long? = null,
    val assignedEmployeeId: Long? = null,
    val priorityType: String = "NORMAL", // PriorityType.name
    val priorityScore: Int = 0,
    val status: String = "WAITING", // TicketStatus.name
    val createdAt: Long = System.currentTimeMillis(),
    val calledAt: Long? = null,
    val servingStartedAt: Long? = null,
    val completedAt: Long? = null,
    val estimatedWaitMinutes: Int = 5,
    val recallCount: Int = 0,
    val notes: String = ""
)

@Entity(
    tableName = "queue_history",
    foreignKeys = [
        ForeignKey(
            entity = QueueTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["actorUserId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["ticketId"]),
        Index(value = ["actorUserId"]),
        Index(value = ["changedAt"])
    ]
)
data class QueueHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ticketId: Long,
    val fromStatus: String,
    val toStatus: String,
    val actorUserId: Long?,
    val note: String,
    val changedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "service_records",
    foreignKeys = [
        ForeignKey(
            entity = QueueTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["userId"],
            childColumns = ["employeeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ServiceCounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["counterId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = BankingServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["ticketId"]),
        Index(value = ["employeeId"]),
        Index(value = ["counterId"]),
        Index(value = ["serviceId"]),
        Index(value = ["recordedAt"])
    ]
)
data class ServiceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ticketId: Long,
    val employeeId: Long,
    val counterId: Long?,
    val serviceId: Long,
    val waitDurationSeconds: Long,
    val serviceDurationSeconds: Long,
    val outcomeNote: String,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = QueueTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["userId", "isRead"]),
        Index(value = ["ticketId"]),
        Index(value = ["createdAt"])
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val ticketId: Long? = null,
    val channel: String = "IN_APP", // IN_APP or SMS_READY
    val type: String, // GENERATED, APPROACHING, CALLED, SKIPPED, CANCELLED, TRANSFERRED
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "complaints",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["userId"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = QueueTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["branchId"]),
        Index(value = ["ticketId"]),
        Index(value = ["status"])
    ]
)
data class ComplaintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val branchId: Long,
    val ticketId: Long? = null,
    val subject: String,
    val description: String,
    val status: String = "OPEN", // ComplaintStatus.name
    val adminResponse: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

@Entity(tableName = "priority_policies")
data class PriorityPolicyEntity(
    @PrimaryKey val priorityType: String, // PriorityType.name
    val label: String,
    val weightScore: Int,
    val maxConsecutivePriority: Int,
    val isEnabled: Boolean = true,
    val description: String
)

@Entity(
    tableName = "audit_logs",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["actorUserId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["actorUserId"]),
        Index(value = ["createdAt"])
    ]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actorUserId: Long?,
    val actorRole: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)
