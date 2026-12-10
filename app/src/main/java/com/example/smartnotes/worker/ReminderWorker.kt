package com.example.smartnotes.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.smartnotes.MainActivity
import java.util.concurrent.TimeUnit

object ReminderNotificationHelper {
    const val CHANNEL_ID = "smart_notes_reminders"
    const val CHANNEL_NAME = "Напоминания о заметках"

    fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления о запланированных заметках Smart Notes"
        }
        manager.createNotificationChannel(channel)
    }
}

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val noteId = inputData.getLong(KEY_NOTE_ID, -1L)
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { "Напоминание Smart Notes" }
        val preview = inputData.getString(KEY_CONTENT).orEmpty()

        ReminderNotificationHelper.createChannel(applicationContext)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOTE_ID, noteId)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            noteId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, ReminderNotificationHelper.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(preview.ifBlank { "Откройте заметку в Smart Notes" })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(preview.ifBlank { "Откройте заметку в Smart Notes" })
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(noteId.toInt().coerceAtLeast(1), notification)

        return Result.success()
    }

    companion object {
        const val KEY_NOTE_ID = "note_id"
        const val KEY_TITLE = "note_title"
        const val KEY_CONTENT = "note_content"
        const val EXTRA_OPEN_NOTE_ID = "open_note_id"

        private fun uniqueWorkName(noteId: Long) = "note_reminder_$noteId"

        fun schedule(
            context: Context,
            noteId: Long,
            title: String,
            content: String,
            triggerAtMillis: Long
        ) {
            val delayMillis = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_NOTE_ID to noteId,
                        KEY_TITLE to title,
                        KEY_CONTENT to content.take(200)
                    )
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName(noteId),
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context, noteId: Long) {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName(noteId))
        }
    }
}
