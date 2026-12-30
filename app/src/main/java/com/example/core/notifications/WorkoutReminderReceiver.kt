package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val planTitle = intent?.getStringExtra(EXTRA_PLAN_TITLE).orEmpty().ifBlank { "BasketMotion AI" }
        val dayLabel = intent?.getStringExtra(EXTRA_DAY_LABEL).orEmpty().ifBlank { "Today" }
        val focusTitle = intent?.getStringExtra(EXTRA_FOCUS_TITLE).orEmpty().ifBlank { "Court Session" }
        val duration = intent?.getIntExtra(EXTRA_DURATION_MIN, 30) ?: 30
        val lang = intent?.getStringExtra(EXTRA_LANGUAGE_CODE).orEmpty().ifBlank { "en" }
        showNotification(context, planTitle, dayLabel, focusTitle, duration, lang)
    }

    companion object {
        const val CHANNEL_ID = "basketmotion_workout_reminders"
        const val NOTIFICATION_ID = 7701
        const val EXTRA_PLAN_TITLE = "extra_plan_title"
        const val EXTRA_DAY_LABEL = "extra_day_label"
        const val EXTRA_FOCUS_TITLE = "extra_focus_title"
        const val EXTRA_DURATION_MIN = "extra_duration_min"
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"

        fun showNotification(
            context: Context,
            planTitle: String,
            dayLabel: String,
            focusTitle: String,
            durationMinutes: Int,
            languageCode: String
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            ensureChannel(context, languageCode)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = when (languageCode) {
                "fr" -> "Entraînement $dayLabel • $planTitle"
                "ar" -> "تدريب $dayLabel • $planTitle"
                else -> "$dayLabel Court Session • $planTitle"
            }
            val body = when (languageCode) {
                "fr" -> "$focusTitle ($durationMinutes min) — Protégez votre série aujourd'hui !"
                "ar" -> "$focusTitle ($durationMinutes دقيقة) — حافظ على سلسلة تدريباتك اليوم!"
                else -> "$focusTitle ($durationMinutes min) — Keep your training streak alive!"
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }

        private fun ensureChannel(context: Context, languageCode: String) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val name = when (languageCode) {
                    "fr" -> "Rappels d'entraînement"
                    "ar" -> "تذكيرات التدريب"
                    else -> "Workout Reminders"
                }
                val description = when (languageCode) {
                    "fr" -> "Rappels locaux synchronisés à votre programme hebdomadaire"
                    "ar" -> "تذكيرات محلية متزامنة مع خطتك الأسبوعية"
                    else -> "Local training reminders synced to your Active Weekly Plan"
                }
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    name,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    this.description = description
                }
                val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                mgr?.createNotificationChannel(channel)
            }
        }
    }
}
