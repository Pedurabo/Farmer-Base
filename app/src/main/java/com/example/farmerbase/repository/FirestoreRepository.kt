package com.example.farmerbase.repository

import android.content.Context
import android.net.Uri
import com.example.farmerbase.models.*
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import com.google.firebase.firestore.toObjects
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID

/**
 * Repository class to handle all Firestore and Storage operations for FarmerBase.
 */
class FirestoreRepository {

    private val db = FirebaseFirestore.getInstance()
    
    // Using default instance - ensure Storage is enabled in Firebase Console.
    // Recommended: gs://farmerbase-1060d.firebasestorage.app
    private val storage = FirebaseStorage.getInstance()

    // --- USER & ROLE MANAGEMENT ---

    fun getUser(userId: String, onSuccess: (AppUser?) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("users").document(userId).get()
            .addOnSuccessListener { onSuccess(it.toObject<AppUser>()) }
            .addOnFailureListener { onFailure(it) }
    }

    fun createUser(user: AppUser, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("users").document(user.userId).set(user)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun updateProfileCompletion(userId: String, completed: Boolean) {
        db.collection("users").document(userId).update("profileCompleted", completed)
    }

    // --- STORAGE OPERATIONS ---

    /**
     * Reliability Engineer Implementation: Robust Image Upload with Retry.
     * 1. Retries once on network failure.
     * 2. Maps technical errors to user-friendly messages.
     * 3. Logs detailed diagnostics.
     */
    fun uploadProduceImage(
        context: Context, 
        imageUri: Uri, 
        onSuccess: (String) -> Unit, 
        onFailure: (Exception) -> Unit
    ) {
        performUpload(imageUri, 0, onSuccess, onFailure)
    }

    private fun performUpload(
        imageUri: Uri,
        retryCount: Int,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // Create unique filename: produce/timestamp_uuid.jpg
        val fileName = "produce/${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg"
        val storageRef = storage.reference.child(fileName)
        
        // Set metadata for correct content handling
        val metadata = StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .build()

        // Chain upload and URL retrieval using continueWithTask
        storageRef.putFile(imageUri, metadata)
            .continueWithTask { task ->
                if (!task.isSuccessful) {
                    task.exception?.let { throw it }
                }
                // Once upload finishes, start download URL task
                storageRef.downloadUrl
            }
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Return the public URL on success
                    onSuccess(task.result.toString())
                } else {
                    val exception = task.exception ?: Exception("Unknown upload failure")
                    
                    // Log detailed error for diagnostics
                    android.util.Log.e("FirestoreRepository", 
                        "Upload failed (Attempt ${retryCount + 1}): ${exception.message}", exception)

                    // Retry Strategy: Only retry once and only for network-related issues
                    if (retryCount < 1 && isNetworkError(exception)) {
                        android.util.Log.i("FirestoreRepository", "Retrying upload due to network error...")
                        performUpload(imageUri, retryCount + 1, onSuccess, onFailure)
                    } else {
                        // Return a user-friendly error message to the UI
                        onFailure(mapToUserFriendlyError(exception))
                    }
                }
            }
    }

    private fun isNetworkError(e: Exception): Boolean {
        // Firebase Storage specific network error or generic connectivity issue
        return (e is StorageException && e.errorCode == StorageException.ERROR_RETRY_LIMIT_EXCEEDED) ||
                e.cause is java.net.ConnectException || 
                e.cause is java.net.UnknownHostException
    }

    private fun mapToUserFriendlyError(e: Exception): Exception {
        if (e is StorageException) {
            return when (e.errorCode) {
                StorageException.ERROR_NOT_AUTHORIZED -> 
                    Exception("Permission denied. Please ensure you are logged in.")
                StorageException.ERROR_QUOTA_EXCEEDED -> 
                    Exception("Server storage is full. Please contact support.")
                StorageException.ERROR_RETRY_LIMIT_EXCEEDED -> 
                    Exception("Network connection is unstable. Please try again in a better signal area.")
                else -> Exception("Upload failed: ${e.localizedMessage}")
            }
        }
        return Exception("An unexpected error occurred during upload. Please try again.")
    }

    // --- NOTIFICATION & TOKEN MANAGEMENT ---

    fun updateFcmToken(userId: String, token: String) {
        val tokenData = mapOf(
            "fcmToken" to token,
            "tokenLastUpdated" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(userId).update(tokenData)
    }

    // --- REAL-TIME LISTENERS (Flows) ---

    fun listenToBuyerOrders(buyerId: String): Flow<List<BuyerOrder>> = callbackFlow {
        val subscription = db.collection("orders")
            .whereEqualTo("buyerId", buyerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.toObjects<BuyerOrder>())
                }
            }
        awaitClose { subscription.remove() }
    }

    fun listenToFarmerOrders(farmerId: String): Flow<List<BuyerOrder>> = callbackFlow {
        val subscription = db.collection("orders")
            .whereEqualTo("farmerId", farmerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.toObjects<BuyerOrder>())
                }
            }
        awaitClose { subscription.remove() }
    }

    fun listenToTransporterDeliveries(transporterId: String): Flow<List<DeliveryOrder>> = callbackFlow {
        val subscription = db.collection("deliveries")
            .whereEqualTo("transporterId", transporterId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(snapshot.toObjects<DeliveryOrder>())
                }
            }
        awaitClose { subscription.remove() }
    }

    // --- CORE OPERATIONS ---

    fun placeOrder(
        buyerId: String,
        listingId: String,
        quantity: Double,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val orderRef = db.collection("orders").document()
        
        db.runTransaction { transaction ->
            val listingRef = db.collection("listings").document(listingId)
            val listingSnapshot = transaction.get(listingRef)
            val listing = listingSnapshot.toObject<ProduceListing>() ?: throw Exception("Listing not found")

            if (listing.quantity < quantity) {
                throw Exception("Insufficient quantity available")
            }

            val totalPrice = quantity * listing.pricePerUnit
            
            val order = BuyerOrder(
                id = orderRef.id,
                buyerId = buyerId,
                listingId = listingId,
                farmerId = listing.farmerId,
                product = listing.product,
                quantity = quantity,
                totalPrice = totalPrice,
                currency = listing.currency,
                status = "pending",
                paymentStatus = "paid"
            )
            
            transaction.set(orderRef, order)
            transaction.update(listingRef, "quantity", listing.quantity - quantity)
            
            if (listing.quantity - quantity <= 0) {
                transaction.update(listingRef, "status", "sold")
            }
        }
        .addOnSuccessListener { onSuccess(orderRef.id) }
        .addOnFailureListener { onFailure(it) }
    }

    fun assignTransporter(
        orderId: String,
        transporterId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val deliveryRef = db.collection("deliveries").document()
        val orderRef = db.collection("orders").document(orderId)

        db.runBatch { batch ->
            val delivery = DeliveryOrder(
                id = deliveryRef.id,
                orderId = orderId,
                transporterId = transporterId,
                status = "pending",
                startTime = System.currentTimeMillis()
            )
            batch.set(deliveryRef, delivery)
            batch.update(orderRef, "status", "assigned")
        }
        .addOnSuccessListener { onSuccess() }
        .addOnFailureListener { onFailure(it) }
    }

    fun updateDeliveryStatus(
        deliveryId: String,
        orderId: String,
        status: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val batch = db.batch()
        val deliveryRef = db.collection("deliveries").document(deliveryId)
        val orderRef = db.collection("orders").document(orderId)

        batch.update(deliveryRef, "status", status)
        
        when (status) {
            "delivered" -> {
                batch.update(deliveryRef, "endTime", System.currentTimeMillis())
                batch.update(orderRef, "status", "delivered")
            }
            "in-transit" -> {
                batch.update(orderRef, "status", "in-transit")
            }
            "pending" -> {
                batch.update(orderRef, "status", "assigned")
            }
        }

        batch.commit()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    // --- DATA METHODS ---

    fun fetchBuyerOrders(buyerId: String, onSuccess: (List<BuyerOrder>) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("orders")
            .whereEqualTo("buyerId", buyerId)
            .get()
            .addOnSuccessListener { onSuccess(it.toObjects<BuyerOrder>()) }
            .addOnFailureListener { onFailure(it) }
    }

    fun fetchFarmerOrders(farmerId: String, onSuccess: (List<BuyerOrder>) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("orders")
            .whereEqualTo("farmerId", farmerId)
            .get()
            .addOnSuccessListener { onSuccess(it.toObjects<BuyerOrder>()) }
            .addOnFailureListener { onFailure(it) }
    }

    fun addFarmer(farmer: Farmer, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("farmers").document(farmer.id).set(farmer)
            .addOnSuccessListener { 
                updateProfileCompletion(farmer.id, true)
                onSuccess() 
            }
            .addOnFailureListener { onFailure(it) }
    }

    fun addBuyerProfile(profile: BuyerProfile, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("buyers").document(profile.id).set(profile)
            .addOnSuccessListener { 
                updateProfileCompletion(profile.id, true)
                onSuccess() 
            }
            .addOnFailureListener { onFailure(it) }
    }

    fun addTransporter(transporter: Transporter, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("transporters").document(transporter.id).set(transporter)
            .addOnSuccessListener { 
                updateProfileCompletion(transporter.id, true)
                onSuccess() 
            }
            .addOnFailureListener { onFailure(it) }
    }

    fun addListing(listing: ProduceListing, onSuccess: (String) -> Unit, onFailure: (Exception) -> Unit) {
        val docRef = db.collection("listings").document()
        val finalListing = listing.copy(id = docRef.id, status = "available")
        docRef.set(finalListing)
            .addOnSuccessListener { onSuccess(docRef.id) }
            .addOnFailureListener { onFailure(it) }
    }

    fun fetchAvailableListings(onSuccess: (List<ProduceListing>) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("listings")
            .whereEqualTo("status", "available")
            .get()
            .addOnSuccessListener { onSuccess(it.toObjects<ProduceListing>()) }
            .addOnFailureListener { onFailure(it) }
    }

    fun fetchTransporters(onSuccess: (List<Transporter>) -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("transporters")
            .get()
            .addOnSuccessListener { onSuccess(it.toObjects<Transporter>()) }
            .addOnFailureListener { onFailure(it) }
    }

    // --- PAYMENT METHODS ---

    fun recordPayment(
        orderId: String,
        amount: Double,
        currency: String,
        status: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val paymentRef = db.collection("payments").document()
        val payment = Payment(
            id = paymentRef.id,
            orderId = orderId,
            amount = amount,
            currency = currency,
            status = status
        )
        paymentRef.set(payment)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun updateBuyerOrderStatus(
        orderId: String,
        status: String,
        paymentStatus: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection("orders").document(orderId)
            .update(mapOf(
                "status" to status,
                "paymentStatus" to paymentStatus
            ))
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    // --- TRACKING METHODS ---

    fun updateTransporterLocation(transporterId: String, lat: Double, lng: Double) {
        db.collection("transporters").document(transporterId)
            .update(mapOf(
                "lastLat" to lat,
                "lastLng" to lng,
                "lastLocationUpdate" to FieldValue.serverTimestamp()
            ))
    }

    fun updateDeliveryLocation(deliveryId: String, lat: Double, lng: Double) {
        db.collection("deliveries").document(deliveryId)
            .update(mapOf(
                "currentLat" to lat,
                "currentLng" to lng,
                "lastUpdate" to FieldValue.serverTimestamp()
            ))
    }
}
