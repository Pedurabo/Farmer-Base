package com.example.farmerbase.analytics

/**
 * Represents analytics for a specific Farmer.
 */
data class FarmerAnalytics(
    val totalEarnings: Map<String, Double> = emptyMap(),
    val escrowFunds: Map<String, Double> = emptyMap(),
    val averageDeliveryTimeMillis: Long = 0L,
    val topSellingProduce: List<ProduceSummary> = emptyList(),
    val earningsByRegion: List<RegionRevenue> = emptyList()
)

/**
 * Helper class for produce performance.
 */
data class ProduceSummary(
    val productName: String = "",
    val totalQuantity: Double = 0.0,
    val totalRevenue: Double = 0.0,
    val currency: String = "UGX"
)

/**
 * Helper class for regional revenue breakdown.
 */
data class RegionRevenue(
    val region: String = "",
    val revenue: Double = 0.0,
    val currency: String = "UGX"
)

/**
 * Represents analytics for a specific Buyer.
 */
data class BuyerAnalytics(
    val totalSpent: Map<String, Double> = emptyMap(),
    val totalOrders: Int = 0,
    val spendByCategory: Map<String, Double> = emptyMap(),
    val spendByCurrency: Map<String, Double> = emptyMap()
)

/**
 * Platform-wide analytics for Administrators.
 */
data class AdminAnalytics(
    val totalRevenue: Map<String, Double> = emptyMap(),
    val salesByRegion: List<RegionRevenue> = emptyList(),
    val salesByProduct: List<ProduceSummary> = emptyList(),
    val totalPendingDeliveries: Int = 0,
    val activeTransportersCount: Int = 0,
    val platformThroughput: Int = 0
)
