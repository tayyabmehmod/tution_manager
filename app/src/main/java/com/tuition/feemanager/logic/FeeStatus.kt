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
    val dueDate: LocalDate,       // cycle start date (or completion due date)
    val cycleEndDate: LocalDate,  // cycle completion date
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
    val dueDate: LocalDate,        // cycle start date
    val cycleEndDate: LocalDate,   // cycle completion date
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
 * Returns the first due date (completion of 1st month) for a student.
 * e.g. joined July 21 → first month completes August 21
 */
fun firstDueDate(joiningDate: LocalDate): LocalDate {
    val next = joiningDate.plusMonths(1)
    return clampedDate(next.year, next.monthValue, joiningDate.dayOfMonth)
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
 * Given today's date, returns the due date (month completion date) of the currently active
 * billing cycle. If today is before first completion date, returns first completion date.
 */
fun currentCycleDueDate(joiningDate: LocalDate, today: LocalDate): LocalDate {
    val first = firstDueDate(joiningDate)
    if (today.isBefore(first)) return first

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
 * Fee for a cycle is UPCOMING during the month, DUE on/after month completion date (cycleEndDate),
 * and OVERDUE after cycleEndDate + gracePeriodDays.
 */
fun computeFeeStatus(
    joiningDate: LocalDate,
    gracePeriodDays: Int,
    payments: List<Payment>,
    today: LocalDate = LocalDate.now()
): FeeStatus {
    val first = firstDueDate(joiningDate)
    val firstStart = clampedDate(joiningDate.year, joiningDate.monthValue, joiningDate.dayOfMonth)

    // Student hasn't reached first month completion date yet
    if (today.isBefore(first)) {
        val cycleKey = firstStart.format(CYCLE_KEY_FMT)
        val paidInAdvance = payments.any { it.forCycleKey == cycleKey }
        val nextDue = nextCycleDueDate(joiningDate, first)
        val nextKey = first.format(CYCLE_KEY_FMT)
        return if (paidInAdvance)
            FeeStatus(FeeState.PAID, cycleKey, firstStart, first, nextCycleKey = nextKey, nextDueDate = first, nextCycleEndDate = nextDue)
        else
            FeeStatus(FeeState.UPCOMING, cycleKey, firstStart, first, nextCycleKey = nextKey, nextDueDate = first, nextCycleEndDate = nextDue)
    }

    val dueDate = currentCycleDueDate(joiningDate, today)
    val prevMonth = dueDate.minusMonths(1)
    val cycleStartDate = clampedDate(prevMonth.year, prevMonth.monthValue, joiningDate.dayOfMonth)
    val cycleKey = cycleStartDate.format(CYCLE_KEY_FMT)

    val nextDue = nextCycleDueDate(joiningDate, dueDate)
    val nextKey = dueDate.format(CYCLE_KEY_FMT)

    val paidThisCycle = payments.any { it.forCycleKey == cycleKey }
    if (paidThisCycle) {
        var activePaidDue = dueDate
        var activePaidStart = cycleStartDate
        var activeNextDue = nextDue
        var activeNextStart = dueDate
        var activeNextKey = nextKey
        while (payments.any { it.forCycleKey == activeNextKey }) {
            activePaidDue = activeNextDue
            activePaidStart = activeNextStart
            activeNextDue = nextCycleDueDate(joiningDate, activePaidDue)
            activeNextStart = activePaidDue
            activeNextKey = activePaidStart.format(CYCLE_KEY_FMT)
        }
        return FeeStatus(
            state = FeeState.PAID,
            cycleKey = activePaidStart.format(CYCLE_KEY_FMT),
            dueDate = activePaidStart,
            cycleEndDate = activePaidDue,
            nextCycleKey = activeNextStart.format(CYCLE_KEY_FMT),
            nextDueDate = activeNextStart,
            nextCycleEndDate = activeNextDue
        )
    }

    val graceEnd = dueDate.plusDays(gracePeriodDays.toLong())
    return when {
        today.isAfter(graceEnd) -> {
            val overdueDays = ChronoUnit.DAYS.between(graceEnd, today)
            FeeStatus(FeeState.OVERDUE, cycleKey, cycleStartDate, dueDate, overdueDays, nextCycleKey = nextKey, nextDueDate = dueDate, nextCycleEndDate = nextDue)
        }
        !today.isBefore(dueDate) -> {
            FeeStatus(FeeState.DUE, cycleKey, cycleStartDate, dueDate, nextCycleKey = nextKey, nextDueDate = dueDate, nextCycleEndDate = nextDue)
        }
        else -> {
            FeeStatus(FeeState.UPCOMING, cycleKey, cycleStartDate, dueDate, nextCycleKey = nextKey, nextDueDate = dueDate, nextCycleEndDate = nextDue)
        }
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
        val prevMonth = cycleDue.minusMonths(1)
        val cycleStart = clampedDate(prevMonth.year, prevMonth.monthValue, cycleDay)
        val key = cycleStart.format(CYCLE_KEY_FMT)
        val payment = paymentMap[key]
        val graceEnd = cycleDue.plusDays(graceDays)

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

        result.add(MonthHistory(key, cycleStart, cycleDue, state, payment, daysDelayed))

        cycleDue = nextCycleDueDate(student.joiningDate, cycleDue)
    }

    return result.reversed() // most recent first
}
