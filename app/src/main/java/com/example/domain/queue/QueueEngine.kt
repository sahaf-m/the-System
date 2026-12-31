package com.example.domain.queue

import com.example.data.local.entity.PriorityPolicyEntity
import com.example.data.local.entity.QueueTicketEntity
import com.example.domain.model.PriorityType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.PriorityQueue
import kotlin.math.ceil

/**
 * Intelligent Queue Scheduling Engine combining:
 * 1. PriorityQueue ordering for eligible priority customers (Emergency > Disability > Pregnant > Elderly)
 * 2. Strict FIFO queue for normal customers
 * 3. Anti-starvation fair dispatch cap (`maxConsecutivePriority`) so normal tickets are never starved
 * 4. Dynamic waiting-time estimation based on service average duration and active eligible counters
 */
object QueueEngine {

    data class QueueOrderEntry(
        val ticket: QueueTicketEntity,
        val position: Int, // 1-based dispatch position
        val estimatedWaitMinutes: Int,
        val promotedByAntiStarvation: Boolean = false
    )

    fun dayKeyFor(timestampMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(timestampMillis))
    }

    /**
     * Selects the next waiting ticket to call using a PriorityQueue + FIFO dual structure
     * with anti-starvation fairness protection.
     */
    fun selectNextTicket(
        waitingTickets: List<QueueTicketEntity>,
        recentDispatchedTickets: List<QueueTicketEntity>,
        policies: Map<String, PriorityPolicyEntity>,
        supportedServiceId: Long? = null
    ): Pair<QueueTicketEntity, Boolean>? {
        val eligible = if (supportedServiceId != null) {
            waitingTickets.filter { it.serviceId == supportedServiceId }
        } else {
            waitingTickets
        }
        if (eligible.isEmpty()) return null

        val priorityQueue = PriorityQueue<QueueTicketEntity> { a, b ->
            val scoreCmp = b.priorityScore.compareTo(a.priorityScore)
            if (scoreCmp != 0) scoreCmp else a.createdAt.compareTo(b.createdAt)
        }
        val normalFifo = ArrayDeque<QueueTicketEntity>()

        eligible.sortedBy { it.createdAt }.forEach { ticket ->
            val policy = policies[ticket.priorityType]
            val isPriorityEnabled = policy?.isEnabled ?: true
            val isPriorityTier = PriorityType.fromName(ticket.priorityType).isPriority &&
                isPriorityEnabled && ticket.priorityScore > 0
            if (isPriorityTier) {
                priorityQueue.add(ticket)
            } else {
                normalFifo.addLast(ticket)
            }
        }

        if (priorityQueue.isEmpty()) {
            return normalFifo.firstOrNull()?.let { it to false }
        }
        if (normalFifo.isEmpty()) {
            return priorityQueue.poll()?.let { it to false }
        }

        val maxConsecutivePriority = policies.values
            .filter { it.isEnabled && PriorityType.fromName(it.priorityType).isPriority }
            .minOfOrNull { it.maxConsecutivePriority }
            ?.coerceAtLeast(1) ?: 2

        val recentConsecutivePriority = recentDispatchedTickets
            .sortedByDescending { it.calledAt ?: it.completedAt ?: it.createdAt }
            .takeWhile { PriorityType.fromName(it.priorityType).isPriority }
            .count()

        return if (recentConsecutivePriority >= maxConsecutivePriority) {
            // Anti-starvation fairness rule: dispatch oldest waiting normal ticket now
            normalFifo.removeFirst() to true
        } else {
            priorityQueue.poll()!! to false
        }
    }

    /**
     * Simulates the exact upcoming dispatch order so customers and tellers see truthful
     * queue positions and dynamically recalculated wait times.
     */
    fun computeOrderedQueue(
        waitingTickets: List<QueueTicketEntity>,
        recentDispatchedTickets: List<QueueTicketEntity>,
        policies: Map<String, PriorityPolicyEntity>,
        avgServiceMinutesByService: Map<Long, Int>,
        activeCounterCountForService: (Long) -> Int
    ): List<QueueOrderEntry> {
        val remaining = waitingTickets.toMutableList()
        val rollingRecent = recentDispatchedTickets.toMutableList()
        val ordered = mutableListOf<QueueOrderEntry>()
        val cumulativeMinutesByService = mutableMapOf<Long, Double>()

        var position = 1
        while (remaining.isNotEmpty()) {
            val pick = selectNextTicket(remaining, rollingRecent, policies) ?: break
            val (ticket, antiStarvation) = pick
            remaining.removeAll { it.id == ticket.id }
            rollingRecent.add(0, ticket.copy(calledAt = System.currentTimeMillis() + position))

            val avgMin = (avgServiceMinutesByService[ticket.serviceId] ?: 6).coerceAtLeast(2)
            val openCounters = activeCounterCountForService(ticket.serviceId).coerceAtLeast(1)
            val priorLoad = cumulativeMinutesByService[ticket.serviceId] ?: 0.0
            val waitMin = ceil(priorLoad + (avgMin.toDouble() / openCounters.toDouble())).toInt()
                .coerceAtLeast(1)
            cumulativeMinutesByService[ticket.serviceId] = priorLoad + (avgMin.toDouble() / openCounters.toDouble())

            ordered.add(
                QueueOrderEntry(
                    ticket = ticket,
                    position = position,
                    estimatedWaitMinutes = waitMin,
                    promotedByAntiStarvation = antiStarvation
                )
            )
            position++
        }
        return ordered
    }
}
