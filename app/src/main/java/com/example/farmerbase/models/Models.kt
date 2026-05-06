package com.example.farmerbase.models

/**
 * Unified User model for Role-Based Access Control.
 */
data class AppUser(
    val userId: String = "",
    val phone: String = "",
    val role: String = "", // "farmer", "buyer", "transporter"
    val profileCompleted: Boolean = false
)

/**
 * Represents a Farmer in the marketplace.
 */
data class Farmer(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val nin: String = "",
    val location: String = "",
    val crops: List<String> = emptyList()
)

/**
 * Represents a Buyer Profile in the marketplace.
 */
data class BuyerProfile(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val businessName: String = "",
    val location: String = "",
    val preferredProducts: List<String> = emptyList()
)

/**
 * Legacy Buyer model.
 */
data class Buyer(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val businessName: String = ""
)

/**
 * Represents a specific batch of produce listed for sale.
 * @property currency Local currency code (e.g., "UGX", "KES").
 * @property imageUrl URL to the produce image stored in Firebase Storage.
 */
data class ProduceListing(
    val id: String = "",
    val farmerId: String = "",
    val product: String = "",
    val quantity: Double = 0.0,
    val pricePerUnit: Double = 0.0,
    val currency: String = "UGX",
    val location: String = "",
    val imageUrl: String? = null,
    val status: String = "available"
)

/**
 * Represents an Order placed by a Buyer.
 */
data class BuyerOrder(
    val id: String = "",
    val buyerId: String = "",
    val listingId: String = "",
    val farmerId: String = "",
    val product: String = "", // Denormalized for dashboard
    val quantity: Double = 0.0,
    val totalPrice: Double = 0.0,
    val currency: String = "UGX",
    val status: String = "pending",
    val paymentStatus: String = "unpaid"
)

/**
 * Represents a rating given by a buyer for a specific order.
 */
data class BuyerRating(
    val id: String = "",
    val orderId: String = "",
    val buyerId: String = "",
    val farmerId: String = "",
    val rating: Int = 0,
    val feedback: String = ""
)

/**
 * Represents a purchase transaction (Phase 1 legacy).
 */
data class Order(
    val id: String = "",
    val buyerId: String = "",
    val listingId: String = "",
    val farmerId: String = "",
    val quantity: Double = 0.0,
    val totalPrice: Double = 0.0,
    val status: String = "pending"
)

/**
 * Represents a payment record for an order.
 */
data class Payment(
    val id: String = "",
    val orderId: String = "",
    val amount: Double = 0.0,
    val currency: String = "UGX",
    val status: String = "pending"
)

/**
 * Represents a logistics provider/transporter for Phase 3.
 */
data class Transporter(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = "", // e.g., "Motorcycle", "Truck", "Pickup"
    val capacity: Double = 0.0,   // Max load capacity in kg
    val location: String = "",    // Current operating base
    val assignedOrders: List<String> = emptyList() // List of DeliveryOrder IDs
)

/**
 * Represents a specific delivery assignment for a transporter.
 */
data class DeliveryOrder(
    val id: String = "",
    val orderId: String = "",        // Reference to the main BuyerOrder
    val transporterId: String = "",  // Reference to the assigned Transporter
    val status: String = "pending",  // "pending", "in-transit", "delivered"
    val startTime: Long = 0L,        // Unix timestamp for start
    val endTime: Long = 0L           // Unix timestamp for completion
)
