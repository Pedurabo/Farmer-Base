package com.example.farmerbase.services

import com.example.farmerbase.models.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.tasks.await

class FirestoreService {
    private val db = FirebaseFirestore.getInstance()

    // --- Farmer Operations ---

    suspend fun saveFarmer(farmer: Farmer): Result<Unit> = runCatching {
        db.collection("farmers").document(farmer.id).set(farmer).await()
    }

    suspend fun getFarmer(id: String): Result<Farmer?> = runCatching {
        val snapshot = db.collection("farmers").document(id).get().await()
        snapshot.toObject<Farmer>()
    }

    // --- Buyer Operations ---

    suspend fun saveBuyer(buyer: Buyer): Result<Unit> = runCatching {
        db.collection("buyers").document(buyer.id).set(buyer).await()
    }

    suspend fun getBuyer(id: String): Result<Buyer?> = runCatching {
        val snapshot = db.collection("buyers").document(id).get().await()
        snapshot.toObject<Buyer>()
    }

    // --- Produce Listing Operations ---

    suspend fun createProduceListing(listing: ProduceListing): Result<String> = runCatching {
        val docRef = db.collection("listings").document()
        val finalListing = listing.copy(id = docRef.id)
        docRef.set(finalListing).await()
        docRef.id
    }

    suspend fun getAvailableListings(): Result<List<ProduceListing>> = runCatching {
        val snapshot = db.collection("listings")
            .whereEqualTo("status", "available")
            .get()
            .await()
        snapshot.toObjects<ProduceListing>()
    }

    // --- Order Operations ---

    suspend fun createOrder(order: Order): Result<String> = runCatching {
        val docRef = db.collection("orders").document()
        val finalOrder = order.copy(id = docRef.id)
        
        // Transaction to ensure listing status is updated to 'reserved' when an order is created
        db.runTransaction { transaction ->
            val listingRef = db.collection("listings").document(order.listingId)
            transaction.update(listingRef, "status", "reserved")
            transaction.set(docRef, finalOrder)
        }.await()
        
        docRef.id
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> = runCatching {
        db.collection("orders").document(orderId)
            .update("status", newStatus)
            .await()
    }

    // --- Transporter Operations ---

    suspend fun saveTransporter(transporter: Transporter): Result<Unit> = runCatching {
        db.collection("transporters").document(transporter.id).set(transporter).await()
    }

    suspend fun getTransporter(id: String): Result<Transporter?> = runCatching {
        val snapshot = db.collection("transporters").document(id).get().await()
        snapshot.toObject<Transporter>()
    }
}
