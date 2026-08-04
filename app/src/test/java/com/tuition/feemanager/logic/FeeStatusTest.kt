package com.tuition.feemanager.logic

import com.tuition.feemanager.data.Payment
import com.tuition.feemanager.data.Student
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FeeStatusTest {

    @Test
    fun `during 1st month status is UPCOMING until month completion date`() {
        val joining = LocalDate.of(2026, 7, 21)
        val today = LocalDate.of(2026, 7, 25) // 1st month completes on 21 Aug 2026
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.UPCOMING, status.state)
        assertEquals(joining, status.dueDate)
        assertEquals(LocalDate.of(2026, 8, 21), status.cycleEndDate)
        assertEquals("21 Jul – 21 Aug 2026", status.cycleRangeText)
    }

    @Test
    fun `on 1st month completion date status becomes DUE`() {
        val joining = LocalDate.of(2026, 7, 21)
        val completionDate = LocalDate.of(2026, 8, 21)
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = completionDate)
        assertEquals(FeeState.DUE, status.state)
        assertEquals(completionDate, status.cycleEndDate)
    }

    @Test
    fun `payment recorded for current cycle marks status PAID and provides next month due date`() {
        val joining = LocalDate.of(2026, 7, 10)
        val today = LocalDate.of(2026, 7, 12)
        val payments = listOf(Payment(id = 1, studentId = 1, forCycleKey = "2026-07", amountPaid = 1000.0, datePaid = today))
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = payments, today = today)
        assertEquals(FeeState.PAID, status.state)
        assertEquals("2026-08", status.nextCycleKey)
        assertEquals(LocalDate.of(2026, 8, 10), status.nextDueDate)
        assertEquals(LocalDate.of(2026, 9, 10), status.nextCycleEndDate)
    }

    @Test
    fun `unpaid within grace period past completion date is DUE not OVERDUE`() {
        val joining = LocalDate.of(2026, 7, 21) // 1st month completes on 21 Aug, grace ends 26 Aug
        val today = LocalDate.of(2026, 8, 24) // 3 days after month completion date
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.DUE, status.state)
    }

    @Test
    fun `unpaid past grace period after month completion is OVERDUE with correct delay day count`() {
        val joining = LocalDate.of(2026, 7, 21) // completion 21 Aug, grace ends 26 Aug
        val today = LocalDate.of(2026, 8, 28)  // 2 days past grace end
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.OVERDUE, status.state)
        assertEquals(2L, status.daysOverdue)
    }

    @Test
    fun `join day 31 clamps correctly in a 30-day month`() {
        val joining = LocalDate.of(2026, 1, 31)
        val today = LocalDate.of(2026, 4, 30) // April has 30 days, completion clamps to 30
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(LocalDate.of(2026, 4, 30), status.cycleEndDate)
    }

    @Test
    fun `join day 31 clamps correctly in February`() {
        val joining = LocalDate.of(2026, 1, 31)
        val today = LocalDate.of(2026, 2, 28) // 2026 is not a leap year
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(LocalDate.of(2026, 2, 28), status.cycleEndDate)
    }

    @Test
    fun `before joining date status is UPCOMING`() {
        val joining = LocalDate.of(2026, 9, 1)
        val today = LocalDate.of(2026, 7, 22)
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = emptyList(), today = today)
        assertEquals(FeeState.UPCOMING, status.state)
    }

    @Test
    fun `previous cycle paid marks status PAID and next cycle key as upcoming`() {
        val joining = LocalDate.of(2026, 6, 15)
        val today = LocalDate.of(2026, 7, 10) // before 15 July, previous cycle (June 15 - July 15) paid
        val payments = listOf(Payment(id = 1, studentId = 1, forCycleKey = "2026-06", amountPaid = 1000.0, datePaid = LocalDate.of(2026, 7, 5)))
        val status = computeFeeStatus(joining, gracePeriodDays = 5, payments = payments, today = today)
        assertEquals(FeeState.PAID, status.state)
        assertEquals("2026-07", status.nextCycleKey)
    }

    @Test
    fun `buildMonthHistory includes next month cycle`() {
        val student = Student(
            id = 1, name = "Test", joiningDate = LocalDate.of(2026, 6, 10), monthlyFee = 1000.0
        )
        val today = LocalDate.of(2026, 7, 12)
        val history = buildMonthHistory(student, emptyList(), today)
        assertEquals(2, history.size)
        assertEquals("2026-07", history[0].cycleKey)
        assertEquals(FeeState.UPCOMING, history[0].state)
        assertEquals("2026-06", history[1].cycleKey)
        assertEquals(FeeState.DUE, history[1].state)
    }
}




