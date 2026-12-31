package com.example

import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.domain.model.PriorityType
import com.example.domain.model.UserRole
import com.example.domain.queue.QueueEngine
import com.example.security.SecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueEngineAndSecurityTest {

    private fun sampleTicket(
        id: Long,
        number: String,
        priority: PriorityType,
        createdAt: Long,
        serviceId: Long = 1L
    ) = QueueTicketEntity(
        id = id,
        ticketNumber = number,
        dayKey = "2026-12-31",
        branchId = 1L,
        serviceId = serviceId,
        customerId = id,
        priorityType = priority.name,
        priorityScore = priority.defaultScore,
        status = "WAITING",
        createdAt = createdAt
    )

    private val defaultPolicies = PriorityType.entries.associate { pt ->
        pt.name to PriorityPolicyEntity(
            priorityType = pt.name,
            label = pt.label,
            weightScore = pt.defaultScore,
            maxConsecutivePriority = 2,
            isEnabled = true,
            description = pt.label
        )
    }

    @Test
    fun selectsHighestPriorityBeforeNormal() {
        val waiting = listOf(
            sampleTicket(1, "DEP-001", PriorityType.NORMAL, createdAt = 1000L),
            sampleTicket(2, "DEP-002", PriorityType.ELDERLY, createdAt = 2000L),
            sampleTicket(3, "DEP-003", PriorityType.EMERGENCY, createdAt = 3000L)
        )
        val pick = QueueEngine.selectNextTicket(waiting, emptyList(), defaultPolicies)
        assertNotNull(pick)
        assertEquals("DEP-003", pick!!.first.ticketNumber)
        assertFalse(pick.second)
    }

    @Test
    fun preventsStarvationAfterMaxConsecutivePriority() {
        val waiting = listOf(
            sampleTicket(1, "DEP-001", PriorityType.NORMAL, createdAt = 1000L),
            sampleTicket(2, "DEP-002", PriorityType.EMERGENCY, createdAt = 2000L)
        )
        val recent = listOf(
            sampleTicket(10, "OLD-1", PriorityType.ELDERLY, createdAt = 500L).copy(calledAt = 900L),
            sampleTicket(11, "OLD-2", PriorityType.PREGNANT, createdAt = 600L).copy(calledAt = 800L)
        )
        val pick = QueueEngine.selectNextTicket(waiting, recent, defaultPolicies)
        assertNotNull(pick)
        assertEquals("DEP-001", pick!!.first.ticketNumber)
        assertTrue(pick.second)
    }

    @Test
    fun preservesFifoOrderWithinNormalTier() {
        val waiting = listOf(
            sampleTicket(2, "DEP-002", PriorityType.NORMAL, createdAt = 2000L),
            sampleTicket(1, "DEP-001", PriorityType.NORMAL, createdAt = 1000L)
        )
        val ordered = QueueEngine.computeOrderedQueue(
            waitingTickets = waiting,
            recentDispatchedTickets = emptyList(),
            policies = defaultPolicies,
            avgServiceMinutesByService = mapOf(1L to 5),
            activeCounterCountForService = { 1 }
        )
        assertEquals(listOf("DEP-001", "DEP-002"), ordered.map { it.ticket.ticketNumber })
        assertEquals(listOf(5, 10), ordered.map { it.estimatedWaitMinutes })
    }

    @Test
    fun passwordHashUsesUniqueSaltAndVerifies() {
        val h1 = SecurityManager.hashPassword("BankPass123!")
        val h2 = SecurityManager.hashPassword("BankPass123!")
        assertTrue(h1.saltBase64 != h2.saltBase64)
        assertTrue(SecurityManager.verifyPassword("BankPass123!", h1.hashBase64, h1.saltBase64))
        assertFalse(SecurityManager.verifyPassword("WrongPass!", h1.hashBase64, h1.saltBase64))
    }

    @Test(expected = SecurityException::class)
    fun rbacBlocksUnauthorizedRole() {
        SecurityManager.requireRole(UserRole.CUSTOMER, UserRole.ADMIN)
    }
}
