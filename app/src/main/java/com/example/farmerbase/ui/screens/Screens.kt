package com.example.farmerbase.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.farmerbase.auth.AuthManager
import com.example.farmerbase.models.*
import com.example.farmerbase.repository.FirestoreRepository

@Composable
fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun LoginScreen(
    authManager: AuthManager, 
    repository: FirestoreRepository,
    onLoginSuccess: () -> Unit,
    onAdminPortal: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 for Phone, 1 for Email
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF0F2F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(60.dp))
            
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Agriculture, 
                    contentDescription = null, 
                    tint = Color.White, 
                    modifier = Modifier.size(48.dp)
                )
            }
            
            Spacer(Modifier.height(16.dp))
            Text(
                "FarmerBase", 
                style = MaterialTheme.typography.displaySmall, 
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Your Direct Link to the Farm", 
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
            
            Spacer(Modifier.height(48.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(2.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {}
                    ) {
                        Tab(
                            selected = selectedTab == 0, 
                            onClick = { selectedTab = 0 },
                            unselectedContentColor = Color.Gray
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Phone", fontWeight = FontWeight.Bold)
                            }
                        }
                        Tab(
                            selected = selectedTab == 1, 
                            onClick = { selectedTab = 1 },
                            unselectedContentColor = Color.Gray
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Email", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    AnimatedVisibility(visible = selectedTab == 0, enter = fadeIn(), exit = fadeOut()) {
                        PhoneLoginView(authManager, repository, onLoginSuccess)
                    }
                    
                    if (selectedTab == 1) {
                        EmailLoginView(authManager, repository, onLoginSuccess)
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            
            TextButton(
                onClick = onAdminPortal,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
            ) {
                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Management Portal", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun AdminAuthScreen(
    authManager: AuthManager, 
    repository: FirestoreRepository,
    onAdminLoginSuccess: () -> Unit, 
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var adminKey by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF0F2F5))) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text("Admin Access", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            
            Spacer(Modifier.height(40.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        if (isRegistering) "Register as Administrator" else "Internal Login",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(24.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                        shape = MaterialTheme.shapes.medium
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                            }
                        },
                        shape = MaterialTheme.shapes.medium
                    )

                    if (isRegistering) {
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = adminKey,
                            onValueChange = { adminKey = it },
                            label = { Text("Master Admin Key") },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Required for registration") },
                            leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null) },
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                    
                    Spacer(Modifier.height(32.dp))
                    
                    Button(
                        enabled = !isLoading && email.isNotEmpty() && password.isNotEmpty() && (!isRegistering || adminKey.isNotEmpty()),
                        onClick = {
                            isLoading = true
                            if (isRegistering) {
                                if (adminKey == "FB-ADMIN-2024") {
                                    authManager.registerWithEmail(email, password, { user ->
                                        val adminUser = AppUser(userId = user.uid, role = "admin", profileCompleted = true)
                                        repository.createUser(adminUser, {
                                            isLoading = false
                                            onAdminLoginSuccess()
                                        }, { err ->
                                            isLoading = false
                                            Toast.makeText(context, "Firestore Error: ${err.message}", Toast.LENGTH_LONG).show()
                                        })
                                    }, { err ->
                                        isLoading = false
                                        Toast.makeText(context, "Registration Failed: $err", Toast.LENGTH_LONG).show()
                                    })
                                } else {
                                    isLoading = false
                                    Toast.makeText(context, "Invalid Admin Key", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                authManager.loginWithEmail(email, password, {
                                    isLoading = false
                                    onAdminLoginSuccess()
                                }, { err ->
                                    isLoading = false
                                    Toast.makeText(context, "Login Failed: $err", Toast.LENGTH_LONG).show()
                                })
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text(if (isRegistering) "Create Account" else "Secure Login")
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    
                    TextButton(
                        onClick = { isRegistering = !isRegistering },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isRegistering) "Already have an admin account? Login" else "New Administrator? Register")
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneLoginView(authManager: AuthManager, repository: FirestoreRepository, onLoginSuccess: () -> Unit) {
    var phoneNumber by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var verificationSent by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column {
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it },
            label = { Text("Phone Number") },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("+256 ...") },
            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = MaterialTheme.shapes.medium
        )
        
        Spacer(Modifier.height(16.dp))

        if (!verificationSent) {
            Button(
                onClick = {
                    isLoading = true
                    authManager.sendOtp(phoneNumber, {
                        verificationSent = true
                        isLoading = false
                    }, { error ->
                        isLoading = false
                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                    })
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = phoneNumber.length >= 10 && !isLoading,
                shape = MaterialTheme.shapes.medium
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                else Text("Send Verification Code")
            }
        } else {
            OutlinedTextField(
                value = otp,
                onValueChange = { otp = it },
                label = { Text("Verification Code") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.LockClock, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = MaterialTheme.shapes.medium
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    isLoading = true
                    authManager.verifyOtp(otp, { user ->
                        repository.getUser(user.uid, { appUser ->
                            if (appUser == null) {
                                val newUser = AppUser(userId = user.uid, role = "farmer")
                                repository.createUser(newUser, { onLoginSuccess() }, {})
                            } else {
                                onLoginSuccess()
                            }
                        }, { onLoginSuccess() })
                    }, { error ->
                        isLoading = false
                        Toast.makeText(context, "Error: $error", Toast.LENGTH_SHORT).show()
                    })
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                else Text("Verify & Continue")
            }
        }
    }
}

@Composable
fun EmailLoginView(authManager: AuthManager, repository: FirestoreRepository, onLoginSuccess: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email Address") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            shape = MaterialTheme.shapes.medium
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            shape = MaterialTheme.shapes.medium
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                isLoading = true
                if (isRegistering) {
                    authManager.registerWithEmail(email, password, { user ->
                        val newUser = AppUser(userId = user.uid, role = "farmer")
                        repository.createUser(newUser, { onLoginSuccess() }, {})
                    }, { error ->
                        isLoading = false
                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                    })
                } else {
                    authManager.loginWithEmail(email, password, {
                        onLoginSuccess()
                    }, { error ->
                        isLoading = false
                        Toast.makeText(context, "Login Failed: $error", Toast.LENGTH_SHORT).show()
                    })
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
            else Text(if (isRegistering) "Register" else "Login")
        }
        TextButton(
            onClick = { isRegistering = !isRegistering },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isRegistering) "Already have an account? Login" else "New here? Create account")
        }
    }
}

@Composable
fun RoleSelectionScreen(repository: FirestoreRepository, authManager: AuthManager, onComplete: () -> Unit) {
    var role by remember { mutableStateOf("buyer") }
    var isSaving by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Select Your Role", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))
        
        Text("I am a:", modifier = Modifier.align(Alignment.Start))
        Row(modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = role == "farmer",
                onClick = { role = "farmer" },
                label = { Text("Farmer") },
                modifier = Modifier.weight(1f).padding(4.dp)
            )
            FilterChip(
                selected = role == "buyer",
                onClick = { role = "buyer" },
                label = { Text("Buyer") },
                modifier = Modifier.weight(1f).padding(4.dp)
            )
            FilterChip(
                selected = role == "transporter",
                onClick = { role = "transporter" },
                label = { Text("Transporter") },
                modifier = Modifier.weight(1f).padding(4.dp)
            )
        }
        
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = {
                isSaving = true
                val uid = authManager.getCurrentUserUid() ?: ""
                val updatedUser = AppUser(
                    userId = uid,
                    role = role,
                    profileCompleted = false
                )
                repository.createUser(updatedUser, { onComplete() }, { err ->
                    isSaving = false
                    Toast.makeText(context, "Error: ${err.message}", Toast.LENGTH_SHORT).show()
                })
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSaving
        ) {
            if (isSaving) CircularProgressIndicator(color = Color.White)
            else Text("Continue")
        }
    }
}

@Composable
fun FarmerRegistrationScreen(repository: FirestoreRepository, authManager: AuthManager, onComplete: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var nin by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    val uid = authManager.getCurrentUserUid() ?: ""

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text("Farmer Registration", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("District/Location") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nin, onValueChange = { nin = it }, label = { Text("NIN Number") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                isSaving = true
                val farmer = Farmer(id = uid, name = name, location = location, nin = nin)
                repository.addFarmer(farmer, { onComplete() }, { isSaving = false })
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSaving && name.isNotEmpty()
        ) {
            if (isSaving) CircularProgressIndicator(color = Color.White) else Text("Complete Registration")
        }
    }
}

@Composable
fun BuyerRegistrationScreen(repository: FirestoreRepository, authManager: AuthManager, onComplete: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    val uid = authManager.getCurrentUserUid() ?: ""

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text("Buyer Registration", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                isSaving = true
                val profile = BuyerProfile(id = uid, name = name, businessName = businessName, location = location)
                repository.addBuyerProfile(profile, { onComplete() }, { isSaving = false })
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSaving && name.isNotEmpty()
        ) {
            if (isSaving) CircularProgressIndicator(color = Color.White) else Text("Complete Registration")
        }
    }
}

@Composable
fun TransporterRegistrationScreen(repository: FirestoreRepository, authManager: AuthManager, onComplete: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    val uid = authManager.getCurrentUserUid() ?: ""

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text("Transporter Registration", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle Type") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity (kg)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                isSaving = true
                val transporter = Transporter(id = uid, name = name, vehicleType = vehicleType, capacity = capacity.toDoubleOrNull() ?: 0.0)
                repository.addTransporter(transporter, { onComplete() }, { isSaving = false })
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSaving && name.isNotEmpty()
        ) {
            if (isSaving) CircularProgressIndicator(color = Color.White) else Text("Complete Registration")
        }
    }
}

@Composable
fun ViewListingsScreen(repository: FirestoreRepository) {
    var listings by remember { mutableStateOf<List<ProduceListing>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        repository.fetchAvailableListings({ 
            listings = it
            isLoading = false
        }, { isLoading = false })
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Market Listings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn {
                items(listings) { listing ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(16.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(listing.product, fontWeight = FontWeight.Bold)
                                Text("${listing.quantity} kg @ ${listing.pricePerUnit} UGX")
                                Text("Location: ${listing.location}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(authManager: AuthManager, repository: FirestoreRepository, onLogout: () -> Unit) {
    val uid = authManager.getCurrentUserUid() ?: ""
    var user by remember { mutableStateOf<AppUser?>(null) }

    LaunchedEffect(uid) {
        repository.getUser(uid, { user = it }, {})
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(100.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text("User Profile", style = MaterialTheme.typography.headlineMedium)
        user?.let {
            Text("Role: ${it.role.uppercase()}", style = MaterialTheme.typography.bodyLarge)
            Text("ID: ${it.userId.take(8)}...", color = Color.Gray)
        }
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = {
                authManager.logout()
                onLogout()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Logout")
        }
    }
}

@Composable
fun AddProduceScreen(
    repository: FirestoreRepository, 
    authManager: AuthManager, 
    onSuccess: () -> Unit
) {
    var product by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val uid = authManager.getCurrentUserUid() ?: ""

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    Column(modifier = Modifier.padding(24.dp).fillMaxSize()) {
        Text("List Your Produce", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.LightGray.copy(alpha = 0.3f))
                .clickable { photoPickerLauncher.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            if (selectedImageUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(selectedImageUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                    Text("Add Produce Photo", color = Color.Gray)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = product, onValueChange = { product = it }, label = { Text("Crop Type (e.g. Maize)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = quantity, 
            onValueChange = { quantity = it }, 
            label = { Text("Quantity (kg)") }, 
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = price, 
            onValueChange = { price = it }, 
            label = { Text("Price per kg (UGX)") }, 
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = location, 
            onValueChange = { location = it }, 
            label = { Text("Pickup Location") }, 
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(Modifier.height(24.dp))
        
        Button(
            enabled = !isSaving && product.isNotEmpty() && selectedImageUri != null,
            onClick = {
                isSaving = true
                selectedImageUri?.let { uri ->
                    // Senior Developer fix: Use robust upload implementation
                    repository.uploadProduceImage(context, uri, { downloadUrl ->
                        val listing = ProduceListing(
                            farmerId = uid,
                            product = product,
                            quantity = quantity.toDoubleOrNull() ?: 0.0,
                            pricePerUnit = price.toDoubleOrNull() ?: 0.0,
                            imageUrl = downloadUrl,
                            location = location
                        )
                        repository.addListing(listing, {
                            isSaving = false
                            onSuccess()
                        }, { err ->
                            isSaving = false
                            Toast.makeText(context, "Failed to save: ${err.message}", Toast.LENGTH_SHORT).show()
                        })
                    }, { err ->
                        isSaving = false
                        Toast.makeText(context, "Image upload failed: ${err.message}", Toast.LENGTH_SHORT).show()
                    })
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isSaving) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Uploading Produce...")
                }
            } else {
                Text("Post Listing")
            }
        }
    }
}
