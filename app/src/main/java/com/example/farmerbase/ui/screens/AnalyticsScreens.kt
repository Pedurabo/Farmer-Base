package com.example.farmerbase.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.farmerbase.analytics.*
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.ui.components.*

/**
 * Entry point for the Farmer Analytics Screen.
 * Uses real-time Flow to update automatically.
 */
@Composable
fun FarmerAnalyticsScreen(
    analyticsManager: AnalyticsManager,
    authManager: AuthManager
) {
    val userId = authManager.getCurrentUserUid() ?: ""
    // Observe the real-time Flow as State
    val analytics by analyticsManager.getFarmerAnalyticsFlow(userId)
        .collectAsState(initial = null)

    FarmerAnalyticsDashboard(analytics)
}

/**
 * Entry point for the Buyer Analytics Screen.
 */
@Composable
fun BuyerAnalyticsScreen(
    analyticsManager: AnalyticsManager,
    authManager: AuthManager
) {
    val userId = authManager.getCurrentUserUid() ?: ""
    val analytics by analyticsManager.getBuyerAnalyticsFlow(userId)
        .collectAsState(initial = null)

    BuyerAnalyticsDashboard(analytics)
}

/**
 * Entry point for the Admin Analytics Screen.
 * Upgraded to use real-time Flow for logistics performance as well.
 */
@Composable
fun AdminAnalyticsScreen(
    analyticsManager: AnalyticsManager,
    logisticsManager: LogisticsAnalyticsManager
) {
    val adminData by analyticsManager.getAdminAnalyticsFlow()
        .collectAsState(initial = null)
    
    val logisticsReport by logisticsManager.getLogisticsPerformanceFlow()
        .collectAsState(initial = null)

    AdminAnalyticsDashboard(adminData, logisticsReport)
}

/**
 * Farmer Dashboard: Focuses on revenue, inventory performance, and escrow safety.
 */
@Composable
fun FarmerAnalyticsDashboard(
    analytics: FarmerAnalytics?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Farmer Insights",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))

        analytics?.let { data ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsCard(
                    title = "Total Earnings",
                    value = "${data.totalEarnings.values.sum().toInt()} UGX",
                    icon = Icons.Default.MonetizationOn,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsCard(
                    title = "In Escrow",
                    value = "${data.escrowFunds.values.sum().toInt()} UGX",
                    icon = Icons.Default.Lock,
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFFFA000)
                )
            }

            Spacer(Modifier.height(24.dp))
            Text("Revenue Trends", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val trendData = listOf("Mon" to 100.0, "Tue" to 150.0, "Wed" to 120.0, "Thu" to 200.0, "Fri" to 180.0)
            EarningsLineChart(earningsData = trendData, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(24.dp))
            Text("Top Selling Produce", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            TopProductsBarChart(products = data.topSellingProduce, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(24.dp))
            Text("Sales by Region", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            data.earningsByRegion.take(3).forEach { region ->
                ListItem(
                    headlineContent = { Text(region.region) },
                    trailingContent = { Text("${region.revenue.toInt()} UGX", fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("Market reach") }
                )
            }
        } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

/**
 * Buyer Dashboard: Focuses on spending habits and category distribution.
 */
@Composable
fun BuyerAnalyticsDashboard(
    analytics: BuyerAnalytics?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "My Spending",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(16.dp))

        analytics?.let { data ->
            AnalyticsCard(
                title = "Total Orders Placed",
                value = data.totalOrders.toString(),
                icon = Icons.Default.ShoppingCart,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))
            Text("Spending Breakdown", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            CategorySpendingChart(spendingByCategory = data.spendByCategory, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(24.dp))
            Text("Top Categories", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            data.spendByCategory.toList().sortedByDescending { it.second }.take(5).forEach { (cat, amt) ->
                ListItem(
                    headlineContent = { Text(cat) },
                    trailingContent = { Text("${amt.toInt()} UGX", fontWeight = FontWeight.Bold) },
                    leadingContent = { Icon(Icons.Default.Category, contentDescription = null) }
                )
            }
        } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

/**
 * Admin Dashboard: High-level system health, regional performance, and logistics.
 */
@Composable
fun AdminAnalyticsDashboard(
    adminData: AdminAnalytics?,
    logisticsReport: LogisticsReport?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "System Overview",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1B5E20)
        )
        Spacer(Modifier.height(16.dp))

        if (adminData != null && logisticsReport != null) {
            val data = adminData!!
            val logistics = logisticsReport!!

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsCard(
                    title = "Global Revenue",
                    value = "${data.totalRevenue.values.sum().toInt()} UGX",
                    icon = Icons.Default.Public,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsCard(
                    title = "Platform Throughput",
                    value = "${data.platformThroughput} Orders",
                    icon = Icons.Default.Speed,
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF4CAF50)
                )
            }

            Spacer(Modifier.height(24.dp))
            Text("Regional Revenue Distribution", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val regionalMap = data.salesByRegion.associate { it.region to it.revenue }
            CategorySpendingChart(spendingByCategory = regionalMap, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(24.dp))
            Text("Logistics Health (Avg Time)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val deliveryTimes = listOf(30L, 45L, 20L, 60L, 35L)
            DeliveryEfficiencyChart(times = deliveryTimes, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(24.dp))
            Text("Top Transporters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            logistics.rankedTransporters.take(3).forEach { transporter ->
                ListItem(
                    headlineContent = { Text(transporter.name) },
                    supportingContent = { Text("Success Rate: ${(transporter.successRate * 100).toInt()}%") },
                    trailingContent = { 
                        Text("${transporter.averageDeliveryTimeMinutes.toInt()}m avg", color = MaterialTheme.colorScheme.primary) 
                    },
                    leadingContent = { Icon(Icons.Default.LocalShipping, contentDescription = null) }
                )
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
fun AnalyticsCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color)
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        }
    }
}
