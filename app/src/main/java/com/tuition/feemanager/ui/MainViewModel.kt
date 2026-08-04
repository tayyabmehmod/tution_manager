package com.tuition.feemanager.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tuition.feemanager.data.FeeRepository
import com.tuition.feemanager.data.Payment
import com.tuition.feemanager.data.Student
import com.tuition.feemanager.logic.FeeStatus
import com.tuition.feemanager.logic.computeFeeStatusFor
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StudentRow(val student: Student, val status: FeeStatus)

class MainViewModel(private val repo: FeeRepository) : ViewModel() {

    val studentRows: StateFlow<List<StudentRow>> =
        combine(repo.students, repo.allPayments) { students, payments ->
            val paymentsByStudent = payments.groupBy { it.studentId }
            students.map { s ->
                StudentRow(s, computeFeeStatusFor(s, paymentsByStudent[s.id].orEmpty(), LocalDate.now()))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addStudent(name: String, phone: String?, joiningDate: LocalDate, monthlyFee: Double, gracePeriodDays: Int = 5) {
        viewModelScope.launch {
            repo.addStudent(Student(name = name, phone = phone, joiningDate = joiningDate, monthlyFee = monthlyFee, gracePeriodDays = gracePeriodDays))
        }
    }

    fun updateStudent(student: Student) {
        viewModelScope.launch { repo.updateStudent(student) }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch { repo.deleteStudent(student) }
    }

    fun markPaid(student: Student, cycleKey: String, amount: Double) {
        viewModelScope.launch {
            repo.recordPayment(
                Payment(studentId = student.id, forCycleKey = cycleKey, amountPaid = amount, datePaid = LocalDate.now())
            )
        }
    }

    fun markUnpaid(student: Student, cycleKey: String) {
        viewModelScope.launch {
            repo.removePayment(student.id, cycleKey)
        }
    }

    fun paymentsFor(studentId: Int): Flow<List<Payment>> = repo.paymentsFor(studentId)

    class Factory(private val repo: FeeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(repo) as T
    }
}
