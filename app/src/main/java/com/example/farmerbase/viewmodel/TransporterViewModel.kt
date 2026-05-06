package com.example.farmerbase.viewmodel

import androidx.lifecycle.ViewModel
import com.example.farmerbase.models.DeliveryOrder
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.services.LocationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * ViewModel to manage the transporter's delivery lifecycle and GPS tracking.
 */
class TransporterViewModel(
    private val repository: FirestoreRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val _activeDelivery = MutableStateFlow<DeliveryOrder?>(null)
    val activeDelivery: StateFlow<DeliveryOrder?> = _activeDelivery

    /**
     * Accepts a delivery and starts real-time tracking.
     */
    fun startDelivery(delivery: DeliveryOrder, transporterId: String) {
        repository.updateDeliveryStatus(delivery.id, delivery.orderId, "in-transit", {
            _activeDelivery.value = delivery.copy(status = "in-transit")
            startLocationTracking(transporterId, delivery.id)
        }, {
            // Error handling could be added here (e.g., via a StateFlow for UI errors)
        })
    }

    /**
     * Starts the GPS tracking service and pushes updates to Firestore.
     */
    private fun startLocationTracking(transporterId: String, deliveryId: String) {
        locationService.startTracking { lat, lng ->
            // Update both the transporter's general position and the specific delivery
            repository.updateTransporterLocation(transporterId, lat, lng)
            repository.updateDeliveryLocation(deliveryId, lat, lng)
        }
    }

    /**
     * Marks the delivery as completed and stops tracking.
     */
    fun completeDelivery(delivery: DeliveryOrder) {
        repository.updateDeliveryStatus(delivery.id, delivery.orderId, "delivered", {
            stopTracking()
            _activeDelivery.value = null
        }, {
            // Error handling
        })
    }

    /**
     * Explicitly stop tracking when the transporter is done or the app is closed.
     */
    fun stopTracking() {
        locationService.stopTracking()
    }

    override fun onCleared() {
        super.onCleared()
        stopTracking()
    }
}
