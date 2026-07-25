package com.tuition.feemanager.logic

import com.tuition.feemanager.data.Payment
import com.tuition.feemanager.data.Student
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class FeeState { UPCOMING, PAID, DUE, OVERDUE }

data class FeeStatus(
    val state: FeeState,
    val cycleKey: String,
    val dueDate: LocalDate,
    val daysOverdue: Long = 0
)

/**
 * Represents one entry in the full month-by-month payment history.
 */
data class MonthHistory(
    val cycleKey: String,       // e.g. "2026-08"
    val dueDate: LocalDate,     // first day student owes for this cycle
    val state: FeeState,        // PAID, OVERDUE (delayed), DUE, UPCOMING
    val payment: Payment? = null, // non-null when paid
    val daysDelayed: Long = 0   // how many days overdue (if OVERDUE)
)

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
 * Rule: the fee is due starting from exactly 1 month after the joining date.
 * e.g. joined July 1 → first due August 1
 *      joined July 15 → first due August 15
 */
fun firstDueDate(joiningDate: LocalDate): LocalDate {
    val next = joiningDate.plusMonths(1)
    return clampedDate(next.year, next.monthValue, joiningDate.dayOfMonth)
}

/**
 * Given today's date, returns the cycleKey (due date) of the currently active
 * billing cycle. If today is before the first due date, returns the first due date.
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

    // Student hasn't reached first due date yet
    if (today.isBefore(first)) {
        val cycleKey = first.format(CYCLE_KEY_FMT)
        // Check if they already paid in advance for the upcoming cycle
        val paidInAdvance = payments.any { it.forCycleKey == cycleKey }
        return if (paidInAdvance)
            FeeStatus(FeeState.PAID, cycleKey, first)
        else
            FeeStatus(FeeState.UPCOMING, cycleKey, first)
    }

    val dueDate = currentCycleDueDate(joiningDate, today)
    val cycleKey = dueDate.format(CYCLE_KEY_FMT)

    val paidThisCycle = payments.any { it.forCycleKey == cycleKey }
    if (paidThisCycle) {
        return FeeStatus(FeeState.PAID, cycleKey, dueDate)
    }

    val graceEnd = dueDate.plusDays(gracePeriodDays.toLong())
    return when {
        today.isAfter(graceEnd) -> {
            val overdueDays = ChronoUnit.DAYS.between(graceEnd, today)
            FeeStatus(FeeState.OVERDUE, cycleKey, dueDate, overdueDays)
        }
        !today.isBefore(dueDate) -> FeeStatus(FeeState.DUE, cycleKey, dueDate)
        else -> FeeStatus(FeeState.UPCOMING, cycleKey, dueDate)
    }
}

fun computeFeeStatusFor(student: Student, payments: List<Payment>, today: LocalDate = LocalDate.now()): FeeStatus =
    computeFeeStatus(student.joiningDate, student.gracePeriodDays, payments, today)

/**
 * Builds the complete month-by-month payment history for a student from their
 * first due date up to and including today's active cycle.
 *
 * Each month either shows:
 *  - PAID   → payment was recorded for that cycle
 *  - OVERDUE → due date has passed, no payment (i.e. "Delay")
 *  - DUE    → currently due, within grace period
 *  - UPCOMING → future cycle not yet due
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

    // If today is before the first due date, only show history if advance payment was made
    if (today.isBefore(first)) {
        val key = first.format(CYCLE_KEY_FMT)
        val payment = paymentMap[key]
        if (payment != null) {
            result.add(MonthHistory(key, first, FeeState.PAID, payment, 0))
        }
        return result
    }


    var cycleDue = first


    while (!cycleDue.isAfter(today)) {
        val key = cycleDue.format(CYCLE_KEY_FMT)
        val payment = paymentMap[key]
        val graceEnd = cycleDue.plusDays(graceDays)

        val state = when {
            payment != null      -> FeeState.PAID
            today.isAfter(graceEnd) -> FeeState.OVERDUE
            !today.isBefore(cycleDue) -> FeeState.DUE
            else                 -> FeeState.UPCOMING
        }

        val daysDelayed = if (state == FeeState.OVERDUE)
            ChronoUnit.DAYS.between(graceEnd, today)
        else 0L

        result.add(MonthHistory(key, cycleDue, state, payment, daysDelayed))

        // Advance to next cycle
        val next = cycleDue.plusMonths(1)
        cycleDue = clampedDate(next.year, next.monthValue, cycleDay)
    }

    return result.reversed() // most recent first
}
