package com.tuition.feemanager.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.LocalDate

@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String? = null,
    val joiningDate: LocalDate,
    val monthlyFee: Double,
    val gracePeriodDays: Int = 5
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId")]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentId: Int,
    val forCycleKey: String, // e.g. "2026-07" — the cycle this payment covers
    val amountPaid: Double,
    val datePaid: LocalDate
)
