package com.example.farmerbase.services

import android.content.Context
import android.widget.Toast
import com.example.farmerbase.models.BuyerOrder
import com.example.farmerbase.models.DeliveryOrder
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.toObject

/**
 * Service to handle real-time notifications for FarmerBase Phase 3.
 * Uses Firestore Snapshot Listeners to trigger local UI notifications.
 */
class NotificationManager(private val context: Context) {

    private val db = FirebaseFirestore.getInstance()
    private var activeListener: ListenerRegistration? = null

    /**
     * 1. FARMER NOTIFICATIONS:
     * Listen for changes in orders where the user is the farmer.
     * Notify when a transporter starts moving their produce.
     */
    fun startFarmerNotifications(farmerId: String) {
        stopListeners()
        activeListener = db.collection("orders")
            .whereEqualTo("farmerId", farmerId)
            .addSnapshotListener { snapshots, e ->
                if (e != null || snapshots == null) return@addSnapshotListener

                for (dc in snapshots.documentChanges) {
                    if (dc.type == DocumentChange.Type.MODIFIED) {
                        val order = dc.document.toObject<BuyerOrder>()
                        when (order.status) {
                            "in-transit" -> showToast("Transporter is on the way with your ${order.product}!")
                            "delivered" -> showToast("Your ${order.product} has been delivered to the buyer.")
                        }
                    }
                }
            }
    }

    /**
     * 2. BUYER NOTIFICATIONS:
     * Listen for changes in orders where the user is the buyer.
     * Notify about delivery progress and completion.
     */
    fun startBuyerNotifications(buyerId: String) {
        stopListeners()
        activeListener = db.collection("orders")
            .whereEqualTo("buyerId", buyerId)
            .addSnapshotListener { snapshots, e ->
                if (e != null || snapshots == null) return@addSnapshotListener

                for (dc in snapshots.documentChanges) {
                    if (dc.type == DocumentChange.Type.MODIFIED) {
                        val order = dc.document.toObject<BuyerOrder>()
                        when (order.status) {
                            "in-transit" -> showToast("Success! Your order for ${order.product} is now in-transit.")
                            "delivered" -> showToast("Great news! Your ${order.product} has arrived.")
                        }
                    }
                }
            }
    }

    /**
     * 3. TRANSPORTER NOTIFICATIONS:
     * Listen for new delivery assignments.
     */
    fun startTransporterNotifications(transporterId: String) {
        stopListeners()
        activeListener = db.collection("deliveries")
            .whereEqualTo("transporterId", transporterId)
            .addSnapshotListener { snapshots, e ->
                if (e != null || snapshots == null) return@addSnapshotListener

                for (dc in snapshots.documentChanges) {
                    if (dc.type == DocumentChange.Type.ADDED) {
                        val delivery = dc.document.toObject<DeliveryOrder>()
                        if (delivery.status == "pending") {
                            showToast("New Assignment! You have a new delivery request (Order ID: ...${delivery.orderId.takeLast(4)})")
                        }
                    }
                }
            }
    }

    /**
     * Helper to show local notifications (Toasts).
     * In a production app, this would trigger a system Notification via NotificationCompat.
     */
    private fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    /**
     * Stops any active listeners to prevent memory leaks and unnecessary data usage.
     */
    fun stopListeners() {
        activeListener?.remove()
        activeListener = null
    }
}
