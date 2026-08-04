package com.tuition.feemanager.data

import kotlinx.coroutines.flow.Flow

class FeeRepository(private val db: AppDatabase) {
    val students: Flow<List<Student>> = db.studentDao().getAll()
    val allPayments: Flow<List<Payment>> = db.paymentDao().getAll()

    suspend fun addStudent(student: Student) = db.studentDao().insert(student)
    suspend fun updateStudent(student: Student) = db.studentDao().update(student)
    suspend fun deleteStudent(student: Student) = db.studentDao().delete(student)

    fun paymentsFor(studentId: Int): Flow<List<Payment>> = db.paymentDao().getForStudent(studentId)

    suspend fun recordPayment(payment: Payment) = db.paymentDao().insert(payment)
    suspend fun removePayment(studentId: Int, cycleKey: String) = db.paymentDao().deletePaymentForCycle(studentId, cycleKey)
}
