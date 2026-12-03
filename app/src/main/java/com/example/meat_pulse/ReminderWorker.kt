package com.example.meat_pulse

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val periodName = inputData.getString(KEY_PERIOD_NAME) ?: "ce repas"
        showNotification(periodName)
        return Result.success()
    }

    private fun showNotification(periodName: String) {
        val userPrefs = PreferencesManager.loadPreferences(context)
        val customSound = userPrefs.customSoundEnabled
        val volume = userPrefs.notificationVolume.coerceIn(0f, 3f)

        val channelId = if (customSound) "meal_reminders_yumyum_silent_v3" else "meal_reminders_default_channel_v2"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = if (customSound) "Rappels de repas (Son YumYum)" else "Rappels de repas (Son standard)"
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications pour enregistrer les repas du midi et du soir"
                if (customSound) {
                    // Son géré par MediaPlayer pour respecter le curseur de volume de l'app
                    setSound(null, null)
                }
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Meat Pulse 🥩")
            .setContentText("C'est l'heure de noter votre repas ($periodName) !")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (customSound) {
            notificationBuilder.setSilent(true)
            playCustomSound(volume)
        }

        notificationManager.notify(if (periodName.contains("test", true)) (100..999).random() else if (periodName.contains("midi", true)) 101 else 102, notificationBuilder.build())
    }

    private fun playCustomSound(volume: Float) {
        if (volume <= 0f) return
        try {
            val soundUri = Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/raw/yumyum")
            var enhancer: LoudnessEnhancer? = null
            val mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, soundUri)
                val playerVol = volume.coerceAtMost(1f)
                setVolume(playerVol, playerVol)
                prepare()
                if (volume > 1f) {
                    // Boost logiciel jusqu'à +20 dB (2000 mB) pour 300%
                    val gainMb = ((volume - 1f) * 1000f).toInt().coerceIn(0, 2000)
                    enhancer = LoudnessEnhancer(audioSessionId).apply {
                        setTargetGain(gainMb)
                        enabled = true
                    }
                }
                setOnCompletionListener {
                    enhancer?.release()
                    it.release()
                }
                setOnErrorListener { mp, _, _ ->
                    enhancer?.release()
                    mp.release()
                    true
                }
                start()
            }
        } catch (_: Exception) {
            // Ignorer si la lecture audio échoue
        }
    }

    companion object {
        const val KEY_PERIOD_NAME = "key_period_name"
        private const val LUNCH_WORK = "meat_pulse_lunch_reminder"
        private const val DINNER_WORK = "meat_pulse_dinner_reminder"

        fun scheduleAllReminders(context: Context, lunchHour: Int = 12, dinnerHour: Int = 20) {
            scheduleDailyReminder(context, LUNCH_WORK, "Midi", lunchHour, 0)
            scheduleDailyReminder(context, DINNER_WORK, "Soir", dinnerHour, 0)
        }

        fun cancelAllReminders(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(LUNCH_WORK)
            workManager.cancelUniqueWork(DINNER_WORK)
        }

        fun triggerTestNotification(context: Context) {
            val inputData = androidx.work.Data.Builder()
                .putString(KEY_PERIOD_NAME, "Test immédiat")
                .build()

            val testRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(2, TimeUnit.SECONDS)
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(context).enqueue(testRequest)
        }

        private fun scheduleDailyReminder(
            context: Context,
            workName: String,
            periodLabel: String,
            targetHour: Int,
            targetMinute: Int
        ) {
            val now = LocalDateTime.now()
            var target = now.with(LocalTime.of(targetHour, targetMinute))
            if (now.isAfter(target)) {
                target = target.plusDays(1)
            }
            val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1)

            val inputData = androidx.work.Data.Builder()
                .putString(KEY_PERIOD_NAME, periodLabel)
                .build()

            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                workName,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                request
            )
        }
    }
}
