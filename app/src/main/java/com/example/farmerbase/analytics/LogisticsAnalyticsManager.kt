package com.example.farmerbase.analytics

import com.example.farmerbase.models.DeliveryOrder
import com.example.farmerbase.models.Transporter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObjects
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Manager class for analyzing logistics and transporter performance with real-time updates.
 */
class LogisticsAnalyticsManager {

    private val db = FirebaseFirestore.getInstance()

    /**
     * Real-time Logistics Performance Flow.
     * Updates when any delivery status changes or a new transporter is registered.
     */
    fun getLogisticsPerformanceFlow(): Flow<LogisticsReport> {
        val deliveriesFlow = callbackFlow {
            val reg = db.collection("deliveries").addSnapshotListener { snap, _ ->
                snap?.let { trySend(it.toObjects<DeliveryOrder>()) }
            }
            awaitClose { reg.remove() }
        }

        val transportersFlow = callbackFlow {
            val reg = db.collection("transporters").addSnapshotListener { snap, _ ->
                snap?.let { trySend(it.toObjects<Transporter>()) }
            }
            awaitClose { reg.remove() }
        }

        return combine(deliveriesFlow, transportersFlow) { allDeliveries, transporterList ->
            val transporters = transporterList.associateBy { it.id }
            val deliveriesByTransporter = allDeliveries.groupBy { it.transporterId }

            val performanceList = transporters.map { (id, transporter) ->
                val transporterDeliveries = deliveriesByTransporter[id] ?: emptyList()
                val completedDeliveries = transporterDeliveries.filter { it.status == "delivered" && it.endTime > it.startTime }

                val avgTimeMillis = if (completedDeliveries.isNotEmpty()) {
                    completedDeliveries.sumOf { it.endTime - it.startTime }.toDouble() / completedDeliveries.size
                } else 0.0

                val successRate = if (transporterDeliveries.isNotEmpty()) {
                    completedDeliveries.size.toDouble() / transporterDeliveries.size
                } else 0.0

                TransporterPerformance(
                    transporterId = id,
                    name = transporter.name,
                    averageDeliveryTimeMinutes = avgTimeMillis / (1000 * 60),
                    fastestDeliveryMinutes = if (completedDeliveries.isNotEmpty()) completedDeliveries.minOf { it.endTime - it.startTime }.toDouble() / (1000 * 60) else 0.0,
                    slowestDeliveryMinutes = if (completedDeliveries.isNotEmpty()) completedDeliveries.maxOf { it.endTime - it.startTime }.toDouble() / (1000 * 60) else 0.0,
                    successRate = successRate,
                    totalDeliveries = transporterDeliveries.size,
                    completedDeliveries = completedDeliveries.size
                )
            }

            val ranked = performanceList.sortedWith(
                compareByDescending<TransporterPerformance> { it.successRate }
                    .thenBy { it.averageDeliveryTimeMinutes }
            )

            val overallAvg = if (performanceList.any { it.completedDeliveries > 0 }) {
                performanceList.filter { it.completedDeliveries > 0 }.map { it.averageDeliveryTimeMinutes }.average()
            } else 0.0

            val overallSuccess = if (performanceList.isNotEmpty()) {
                performanceList.map { it.successRate }.average()
            } else 0.0

            LogisticsReport(ranked, overallAvg, overallSuccess)
        }.distinctUntilChanged()
    }

    // Keep callback version for legacy support if needed
    fun getLogisticsPerformance(onResult: (LogisticsReport) -> Unit) {
        // Implementation could collect from flow once
    }
}
