package com.example.farmerbase.analytics

/**
 * Performance metrics for an individual transporter.
 */
data class TransporterPerformance(
    val transporterId: String,
    val name: String,
    val averageDeliveryTimeMinutes: Double,
    val fastestDeliveryMinutes: Double,
    val slowestDeliveryMinutes: Double,
    val successRate: Double, // 0.0 to 1.0
    val totalDeliveries: Int,
    val completedDeliveries: Int
)

/**
 * Aggregated logistics health report.
 */
data class LogisticsReport(
    val rankedTransporters: List<TransporterPerformance>,
    val overallAverageDeliveryTime: Double,
    val overallSuccessRate: Double
)
