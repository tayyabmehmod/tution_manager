package com.tuition.feemanager.logic

import com.tuition.feemanager.data.Payment
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FeeStatusTest {

    @Test
    fun `student who joined this cycle and has not paid yet is DUE on the join day`() {
        val joining = LocalDate.of(2026, 7, 10)
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = joining)
        assertEquals(FeeState.DUE, status.state)
        assertEquals(joining, status.dueDate)
    }

    @Test
    fun `payment recorded for current cycle marks status PAID`() {
        val joining = LocalDate.of(2026, 1, 10)
        val today = LocalDate.of(2026, 7, 12)
        val payments = listOf(Payment(id = 1, studentId = 1, forCycleKey = "2026-07", amountPaid = 1000.0, datePaid = today))
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = payments, today = today)
        assertEquals(FeeState.PAID, status.state)
    }

    @Test
    fun `unpaid within grace period is DUE not OVERDUE`() {
        val joining = LocalDate.of(2026, 1, 10)
        val today = LocalDate.of(2026, 7, 13) // 3 days after due date, grace = 5
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.DUE, status.state)
    }

    @Test
    fun `unpaid past grace period is OVERDUE with correct day count`() {
        val joining = LocalDate.of(2026, 1, 10)
        val today = LocalDate.of(2026, 7, 20) // due=10, grace ends 15, today is 5 days past that
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.OVERDUE, status.state)
        assertEquals(5L, status.daysOverdue)
    }

    @Test
    fun `join day 31 clamps correctly in a 30-day month`() {
        val joining = LocalDate.of(2026, 1, 31)
        val today = LocalDate.of(2026, 4, 30) // April has 30 days, due should clamp to 30
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(LocalDate.of(2026, 4, 30), status.dueDate)
    }

    @Test
    fun `join day 31 clamps correctly in February`() {
        val joining = LocalDate.of(2026, 1, 31)
        val today = LocalDate.of(2026, 2, 28) // 2026 is not a leap year
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(LocalDate.of(2026, 2, 28), status.dueDate)
    }

    @Test
    fun `before joining date status is UPCOMING`() {
        val joining = LocalDate.of(2026, 9, 1)
        val today = LocalDate.of(2026, 7, 22)
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.UPCOMING, status.state)
    }

    @Test
    fun `previous cycle paid and new cycle not yet due is UPCOMING`() {
        val joining = LocalDate.of(2026, 1, 15)
        val today = LocalDate.of(2026, 7, 10) // before the 15th, previous cycle (June 15) already paid
        val payments = listOf(Payment(id = 1, studentId = 1, forCycleKey = "2026-06", amountPaid = 1000.0, datePaid = LocalDate.of(2026, 6, 15)))
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = payments, today = today)
        assertEquals(FeeState.UPCOMING, status.state)
    }
}
