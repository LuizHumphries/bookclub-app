package com.bookclub.app.feature.push

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.bookclub.app.BookclubApplication
import com.bookclub.app.BookclubDependencies
import com.bookclub.app.MainActivity
import com.bookclub.app.R
import com.bookclub.app.feature.push.models.PushPayload
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class BookclubMessagingService : FirebaseMessagingService() {
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        dependencies.pushTokenSynchronizer.tokenDidChange(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val payload = PushPayload.parse(message.data) ?: return
        val title = message.notification?.title ?: return
        val body = message.notification?.body ?: return
        ensureChannel()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            payload.putInto(this)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            payload.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = Notification.Builder(this, ChannelId)
            // Platform notification glyph until the product supplies a monochrome icon master.
            .setSmallIcon(R.drawable.ic_notification_bookclub)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        getSystemService(NotificationManager::class.java)
            .notify(payload.hashCode(), notification)
    }

    private val dependencies: BookclubDependencies
        get() = (application as BookclubApplication).dependencies

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            ChannelId,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val ChannelId = "bookclub_updates"
    }
}
