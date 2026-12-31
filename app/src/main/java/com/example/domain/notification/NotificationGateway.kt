package com.example.domain.notification

import com.example.data.local.dao.OpsDao
import com.example.data.local.entity.NotificationEntity

/**
 * Pluggable SMS port so an external SMS gateway (Twilio/SMPP/etc.) can be plugged in later
 * without changing queue or teller workflow logic.
 */
interface SmsNotificationPort {
    suspend fun enqueueSms(phoneNumber: String, message: String)
}

/** Local database-backed SMS-ready outbox adapter (logs SMS_READY records without external network). */
class LocalSmsOutboxAdapter(private val opsDao: OpsDao) : SmsNotificationPort {
    suspend fun recordReady(userId: Long, ticketId: Long?, type: String, title: String, message: String) {
        opsDao.insertNotification(
            NotificationEntity(
                userId = userId,
                ticketId = ticketId,
                channel = "SMS_READY",
                type = type,
                title = title,
                message = message,
                isRead = true
            )
        )
    }

    override suspend fun enqueueSms(phoneNumber: String, message: String) {
        // Integration point for future SMS gateway provider
    }
}

class NotificationService(
    private val opsDao: OpsDao,
    private val smsAdapter: LocalSmsOutboxAdapter
) {
    suspend fun notify(
        userId: Long,
        ticketId: Long?,
        type: String,
        title: String,
        message: String,
        phoneNumberForSmsReady: String? = null
    ) {
        opsDao.insertNotification(
            NotificationEntity(
                userId = userId,
                ticketId = ticketId,
                channel = "IN_APP",
                type = type,
                title = title,
                message = message,
                isRead = false
            )
        )
        if (!phoneNumberForSmsReady.isNullOrBlank()) {
            smsAdapter.recordReady(userId, ticketId, type, title, message)
            smsAdapter.enqueueSms(phoneNumberForSmsReady, "$title: $message")
        }
    }
}
