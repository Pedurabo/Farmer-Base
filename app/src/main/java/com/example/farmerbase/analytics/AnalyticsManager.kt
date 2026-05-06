package com.example.farmerbase.analytics

import com.example.farmerbase.models.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*

/**
 * Manager class responsible for aggregating Firestore data into meaningful analytics.
 * Optimized for real-time updates using Firestore Snapshot Listeners and Kotlin Flow.
 */
class AnalyticsManager {

    private val db = FirebaseFirestore.getInstance()

    /**
     * Generic helper to listen to a Firestore collection and emit updates as a Flow.
     * Optimization: Uses callbackFlow to efficiently bridge Firestore's listener to Coroutines.
     */
    private inline fun <reified T : Any> listenToCollection(collectionPath: String): Flow<List<T>> = callbackFlow {
        val registration = db.collection(collectionPath).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.toObjects<T>()).isSuccess
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Real-time Farmer Analytics Flow.
     * Reacts automatically to:
     * - New orders or status changes (Pending -> Delivered).
     * - Changes in listings (Location/Region updates).
     * - New payments (Escrow -> Earnings).
     * - Delivery completion (Timing metrics).
     */
    fun getFarmerAnalyticsFlow(farmerId: String): Flow<FarmerAnalytics> {
        val ordersFlow = callbackFlow {
            val reg = db.collection("orders").whereEqualTo("farmerId", farmerId)
                .addSnapshotListener { snap, _ -> snap?.let { trySend(it.toObjects<BuyerOrder>()) } }
            awaitClose { reg.remove() }
        }

        val listingsFlow = callbackFlow {
            val reg = db.collection("listings").whereEqualTo("farmerId", farmerId)
                .addSnapshotListener { snap, _ -> snap?.let { trySend(it.toObjects<ProduceListing>()) } }
            awaitClose { reg.remove() }
        }

        val deliveriesFlow = listenToCollection<DeliveryOrder>("deliveries")
        val paymentsFlow = listenToCollection<Payment>("payments")

        // Optimization: 'combine' ensures we only recompute when one of the source collections changes.
        return combine(ordersFlow, listingsFlow, deliveriesFlow, paymentsFlow) { orders, listingsList, deliveries, paymentsList ->
            val listings = listingsList.associateBy { it.id }
            val payments = paymentsList.groupBy { it.orderId }
            val farmerOrderIds = orders.map { it.id }.toSet()

            // Verify payments from separate collection to ensure data integrity
            val verifiedPaidOrderIds = payments.filterValues { pList ->
                pList.any { it.status in listOf("paid", "completed", "success") }
            }.keys

            // Logic for Total Earnings vs Escrow
            val totalEarnings = orders.filter { 
                it.status == "delivered" && (it.paymentStatus == "paid" || it.id in verifiedPaidOrderIds)
            }.groupBy { it.currency }.mapValues { it.value.sumOf { o -> o.totalPrice } }

            val escrow = orders.filter { 
                it.status != "delivered" && (it.paymentStatus == "paid" || it.id in verifiedPaidOrderIds)
            }.groupBy { it.currency }.mapValues { it.value.sumOf { o -> o.totalPrice } }

            // Logistics metrics
            val farmerDeliveries = deliveries.filter { it.orderId in farmerOrderIds && it.status == "delivered" && it.endTime > 0 }
            val avgTime = if (farmerDeliveries.isNotEmpty()) {
                farmerDeliveries.sumOf { it.endTime - it.startTime } / farmerDeliveries.size
            } else 0L

            // Product Performance
            val produceSummary = orders.filter { it.status == "delivered" }
                .groupBy { it.product to it.currency }
                .map { (key, items) ->
                    ProduceSummary(
                        productName = key.first,
                        totalQuantity = items.sumOf { it.quantity },
                        totalRevenue = items.sumOf { it.totalPrice },
                        currency = key.second
                    )
                }.sortedByDescending { it.totalRevenue }

            // Regional insights
            val earningsByRegion = orders.filter { it.status == "delivered" }
                .mapNotNull { order ->
                    val location = listings[order.listingId]?.location ?: "Unknown"
                    Triple(location, order.currency, order.totalPrice)
                }.groupBy { it.first to it.second }
                .map { (key, items) -> 
                    RegionRevenue(
                        region = key.first,
                        revenue = items.sumOf { it.third },
                        currency = key.second
                    ) 
                }

            FarmerAnalytics(totalEarnings, escrow, avgTime, produceSummary, earningsByRegion)
        }.distinctUntilChanged() // Optimization: Do not emit if result is identical to previous
    }

    /**
     * Real-time Buyer Analytics Flow.
     * Updates when the buyer places new orders or payment status changes.
     */
    fun getBuyerAnalyticsFlow(buyerId: String): Flow<BuyerAnalytics> {
        return callbackFlow {
            val reg = db.collection("orders").whereEqualTo("buyerId", buyerId)
                .addSnapshotListener { snap, _ -> 
                    snap?.let { trySend(it.toObjects<BuyerOrder>()) }
                }
            awaitClose { reg.remove() }
        }.map { orders ->
            val totalSpent = orders.filter { it.paymentStatus == "paid" }
                .groupBy { it.currency }.mapValues { it.value.sumOf { o -> o.totalPrice } }

            val spendByCategory = orders.groupBy { it.product }
                .mapValues { it.value.sumOf { o -> o.totalPrice } }

            BuyerAnalytics(totalSpent, orders.size, spendByCategory, totalSpent)
        }.distinctUntilChanged()
    }

    /**
     * Real-time Admin Analytics Flow.
     * Aggregates platform-wide metrics across all collections.
     */
    fun getAdminAnalyticsFlow(): Flow<AdminAnalytics> {
        return combine(
            listenToCollection<BuyerOrder>("orders"),
            listenToCollection<DeliveryOrder>("deliveries"),
            listenToCollection<Transporter>("transporters"),
            listenToCollection<ProduceListing>("listings")
        ) { orders, deliveries, transporters, listingsList ->
            val listings = listingsList.associateBy { it.id }
            val pendingCount = deliveries.count { it.status == "pending" }

            val globalRevenue = orders.filter { it.paymentStatus == "paid" }
                .groupBy { it.currency }.mapValues { it.value.sumOf { o -> o.totalPrice } }

            val salesByProduct = orders.groupBy { it.product to it.currency }
                .map { (key, items) ->
                    ProduceSummary(
                        productName = key.first,
                        totalQuantity = items.sumOf { it.quantity },
                        totalRevenue = items.sumOf { it.totalPrice },
                        currency = key.second
                    )
                }.sortedByDescending { it.totalRevenue }

            val salesByRegion = orders.groupBy { (listings[it.listingId]?.location ?: "Unknown") to it.currency }
                .map { (key, items) -> 
                    RegionRevenue(
                        region = key.first,
                        revenue = items.sumOf { it.totalPrice },
                        currency = key.second
                    ) 
                }

            AdminAnalytics(globalRevenue, salesByRegion, salesByProduct, pendingCount, transporters.size, orders.size)
        }.distinctUntilChanged()
    }
}
