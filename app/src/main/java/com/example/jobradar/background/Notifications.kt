package com.example.jobradar.background

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.jobradar.MainActivity
import com.example.jobradar.R

private const val CHANNEL_ID = "new_vacancies"
private const val NOTIFICATION_ID = 1

@SuppressLint("MissingPermission") // разрешение проверяет areNotificationsEnabled
internal fun showNewVacancies(context: Context, searchText: String, count: Int) {
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return

    manager.createNotificationChannel(
        NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_new_vacancies),
            NotificationManager.IMPORTANCE_DEFAULT,
        ),
    )
    val openApp = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_radar)
        .setContentTitle(
            context.resources.getQuantityString(R.plurals.new_vacancies, count, count),
        )
        .setContentText(context.getString(R.string.notification_query, searchText))
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .build()
    manager.notify(NOTIFICATION_ID, notification)
}
