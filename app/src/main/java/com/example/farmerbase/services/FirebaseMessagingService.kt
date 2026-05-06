package com.example.farmerbase.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.farmerbase.MainActivity
import com.example.farmerbase.repository.FirestoreRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Service to handle incoming Firebase Cloud Messaging (FCM) notifications.
 * Optimized for UX with deep-linking support.
 */
class MyFirebaseMessagingService : FirebaseMessagingService() {

    private val repository = FirestoreRepository()
    private val auth = FirebaseAuth.getInstance()

    private companion object {
        const val TAG = "FCM_SERVICE"
        const val CHANNEL_ID = "farmerbase_notifications"
        const val CHANNEL_NAME = "FarmerBase Updates"
    }

    override fun onNewToken(token: String) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            repository.updateFcmToken(userId, token)
        }
    }

    /**
     * Called when a message is received.
     * Extracts data payload for deep-linking.
     */
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "FarmerBase Update"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: ""
        
        // Data payload for deep-linking
        val type = remoteMessage.data["type"] // e.g., "ORDER", "DELIVERY"
        val id = remoteMessage.data["id"]     // e.g., orderId or deliveryId

        showNotification(title, body, type, id)
    }

    /**
     * Builds a notification with specific Intents for deep-linking.
     */
    private fun showNotification(title: String, message: String, type: String?, id: String?) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        // Intent logic for UX Deep-linking
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // Pass deep-link data to MainActivity
            putExtra("nav_type", type)
            putExtra("nav_id", id)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }
}
