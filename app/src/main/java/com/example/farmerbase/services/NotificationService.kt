package com.example.farmerbase.services

import com.example.farmerbase.models.BuyerOrder
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.toObject

/**
 * Service to handle in-app notifications using Firestore real-time listeners.
 */
class NotificationService {
    private val db = FirebaseFirestore.getInstance()
    private var farmerListener: ListenerRegistration? = null
    private var buyerListener: ListenerRegistration? = null

    /**
     * Listen for new orders placed with a specific farmer.
     */
    fun startFarmerOrderListener(
        farmerId: String,
        onNewOrder: (BuyerOrder) -> Unit
    ) {
        stopFarmerListener()
        farmerListener = db.collection("orders")
            .whereEqualTo("farmerId", farmerId)
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener

                snapshots?.documentChanges?.forEach { dc ->
                    // We only care about newly added orders
                    if (dc.type == DocumentChange.Type.ADDED) {
                        val order = dc.document.toObject<BuyerOrder>()
                        onNewOrder(order)
                    }
                }
            }
    }

    /**
     * Listen for status updates on orders placed by a specific buyer.
     */
    fun startBuyerOrderListener(
        buyerId: String,
        onStatusUpdate: (BuyerOrder) -> Unit
    ) {
        stopBuyerListener()
        buyerListener = db.collection("orders")
            .whereEqualTo("buyerId", buyerId)
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener

                snapshots?.documentChanges?.forEach { dc ->
                    // We care about modifications to order status
                    if (dc.type == DocumentChange.Type.MODIFIED) {
                        val order = dc.document.toObject<BuyerOrder>()
                        // Only notify if status is 'confirmed' or 'delivered'
                        if (order.status == "confirmed" || order.status == "delivered") {
                            onStatusUpdate(order)
                        }
                    }
                }
            }
    }

    fun stopFarmerListener() {
        farmerListener?.remove()
        farmerListener = null
    }

    fun stopBuyerListener() {
        buyerListener?.remove()
        buyerListener = null
    }
}
