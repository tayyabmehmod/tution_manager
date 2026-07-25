package com.tuition.feemanager

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.tuition.feemanager.data.AppDatabase
import com.tuition.feemanager.data.FeeRepository
import com.tuition.feemanager.ui.AppNavHost
import com.tuition.feemanager.ui.MainViewModel
import com.tuition.feemanager.ui.theme.AppTheme
import com.tuition.feemanager.worker.FeeCheckWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val repo by lazy { FeeRepository(AppDatabase.getInstance(applicationContext)) }
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory(repo) }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* handled silently */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Enable edge-to-edge BEFORE setContent so insets are correct from the first frame.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)

        requestNotificationPermission()
        scheduleDailyFeeCheck()

        setContent {
            AppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost(viewModel)
                }
            }
        }
    }

    /** Asks for POST_NOTIFICATIONS on Android 13+; silently skips on older versions. */
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun scheduleDailyFeeCheck() {
        val request = PeriodicWorkRequestBuilder<FeeCheckWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(applicationContext)
            .enqueueUniquePeriodicWork(
                "daily_fee_check",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }
}
