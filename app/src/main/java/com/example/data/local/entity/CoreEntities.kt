package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["role"])
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String, // UserRole.name
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "branches",
    indices = [Index(value = ["code"], unique = true)]
)
data class BranchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val name: String,
    val address: String,
    val openHours: String,
    val totalCounters: Int,
    val isActive: Boolean = true
)

@Entity(
    tableName = "banking_services",
    indices = [Index(value = ["code"], unique = true)]
)
data class BankingServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val name: String,
    val description: String,
    val avgDurationMinutes: Int,
    val iconKey: String,
    val isActive: Boolean = true
)

@Entity(
    tableName = "service_counters",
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
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["branchId"]),
        Index(value = ["serviceId"]),
        Index(value = ["branchId", "counterNumber"], unique = true)
    ]
)
data class ServiceCounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val branchId: Long,
    val counterNumber: Int,
    val label: String,
    val serviceId: Long? = null, // null indicates universal counter supporting all services
    val status: String = "OPEN" // CounterStatus.name
)

@Entity(
    tableName = "customers",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["defaultBranchId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["accountRef"], unique = true),
        Index(value = ["defaultBranchId"])
    ]
)
data class CustomerEntity(
    @PrimaryKey val userId: Long,
    val accountRef: String, // Masked non-sensitive banking reference ID only (never PIN/account password)
    val defaultBranchId: Long? = null,
    val isPriorityEligible: Boolean = false,
    val defaultPriorityType: String = "NORMAL"
)

@Entity(
    tableName = "employees",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BranchEntity::class,
            parentColumns = ["id"],
            childColumns = ["branchId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ServiceCounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["assignedCounterId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["employeeCode"], unique = true),
        Index(value = ["branchId"]),
        Index(value = ["assignedCounterId"])
    ]
)
data class EmployeeEntity(
    @PrimaryKey val userId: Long,
    val employeeCode: String,
    val branchId: Long,
    val assignedCounterId: Long? = null,
    val status: String = "AVAILABLE" // EmployeeStatus.name
)

@Entity(
    tableName = "administrators",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AdministratorEntity(
    @PrimaryKey val userId: Long,
    val adminLevel: String,
    val department: String
)
