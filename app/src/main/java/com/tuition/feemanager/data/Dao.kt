package com.tuition.feemanager.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun getAll(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getById(id: Int): Student?

    @Insert
    suspend fun insert(student: Student): Long

    @Update
    suspend fun update(student: Student)

    @Delete
    suspend fun delete(student: Student)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE studentId = :studentId ORDER BY datePaid DESC")
    fun getForStudent(studentId: Int): Flow<List<Payment>>

    @Query("SELECT * FROM payments")
    fun getAll(): Flow<List<Payment>>

    @Insert
    suspend fun insert(payment: Payment): Long

    @Delete
    suspend fun delete(payment: Payment)

    @Query("DELETE FROM payments WHERE studentId = :studentId AND forCycleKey = :cycleKey")
    suspend fun deletePaymentForCycle(studentId: Int, cycleKey: String)
}
