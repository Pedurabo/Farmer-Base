package com.example.farmerbase.repository

import com.google.firebase.firestore.FirebaseFirestore

/**
 * Phase 3 Payment Manager.
 * Handles escrow logic and fund release upon delivery confirmation.
 */
class PaymentManager {
    private val db = FirebaseFirestore.getInstance()

    /**
     * Releases funds from escrow to the farmer's wallet after successful delivery.
     * In a real app, this would integrate with M-Pesa or MTN Mobile Money APIs.
     */
    fun releaseFundsOnDelivery(orderId: String, amount: Double, farmerId: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val farmerRef = db.collection("farmers").document(farmerId)
        val orderRef = db.collection("orders").document(orderId)

        db.runTransaction { transaction ->
            // 1. Mark order payment as 'completed' (funds released)
            transaction.update(orderRef, "paymentStatus", "completed")

            // 2. Add funds to farmer's internal balance (mocking a wallet)
            // Note: FieldValue.increment is better for concurrency
            transaction.update(farmerRef, "balance", com.google.firebase.firestore.FieldValue.increment(amount))
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener {
            onFailure(it)
        }
    }
}
