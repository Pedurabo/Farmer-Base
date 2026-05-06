package com.example.farmerbase.services

import com.example.farmerbase.repository.FirestoreRepository
import kotlinx.coroutines.delay
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * Enhanced Payment Manager for FarmerBase.
 * Communicates with the Unified Payment Node.js Backend with security headers.
 */
class PaymentManager(private val repository: FirestoreRepository) {

    // Base URL of your Node.js backend.
    private val BASE_URL = "https://your-payment-backend.herokuapp.com/"
    
    // SECURITY: This must match the INTERNAL_API_KEY set in your Node.js environment.
    // In production, move this to local.properties or use encrypted shared preferences.
    private val INTERNAL_API_KEY = "YOUR_SECURE_INTERNAL_API_KEY"

    private val apiService: PaymentApiService by lazy {
        // 1. Logging Interceptor for debugging
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        // 2. Security Interceptor to add X-API-KEY header
        val headerInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("X-API-KEY", INTERNAL_API_KEY)
                .addHeader("Content-Type", "application/json")
                .build()
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor(headerInterceptor)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(PaymentApiService::class.java)
    }

    /**
     * Step 1: Initiate Payment
     * Now includes secure header injection via OkHttp Interceptor.
     */
    fun initiatePayment(
        orderId: String,
        amount: Double,
        phone: String,
        network: String, // "MTN" or "AIRTEL"
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // Record 'pending' locally for UI responsiveness
        repository.recordPayment(orderId, amount, "UGX", "pending", {
            
            val request = PaymentRequest(orderId, amount, phone, network)
            
            apiService.initiatePayment(request).enqueue(object : Callback<PaymentResponse> {
                override fun onResponse(call: Call<PaymentResponse>, response: Response<PaymentResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        onSuccess(orderId)
                    } else {
                        // Handle server-side security/validation errors
                        val errorMsg = response.body()?.error ?: "Payment initiation rejected by server"
                        onFailure(Exception(errorMsg))
                    }
                }

                override fun onFailure(call: Call<PaymentResponse>, t: Throwable) {
                    onFailure(Exception("Network error: ${t.message}"))
                }
            })
            
        }, onFailure)
    }

    /**
     * Step 2: Confirm Payment (Simulation)
     * For production, wait for the Firestore Real-time listener to trigger status change.
     */
    suspend fun simulateConfirmPayment(
        orderId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        delay(2000) 
        repository.updateBuyerOrderStatus(orderId, "confirmed", "held", {
            onSuccess()
        }, onFailure)
    }

    /**
     * Step 3: Release Payment
     * Moves funds from Escrow (held) to Farmer (released) upon delivery confirmation.
     */
    fun releasePayment(
        orderId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        repository.updateBuyerOrderStatus(orderId, "completed", "released", {
            onSuccess()
        }, onFailure)
    }
}
