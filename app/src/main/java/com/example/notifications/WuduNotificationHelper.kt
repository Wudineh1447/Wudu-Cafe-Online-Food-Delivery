package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.AppPortal
import com.example.update.AppUpdateChecker

object WuduNotificationHelper {
    const val CHANNEL_CUSTOMER = "wudu_customer_updates"
    const val CHANNEL_ADMIN = "wudu_admin_alerts"
    const val CHANNEL_RIDER = "wudu_rider_dispatch"
    const val CHANNEL_APP_UPDATES = "wudu_app_updates"

    const val EXTRA_TARGET_PORTAL = "extra_target_portal"
    const val EXTRA_ORDER_ID = "extra_order_id"

    @Volatile
    private var channelsInitialized = false

    fun ensureChannels(context: Context) {
        if (channelsInitialized || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        synchronized(this) {
            if (channelsInitialized) return
            runCatching {
                val manager = context.applicationContext.getSystemService(NotificationManager::class.java)
                    ?: return
                val channels = listOf(
                    NotificationChannel(
                        CHANNEL_CUSTOMER,
                        "Customer Order Updates",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Live confirmation, preparation, pickup, and delivery updates for your orders."
                    },
                    NotificationChannel(
                        CHANNEL_ADMIN,
                        "Admin Cafe Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Real-time alerts when customers place orders or riders update deliveries."
                    },
                    NotificationChannel(
                        CHANNEL_RIDER,
                        "Rider Delivery Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Instant pickup broadcasts and delivery assignments from Wudu Cafe."
                    },
                    NotificationChannel(
                        CHANNEL_APP_UPDATES,
                        "App Version Updates",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Alerts when a new improved version of Wudu Cafe is ready to download."
                    }
                )
                manager.createNotificationChannels(channels)
                channelsInitialized = true
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showNotification(context: Context, notification: AppNotification) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val portal = notification.parsedPortal()
        val channelId = when (portal) {
            AppPortal.CUSTOMER -> CHANNEL_CUSTOMER
            AppPortal.ADMIN -> CHANNEL_ADMIN
            AppPortal.RIDER -> CHANNEL_RIDER
        }
        val portalBadge = when (portal) {
            AppPortal.CUSTOMER -> "Wudu Cafe • Customer"
            AppPortal.ADMIN -> "Wudu Cafe • Admin"
            AppPortal.RIDER -> "Wudu Cafe • Rider"
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_PORTAL, portal.name)
            putExtra(EXTRA_ORDER_ID, notification.orderId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (portal.name + notification.id).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_coffee)
            .setSubText(portalBadge)
            .setContentTitle(notification.title)
            .setContentText(notification.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        NotificationManagerCompat.from(context)
            .notify((portal.name + "_" + notification.id).hashCode(), builder.build())
    }

    fun showAppUpdateNotification(
        context: Context,
        versionName: String,
        versionCode: Int,
        apkUrl: String,
        releaseNotes: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val downloadIntent = Intent(
            Intent.ACTION_VIEW,
            AppUpdateChecker.buildDownloadUri(apkUrl, versionCode)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9000 + versionCode,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (releaseNotes.isNotBlank()) {
            "Wudu Cafe v$versionName is ready! $releaseNotes"
        } else {
            "A new improved version (v$versionName) of Wudu Cafe is ready. Tap to download and update."
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_APP_UPDATES)
            .setSmallIcon(R.drawable.ic_notification_coffee)
            .setSubText("Wudu Cafe • Update")
            .setContentTitle("Update New Version (v$versionName)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        NotificationManagerCompat.from(context).notify(9000 + versionCode, builder.build())
    }
}
