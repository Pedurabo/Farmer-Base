package com.example.farmerbase.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.models.*
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.viewmodel.AdminViewModel
import com.example.farmerbase.viewmodel.AdminUiState
import com.example.farmerbase.ui.components.EarningsLineChart
import com.example.farmerbase.ui.components.TopProductsBarChart

/**
 * Main Entry point for the Admin Dashboard.
 * Uses a ScrollableTabRow for navigation between different administrative modules.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    authManager: AuthManager,
    repository: FirestoreRepository,
    onLogout: () -> Unit,
    viewModel: AdminViewModel = viewModel(factory = AdminViewModelFactory(repository))
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Users", "Orders", "Payments", "Logistics", "Analytics")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("FarmerBase Admin", style = MaterialTheme.typography.titleLarge)
                        Text("System Control Panel", style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refreshAllData) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = {
                        authManager.logout()
                        onLogout()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout, 
                            contentDescription = "Logout", 
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.error != null) {
                ErrorView(error = uiState.error!!, onRetry = viewModel::refreshAllData)
            } else {
                when (selectedTab) {
                    0 -> OverviewTab(uiState)
                    1 -> UsersTab(uiState, viewModel)
                    2 -> OrdersTab(uiState, viewModel)
                    3 -> PaymentsTab(uiState)
                    4 -> DeliveriesTab(uiState, viewModel)
                    5 -> AdminAnalyticsTab(uiState)
                }
            }
        }
    }
}

// --- 1. DASHBOARD OVERVIEW ---

@Composable
fun OverviewTab(state: AdminUiState) {
    val totalRevenue = state.payments.filter { it.status == "released" || it.status == "held" }.sumOf { it.amount }
    val activeDeliveries = state.deliveries.count { it.status != "delivered" }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Platform Summary", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminStatCard("Total Revenue", "UGX ${totalRevenue.toInt()}", Icons.Default.MonetizationOn, Color(0xFF4CAF50), Modifier.weight(1f))
                AdminStatCard("Total Users", state.users.size.toString(), Icons.Default.People, Color(0xFF2196F3), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminStatCard("Orders", state.orders.size.toString(), Icons.Default.ShoppingCart, Color(0xFFFF9800), Modifier.weight(1f))
                AdminStatCard("Deliveries", activeDeliveries.toString(), Icons.Default.LocalShipping, Color(0xFF9C27B0), Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
            Text("System Health", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            SystemHealthCard(state)
        }
    }
}

@Composable
fun AdminStatCard(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

// --- 2. USER MANAGEMENT ---

@Composable
fun UsersTab(state: AdminUiState, viewModel: AdminViewModel) {
    var selectedRoleFilter by remember { mutableStateOf("all") }
    val filteredUsers = if (selectedRoleFilter == "all") state.users else state.users.filter { it.role == selectedRoleFilter }

    Column(modifier = Modifier.fillMaxSize()) {
        FilterChipRow(
            options = listOf("all", "farmer", "buyer", "transporter", "suspended"),
            selected = selectedRoleFilter,
            onSelected = { selectedRoleFilter = it }
        )

        LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
            items(filteredUsers) { user ->
                UserListItem(user, state, viewModel)
            }
        }
    }
}

@Composable
fun UserListItem(user: AppUser, state: AdminUiState, viewModel: AdminViewModel) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { expanded = !expanded },
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = getRoleColor(user.role).copy(alpha = 0.2f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (user.role == "suspended") Icons.Default.Block else Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = getRoleColor(user.role)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.phone, fontWeight = FontWeight.Bold)
                    Text(user.role.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    
                    // Display Detailed Information based on Role
                    when (user.role) {
                        "farmer" -> {
                            val farmer = state.farmers.find { it.id == user.userId }
                            if (farmer != null) {
                                UserDetailRow("Name", farmer.name)
                                UserDetailRow("NIN", farmer.nin)
                                UserDetailRow("District", farmer.location)
                                if (farmer.crops.isNotEmpty()) {
                                    UserDetailRow("Focus Crops", farmer.crops.joinToString(", "))
                                }
                            } else {
                                Text("Farmer profile details not found", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                        "buyer" -> {
                            val buyer = state.buyers.find { it.id == user.userId }
                            if (buyer != null) {
                                UserDetailRow("Name", buyer.name)
                                UserDetailRow("Business", buyer.businessName)
                                UserDetailRow("Location", buyer.location)
                            } else {
                                Text("Buyer profile details not found", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                        "transporter" -> {
                            val transporter = state.transporters.find { it.id == user.userId }
                            if (transporter != null) {
                                UserDetailRow("Name", transporter.name)
                                UserDetailRow("Vehicle", transporter.vehicleType)
                                UserDetailRow("Capacity", "${transporter.capacity} kg")
                                UserDetailRow("Operation Area", transporter.location)
                            } else {
                                Text("Transporter profile details not found", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }
                    
                    Spacer(Modifier.height(8.dp))
                    Text("User ID: ${user.userId}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    Text("System Status: ${if (user.profileCompleted) "Complete" else "Incomplete"}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                        if (user.role != "admin") {
                            TextButton(
                                onClick = { viewModel.toggleUserStatus(user) },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = if (user.role == "suspended") Color(0xFF4CAF50) else Color.Red
                                )
                            ) {
                                Text(if (user.role == "suspended") "ACTIVATE USER" else "SUSPEND USER")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("$label: ", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

// --- 3. ORDERS SCREEN ---

@Composable
fun OrdersTab(state: AdminUiState, viewModel: AdminViewModel) {
    var statusFilter by remember { mutableStateOf("all") }
    val filteredOrders = if (statusFilter == "all") state.orders else state.orders.filter { it.status == statusFilter }

    Column(modifier = Modifier.fillMaxSize()) {
        FilterChipRow(
            options = listOf("all", "pending", "confirmed", "in-transit", "delivered", "completed"),
            selected = statusFilter,
            onSelected = { statusFilter = it }
        )

        LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
            items(filteredOrders) { order ->
                OrderListItem(order, viewModel)
            }
        }
    }
}

@Composable
fun OrderListItem(order: BuyerOrder, viewModel: AdminViewModel) {
    var showMenu by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.product, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                AdminStatusBadge(order.status)
            }
            Text("${order.quantity} units @ ${order.totalPrice} ${order.currency}", style = MaterialTheme.typography.bodyMedium)
            Text("From: Farmer ${order.farmerId.takeLast(6)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Payment: ${order.paymentStatus.uppercase()}", color = if(order.paymentStatus == "paid") Color(0xFF4CAF50) else Color.Red, style = MaterialTheme.typography.labelSmall)
                
                Box {
                    TextButton(onClick = { showMenu = true }) {
                        Text("Update Status")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        listOf("pending", "confirmed", "delivered", "completed").forEach { status ->
                            DropdownMenuItem(
                                text = { Text(status.uppercase()) },
                                onClick = {
                                    viewModel.updateOrderStatus(order.id, status)
                                    showMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 4. PAYMENTS SCREEN ---

@Composable
fun PaymentsTab(state: AdminUiState) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Transaction Logs", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
        }

        items(state.payments) { payment ->
            val isFailed = payment.status == "failed"
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isFailed) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surface
                ),
                border = if (isFailed) BorderStroke(1.dp, Color.Red) else null
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isFailed) Icons.Default.Error else Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (isFailed) Color.Red else Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${payment.currency} ${payment.amount}", fontWeight = FontWeight.Bold)
                        Text("Order Ref: ${payment.orderId.takeLast(8)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Surface(
                        color = getPaymentStatusColor(payment.status).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            payment.status.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = getPaymentStatusColor(payment.status)
                        )
                    }
                }
            }
        }
    }
}

// --- 5. DELIVERIES SCREEN ---

@Composable
fun DeliveriesTab(state: AdminUiState, viewModel: AdminViewModel) {
    var showAssignDialog by remember { mutableStateOf<String?>(null) } // deliveryId

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Logistics Control", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
        }

        items(state.deliveries) { delivery ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ID: ...${delivery.id.takeLast(6)}", fontWeight = FontWeight.Bold)
                        AdminStatusBadge(delivery.status)
                    }
                    
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person, 
                            contentDescription = null, 
                            modifier = Modifier.size(16.dp), 
                            tint = Color.Gray
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (delivery.transporterId.isEmpty()) "UNASSIGNED" else "Transporter ID: ${delivery.transporterId.takeLast(6)}",
                            color = if (delivery.transporterId.isEmpty()) Color.Red else Color.Unspecified,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (delivery.transporterId.isEmpty()) {
                        Button(
                            onClick = { showAssignDialog = delivery.id },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Assign Transporter")
                        }
                    } else {
                        Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.updateDeliveryStatus(delivery.id, "in-transit") },
                                modifier = Modifier.weight(1f),
                                enabled = delivery.status == "assigned"
                            ) { Text("Start") }
                            
                            Button(
                                onClick = { viewModel.updateDeliveryStatus(delivery.id, "delivered") },
                                modifier = Modifier.weight(1f),
                                enabled = delivery.status == "in-transit"
                            ) { Text("Complete") }
                        }
                    }
                }
            }
        }
    }

    if (showAssignDialog != null) {
        val transporters = state.users.filter { it.role == "transporter" }
        AlertDialog(
            onDismissRequest = { showAssignDialog = null },
            title = { Text("Assign Transporter") },
            text = {
                if (transporters.isEmpty()) {
                    Text("No registered transporters found.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(transporters) { t ->
                            ListItem(
                                headlineContent = { Text(t.phone) },
                                supportingContent = { Text("ID: ${t.userId.take(8)}") },
                                leadingContent = { Icon(Icons.Default.LocalShipping, null) },
                                modifier = Modifier.clickable {
                                    viewModel.manualAssignTransporter(showAssignDialog!!, t.userId)
                                    showAssignDialog = null
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAssignDialog = null }) { Text("Cancel") }
            }
        )
    }
}

// --- 6. ANALYTICS SCREEN ---

@Composable
fun AdminAnalyticsTab(state: AdminUiState) {
    val revenueTrend = state.payments
        .filter { it.status == "released" }
        .map { "P" to it.amount }
    
    val productData = state.orders
        .groupBy { it.product }
        .map { (name, list) -> 
            com.example.farmerbase.analytics.ProduceSummary(name, list.sumOf { it.quantity }, list.sumOf { it.totalPrice }) 
        }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("System Analytics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
        }

        item {
            EarningsLineChart(
                earningsData = revenueTrend,
                modifier = Modifier.fillMaxWidth().height(280.dp)
            )
            Spacer(Modifier.height(16.dp))
        }

        item {
            TopProductsBarChart(
                products = productData.take(5),
                modifier = Modifier.fillMaxWidth().height(280.dp)
            )
        }

        item {
            Spacer(Modifier.height(24.dp))
            Card(
                modifier = Modifier.fillMaxWidth(), 
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Inventory Stats", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Live Listings: ${state.listings.size}", style = MaterialTheme.typography.bodyLarge)
                    Text("Total Stock: ${state.listings.sumOf { it.quantity }} units", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

// --- UTILITY COMPONENTS ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterChipRow(options: List<String>, selected: String, onSelected: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options) { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelected(option) },
                label = { Text(option.replaceFirstChar { it.uppercase() }) }
            )
        }
    }
}

@Composable
fun AdminStatusBadge(status: String) {
    val color = when (status) {
        "pending" -> Color(0xFFFFA500)
        "confirmed", "assigned" -> Color.Blue
        "in-transit" -> Color(0xFF9C27B0)
        "delivered", "completed" -> Color(0xFF4CAF50)
        else -> Color.Gray
    }
    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
        Text(
            text = status.uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SystemHealthCard(state: AdminUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            HealthRow("Database", "Active", Color(0xFF4CAF50))
            HealthRow("Auth Service", "Active", Color(0xFF4CAF50))
            HealthRow("Pending Actions", "${state.orders.count { it.status == "pending" }} items", Color(0xFFFF9800))
        }
    }
}

@Composable
fun HealthRow(label: String, status: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(status, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ErrorView(error: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline, 
            contentDescription = null, 
            modifier = Modifier.size(64.dp), 
            tint = Color.Red
        )
        Spacer(Modifier.height(16.dp))
        Text("Oops! Something went wrong", style = MaterialTheme.typography.titleMedium)
        Text(error, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry) { Text("Retry Connection") }
    }
}

fun getRoleColor(role: String): Color = when (role) {
    "farmer" -> Color(0xFF4CAF50)
    "buyer" -> Color(0xFF2196F3)
    "transporter" -> Color(0xFFFF9800)
    "suspended" -> Color.Red
    else -> Color.Gray
}

fun getPaymentStatusColor(status: String): Color = when (status) {
    "released", "paid" -> Color(0xFF4CAF50)
    "held", "pending" -> Color(0xFFFF9800)
    "failed" -> Color.Red
    else -> Color.Gray
}

class AdminViewModelFactory(private val repository: FirestoreRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AdminViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AdminViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
