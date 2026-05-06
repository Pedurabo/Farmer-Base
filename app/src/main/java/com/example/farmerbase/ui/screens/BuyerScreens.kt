package com.example.farmerbase.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.models.*
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.repository.ListingRepository
import com.example.farmerbase.services.PaymentManager
import com.example.farmerbase.ui.components.StatusBadge
import com.example.farmerbase.util.Resource
import com.example.farmerbase.viewmodel.BuyerViewModel
import com.example.farmerbase.viewmodel.BuyerViewModelFactory
import kotlinx.coroutines.launch

/**
 * SCREEN 1: BrowseListings
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseListingsScreen(
    listingRepository: ListingRepository,
    navController: NavHostController,
    viewModel: BuyerViewModel = viewModel(factory = BuyerViewModelFactory(listingRepository))
) {
    val listingsResource by viewModel.listingsState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    
    val categories = listOf("All", "Maize", "Beans", "Coffee", "Cassava", "Rice", "Matooke")

    val listings = listingsResource.data ?: emptyList()
    val filteredListings = listings.filter { 
        val matchesSearch = it.product.contains(searchQuery, ignoreCase = true) || 
                          it.location.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == null || selectedCategory == "All" || 
                             it.product.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Find Produce", 
            style = MaterialTheme.typography.headlineMedium, 
            fontWeight = FontWeight.Bold
        )
        
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            placeholder = { Text("Search by crop or location...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            shape = MaterialTheme.shapes.medium
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                FilterChip(
                    selected = (selectedCategory ?: "All") == category,
                    onClick = { selectedCategory = if (category == "All") null else category },
                    label = { Text(category) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredListings.isEmpty() && listingsResource is Resource.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filteredListings.isEmpty() && listingsResource !is Resource.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.SearchOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                    Text("No produce found matching your criteria.", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredListings) { listing ->
                    ListingItem(listing) {
                        navController.navigate("listing_detail/${listing.id}")
                    }
                }
            }
        }
    }
}

@Composable
fun ListingItem(listing: ProduceListing, onClick: () -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        elevation = CardDefaults.cardElevation(2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (listing.imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(listing.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = listing.product,
                    modifier = Modifier.size(64.dp).padding(end = 12.dp),
                    contentScale = ContentScale.Crop
                )
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(listing.product, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Text(" ${listing.location}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                Text("Stock: ${listing.quantity} kg", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
            Text(
                text = "${listing.pricePerUnit} ${listing.currency}/kg", 
                color = MaterialTheme.colorScheme.primary, 
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

/**
 * SCREEN 2: ListingDetails
 * Enhanced to initiate payment immediately after order placement.
 */
@Composable
fun ListingDetailScreen(
    listingId: String,
    repository: FirestoreRepository,
    authManager: AuthManager,
    onOrderPlaced: () -> Unit
) {
    var listing by remember { mutableStateOf<ProduceListing?>(null) }
    var orderQuantity by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val paymentManager = remember { PaymentManager(repository) }

    LaunchedEffect(listingId) {
        repository.fetchAvailableListings({ all ->
            listing = all.find { it.id == listingId }
        }, {
            errorMessage = "Failed to load listing details. Please check your connection."
        })
    }

    if (errorMessage != null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                Button(onClick = { errorMessage = null }) {
                    Text("Retry")
                }
            }
        }
    } else {
        listing?.let { item ->
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                if (item.imageUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.product,
                        modifier = Modifier.fillMaxWidth().height(200.dp).padding(bottom = 16.dp),
                        contentScale = ContentScale.Crop
                    )
                }

                Text(item.product, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text("Farmer ID: ${item.farmerId}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                
                Spacer(Modifier.height(16.dp))
                
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Stock Available: ${item.quantity} kg", fontWeight = FontWeight.Bold)
                        Text("Price: ${item.pricePerUnit} ${item.currency} per kg")
                        Text("Location: ${item.location}")
                    }
                }

                Spacer(Modifier.height(32.dp))

                OutlinedTextField(
                    value = orderQuantity,
                    onValueChange = { orderQuantity = it },
                    label = { Text("Quantity to Buy (kg)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        val qty = orderQuantity.toDoubleOrNull() ?: 0.0
                        if (qty <= 0) {
                            Toast.makeText(context, "Please enter a valid quantity", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (qty > item.quantity) {
                            Toast.makeText(context, "Insufficient stock available", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        
                        isProcessing = true
                        
                        // Step 1: Place Order
                        repository.placeOrder(
                            buyerId = authManager.getCurrentUserUid() ?: "",
                            listingId = item.id,
                            quantity = qty,
                            onSuccess = { orderId ->
                                // Step 2: Initiate Payment (Simulation)
                                scope.launch {
                                    val amount = qty * item.pricePerUnit
                                    paymentManager.initiatePayment(
                                        orderId = orderId,
                                        amount = amount,
                                        phone = "256700000000", // Default for demo
                                        network = "MTN",
                                        onSuccess = {
                                            // Step 3: Confirm Payment (Simulation)
                                            scope.launch {
                                                paymentManager.simulateConfirmPayment(orderId, {
                                                    isProcessing = false
                                                    Toast.makeText(context, "Payment Successful! Order Confirmed.", Toast.LENGTH_LONG).show()
                                                    onOrderPlaced()
                                                }, {
                                                    isProcessing = false
                                                    Toast.makeText(context, "Payment Confirmation Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                                })
                                            }
                                        },
                                        onFailure = {
                                            isProcessing = false
                                            Toast.makeText(context, "Payment Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            },
                            onFailure = {
                                isProcessing = false
                                Toast.makeText(context, "Order failed: ${it.localizedMessage ?: "Unknown error"}", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isProcessing
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Processing Payment...")
                    } else {
                        Text("Pay & Confirm Order")
                    }
                }
            }
        } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

/**
 * SCREEN 3: BuyerOrders
 */
@Composable
fun BuyerOrdersScreen(
    repository: FirestoreRepository,
    authManager: AuthManager,
    navController: NavHostController? = null
) {
    var orders by remember { mutableStateOf<List<BuyerOrder>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val paymentManager = remember { com.example.farmerbase.services.PaymentManager(repository) }

    fun refreshOrders() {
        isLoading = true
        error = null
        val uid = authManager.getCurrentUserUid() ?: ""
        repository.fetchBuyerOrders(uid, {
            orders = it
            isLoading = false
        }, {
            isLoading = false
            error = "Unable to fetch orders. Check your internet connection."
        })
    }

    LaunchedEffect(Unit) {
        refreshOrders()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("My Orders", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = { refreshOrders() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
            }
        }

        Spacer(Modifier.height(16.dp))

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (error != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { refreshOrders() }) { Text("Retry") }
                }
            }
        } else if (orders.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("You haven't placed any orders yet.") }
        } else {
            LazyColumn {
                items(orders) { order ->
                    BuyerOrderItem(order, paymentManager, navController, onUpdate = { refreshOrders() })
                }
            }
        }
    }
}

@Composable
fun BuyerOrderItem(
    order: BuyerOrder, 
    paymentManager: com.example.farmerbase.services.PaymentManager, 
    navController: NavHostController? = null,
    onUpdate: () -> Unit
) {
    val context = LocalContext.current
    var isUpdating by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Order ID: ...${order.id.takeLast(6)}", style = MaterialTheme.typography.labelSmall)
                StatusBadge(order.status)
            }
            Spacer(Modifier.height(8.dp))
            Text(order.product, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Quantity: ${order.quantity} kg")
            Text("Total Price: ${order.totalPrice} ${order.currency}", color = MaterialTheme.colorScheme.primary)
            
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (order.status == "in-transit" || order.status == "assigned") {
                    OutlinedButton(
                        onClick = { 
                            navController?.navigate("delivery_map/${order.id}") 
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Track Delivery")
                    }
                }

                if (order.status == "delivered" || order.status == "in-transit") {
                    Button(
                        onClick = {
                            isUpdating = true
                            paymentManager.releasePayment(order.id, {
                                isUpdating = false
                                Toast.makeText(context, "Delivery Confirmed!", Toast.LENGTH_SHORT).show()
                                onUpdate()
                            }, {
                                isUpdating = false
                                Toast.makeText(context, "Error: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                            })
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isUpdating,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        if (isUpdating) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        else Text("Confirm Receipt")
                    }
                }
            }
        }
    }
}
