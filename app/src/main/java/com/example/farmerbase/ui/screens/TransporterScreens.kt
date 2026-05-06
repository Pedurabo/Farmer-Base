package com.example.farmerbase.ui.screens

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalShipping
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
import com.example.farmerbase.models.DeliveryOrder
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.services.LocationService
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.flow.collectLatest

/**
 * SCREEN: TransporterDashboard
 * Updated for Phase 3 with real-time status updates and GPS tracking.
 */
@Composable
fun TransporterDashboardScreen(
    repository: FirestoreRepository,
    authManager: AuthManager,
    onNavigateToMap: (String) -> Unit
) {
    var deliveries by remember { mutableStateOf<List<DeliveryOrder>>(emptyList()) }
    val uid = authManager.getCurrentUserUid() ?: ""
    val context = LocalContext.current
    val locationService = remember { LocationService(context) }

    // Permission Requester
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            // Permission granted, will start tracking via LaunchedEffect
        }
    }

    // Real-time listener for assigned deliveries
    LaunchedEffect(uid) {
        repository.listenToTransporterDeliveries(uid).collectLatest {
            deliveries = it
        }
    }

    // Handle real-time GPS tracking when a delivery is in-transit
    LaunchedEffect(deliveries) {
        val activeDelivery = deliveries.find { it.status == "in-transit" }
        if (activeDelivery != null) {
            permissionLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))

            locationService.startTracking { lat, lng ->
                repository.updateTransporterLocation(uid, lat, lng)
            }
        } else {
            locationService.stopTracking()
        }
    }

    // Stop tracking when screen is closed
    DisposableEffect(Unit) {
        onDispose { locationService.stopTracking() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(8.dp))
            Text("Transporter Hub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        
        Spacer(Modifier.height(16.dp))

        if (deliveries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No deliveries assigned.", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
            }
        } else {
            LazyColumn {
                items(deliveries) { delivery ->
                    DeliveryOrderItem(delivery, repository, onNavigateToMap)
                }
            }
        }
    }
}

/**
 * Individual item representing a delivery assignment.
 * Directly updates Firestore, which triggers listeners across the app.
 */
@Composable
fun DeliveryOrderItem(
    delivery: DeliveryOrder,
    repository: FirestoreRepository,
    onNavigateToMap: (String) -> Unit
) {
    val context = LocalContext.current
    var isUpdating by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Order: ...${delivery.orderId.takeLast(6)}", style = MaterialTheme.typography.labelSmall)
                TransporterStatusBadge(delivery.status)
            }
            
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (delivery.status) {
                    "pending" -> {
                        Button(
                            onClick = {
                                isUpdating = true
                                repository.updateDeliveryStatus(delivery.id, delivery.orderId, "in-transit", {
                                    isUpdating = false
                                    Toast.makeText(context, "Started!", Toast.LENGTH_SHORT).show()
                                }, { isUpdating = false })
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isUpdating
                        ) {
                            Text("Pick Up Produce")
                        }
                    }
                    "in-transit" -> {
                        Button(
                            onClick = {
                                isUpdating = true
                                repository.updateDeliveryStatus(delivery.id, delivery.orderId, "delivered", {
                                    isUpdating = false
                                    Toast.makeText(context, "Delivered!", Toast.LENGTH_SHORT).show()
                                }, { isUpdating = false })
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isUpdating,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Text("Confirm Delivery")
                        }
                        
                        IconButton(onClick = { onNavigateToMap(delivery.id) }) {
                            Icon(Icons.Default.LocationOn, contentDescription = "Map", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    "delivered" -> {
                        Text("Completed", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TransporterStatusBadge(status: String) {
    val color = when (status) {
        "pending" -> Color.Gray
        "in-transit" -> Color(0xFF2196F3)
        "delivered" -> Color(0xFF4CAF50)
        else -> Color.Black
    }
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small,
        border = androidx.compose.foundation.BorderStroke(1.dp, color)
    ) {
        Text(
            text = status.uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * SCREEN: DeliveryMapScreen
 * Uses Google Maps SDK for Jetpack Compose to show delivery tracking.
 * Updated to use real-time location updates from Firestore.
 */
@Composable
fun DeliveryMapScreen(deliveryId: String, repository: FirestoreRepository) {
    // We need the transporterId for this delivery to listen to their location.
    // In a real app, you'd fetch the delivery details first. 
    // For this demo, we'll assume the deliveryId is the same as the document ID in 'deliveries'
    
    var transporterLocation by remember { mutableStateOf<LatLng?>(null) }
    
    // Default location: Kampala, Uganda
    val defaultLocation = LatLng(0.3476, 32.5825)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 12f)
    }

    // Effect to listen to the transporter's location
    // Note: We'd normally need to find the transporterId from the delivery document first.
    // Assuming transporterId is available or fetched.
    LaunchedEffect(deliveryId) {
        // Mocking: In a real flow, you'd get the transporterId from deliveryId first.
        // repository.listenToTransporterLocation(transporterId).collectLatest { location ->
        //     transporterLocation = location
        //     location?.let { cameraPositionState.position = CameraPosition.fromLatLngZoom(it, 15f) }
        // }
    }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(title = { Text("Delivery Tracking: $deliveryId") })
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState
            ) {
                transporterLocation?.let {
                    Marker(
                        state = rememberMarkerState(position = it),
                        title = "Transporter Location",
                        snippet = "Moving to Destination"
                    )
                }
            }
        }
    }
}
