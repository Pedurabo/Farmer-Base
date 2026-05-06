package com.example.farmerbase.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.models.BuyerOrder
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.repository.PaymentManager
import kotlinx.coroutines.flow.collectLatest

/**
 * A combined screen to demonstrate the Phase 3 real-time flow.
 * In a real app, these would be separate Farmer and Buyer screens.
 */
@Composable
fun Phase3FlowDemoScreen(
    repository: FirestoreRepository,
    authManager: AuthManager,
    paymentManager: PaymentManager
) {
    val uid = authManager.getCurrentUserUid() ?: ""
    var buyerOrders by remember { mutableStateOf<List<BuyerOrder>>(emptyList()) }
    var farmerOrders by remember { mutableStateOf<List<BuyerOrder>>(emptyList()) }

    // 1. Real-time Listeners for Buyer and Farmer
    LaunchedEffect(uid) {
        repository.listenToBuyerOrders(uid).collectLatest { buyerOrders = it }
    }
    LaunchedEffect(uid) {
        repository.listenToFarmerOrders(uid).collectLatest { farmerOrders = it }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Phase 3: End-to-End Flow Demo", style = MaterialTheme.typography.headlineSmall)
        
        Spacer(Modifier.height(20.dp))

        // --- BUYER SECTION ---
        Text("Buyer View (My Orders)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(buyerOrders) { order ->
                OrderFlowItem(order, isBuyer = true)
            }
        }

        Spacer(Modifier.height(20.dp))

        // --- FARMER SECTION ---
        Text("Farmer View (Incoming Orders)", style = MaterialTheme.typography.titleMedium, color = Color(0xFF388E3C))
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(farmerOrders) { order ->
                OrderFlowItem(order, isBuyer = false) {
                    // Logic: If delivered, release funds
                    if (order.status == "delivered" && order.paymentStatus == "paid") {
                        paymentManager.releaseFundsOnDelivery(order.id, order.totalPrice, order.farmerId, {}, {})
                    }
                }
            }
        }
    }
}

@Composable
fun OrderFlowItem(order: BuyerOrder, isBuyer: Boolean, onAction: () -> Unit = {}) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(order.product, fontWeight = FontWeight.Bold)
                Text("Status: ${order.status.uppercase()}", color = if(order.status == "delivered") Color.Green else Color.Gray)
                Text("Payment: ${order.paymentStatus}", style = MaterialTheme.typography.bodySmall)
            }
            if (!isBuyer && order.status == "delivered" && order.paymentStatus == "paid") {
                Button(onClick = onAction) {
                    Text("Claim Funds")
                }
            }
        }
    }
}
