package com.tuition.feemanager.logic

import com.tuition.feemanager.data.Payment
import com.tuition.feemanager.data.Student
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class FeeState { UPCOMING, PAID, DUE, OVERDUE }

/**
 * Formats a cycle date range, e.g. "21 Jul – 21 Aug 2026".
 */
fun formatCycleRange(startDate: LocalDate, endDate: LocalDate): String {
    val startFmt = DateTimeFormatter.ofPattern("d MMM")
    val endFmt = DateTimeFormatter.ofPattern("d MMM yyyy")
    return if (startDate.year == endDate.year) {
        "${startDate.format(startFmt)} – ${endDate.format(endFmt)}"
    } else {
        val startWithYearFmt = DateTimeFormatter.ofPattern("d MMM yyyy")
        "${startDate.format(startWithYearFmt)} – ${endDate.format(endFmt)}"
    }
}

data class FeeStatus(
    val state: FeeState,
    val cycleKey: String,
    val dueDate: LocalDate,       // start of cycle (joining day)
    val cycleEndDate: LocalDate,  // end of cycle (joining day next month)
    val daysOverdue: Long = 0,
    val nextCycleKey: String? = null,
    val nextDueDate: LocalDate? = null,
    val nextCycleEndDate: LocalDate? = null
) {
    val cycleRangeText: String
        get() = formatCycleRange(dueDate, cycleEndDate)

    val nextCycleRangeText: String?
        get() = if (nextDueDate != null && nextCycleEndDate != null) formatCycleRange(nextDueDate, nextCycleEndDate) else null
}

/**
 * Represents one entry in the full month-by-month payment history.
 */
data class MonthHistory(
    val cycleKey: String,          // e.g. "2026-07"
    val dueDate: LocalDate,        // start of cycle (joining day)
    val cycleEndDate: LocalDate,   // end of cycle (joining day next month)
    val state: FeeState,           // PAID, OVERDUE (delayed), DUE, UPCOMING
    val payment: Payment? = null, // non-null when paid
    val daysDelayed: Long = 0      // how many days overdue (if OVERDUE)
) {
    val cycleRangeText: String
        get() = formatCycleRange(dueDate, cycleEndDate)
}

private val CYCLE_KEY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

/**
 * Clamp a target day-of-month to a valid date within the given year/month.
 */
private fun clampedDate(year: Int, month: Int, day: Int): LocalDate {
    val ym = YearMonth.of(year, month)
    val validDay = day.coerceAtMost(ym.lengthOfMonth())
    return LocalDate.of(year, month, validDay)
}

/**
 * Returns the first due date for a student.
 * Rule: cycle 1 starts directly on the joining date.
 * e.g. joined July 21 → first cycle starts July 21 (runs 21 Jul – 21 Aug)
 */
fun firstDueDate(joiningDate: LocalDate): LocalDate {
    return joiningDate
}

/**
 * Returns the due date for the cycle following the given current due date.
 */
fun nextCycleDueDate(joiningDate: LocalDate, currentDueDate: LocalDate): LocalDate {
    val cycleDay = joiningDate.dayOfMonth
    val next = currentDueDate.plusMonths(1)
    return clampedDate(next.year, next.monthValue, cycleDay)
}

/**
 * Given today's date, returns the cycle start (due date) of the currently active
 * billing cycle. If today is before joining date, returns joining date.
 */
fun currentCycleDueDate(joiningDate: LocalDate, today: LocalDate): LocalDate {
    val first = firstDueDate(joiningDate)
    if (today.isBefore(first)) return first

    // Walk forward month by month to find the cycle whose due date <= today
    // but the NEXT cycle's due date > today
    val cycleDay = joiningDate.dayOfMonth
    var candidate = first
    while (true) {
        val nextCandidate = candidate.plusMonths(1).let {
            clampedDate(it.year, it.monthValue, cycleDay)
        }
        if (nextCandidate.isAfter(today)) break
        candidate = nextCandidate
    }
    return candidate
}

/**
 * Determines a student's fee status for "today" given their payment history.
 */
fun computeFeeStatus(
    joiningDate: LocalDate,
    gracePeriodDays: Int,
    payments: List<Payment>,
    today: LocalDate = LocalDate.now()
): FeeStatus {
    val first = firstDueDate(joiningDate)
    val firstEnd = nextCycleDueDate(joiningDate, first)

    // Student hasn't reached joining date yet
    if (today.isBefore(first)) {
        val cycleKey = first.format(CYCLE_KEY_FMT)
        val paidInAdvance = payments.any { it.forCycleKey == cycleKey }
        val nextDue = firstEnd
        val nextEnd = nextCycleDueDate(joiningDate, nextDue)
        val nextKey = nextDue.format(CYCLE_KEY_FMT)
        return if (paidInAdvance)
            FeeStatus(FeeState.PAID, cycleKey, first, firstEnd, nextCycleKey = nextKey, nextDueDate = nextDue, nextCycleEndDate = nextEnd)
        else
            FeeStatus(FeeState.UPCOMING, cycleKey, first, firstEnd, nextCycleKey = nextKey, nextDueDate = nextDue, nextCycleEndDate = nextEnd)
    }

    val dueDate = currentCycleDueDate(joiningDate, today)
    val cycleEndDate = nextCycleDueDate(joiningDate, dueDate)
    val cycleKey = dueDate.format(CYCLE_KEY_FMT)
    val nextDue = cycleEndDate
    val nextEndDate = nextCycleDueDate(joiningDate, nextDue)
    val nextKey = nextDue.format(CYCLE_KEY_FMT)

    val paidThisCycle = payments.any { it.forCycleKey == cycleKey }
    if (paidThisCycle) {
        // If current cycle is paid, check if subsequent cycles are paid to determine the next upcoming cycle
        var activePaidDue = dueDate
        var activePaidEnd = cycleEndDate
        var activeNextDue = nextDue
        var activeNextEnd = nextEndDate
        var activeNextKey = nextKey
        while (payments.any { it.forCycleKey == activeNextKey }) {
            activePaidDue = activeNextDue
            activePaidEnd = activeNextEnd
            activeNextDue = activeNextEnd
            activeNextEnd = nextCycleDueDate(joiningDate, activeNextDue)
            activeNextKey = activeNextDue.format(CYCLE_KEY_FMT)
        }
        return FeeStatus(
            state = FeeState.PAID,
            cycleKey = activePaidDue.format(CYCLE_KEY_FMT),
            dueDate = activePaidDue,
            cycleEndDate = activePaidEnd,
            nextCycleKey = activeNextKey,
            nextDueDate = activeNextDue,
            nextCycleEndDate = activeNextEnd
        )
    }

    val graceEnd = dueDate.plusDays(gracePeriodDays.toLong())
    return when {
        today.isAfter(graceEnd) -> {
            val overdueDays = ChronoUnit.DAYS.between(graceEnd, today)
            FeeStatus(FeeState.OVERDUE, cycleKey, dueDate, cycleEndDate, overdueDays, nextCycleKey = nextKey, nextDueDate = nextDue, nextCycleEndDate = nextEndDate)
        }
        !today.isBefore(dueDate) -> FeeStatus(FeeState.DUE, cycleKey, dueDate, cycleEndDate, nextCycleKey = nextKey, nextDueDate = nextDue, nextCycleEndDate = nextEndDate)
        else -> FeeStatus(FeeState.UPCOMING, cycleKey, dueDate, cycleEndDate, nextCycleKey = nextKey, nextDueDate = nextDue, nextCycleEndDate = nextEndDate)
    }
}

fun computeFeeStatusFor(student: Student, payments: List<Payment>, today: LocalDate = LocalDate.now()): FeeStatus =
    computeFeeStatus(student.joiningDate, student.gracePeriodDays, payments, today)

/**
 * Builds the complete month-by-month payment history for a student from their
 * first due date up to and including the next upcoming cycle.
 */
fun buildMonthHistory(
    student: Student,
    payments: List<Payment>,
    today: LocalDate = LocalDate.now()
): List<MonthHistory> {
    val first = firstDueDate(student.joiningDate)
    val paymentMap = payments.associateBy { it.forCycleKey }
    val cycleDay = student.joiningDate.dayOfMonth
    val graceDays = student.gracePeriodDays.toLong()
    val result = mutableListOf<MonthHistory>()

    // Determine the cutoff cycle date: include up to 1 month past current cycle or latest paid cycle
    val latestPaymentCycle = payments.mapNotNull { p ->
        try {
            val ym = YearMonth.parse(p.forCycleKey)
            clampedDate(ym.year, ym.monthValue, cycleDay)
        } catch (e: Exception) {
            null
        }
    }.maxOrNull()

    val currentCycle = if (today.isBefore(first)) first else currentCycleDueDate(student.joiningDate, today)
    val cutoffCycle = if (latestPaymentCycle != null && latestPaymentCycle.isAfter(currentCycle)) {
        nextCycleDueDate(student.joiningDate, latestPaymentCycle)
    } else {
        nextCycleDueDate(student.joiningDate, currentCycle)
    }

    var cycleDue = first

    while (!cycleDue.isAfter(cutoffCycle)) {
        val key = cycleDue.format(CYCLE_KEY_FMT)
        val payment = paymentMap[key]
        val graceEnd = cycleDue.plusDays(graceDays)
        val cycleEnd = nextCycleDueDate(student.joiningDate, cycleDue)

        val state = when {
            payment != null           -> FeeState.PAID
            today.isBefore(cycleDue)  -> FeeState.UPCOMING
            today.isAfter(graceEnd)   -> FeeState.OVERDUE
            !today.isBefore(cycleDue) -> FeeState.DUE
            else                      -> FeeState.UPCOMING
        }

        val daysDelayed = if (state == FeeState.OVERDUE)
            ChronoUnit.DAYS.between(graceEnd, today)
        else 0L

        result.add(MonthHistory(key, cycleDue, cycleEnd, state, payment, daysDelayed))

        cycleDue = cycleEnd
    }

    return result.reversed() // most recent first
}


