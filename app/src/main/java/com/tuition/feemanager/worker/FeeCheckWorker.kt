package com.tuition.feemanager.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tuition.feemanager.R
import com.tuition.feemanager.data.AppDatabase
import com.tuition.feemanager.logic.FeeState
import com.tuition.feemanager.logic.computeFeeStatusFor
import kotlinx.coroutines.flow.first

private const val CHANNEL_ID = "fee_alerts"

class FeeCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val students = db.studentDao().getAll().first()
        val payments = db.paymentDao().getAll().first().groupBy { it.studentId }

        ensureChannel()

        students.forEach { student ->
            val status = computeFeeStatusFor(student, payments[student.id].orEmpty())
            if (status.state == FeeState.DUE || status.state == FeeState.OVERDUE) {
                notify(student.id, student.name, status.state.name, student.monthlyFee)
            }
        }
        return Result.success()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(CHANNEL_ID, "Fee Alerts", NotificationManager.IMPORTANCE_DEFAULT)
            manager.createNotificationChannel(channel)
        }
    }

    private fun notify(studentId: Int, name: String, stateLabel: String, fee: Double) {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Fee $stateLabel: $name")
            .setContentText("Rs. $fee")
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(studentId, notification)
    }
}
