package com.atelier.court.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.atelier.court.MainActivity
import com.atelier.court.R
import com.atelier.court.data.local.AtelierCourtDatabase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object SnackReminder {
    private const val name = "afternoon-snack"

    suspend fun reconcile(context: Context, enabled: Boolean, minute: Int) = withContext(Dispatchers.IO) {
        val manager = WorkManager.getInstance(context)
        if (enabled) schedule(context, minute, ZonedDateTime.now(), false)
        else manager.cancelAllWorkByTag(name).result.get()
        Unit
    }

    internal fun schedule(context: Context, minute: Int, now: ZonedDateTime, tomorrow: Boolean) {
        val time = now.toLocalDate().atStartOfDay().plusMinutes(minute.toLong()).atZone(now.zone)
        val next = if (tomorrow || time <= now) time.plusDays(1) else time
        val request = OneTimeWorkRequestBuilder<SnackReminderWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("date" to next.toLocalDate().toString(), "minute" to minute))
            .addTag(name).build()
        WorkManager.getInstance(context).enqueueUniqueWork("$name-${next.toLocalDate()}-$minute",
            ExistingWorkPolicy.KEEP, request).result.get()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SnackReminderDatabase {
    fun database(): AtelierCourtDatabase
}

class SnackReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val config = EntryPointAccessors.fromApplication(context, SnackReminderDatabase::class.java)
            .database().proteinConfig().find() ?: return@withContext Result.success()
        val minute = inputData.getInt("minute", -1)
        if (!config.snackReminderEnabled || config.snackReminderMinute != minute) return@withContext Result.success()
        val now = ZonedDateTime.now()
        val due = inputData.getString("date")?.let(LocalDate::parse) ?: return@withContext Result.success()
        SnackReminder.schedule(context, minute, now, due == now.toLocalDate())
        val localMinute = now.hour * 60 + now.minute
        if (due == now.toLocalDate() && localMinute in minute..minOf(1439, minute + 90)) notifySnack(context)
        Result.success()
    }

    private fun notifySnack(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val notifications = context.getSystemService(NotificationManager::class.java) ?: return
        notifications.createNotificationChannel(NotificationChannel("snack", "下午加餐", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
            .putExtra("nutrition", true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        notifications.notify(51, NotificationCompat.Builder(context, "snack").setSmallIcon(R.drawable.ic_court)
            .setContentTitle("下午加餐").setContentText("方便的话，喝点水，按今天的安排补一份加餐。")
            .setContentIntent(open).setAutoCancel(true).build())
    }
}
