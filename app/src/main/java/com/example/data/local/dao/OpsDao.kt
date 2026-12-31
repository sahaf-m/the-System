package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AuditLogEntity
import com.example.data.local.entity.ComplaintEntity
import com.example.data.local.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OpsDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId AND channel = 'IN_APP' ORDER BY createdAt DESC")
    fun observeNotificationsForUser(userId: Long): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND channel = 'IN_APP' AND isRead = 0")
    fun observeUnreadCount(userId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId AND channel = 'IN_APP'")
    suspend fun markAllNotificationsRead(userId: Long)

    @Query("SELECT * FROM complaints ORDER BY createdAt DESC")
    fun observeAllComplaints(): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeCustomerComplaints(customerId: Long): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints WHERE id = :complaintId LIMIT 1")
    suspend fun getComplaintById(complaintId: Long): ComplaintEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertComplaint(complaint: ComplaintEntity): Long

    @Update
    suspend fun updateComplaint(complaint: ComplaintEntity)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity)
}
