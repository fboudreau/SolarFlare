package com.solarflare.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.solarflare.app.MainActivity
import android.app.PendingIntent
import android.content.Intent
import android.annotation.SuppressLint

object NotificationHelper {

    private const val CHANNEL_ID = "kp_alerts"
    private const val CHANNEL_NAME = "Geomagnetic storm alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when the Kp index crosses your threshold in your area"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    // Caller is responsible for having already requested POST_NOTIFICATIONS
    // at runtime on API 33+ (see MainActivity's permission launcher).
    @SuppressLint("MissingPermission")
    fun showKpAlert(context: Context, kp: Double, plainLanguage: String) {
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // swap for a real app icon
            .setContentTitle("Kp $kp — aurora may be visible tonight")
            .setContentText(plainLanguage)
            .setStyle(NotificationCompat.BigTextStyle().bigText(plainLanguage))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(KP_ALERT_NOTIFICATION_ID, notification)
    }

    private const val KP_ALERT_NOTIFICATION_ID = 1001
}
