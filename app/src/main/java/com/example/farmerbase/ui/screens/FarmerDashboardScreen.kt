package com.example.farmerbase.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.models.BuyerOrder
import com.example.farmerbase.models.Transporter
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.ui.components.StatusBadge

/**
 * SCREEN: FarmerDashboard
 * Allows farmers to track their earnings and manage incoming orders.
 * Updated to allow assigning transporters to orders.
 */
@Composable
fun FarmerDashboardScreen(
    repository: FirestoreRepository,
    authManager: AuthManager
) {
    var orders by remember { mutableStateOf<List<BuyerOrder>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val uid = authManager.getCurrentUserUid() ?: ""

    fun loadOrders() {
        isLoading = true
        repository.fetchFarmerOrders(uid, {
            orders = it
            isLoading = false
        }, { isLoading = false })
    }

    LaunchedEffect(Unit) {
        loadOrders()
    }

    // Calculations
    val totalEarnings = orders.filter { it.paymentStatus == "released" }.sumOf { it.totalPrice }
    val pendingPayouts = orders.filter { it.paymentStatus == "held" || it.paymentStatus == "paid" }.sumOf { it.totalPrice }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Farmer Dashboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = { loadOrders() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
            }
        }
        
        Spacer(Modifier.height(16.dp))

        // Earnings Overview Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Total Earnings", style = MaterialTheme.typography.titleMedium)
                Text("${totalEarnings.toInt()} UGX", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Color.White.copy(alpha = 0.5f))
                
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("In Escrow (Pending)", style = MaterialTheme.typography.labelSmall)
                        Text("${pendingPayouts.toInt()} UGX", fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color.Gray)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("Recent Sales", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (orders.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No sales recorded yet.") }
        } else {
            LazyColumn {
                items(orders) { order ->
                    SaleItem(order, repository, onUpdate = { loadOrders() })
                }
            }
        }
    }
}

@Composable
fun SaleItem(order: BuyerOrder, repository: FirestoreRepository, onUpdate: () -> Unit) {
    var showTransporterDialog by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.product, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusBadge(order.status)
            }
            Text("Quantity: ${order.quantity} kg", style = MaterialTheme.typography.bodySmall)
            Text("Revenue: ${order.totalPrice} ${order.currency}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Payment: ", style = MaterialTheme.typography.labelSmall)
                    Text(
                        order.paymentStatus.uppercase(), 
                        style = MaterialTheme.typography.labelSmall, 
                        fontWeight = FontWeight.Bold,
                        color = if (order.paymentStatus == "released") Color(0xFF006400) else Color.Red
                    )
                }

                if (order.status == "paid" || order.status == "pending" || order.status == "confirmed") {
                    Button(
                        onClick = { showTransporterDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Assign Transport", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showTransporterDialog) {
        TransporterSelectionDialog(
            onDismiss = { showTransporterDialog = false },
            onTransporterSelected = { transporterId ->
                repository.assignTransporter(order.id, transporterId, {
                    showTransporterDialog = false
                    onUpdate()
                }, {
                    // Handle error
                })
            },
            repository = repository
        )
    }
}

@Composable
fun TransporterSelectionDialog(
    onDismiss: () -> Unit,
    onTransporterSelected: (String) -> Unit,
    repository: FirestoreRepository
) {
    var transporters by remember { mutableStateOf<List<Transporter>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        repository.fetchTransporters({ list ->
            transporters = list
            isLoading = false
        }, {
            isLoading = false
        })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Transporter") },
        text = {
            if (isLoading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (transporters.isEmpty()) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No transporters found in your area.", color = Color.Gray)
                }
            } else {
                LazyColumn {
                    items(transporters) { transporter ->
                        ListItem(
                            headlineContent = { Text(transporter.name) },
                            supportingContent = { Text("${transporter.vehicleType} - ${transporter.capacity}kg max") },
                            modifier = Modifier.clickable { onTransporterSelected(transporter.id) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
