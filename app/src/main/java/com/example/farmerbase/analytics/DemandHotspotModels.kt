package com.example.farmerbase.analytics

/**
 * Represents a Demand Hotspot identified through order analysis.
 * 
 * @property region The name of the geographic region (e.g., "Central Kampala").
 * @property lat Latitude coordinate of the hotspot center.
 * @property lng Longitude coordinate of the hotspot center.
 * @property orderCount Total number of orders placed in this region.
 * @property totalDemand Intensity value (e.g., sum of quantities) for heatmap.
 * @property topProducts List of most frequently ordered products in this specific region.
 */
data class DemandHotspot(
    val region: String,
    val lat: Double,
    val lng: Double,
    val orderCount: Int,
    val totalDemand: Double,
    val topProducts: List<String>
)

/**
 * Data structure optimized for Google Maps Heatmap layer.
 */
data class HeatmapPoint(
    val lat: Double,
    val lng: Double,
    val intensity: Double
)
