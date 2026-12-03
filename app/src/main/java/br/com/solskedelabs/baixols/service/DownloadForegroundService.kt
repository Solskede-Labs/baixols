package br.com.solskedelabs.baixols.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import br.com.solskedelabs.baixols.BaiXolsApp
import br.com.solskedelabs.baixols.MainActivity
import br.com.solskedelabs.baixols.R
import kotlin.math.roundToInt

class DownloadForegroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val jobId = intent.getStringExtra(EXTRA_JOB_ID)
                if (!jobId.isNullOrBlank()) {
                    (application as? BaiXolsApp)?.container?.downloadCoordinator?.cancel(jobId)
                }
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val jobId = intent?.getStringExtra(EXTRA_JOB_ID).orEmpty()
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
                val progress = intent?.getFloatExtra(EXTRA_PROGRESS, 0f) ?: 0f
                val notification = buildProgressNotification(this, jobId, title, progress)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        ONGOING_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                    )
                } else {
                    startForeground(ONGOING_NOTIFICATION_ID, notification)
                }
                return START_NOT_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_PROGRESS = "baixols_downloads_progress"
        const val CHANNEL_ALERTS = "baixols_downloads_alerts"
        private const val ONGOING_NOTIFICATION_ID = 1001
        private const val ACTION_UPDATE = "br.com.solskedelabs.baixols.action.UPDATE"
        private const val ACTION_CANCEL = "br.com.solskedelabs.baixols.action.CANCEL"
        private const val ACTION_STOP = "br.com.solskedelabs.baixols.action.STOP"
        private const val EXTRA_JOB_ID = "extra_job_id"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_PROGRESS = "extra_progress"

        fun startOrUpdate(context: Context, jobId: String, title: String, progress: Float) {
            ensureChannels(context)
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_JOB_ID, jobId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_PROGRESS, progress)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
        }

        fun notifyCompleted(context: Context, jobId: String, title: String) {
            if (!canPostNotifications(context)) return
            ensureChannels(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val openIntent = PendingIntent.getActivity(
                context,
                jobId.hashCode(),
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_baixols)
                .setContentTitle("Prontinho! Seu arquivo foi salvo.")
                .setContentText(title)
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .build()
            manager.notify(jobId.hashCode(), notification)
        }

        fun notifyFailed(context: Context, jobId: String, title: String, reason: String) {
            if (!canPostNotifications(context)) return
            ensureChannels(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val openIntent = PendingIntent.getActivity(
                context,
                jobId.hashCode(),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_baixols)
                .setContentTitle(title)
                .setContentText(reason)
                .setAutoCancel(true)
                .setContentIntent(openIntent)
                .build()
            manager.notify(jobId.hashCode(), notification)
        }

        fun notifyCancelled(context: Context, jobId: String) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(jobId.hashCode())
        }

        private fun buildProgressNotification(
            context: Context,
            jobId: String,
            title: String,
            progress: Float,
        ): Notification {
            val pct = progress.roundToInt().coerceIn(0, 100)
            val indeterminate = progress <= 0f
            val openIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val cancelIntent = PendingIntent.getService(
                context,
                jobId.hashCode(),
                Intent(context, DownloadForegroundService::class.java).apply {
                    action = ACTION_CANCEL
                    putExtra(EXTRA_JOB_ID, jobId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                .setSmallIcon(R.drawable.ic_stat_baixols)
                .setContentTitle("Baixando com BaiXols")
                .setContentText(title)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setProgress(100, pct, indeterminate)
                .setContentIntent(openIntent)
                .addAction(0, "Cancelar", cancelIntent)
                .build()
        }

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_PROGRESS) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_PROGRESS,
                        context.getString(R.string.notification_channel_downloads_name),
                        NotificationManager.IMPORTANCE_LOW,
                    ).apply {
                        description = context.getString(R.string.notification_channel_downloads_desc)
                    }
                )
            }
            if (manager.getNotificationChannel(CHANNEL_ALERTS) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ALERTS,
                        "Conclusão de downloads",
                        NotificationManager.IMPORTANCE_DEFAULT,
                    )
                )
            }
        }

        private fun canPostNotifications(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
