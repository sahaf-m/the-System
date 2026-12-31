package com.example.domain.model

/** Role-based access roles enforced across navigation and repository mutations. */
enum class UserRole(val displayName: String) {
    CUSTOMER("Customer"),
    EMPLOYEE("Bank Teller"),
    ADMIN("Administrator")
}

/** Priority eligibility categories for fair, policy-driven queue scheduling. */
enum class PriorityType(val label: String, val defaultScore: Int, val isPriority: Boolean) {
    NORMAL("Standard", 0, false),
    ELDERLY("Senior Citizen", 20, true),
    PREGNANT("Expectant Mother", 25, true),
    DISABILITY("Accessibility Support", 30, true),
    EMERGENCY("Urgent Banking Case", 50, true);

    companion object {
        fun fromName(value: String): PriorityType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

enum class TicketStatus(val label: String) {
    WAITING("Waiting"),
    CALLED("Called"),
    SERVING("Serving"),
    COMPLETED("Completed"),
    SKIPPED("Skipped"),
    CANCELLED("Cancelled");

    val isActive: Boolean
        get() = this == WAITING || this == CALLED || this == SERVING

    companion object {
        fun fromName(value: String): TicketStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: WAITING
    }
}

enum class EmployeeStatus(val label: String) {
    AVAILABLE("Available"),
    BUSY("Busy"),
    ON_BREAK("On Break");

    companion object {
        fun fromName(value: String): EmployeeStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class CounterStatus(val label: String) {
    OPEN("Open"),
    BUSY("Busy"),
    CLOSED("Closed");

    companion object {
        fun fromName(value: String): CounterStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OPEN
    }
}

enum class ComplaintStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved");

    companion object {
        fun fromName(value: String): ComplaintStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OPEN
    }
}

enum class ReportPeriod(val label: String, val daysBack: Long) {
    DAILY("Daily", 1L),
    WEEKLY("Weekly", 7L),
    MONTHLY("Monthly", 30L)
}
