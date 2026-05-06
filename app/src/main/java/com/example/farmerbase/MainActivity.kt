package com.example.farmerbase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.farmerbase.analytics.AnalyticsManager
import com.example.farmerbase.analytics.LogisticsAnalyticsManager
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.data.local.AppDatabase
import com.example.farmerbase.models.AppUser
import com.example.farmerbase.repository.FirestoreRepository
import com.example.farmerbase.repository.ListingRepository
import com.example.farmerbase.repository.PaymentManager
import com.example.farmerbase.ui.screens.*
import com.example.farmerbase.ui.theme.FarmerBaseTheme
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {
    private val repository = FirestoreRepository()
    private val analyticsManager = AnalyticsManager()
    private val logisticsManager = LogisticsAnalyticsManager()
    private val paymentManager = PaymentManager()
    private lateinit var authManager: AuthManager
    
    private lateinit var database: AppDatabase
    private lateinit var listingRepository: ListingRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        authManager = AuthManager(this)
        database = AppDatabase.getDatabase(this)
        listingRepository = ListingRepository(database.listingDao())
        
        setContent {
            FarmerBaseTheme {
                val navController = rememberNavController()
                
                var isLoggedIn by remember { mutableStateOf(authManager.isUserLoggedIn()) }
                var currentUser by remember { mutableStateOf<AppUser?>(null) }
                var isLoading by remember { mutableStateOf(true) }
                var isAdminPortal by remember { mutableStateOf(false) }

                fun checkUserStatus() {
                    if (isLoggedIn) {
                        val uid = authManager.getCurrentUserUid() ?: ""
                        repository.getUser(uid, { user ->
                            currentUser = user
                            isLoading = false
                            
                            if (user != null) {
                                FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                                    repository.updateFcmToken(uid, token)
                                }
                            }
                        }, { isLoading = false })
                    } else {
                        isLoading = false
                        currentUser = null
                    }
                }

                LaunchedEffect(isLoggedIn) {
                    checkUserStatus()
                }

                if (isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { 
                        CircularProgressIndicator() 
                    }
                } else if (!isLoggedIn) {
                    if (isAdminPortal) {
                        AdminAuthScreen(authManager, repository, { 
                            isLoggedIn = true
                            isAdminPortal = false
                        }, { isAdminPortal = false })
                    } else {
                        LoginScreen(authManager, repository, { isLoggedIn = true }, { isAdminPortal = true })
                    }
                } else if (currentUser == null) {
                    RoleSelectionScreen(repository, authManager) { checkUserStatus() }
                } else if (currentUser!!.role == "admin") {
                    AdminDashboardScreen(
                        authManager = authManager,
                        repository = repository,
                        onLogout = { isLoggedIn = false }
                    )
                } else if (!currentUser!!.profileCompleted) {
                    when (currentUser!!.role) {
                        "farmer" -> FarmerRegistrationScreen(repository, authManager) { checkUserStatus() }
                        "buyer" -> BuyerRegistrationScreen(repository, authManager) { checkUserStatus() }
                        "transporter" -> TransporterRegistrationScreen(repository, authManager) { checkUserStatus() }
                    }
                } else {
                    val role = currentUser!!.role
                    Scaffold(
                        bottomBar = { BottomNav(navController, role) }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = when(role) {
                                "farmer" -> "farmer_dashboard"
                                "buyer" -> "browse_listings"
                                "transporter" -> "transporter_dashboard"
                                else -> "profile"
                            },
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            // Farmer Routes
                            composable("farmer_dashboard") { FarmerDashboardScreen(repository, authManager) }
                            composable("view_listings") { ViewListingsScreen(repository) }
                            composable("add_produce") { AddProduceScreen(repository, authManager) { navController.navigate("farmer_dashboard") }}
                            composable("farmer_analytics") { FarmerAnalyticsScreen(analyticsManager, authManager) }
                            
                            // Buyer Routes
                            composable("browse_listings") { BrowseListingsScreen(listingRepository, navController) }
                            composable("listing_detail/{listingId}") { backStackEntry ->
                                val listingId = backStackEntry.arguments?.getString("listingId") ?: ""
                                ListingDetailScreen(listingId, repository, authManager) { navController.navigate("buyer_orders") }
                            }
                            composable("buyer_orders") { BuyerOrdersScreen(repository, authManager, navController) }
                            composable("buyer_analytics") { BuyerAnalyticsScreen(analyticsManager, authManager) }

                            // Transporter Routes
                            composable("transporter_dashboard") { 
                                TransporterDashboardScreen(repository, authManager) { deliveryId ->
                                    navController.navigate("delivery_map/$deliveryId")
                                } 
                            }
                            composable("delivery_map/{deliveryId}") { backStackEntry ->
                                val deliveryId = backStackEntry.arguments?.getString("deliveryId") ?: ""
                                DeliveryMapScreen(deliveryId, repository)
                            }

                            composable("profile") { 
                                ProfileScreen(authManager, repository) {
                                    isLoggedIn = false
                                } 
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNav(navController: NavHostController, role: String) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar {
        when (role) {
            "farmer" -> {
                NavigationBarItem(icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Sales") }, selected = currentRoute == "farmer_dashboard", onClick = { navController.navigate("farmer_dashboard") })
                NavigationBarItem(icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("Market") }, selected = currentRoute == "view_listings", onClick = { navController.navigate("view_listings") })
                NavigationBarItem(icon = { Icon(Icons.Default.Add, null) }, label = { Text("Sell") }, selected = currentRoute == "add_produce", onClick = { navController.navigate("add_produce") })
            }
            "buyer" -> {
                NavigationBarItem(icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("Browse") }, selected = currentRoute == "browse_listings", onClick = { navController.navigate("browse_listings") })
                NavigationBarItem(icon = { Icon(Icons.Default.ShoppingCart, null) }, label = { Text("Orders") }, selected = currentRoute == "buyer_orders", onClick = { navController.navigate("buyer_orders") })
                NavigationBarItem(icon = { Icon(Icons.Default.BarChart, null) }, label = { Text("Stats") }, selected = currentRoute == "buyer_analytics", onClick = { navController.navigate("buyer_analytics") })
            }
            "transporter" -> {
                NavigationBarItem(icon = { Icon(Icons.Default.LocalShipping, null) }, label = { Text("Deliveries") }, selected = currentRoute == "transporter_dashboard", onClick = { navController.navigate("transporter_dashboard") })
            }
        }
        NavigationBarItem(icon = { Icon(Icons.Default.Person, null) }, label = { Text("Profile") }, selected = currentRoute == "profile", onClick = { navController.navigate("profile") })
    }
}
