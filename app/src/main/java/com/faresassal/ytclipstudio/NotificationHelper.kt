package com.faresassal.ytclipstudio

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationHelper {
    private const val CHANNEL_ID = "ytclip_downloads"
    private const val NOTIF_ID = 1001
    private var lastUpdateMs = 0L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "YT Clip Studio download progress"
                setShowBadge(false)
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun canNotify(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun updateProgress(
        context: Context,
        title: String,
        percent: Int,
        speed: String,
        eta: String,
        force: Boolean = false
    ) {
        if (!canNotify(context)) return
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdateMs < 500L) return
        lastUpdateMs = now
        ensureChannel(context)

        val pi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detail = "$percent%  •  $speed  •  ETA $eta"
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "YT Clip Studio" })
            .setContentText(detail)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, percent.coerceIn(0, 100), percent <= 0)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID, builder.build())
        }
    }

    fun showDone(context: Context, title: String, message: String) {
        if (!canNotify(context)) return
        ensureChannel(context)

        val pi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setOngoing(false)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID, builder.build())
        }
    }
}
