package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.QueueHistoryEntity
import com.example.data.local.entity.QueueSequenceEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.data.local.entity.ServiceRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_sequences WHERE branchId = :branchId AND serviceId = :serviceId AND dayKey = :dayKey LIMIT 1")
    suspend fun getSequence(branchId: Long, serviceId: Long, dayKey: String): QueueSequenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSequence(seq: QueueSequenceEntity)

    @Query("SELECT * FROM queue_tickets ORDER BY createdAt DESC")
    fun observeAllTickets(): Flow<List<QueueTicketEntity>>

    @Query("SELECT * FROM queue_tickets WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeCustomerTickets(customerId: Long): Flow<List<QueueTicketEntity>>

    @Query("SELECT * FROM queue_tickets WHERE branchId = :branchId AND status IN ('WAITING', 'CALLED', 'SERVING') ORDER BY createdAt ASC")
    fun observeActiveTicketsByBranch(branchId: Long): Flow<List<QueueTicketEntity>>

    @Query("SELECT * FROM queue_tickets WHERE branchId = :branchId AND serviceId = :serviceId AND status = 'WAITING' ORDER BY createdAt ASC")
    suspend fun getWaitingTickets(branchId: Long, serviceId: Long): List<QueueTicketEntity>

    @Query("SELECT * FROM queue_tickets WHERE branchId = :branchId AND status = 'WAITING' ORDER BY createdAt ASC")
    suspend fun getWaitingTicketsByBranch(branchId: Long): List<QueueTicketEntity>

    @Query(
        "SELECT * FROM queue_tickets WHERE customerId = :customerId AND branchId = :branchId " +
            "AND serviceId = :serviceId AND status IN ('WAITING', 'CALLED', 'SERVING') LIMIT 1"
    )
    suspend fun findDuplicateActiveTicket(
        customerId: Long,
        branchId: Long,
        serviceId: Long
    ): QueueTicketEntity?

    @Query("SELECT * FROM queue_tickets WHERE id = :ticketId LIMIT 1")
    suspend fun getTicketById(ticketId: Long): QueueTicketEntity?

    @Query("SELECT * FROM queue_tickets WHERE assignedEmployeeId = :employeeId AND status IN ('CALLED', 'SERVING') ORDER BY calledAt DESC LIMIT 1")
    suspend fun getActiveTicketForEmployee(employeeId: Long): QueueTicketEntity?

    @Query("SELECT * FROM queue_tickets WHERE status IN ('COMPLETED', 'SKIPPED') AND branchId = :branchId AND serviceId = :serviceId ORDER BY completedAt DESC LIMIT 10")
    suspend fun getRecentDispatchedTickets(branchId: Long, serviceId: Long): List<QueueTicketEntity>

    @Query("SELECT * FROM queue_tickets WHERE status IN ('COMPLETED', 'CALLED', 'SERVING') AND branchId = :branchId ORDER BY COALESCE(calledAt, completedAt, createdAt) DESC LIMIT 12")
    suspend fun getRecentBranchDispatched(branchId: Long): List<QueueTicketEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTicket(ticket: QueueTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: QueueTicketEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHistory(history: QueueHistoryEntity)

    @Query("SELECT * FROM queue_history WHERE ticketId = :ticketId ORDER BY changedAt ASC")
    fun observeHistoryForTicket(ticketId: Long): Flow<List<QueueHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertServiceRecord(record: ServiceRecordEntity)

    @Query("SELECT * FROM service_records ORDER BY recordedAt DESC")
    fun observeAllServiceRecords(): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records WHERE employeeId = :employeeId ORDER BY recordedAt DESC")
    fun observeEmployeeServiceRecords(employeeId: Long): Flow<List<ServiceRecordEntity>>

    @Query("SELECT AVG(serviceDurationSeconds) FROM service_records WHERE serviceId = :serviceId")
    suspend fun getAverageServiceSeconds(serviceId: Long): Double?
}
