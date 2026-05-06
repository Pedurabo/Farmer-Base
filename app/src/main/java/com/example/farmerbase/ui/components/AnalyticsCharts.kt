package com.example.farmerbase.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.farmerbase.analytics.ProduceSummary
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryModelOf

@Composable
fun EarningsLineChart(
    earningsData: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    val chartEntryModelProducer = remember(earningsData) {
        ChartEntryModelProducer(
            earningsData.mapIndexed { index, pair ->
                FloatEntry(index.toFloat(), pair.second.toFloat())
            }
        )
    }

    Card(
        modifier = modifier.padding(8.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Earnings Trend", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Chart(
                chart = lineChart(),
                chartModelProducer = chartEntryModelProducer,
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis(),
                modifier = Modifier.height(200.dp)
            )
        }
    }
}

@Composable
fun TopProductsBarChart(
    products: List<ProduceSummary>,
    modifier: Modifier = Modifier
) {
    val model = remember(products) {
        entryModelOf(*products.map { it.totalRevenue.toFloat() }.toTypedArray())
    }

    Card(
        modifier = modifier.padding(8.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Product Performance (Revenue)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Chart(
                chart = columnChart(),
                model = model,
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis(),
                modifier = Modifier.height(200.dp)
            )
        }
    }
}

@Composable
fun CategorySpendingChart(
    spendingByCategory: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    val model = remember(spendingByCategory) {
        entryModelOf(*spendingByCategory.values.map { it.toFloat() }.toTypedArray())
    }

    Card(
        modifier = modifier.padding(8.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Spending by Category", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Chart(
                chart = columnChart(),
                model = model,
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis(),
                modifier = Modifier.height(200.dp)
            )
        }
    }
}

@Composable
fun DeliveryEfficiencyChart(
    times: List<Long>,
    modifier: Modifier = Modifier
) {
    val model = remember(times) {
        entryModelOf(*times.map { it.toFloat() / (1000 * 60) }.toTypedArray())
    }

    Card(
        modifier = modifier.padding(8.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Avg. Delivery Time (Mins)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Chart(
                chart = lineChart(),
                model = model,
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis(),
                modifier = Modifier.height(200.dp)
            )
        }
    }
}
