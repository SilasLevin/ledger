package com.workbuddy.ledger.core.notification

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
import com.workbuddy.ledger.MainActivity
import com.workbuddy.ledger.R
import com.workbuddy.ledger.core.common.Money
import com.workbuddy.ledger.domain.model.PostedOccurrence
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LedgerNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "周期账与订阅",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "固定收支、账单、还款与订阅的自动入账通知" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun notifyPosted(items: List<PostedOccurrence>) {
        if (items.none { it.notify }) return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        items.filter { it.notify }.forEach { item ->
            val intent = PendingIntent.getActivity(
                context,
                item.ruleId.hashCode(),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("已自动入账 · ${item.title}")
                .setContentText("${item.occurredOn}  ${Money.format(item.amountCents, true)}")
                .setContentIntent(intent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            runCatching { manager.notify((item.ruleId + item.occurredOn).hashCode(), notification) }
        }
    }

    companion object { const val CHANNEL_ID = "ledger_recurring" }
}
