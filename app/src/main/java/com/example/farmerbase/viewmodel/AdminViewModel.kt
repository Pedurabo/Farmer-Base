package com.example.farmerbase.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.farmerbase.models.*
import com.example.farmerbase.repository.FirestoreRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * State representation for the Admin Dashboard.
 */
data class AdminUiState(
    val isLoading: Boolean = false,
    val users: List<AppUser> = emptyList(),
    val farmers: List<Farmer> = emptyList(),
    val buyers: List<BuyerProfile> = emptyList(),
    val transporters: List<Transporter> = emptyList(),
    val orders: List<BuyerOrder> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val deliveries: List<DeliveryOrder> = emptyList(),
    val listings: List<ProduceListing> = emptyList(),
    val error: String? = null
)

class AdminViewModel(private val repository: FirestoreRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState

    private val db = FirebaseFirestore.getInstance()

    init {
        setupRealtimeListeners()
        refreshAllData()
    }

    private fun setupRealtimeListeners() {
        // Observe users in real-time to ensure new registrations appear immediately
        db.collection("users").addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                _uiState.value = _uiState.value.copy(users = snapshot.toObjects<AppUser>())
            }
        }
        
        // Observe orders in real-time
        db.collection("orders").addSnapshotListener { snapshot, error ->
            if (error == null && snapshot != null) {
                _uiState.value = _uiState.value.copy(orders = snapshot.toObjects<BuyerOrder>())
            }
        }
    }

    /**
     * Fetches core collections from Firestore.
     */
    fun refreshAllData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val paymentsTask = db.collection("payments").get()
                val deliveriesTask = db.collection("deliveries").get()
                val listingsTask = db.collection("listings").get()
                
                val farmersTask = db.collection("farmers").get()
                val buyersTask = db.collection("buyers").get()
                val transportersTask = db.collection("transporters").get()

                _uiState.value = _uiState.value.copy(
                    payments = paymentsTask.await().toObjects<Payment>(),
                    deliveries = deliveriesTask.await().toObjects<DeliveryOrder>(),
                    listings = listingsTask.await().toObjects<ProduceListing>(),
                    farmers = farmersTask.await().toObjects<Farmer>(),
                    buyers = buyersTask.await().toObjects<BuyerProfile>(),
                    transporters = transportersTask.await().toObjects<Transporter>(),
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to load admin data: ${e.localizedMessage}"
                )
            }
        }
    }

    /**
     * Updates a user's role/status. 
     * In this implementation, 'suspended' is treated as a role for simplicity.
     */
    fun toggleUserStatus(user: AppUser, targetRole: String? = null) {
        val newRole = targetRole ?: if (user.role == "suspended") "farmer" else "suspended"
        viewModelScope.launch {
            try {
                db.collection("users").document(user.userId).update("role", newRole).await()
                // UI updates automatically via snapshot listener
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "User update failed: ${e.message}")
            }
        }
    }

    /**
     * Updates the status of an order.
     */
    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                db.collection("orders").document(orderId).update("status", newStatus).await()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Order update failed")
            }
        }
    }

    /**
     * Manually assigns a transporter to a delivery and updates its status.
     */
    fun manualAssignTransporter(deliveryId: String, transporterId: String) {
        viewModelScope.launch {
            try {
                db.collection("deliveries").document(deliveryId)
                    .update(
                        "transporterId", transporterId,
                        "status", "assigned"
                    ).await()
                refreshAllData()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Assignment failed")
            }
        }
    }

    /**
     * Updates delivery status.
     */
    fun updateDeliveryStatus(deliveryId: String, status: String) {
        viewModelScope.launch {
            try {
                db.collection("deliveries").document(deliveryId).update("status", status).await()
                refreshAllData()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Delivery update failed")
            }
        }
    }

    /**
     * Deletes a produce listing.
     */
    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            try {
                db.collection("listings").document(listingId).delete().await()
                refreshAllData()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Delete failed")
            }
        }
    }
}
