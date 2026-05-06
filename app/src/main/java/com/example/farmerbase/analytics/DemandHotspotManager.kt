package com.example.farmerbase.analytics

import com.example.farmerbase.models.*
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObjects

/**
 * Manager class to analyze demand patterns and identify hotspots.
 */
class DemandHotspotManager {

    private val db = FirebaseFirestore.getInstance()

    // Mock coordinate mapping for regions (In production, use a Geocoding API)
    private val regionCoordinates = mapOf(
        "Kampala" to (0.3476 to 32.5825),
        "Entebbe" to (0.0512 to 32.4435),
        "Mbarara" to (-0.6072 to 30.6545),
        "Jinja" to (0.4244 to 33.2041),
        "Gulu" to (2.7747 to 32.2990)
    )

    /**
     * Implementation of Demand Hotspot Analysis.
     * 
     * Logic:
     * 1. Fetches all orders and associated listings.
     * 2. Groups orders by geographic region (obtained from listing location).
     * 3. Calculates demand intensity based on order count and total quantity.
     * 4. Identifies the most popular products in each region.
     * 5. Maps textual regions to GPS coordinates for visualization.
     */
    fun analyzeDemandHotspots(onResult: (List<DemandHotspot>) -> Unit) {
        val ordersTask = db.collection("orders").get()
        val listingsTask = db.collection("listings").get()

        Tasks.whenAllSuccess<Any>(ordersTask, listingsTask).addOnSuccessListener { results ->
            val orders = (results[0] as com.google.firebase.firestore.QuerySnapshot).toObjects<BuyerOrder>()
            val listings = (results[1] as com.google.firebase.firestore.QuerySnapshot).toObjects<ProduceListing>().associateBy { it.id }

            // Step 1: Group orders by region
            val regionalOrders = orders.groupBy { 
                listings[it.listingId]?.location ?: "Unknown" 
            }

            // Step 2: Transform grouped data into DemandHotspot objects
            val hotspots = regionalOrders.mapNotNull { (region, regionOrders) ->
                val coords = regionCoordinates[region] ?: (0.0 to 0.0)
                
                // Identify top products in this specific region
                val topProducts = regionOrders.groupBy { it.product }
                    .mapValues { it.value.size }
                    .toList()
                    .sortedByDescending { it.second }
                    .take(3)
                    .map { it.first }

                DemandHotspot(
                    region = region,
                    lat = coords.first,
                    lng = coords.second,
                    orderCount = regionOrders.size,
                    totalDemand = regionOrders.sumOf { it.quantity },
                    topProducts = topProducts
                )
            }.sortedByDescending { it.totalDemand }

            onResult(hotspots)
        }
    }

    /**
     * Converts Hotspot data into format usable by Google Maps Heatmap.
     */
    fun getHeatmapData(hotspots: List<DemandHotspot>): List<HeatmapPoint> {
        return hotspots.map { 
            HeatmapPoint(it.lat, it.lng, it.totalDemand)
        }
    }
}
